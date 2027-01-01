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
import com.tenio.engine.ecs.basis.Entity;
import com.tenio.engine.ecs.basis.implement.ContextInfo;
import com.tenio.engine.ecs.basis.implement.EntityImpl;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.RejectedExecutionException;

/**
 * Explicitly borrowed, bounded entity storage. Each checkout receives a new logical ID. Never
 * retain an entity reference after repayment. Contexts expose long-lived identity handles and
 * therefore allocate fresh logical entities rather than recycling an exposed Java object.
 */
public final class EntityPool extends SystemLogger implements ElementPool<Entity> {

    /** Default maximum allocated entities in an explicit pool. */
    private static final int DEFAULT_MAX_CAPACITY = 65_536;
    private final Constructor<? extends EntityImpl> constructor;
    private final ContextInfo contextInfo;
    private final int maximumCapacity;
    private final Map<Entity, Boolean> elements;
    private final ArrayDeque<Entity> available;

    /**
     * Creates bounded storage for explicitly borrowed entities.
     *
     * @param clazz entity implementation with an accessible no-argument constructor
     * @param contextInfo component schema
     */
    public EntityPool(Class<? extends EntityImpl> clazz, ContextInfo contextInfo) {
        this(clazz, contextInfo, DEFAULT_MAX_CAPACITY);
    }

    /**
     * Creates explicitly bounded entity storage.
     *
     * @param clazz entity implementation with an accessible no-argument constructor
     * @param contextInfo component schema
     * @param maximumCapacity maximum allocated entities
     * @since 1.1.0
     */
    public EntityPool(Class<? extends EntityImpl> clazz, ContextInfo contextInfo, int maximumCapacity) {
        this.elements = new IdentityHashMap<>();
        this.available = new ArrayDeque<>();
        this.contextInfo = Objects.requireNonNull(contextInfo, "contextInfo");
        if (maximumCapacity <= 0) {
            throw new IllegalArgumentException("Entity pool capacity must be positive");
        }
        try {
            constructor = Objects.requireNonNull(clazz, "clazz").getDeclaredConstructor();
        } catch (ReflectiveOperationException exception) {
            throw new IllegalArgumentException("Cannot create pooled entity", exception);
        }
        this.maximumCapacity = maximumCapacity;
        grow(Math.min(maximumCapacity, CommonConstant.DEFAULT_NUMBER_ELEMENTS_POOL));
    }

    @Override
    public synchronized Entity get() {
        if (available.isEmpty()) {
            int remaining = maximumCapacity - elements.size();
            if (remaining <= 0) {
                throw new RejectedExecutionException("Entity pool is full");
            }
            grow(Math.min(remaining, CommonConstant.ADDITIONAL_NUMBER_ELEMENTS_POOL));
        }
        var entity = available.removeFirst();
        entity.setId(UUID.randomUUID().toString());
        elements.put(entity, true);
        return entity;
    }

    @Override
    public synchronized void repay(Entity element) {
        if (!Boolean.TRUE.equals(elements.get(Objects.requireNonNull(element, "element")))) {
            throw new NullElementPoolException("Entity is not borrowed");
        }
        element.reset();
        elements.put(element, false);
        available.addFirst(element);
    }

    /** Returns all elements; callers must stop accessing borrowed references before cleanup. */
    @Override
    public synchronized void cleanup() {
        available.clear();
        for (var element : elements.keySet()) {
            element.reset();
            elements.put(element, false);
            available.addLast(element);
        }
    }

    @Override
    public synchronized int getPoolSize() {
        return elements.size();
    }

    @Override
    public synchronized int getAvailableSlot() {
        return available.size();
    }

    private void grow(int count) {
        var added = new ArrayList<Entity>(count);
        try {
            for (int i = 0; i < count; i++) {
                var entity = constructor.newInstance();
                entity.setContextInfo(contextInfo);
                added.add(entity);
            }
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException failure) {
            throw new IllegalArgumentException("Cannot create pooled entity", failure);
        }
        for (var element : added) {
            elements.put(element, false);
            available.addLast(element);
        }
    }
}
