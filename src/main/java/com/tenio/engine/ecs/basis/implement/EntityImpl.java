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

import com.tenio.common.logger.AbstractLogger;
import com.tenio.common.pool.ElementPool;
import com.tenio.engine.ecs.basis.Component;
import com.tenio.engine.ecs.basis.Entity;
import com.tenio.engine.ecs.pool.ComponentPool;
import com.tenio.engine.exception.ComponentIsNotExistedException;
import com.tenio.engine.exception.DuplicatedComponentException;
import java.util.Objects;

/**
 * An ECS logical entity. Construction and mutation belong to its simulation thread; context-owned
 * entity IDs are immutable and retirement is permanent. Attached pooled components are released
 * exactly once when removed or replaced.
 */
public class EntityImpl extends AbstractLogger implements Entity {

    /** Creates an unregistered ECS entity; its identity is assigned by the context. */
    public EntityImpl() {
    }


    private ElementPool<Component>[] componentPools;
    private Component[] components;
    private ContextInfo contextInfo;
    private String id;
    private boolean sealed;
    private boolean retired;

    @Override
    public final String getId() {
        return id;
    }

    @Override
    public final void setId(String id) {
        if (sealed) {
            throw new IllegalStateException("Context-owned entity ID cannot change");
        }
        this.id = Objects.requireNonNull(id, "id");
    }

    /** Seals the identity of a newly registered context-owned entity. */
    final void sealId() {
        Objects.requireNonNull(id, "id");
        sealed = true;
    }

    /** Permanently retires this logical entity and releases every attached component. */
    final void retire() {
        removeAllComponents();
        retired = true;
    }

    @Override
    public ElementPool<Component>[] getComponentPools() {
        return componentPools == null ? null : componentPools.clone();
    }

    @Override
    public ElementPool<Component> getComponentPool(int index) {
        checkIndex(index);
        return componentPools == null ? null : componentPools[index];
    }

    @Override
    public void setComponentPools(ElementPool<Component>[] componentPools) {
        if (this.componentPools == null) {
            Objects.requireNonNull(componentPools, "componentPools");
            if (contextInfo == null || componentPools.length != contextInfo.getNumberComponents()) {
                throw new IllegalArgumentException("Invalid component pool schema");
            }
            this.componentPools = componentPools.clone();
        }
    }

    @Override
    public ContextInfo getContextInfo() {
        return contextInfo;
    }

    @Override
    public void setContextInfo(ContextInfo contextInfo) {
        if (this.contextInfo == null) {
            this.contextInfo = Objects.requireNonNull(contextInfo, "contextInfo");
            components = new Component[contextInfo.getNumberComponents()];
        }
    }

    @Override
    public void setComponent(int index, Component component) {
        requireActive();
        checkIndex(index);
        if (components[index] != null) {
            throw new DuplicatedComponentException();
        }
        attach(index, Objects.requireNonNull(component, "component"));
        components[index] = component;
    }

    @Override
    public void removeComponent(int index) {
        requireActive();
        checkIndex(index);
        if (components[index] == null) {
            throw new ComponentIsNotExistedException();
        }
        replaceComponentInternal(index, null);
    }

    @Override
    public void replaceComponent(int index, Component component) {
        requireActive();
        checkIndex(index);
        replaceComponentInternal(index, component);
    }

    private void replaceComponentInternal(int index, Component replacement) {
        var previous = components[index];
        if (replacement == previous) {
            return;
        }
        if (replacement != null) {
            attach(index, replacement);
        }
        if (previous != null) {
            var pool = getComponentPool(index);
            if (pool instanceof ComponentPool componentPool) {
                componentPool.release(previous, this);
            }
        }
        components[index] = replacement;
    }

    private void attach(int index, Component component) {
        Class<?> expected = contextInfo.getComponentType(index);
        if (expected == null || !expected.isInstance(component)) {
            throw new IllegalArgumentException("Component does not match schema index: " + index);
        }
        var pool = getComponentPool(index);
        if (pool instanceof ComponentPool componentPool) {
            componentPool.claim(component, this);
        }
    }

    @Override
    public Component getComponent(int index) {
        checkIndex(index);
        return components[index];
    }

    @Override
    public Component[] getComponents() {
        return components == null ? new Component[0] : components.clone();
    }

    @Override
    public boolean hasComponent(int index) {
        return components != null && index >= 0 && index < components.length && components[index] != null;
    }

    @Override
    public boolean hasComponents(int... indices) {
        for (int index : indices) {
            if (!hasComponent(index)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean hasAnyComponent(int... indices) {
        for (int index : indices) {
            if (hasComponent(index)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void removeAllComponents() {
        if (components != null) {
            for (int i = 0; i < components.length; i++) {
                if (components[i] != null) {
                    replaceComponentInternal(i, null);
                }
            }
        }
    }

    @Override
    public final boolean equals(Object other) {
        return this == other;
    }

    @Override
    public final int hashCode() {
        return System.identityHashCode(this);
    }

    @Override
    public void reset() {
        removeAllComponents();
    }

    private void requireActive() {
        if (retired) {
            throw new IllegalStateException("Entity has retired");
        }
    }

    private void checkIndex(int index) {
        if (components == null || index < 0 || index >= components.length) {
            throw new IndexOutOfBoundsException("Component index: " + index);
        }
    }
}
