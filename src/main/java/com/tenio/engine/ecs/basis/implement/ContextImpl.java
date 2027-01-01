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

package com.tenio.engine.ecs.basis.implement;

import com.tenio.common.pool.ElementPool;
import com.tenio.engine.ecs.basis.Component;
import com.tenio.engine.ecs.basis.Context;
import com.tenio.engine.ecs.pool.ComponentPool;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.RejectedExecutionException;

/**
 * Context-owned entity lifecycle. Logical entity references and IDs are never recycled, so stale
 * references cannot destroy replacement entities. Components may be pooled by their declared type.
 * Registry operations are serialized; mutable entity and component state remains simulation-owned.
 *
 * @param <T> entity type
 */
public class ContextImpl<T extends EntityImpl> implements Context<T> {

    /** Maximum active entities in a default context. */
    private static final int DEFAULT_ENTITY_CAPACITY = 65_536;
    private final Map<String, T> entities;
    private final ContextInfo contextInfo;
    private final Constructor<T> constructor;
    private final ElementPool<Component>[] componentPools;
    private final int entityCapacity;

    /**
     * Constructs a context and resolves immutable component/constructor metadata once.
     *
     * @param contextInfo component schema
     * @param clazz entity implementation
     */
    public ContextImpl(ContextInfo contextInfo, Class<T> clazz) {
        this(contextInfo, clazz, DEFAULT_ENTITY_CAPACITY);
    }

    /**
     * Constructs a context with an explicit active-entity capacity.
     *
     * @param contextInfo component schema
     * @param clazz entity implementation
     * @param entityCapacity maximum active entities
     * @since 1.1.0
     */
    public ContextImpl(ContextInfo contextInfo, Class<T> clazz, int entityCapacity) {
        this.entities = new LinkedHashMap<>();
        this.contextInfo = Objects.requireNonNull(contextInfo, "contextInfo");
        if (entityCapacity <= 0 || entityCapacity == Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Entity capacity must be positive");
        }
        this.entityCapacity = entityCapacity;
        try {
            constructor = Objects.requireNonNull(clazz, "clazz").getDeclaredConstructor();
        } catch (ReflectiveOperationException exception) {
            throw new IllegalArgumentException("Cannot create context entity", exception);
        }
        var types = contextInfo.getComponentTypes();
        componentPools = new ComponentPool[types.length];
        for (int i = 0; i < types.length; i++) {
            if (types[i] != null) {
                componentPools[i] = new ComponentPool(types[i], entityCapacity + 1);
            }
        }
    }

    @Override
    public synchronized T createEntity() {
        if (entities.size() >= entityCapacity) {
            throw new RejectedExecutionException("Context entity capacity exhausted");
        }
        try {
            var entity = constructor.newInstance();
            entity.setContextInfo(contextInfo);
            entity.setId(UUID.randomUUID().toString());
            entity.setComponentPools(componentPools);
            entity.sealId();
            entities.put(entity.getId(), entity);
            return entity;
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException failure) {
            throw new IllegalArgumentException("Cannot create context entity", failure);
        }
    }

    @Override
    public synchronized T getEntity(String entityId) {
        return entities.get(entityId);
    }

    @Override
    public synchronized void destroyEntity(T entity) {
        Objects.requireNonNull(entity, "entity");
        if (entities.get(entity.getId()) == entity) {
            entity.retire();
            entities.remove(entity.getId());
        }
    }

    @Override
    public synchronized boolean hasEntity(T entity) {
        return entity != null && entities.get(entity.getId()) == entity;
    }

    @Override
    public synchronized Map<String, T> getEntities() {
        return Map.copyOf(entities);
    }

    @Override
    public ContextInfo getContextInfo() {
        return contextInfo;
    }

    @Override
    public synchronized int getEntitiesCount() {
        return entities.size();
    }

    @Override
    public synchronized void destroyAllEntities() {
        for (var entity : List.copyOf(entities.values())) {
            destroyEntity(entity);
        }
    }

    @Override
    public synchronized void reset() {
        destroyAllEntities();
        for (var componentPool : componentPools) {
            if (componentPool != null) {
                componentPool.cleanup();
            }
        }
    }
}
