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

package com.tenio.engine.ecs.pool;

import com.tenio.common.constant.CommonConstant;
import com.tenio.common.exception.NullElementPoolException;
import com.tenio.common.logger.SystemLogger;
import com.tenio.common.pool.ElementPool;
import com.tenio.engine.ecs.basis.Component;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.RejectedExecutionException;
import javax.annotation.concurrent.GuardedBy;

/**
 * Bounded, identity-based component pool. A component attached to an entity is unavailable until
 * that exact owner removes it. Callers must initialize the fields of a borrowed component before
 * exposing it as game state. Mutable component state is simulation-owned.
 */
public final class ComponentPool extends SystemLogger implements ElementPool<Component> {

    /** Default maximum number of pooled components of a single type. */
    private static final int DEFAULT_MAX_CAPACITY = 65_536;
    private final Constructor<? extends Component> constructor;
    private final int maximumCapacity;
    @GuardedBy("this")
    private final Map<Component, Lease> components;
    @GuardedBy("this")
    private final ArrayDeque<Component> available;

    /**
     * Constructs a pool for one component type.
     *
     * @param clazz component implementation with an accessible no-argument constructor
     */
    public ComponentPool(Class<?> clazz) {
        this(clazz, DEFAULT_MAX_CAPACITY);
    }

    /**
     * Constructs a pool with a bounded maximum capacity.
     *
     * @param clazz component implementation with an accessible no-argument constructor
     * @param maximumCapacity maximum number of pooled components
     * @since 1.1.0
     */
    public ComponentPool(Class<?> clazz, int maximumCapacity) {
        this.components = new IdentityHashMap<>();
        this.available = new ArrayDeque<>();
        Objects.requireNonNull(clazz, "clazz");
        if (!Component.class.isAssignableFrom(clazz) || maximumCapacity <= 0) {
            throw new IllegalArgumentException("Invalid component pool type or capacity");
        }
        try {
            constructor = clazz.asSubclass(Component.class).getDeclaredConstructor();
        } catch (ReflectiveOperationException exception) {
            throw new IllegalArgumentException("Cannot create pooled component: " + clazz.getName(), exception);
        }
        this.maximumCapacity = maximumCapacity;
        grow(Math.min(maximumCapacity, CommonConstant.DEFAULT_NUMBER_ELEMENTS_POOL));
    }

    @Override
    public synchronized Component get() {
        if (available.isEmpty()) {
            int remaining = maximumCapacity - components.size();
            if (remaining <= 0) {
                throw new RejectedExecutionException("Component pool is full");
            }
            grow(Math.min(remaining, CommonConstant.ADDITIONAL_NUMBER_ELEMENTS_POOL));
        }
        var component = available.removeFirst();
        components.get(component).borrowed = true;
        return component;
    }

    @Override
    public synchronized void repay(Component element) {
        var lease = components.get(Objects.requireNonNull(element, "element"));
        if (lease == null || !lease.borrowed) {
            throw new NullElementPoolException("Component is not borrowed");
        }
        // Existing callers may request repayment just before removeComponent. Keep the component
        // attached and unavailable until its exact owner actually removes it.
        if (lease.owner == null) {
            release(element, lease);
        }
    }

    /**
     * Attaches a borrowed pooled component to an exact entity instance.
     * Application-created components are not pooled and return false.
     *
     * @param element component to attach
     * @param owner entity that will own the component
     * @return whether the component originated in this pool
     * @since 1.1.0
     */
    public synchronized boolean claim(Component element, Object owner) {
        Objects.requireNonNull(owner, "owner");
        var lease = components.get(Objects.requireNonNull(element, "element"));
        if (lease == null) {
            return false;
        }
        if (!lease.borrowed || lease.owner != null) {
            throw new IllegalStateException("Component is not available for attachment");
        }
        lease.owner = owner;
        return true;
    }

    /**
     * Releases a component attached to the supplied owner. An external component is ignored.
     *
     * @param element previously attached component
     * @param owner entity removing the component
     * @throws NullPointerException if either argument is null
     * @since 1.1.0
     */
    public synchronized void release(Component element, Object owner) {
        Objects.requireNonNull(owner, "owner");
        var lease = components.get(Objects.requireNonNull(element, "element"));
        if (lease != null) {
            if (lease.owner != owner) {
                throw new IllegalStateException("Component belongs to a different owner");
            }
            release(element, lease);
        }
    }

    private void release(Component element, Lease lease) {
        lease.owner = null;
        lease.borrowed = false;
        available.addFirst(element);
    }

    /**
     * Returns all unattached elements to the pool. Cleanup requires that entities have already
     * released their attached components and no caller retains an outstanding borrowed reference.
     */
    @Override
    public synchronized void cleanup() {
        if (components.values().stream().anyMatch(lease -> lease.owner != null)) {
            throw new IllegalStateException("Attached components must be removed before cleanup");
        }
        available.clear();
        components.forEach((element, lease) -> {
            lease.borrowed = false;
            available.addLast(element);
        });
    }

    @Override
    public synchronized int getPoolSize() {
        return components.size();
    }

    @Override
    public synchronized int getAvailableSlot() {
        return available.size();
    }

    /**
     * Checks whether a particular pooled component is checked out.
     *
     * @param element component identity
     * @return true if checked out
     */
    public synchronized boolean isBorrowed(Component element) {
        var lease = components.get(element);
        return lease != null && lease.borrowed;
    }

    private void grow(int count) {
        var added = new ArrayList<Component>(count);
        try {
            for (int i = 0; i < count; i++) {
                added.add(constructor.newInstance());
            }
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException failure) {
            throw new IllegalArgumentException("Cannot create pooled component", failure);
        }
        for (var element : added) {
            components.put(element, new Lease());
            available.addLast(element);
        }
    }

    /** Mutable checkout state owned by the pool monitor. */
    private static final class Lease {
        private boolean borrowed;
        private Object owner;
    }
}
