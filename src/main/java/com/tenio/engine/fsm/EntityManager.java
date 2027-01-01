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

import com.tenio.common.logger.SystemLogger;
import com.tenio.engine.exception.DuplicatedEntityException;
import com.tenio.engine.fsm.entity.AbstractEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry for FSM entities. Each registration has its own identity, even when the same object is
 * removed and registered again. Gameplay updates and registration transitions belong to one
 * simulation owner; concurrent lookups are safe.
 */
public final class EntityManager extends SystemLogger {

    /** Creates an empty entity registry for the simulation owner. */
    public EntityManager() {
        this.entities = new ConcurrentHashMap<>();
    }


    private final Map<String, Registration> entities;

    /**
     * Registers an entity without replacing an existing ID.
     *
     * @param entity entity to register
     */
    public void register(AbstractEntity entity) {
        Objects.requireNonNull(entity, "entity");
        String id = Objects.requireNonNull(entity.getId(), "id");
        synchronized (entity) {
            if (entities.putIfAbsent(id, new Registration(entity)) == null) {
                entity.sealIdentity();
            } else if (isErrorEnabled()) {
                error(new DuplicatedEntityException(), "entity id: ", id);
            }
        }
    }

    /**
     * Indicates whether an identifier is registered.
     *
     * @param id entity identifier
     * @return true if present
     */
    public boolean contain(String id) {
        return entities.containsKey(id);
    }

    /**
     * Returns the number of registered entities.
     *
     * @return current registry size
     */
    public long count() {
        return entities.size();
    }

    /**
     * Resolves an identifier to the current registered entity.
     *
     * @param id entity identifier
     * @return entity, or null if absent
     */
    public AbstractEntity get(String id) {
        var entry = registration(id);
        return entry == null ? null : entry.entity();
    }

    /** Resolves the exact lifetime of a registered identifier. */
    Registration registration(String id) {
        return entities.get(id);
    }

    /**
     * Advances registered entities on the owner thread.
     *
     * @param deltaTime seconds between simulation steps
     */
    public void update(float deltaTime) {
        for (var entry : entities.entrySet()) {
            var registration = entry.getValue();
            if (entities.get(entry.getKey()) == registration) {
                registration.entity().update(deltaTime);
            }
        }
    }

    /**
     * Creates an immutable snapshot of the registry membership (entity state remains mutable).
     *
     * @return entities keyed by identifier
     */
    public Map<String, AbstractEntity> gets() {
        var result = new HashMap<String, AbstractEntity>();
        entities.forEach((id, registration) -> result.put(id, registration.entity()));
        return Map.copyOf(result);
    }

    /**
     * Removes the current registration for an identifier, invalidating its delayed messages.
     *
     * @param id entity identifier
     */
    public void remove(String id) {
        entities.remove(id);
    }

    /** Removes every registration, invalidating pending messages for each lifetime. */
    public void clear() {
        entities.clear();
    }

    /** Unique registry membership object; equality checks must use identity, not record equality. */
    record Registration(AbstractEntity entity) {
    }
}
