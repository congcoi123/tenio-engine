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

package com.tenio.engine.world;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.function.BiFunction;

/**
 * Bounded client-side input replay for one locally controlled entity. Confine to one thread.
 * The application supplies the same pure movement reducer used by its server simulation.
 *
 * @param <T> immutable application input type
 */
public final class InputPrediction<T> {

    private final int capacity;
    private final ArrayDeque<Input<T>> inputs;
    private final BiFunction<WorldEntity, T, WorldEntity> reducer;
    private WorldEntity predicted;
    private long lastSequence;
    private long acknowledged;

    /**
     * Starts prediction from a snapshot of the controlled entity.
     *
     * @param initial  initial authoritative state
     * @param capacity maximum retained unacknowledged inputs
     * @param reducer  deterministic simulation of one input
     */
    public InputPrediction(WorldEntity initial, int capacity,
                           BiFunction<WorldEntity, T, WorldEntity> reducer) {
        this.inputs = new ArrayDeque<>();
        if (capacity <= 0) {
            throw new IllegalArgumentException("Expected a positive prediction capacity");
        }
        this.capacity = capacity;
        this.reducer = Objects.requireNonNull(reducer, "reducer");
        predicted = Objects.requireNonNull(initial, "initial");
    }

    /**
     * Predicts one input. On a full buffer the caller must pause prediction or resynchronize.
     *
     * @param sequence strictly increasing positive input sequence
     * @param input    immutable input
     * @return false when the buffer is full
     */
    public boolean predict(long sequence, T input) {
        Objects.requireNonNull(input, "input");
        if (sequence <= lastSequence) {
            throw new IllegalArgumentException("Expected an increasing input sequence");
        }
        if (inputs.size() >= capacity) {
            return false;
        }
        var next = reduce(predicted, input);
        inputs.addLast(new Input<>(sequence, input));
        predicted = next;
        lastSequence = sequence;
        return true;
    }

    /**
     * Replaces the prediction baseline, then replays all inputs above the server watermark.
     * Pass only frames accepted by the current stream's replica.
     *
     * @param state           authoritative snapshot of the controlled entity
     * @param throughSequence highest input incorporated by the server
     * @return updated prediction
     */
    public WorldEntity reconcile(WorldEntity state, long throughSequence) {
        if (state.id() != predicted.id() || throughSequence < acknowledged) {
            throw new IllegalArgumentException("Invalid prediction baseline");
        }
        var next = state;
        for (var input : inputs) {
            if (input.sequence() > throughSequence) {
                next = reduce(next, input.value());
            }
        }
        while (!inputs.isEmpty() && inputs.getFirst().sequence() <= throughSequence) {
            inputs.removeFirst();
        }
        predicted = next;
        acknowledged = throughSequence;
        lastSequence = Math.max(lastSequence, throughSequence);
        return predicted;
    }

    /**
     * Returns the current predicted state.
     *
     * @return immutable predicted state
     */
    public WorldEntity state() {
        return predicted;
    }

    private WorldEntity reduce(WorldEntity state, T input) {
        var result = reducer.apply(state, input);
        if (result == null || result.id() != state.id()) {
            throw new IllegalStateException("Prediction reducer must preserve the controlled entity");
        }
        return result;
    }

    /** An immutable predicted-input entry retaining the sequence and application input. */
    private record Input<T>(long sequence, T value) {
    }
}
