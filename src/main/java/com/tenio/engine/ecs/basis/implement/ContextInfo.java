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

import java.util.Arrays;
import java.util.Objects;

/** Immutable context schema. Component names and types are defensively copied at setup. */
public final class ContextInfo {

    private final String[] componentNames;
    private final Class<?>[] componentTypes;
    private final String name;

    /**
     * Creates a component schema.
     *
     * @param name context name
     * @param componentNames component names indexed by slot
     * @param componentTypes component classes indexed by slot
     * @param numberComponents number of component slots
     */
    public ContextInfo(String name, String[] componentNames, Class<?>[] componentTypes, int numberComponents) {
        this.name = Objects.requireNonNull(name, "name");
        this.componentNames = Objects.requireNonNull(componentNames, "componentNames").clone();
        this.componentTypes = Objects.requireNonNull(componentTypes, "componentTypes").clone();
        if (numberComponents < 0 || this.componentNames.length != numberComponents
                || this.componentTypes.length != numberComponents) {
            throw new IllegalArgumentException("Inconsistent component schema");
        }
    }

    /**
     * Returns the context name.
     *
     * @return context name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns a defensive copy of the slot names.
     *
     * @return component names
     */
    public String[] getComponentNames() {
        return componentNames.clone();
    }

    /**
     * Returns a defensive copy of the slot types.
     *
     * @return component types
     */
    public Class<?>[] getComponentTypes() {
        return componentTypes.clone();
    }

    /**
     * Returns a single slot type without copying the complete schema.
     *
     * @param index component slot
     * @return component type or null for a reserved slot
     * @since 1.1.0
     */
    public Class<?> getComponentType(int index) {
        return componentTypes[index];
    }

    /**
     * Returns the number of slots in the immutable schema.
     *
     * @return component slot count
     */
    public int getNumberComponents() {
        return componentTypes.length;
    }

    @Override
    public String toString() {
        return String.format("ContextInfo{name=%s, numberComponents=%d, componentNames=%s}", name,
                getNumberComponents(), Arrays.toString(componentNames));
    }
}
