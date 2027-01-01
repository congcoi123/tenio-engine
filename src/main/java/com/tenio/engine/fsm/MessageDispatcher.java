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

package com.tenio.engine.fsm;

import com.tenio.engine.constant.EngineConstant;
import com.tenio.engine.fsm.entity.AbstractEntity;
import com.tenio.engine.fsm.entity.Telegram;
import com.tenio.engine.message.ExtraMessage;
import com.tenio.engine.time.MonotonicDeadline;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongSupplier;

/**
 * Simulation-owned message dispatcher. Immediate delivery executes on the calling thread;
 * schedule only from the owning simulation or serialize callers at the application boundary.
 * Delayed messages use bounded monotonic scheduling and exact receiver identity.
 */
public final class MessageDispatcher {

    /** Maximum pending delayed messages for the default dispatcher. */
    private static final int DEFAULT_CAPACITY = 4096;
    /** Maximum delayed deliveries per update for the default dispatcher. */
    private static final int DEFAULT_DELIVERY_BUDGET = 256;
    /** Chronological ordering with stable FIFO order for equal deadlines. */
    private static final Comparator<Pending> ORDER = (first, second) -> {
        int byDeadline = MonotonicDeadline.compare(first.deadline, second.deadline);
        return byDeadline != 0 ? byDeadline : Long.compare(first.sequence, second.sequence);
    };
    private final PriorityQueue<Pending> telegrams;
    private final EntityManager entityManager;
    private final List<MessageListener> messageListeners;
    private final AtomicBoolean updating;
    private final LongSupplier clock;
    private final int capacity;
    private final int deliveryBudget;
    private long sequence;

    /**
     * Constructs a dispatcher with default capacity and delivery budget.
     *
     * @param manager receiver registry
     */
    public MessageDispatcher(EntityManager manager) {
        this(manager, DEFAULT_CAPACITY, DEFAULT_DELIVERY_BUDGET, System::nanoTime);
    }

    /**
     * Constructs a dispatcher with explicit limits.
     *
     * @param manager receiver registry
     * @param capacity maximum pending messages
     * @param deliveryBudget maximum deliveries per update
     * @since 1.1.0
     */
    public MessageDispatcher(EntityManager manager, int capacity, int deliveryBudget) {
        this(manager, capacity, deliveryBudget, System::nanoTime);
    }

    /** Supplies a deterministic clock for package-level tests. */
    MessageDispatcher(EntityManager manager, int capacity, int deliveryBudget, LongSupplier clock) {
        this.telegrams = new PriorityQueue<>(ORDER);
        this.messageListeners = new CopyOnWriteArrayList<>();
        this.updating = new AtomicBoolean();
        entityManager = Objects.requireNonNull(manager, "manager");
        this.clock = Objects.requireNonNull(clock, "clock");
        if (capacity <= 0 || deliveryBudget <= 0) {
            throw new IllegalArgumentException("Capacity and delivery budget must be positive");
        }
        this.capacity = capacity;
        this.deliveryBudget = deliveryBudget;
    }

    /**
     * Delivers immediately or schedules bounded delayed work. The original receiver instance must
     * remain registered at delivery. No application callback executes under the queue monitor.
     *
     * @param delay delay in seconds; nonpositive values are immediate
     * @param sender sender ID
     * @param receiver receiver ID
     * @param msgType application message type
     * @param info message payload
     * @throws RejectedExecutionException when the delayed mailbox is full
     */
    public void dispatchMessage(double delay, String sender, String receiver, int msgType,
                                ExtraMessage info) {
        if (!Double.isFinite(delay)) {
            throw new IllegalArgumentException("delay must be finite");
        }
        var recipient = entityManager.registration(receiver);
        if (recipient == null) {
            return;
        }
        var telegram = new Telegram(0, sender, receiver, msgType, info);
        if (delay <= EngineConstant.SEND_MSG_IMMEDIATELY) {
            discharge(recipient.entity(), telegram);
        } else {
            long deadline = MonotonicDeadline.afterSeconds(clock.getAsLong(), delay);
            telegram.setDelayTime(delay);
            synchronized (telegrams) {
                if (telegrams.size() >= capacity) {
                    throw new RejectedExecutionException("FSM delayed mailbox is full");
                }
                telegrams.add(new Pending(deadline, sequence++, recipient, telegram));
            }
        }
    }

    /**
     * Delivers due messages up to the configured per-update budget. Reentrant or concurrent
     * updates do not start a second drain. An entry is removed before invoking callbacks.
     *
     * @param deltaTime simulation delta; timers use the injected monotonic clock
     */
    public void update(float deltaTime) {
        if (!updating.compareAndSet(false, true)) {
            return;
        }
        try {
            long now = clock.getAsLong();
            for (int delivered = 0; delivered < deliveryBudget; delivered++) {
                Pending pending;
                synchronized (telegrams) {
                    var first = telegrams.peek();
                    if (first == null || !MonotonicDeadline.isDue(now, first.deadline)) {
                        return;
                    }
                    pending = telegrams.remove();
                }
                if (entityManager.registration(pending.telegram.getReceiver()) == pending.receiver) {
                    discharge(pending.receiver.entity(), pending.telegram);
                }
            }
        } finally {
            updating.set(false);
        }
    }

    private void discharge(AbstractEntity receiver, Telegram message) {
        boolean handled = receiver.handleMessage(message);
        for (var listener : messageListeners) {
            listener.onListen(message, handled);
        }
    }

    /**
     * Registers an observation callback.
     *
     * @param listener listener invoked on the delivery thread
     */
    public void listen(MessageListener listener) {
        messageListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Releases pending delayed work and observation listeners. */
    public void clear() {
        synchronized (telegrams) {
            telegrams.clear();
        }
        messageListeners.clear();
    }

    /** A queued message bound to its receiver and immutable scheduling metadata. */
    private record Pending(long deadline, long sequence, EntityManager.Registration receiver, Telegram telegram) {
    }
}
