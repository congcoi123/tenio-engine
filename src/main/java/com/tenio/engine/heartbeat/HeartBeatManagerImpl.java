/*
The MIT License

Copyright (c) 2016-2027 kong <congcoi123@gmail.com>

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
THE SOFTWARE.
*/

package com.tenio.engine.heartbeat;

import com.tenio.common.logger.SystemLogger;
import com.tenio.engine.message.ExtraMessage;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import javax.annotation.concurrent.GuardedBy;
import javax.annotation.concurrent.ThreadSafe;

/**
 * Owns at most the configured number of heartbeat loops. Admission and shutdown are serialized;
 * application callbacks execute outside the manager and mailbox monitors. Stopping loops retain
 * their admission slot until they actually exit.
 */
@ThreadSafe
public final class HeartBeatManagerImpl extends SystemLogger implements HeartBeatManager {

    /** Default maximum pending messages for one heartbeat. */
    private static final int DEFAULT_MESSAGE_CAPACITY = 1024;
    private final int messageCapacity;
    @GuardedBy("this")
    private final Map<String, Registration> registrations;
    @GuardedBy("this")
    private int capacity;
    @GuardedBy("this")
    private boolean closing;

    /** Constructs a manager with the default per-heartbeat message capacity. */
    public HeartBeatManagerImpl() {
        this(DEFAULT_MESSAGE_CAPACITY);
    }

    /**
     * Constructs a manager with an explicit bounded delayed-message capacity.
     *
     * @param messageCapacity maximum pending messages per heartbeat
     * @since 1.1.0
     */
    public HeartBeatManagerImpl(int messageCapacity) {
        this.registrations = new HashMap<>();
        if (messageCapacity <= 0) {
            throw new IllegalArgumentException("Message capacity must be positive");
        }
        this.messageCapacity = messageCapacity;
    }

    @Override
    public synchronized void initialize(int maxHeartbeat) {
        if (maxHeartbeat <= 0) {
            throw new IllegalArgumentException("maxHeartbeat must be positive");
        }
        if (capacity != 0 || !registrations.isEmpty()) {
            throw new IllegalStateException("Heartbeat manager is already initialized or stopping");
        }
        closing = false;
        capacity = maxHeartbeat;
    }

    @Override
    public synchronized void create(String id, AbstractHeartBeat heartbeat) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(heartbeat, "heartbeat");
        if (capacity == 0 || closing) {
            throw new IllegalStateException("Heartbeat manager is not accepting loops");
        }
        if (registrations.containsKey(id)) {
            throw new IllegalArgumentException("Heartbeat id already exists: " + id);
        }
        if (registrations.size() >= capacity) {
            throw new RejectedExecutionException("Heartbeat capacity exhausted");
        }
        if (registrations.values().stream().anyMatch(registration -> registration.heartbeat == heartbeat)) {
            throw new IllegalArgumentException("Heartbeat instance already registered");
        }
        var registration = new Registration(heartbeat);
        heartbeat.setMessageListener(registration.messages);
        registration.thread = Thread.ofPlatform().name("tenio-heartbeat-" + id)
                .unstarted(() -> run(id, registration));
        registrations.put(id, registration);
        try {
            registration.thread.start();
        } catch (RuntimeException | Error failure) {
            registrations.remove(id);
            throw failure;
        }
    }

    private void run(String id, Registration registration) {
        try {
            registration.heartbeat.call();
        } catch (RuntimeException failure) {
            if (isErrorEnabled()) {
                error(failure, "Heartbeat failed: ", id);
            }
            throw failure;
        } finally {
            synchronized (this) {
                registrations.remove(id, registration);
                notifyAll();
                if (closing && registrations.isEmpty()) {
                    capacity = 0;
                }
            }
        }
    }

    @Override
    public synchronized void dispose(String id) {
        Objects.requireNonNull(id, "id");
        var registration = registrations.get(id);
        if (registration != null) {
            stop(registration);
        }
    }

    /**
     * Waits for all registered loops to terminate. Do not call from a managed heartbeat callback.
     *
     * @param timeout maximum wait
     * @return true if no loops remain, false on timeout
     * @throws InterruptedException if the waiting thread is interrupted
     * @since 1.1.0
     */
    public synchronized boolean awaitQuiescence(Duration timeout) throws InterruptedException {
        long nanos = Objects.requireNonNull(timeout, "timeout").toNanos();
        if (nanos < 0) {
            throw new IllegalArgumentException("Timeout must be nonnegative");
        }
        long start = System.nanoTime();
        while (!registrations.isEmpty()) {
            long remaining = nanos - (System.nanoTime() - start);
            if (remaining <= 0) {
                return false;
            }
            TimeUnit.NANOSECONDS.timedWait(this, remaining);
        }
        return true;
    }

    private static void stop(Registration registration) {
        if (!registration.stopping) {
            registration.stopping = true;
            registration.heartbeat.requestStop();
            registration.thread.interrupt();
            synchronized (registration.messages) {
                registration.messages.clear();
            }
        }
    }

    @Override
    public synchronized boolean contains(String id) {
        var registration = registrations.get(id);
        return registration != null && !registration.stopping;
    }

    @Override
    public synchronized void clear() {
        closing = true;
        for (var registration : registrations.values()) {
            stop(registration);
        }
        if (registrations.isEmpty()) {
            capacity = 0;
        }
    }

    @Override
    public synchronized void sendMessage(String id, ExtraMessage message, double delayTime) {
        Objects.requireNonNull(id, "id");
        var registration = registrations.get(id);
        if (registration == null || registration.stopping) {
            throw new IllegalArgumentException("Heartbeat not found: " + id);
        }
        synchronized (registration.messages) {
            if (registration.messages.size() >= messageCapacity) {
                throw new RejectedExecutionException("Heartbeat mailbox is full: " + id);
            }
            registration.messages.add(HeartbeatMessage.newInstance(message, delayTime));
        }
    }

    @Override
    public void sendMessage(String id, ExtraMessage message) {
        sendMessage(id, message, 0);
    }

    /** Registration state; owned by the manager except the independently locked message queue. */
    private static final class Registration {

        private final AbstractHeartBeat heartbeat;
        private final TreeSet<HeartbeatMessage> messages;
        private Thread thread;
        private boolean stopping;

        private Registration(AbstractHeartBeat heartbeat) {
            this.messages = new TreeSet<>();
            this.heartbeat = heartbeat;
        }
    }
}
