/*
 * Copyright (C) 2025 Alberto Irurueta Carro (alberto@irurueta.com)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.irurueta.hermes;

import java.util.ArrayList;
import java.util.List;

/**
 * {@link MovableSequence} backed by an {@link ArrayList}.
 * <p>
 * Lookup by identity is a linear scan and removal/insertion shift elements, so every operation is O(N). Its low
 * constant factor makes it the best choice for small sequences.
 *
 * @param <N> type of nodes.
 */
final class ArrayListMovableSequence<N> implements MovableSequence<N> {

    /**
     * Message of the exception thrown when an index is out of range.
     */
    private static final String INDEX_OUT_OF_RANGE = "index out of range";

    /**
     * Nodes in sequence order.
     */
    private final List<N> nodes;

    /**
     * Constructor.
     *
     * @param initial initial nodes in order; copied, so later changes to it are not reflected.
     * @throws IllegalArgumentException if the list is null.
     */
    ArrayListMovableSequence(final List<N> initial) {
        if (initial == null) {
            throw new IllegalArgumentException("initial list must not be null");
        }
        nodes = new ArrayList<>(initial);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int size() {
        return nodes.size();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int indexOf(final N node) {
        final var count = nodes.size();
        for (var i = 0; i < count; i++) {
            if (nodes.get(i) == node) {
                return i;
            }
        }
        return -1;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void remove(final N node) {
        final var index = indexOf(node);
        if (index < 0) {
            throw new IllegalArgumentException("node is not in the sequence");
        }
        nodes.remove(index);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void insertAt(final N node, final int index) {
        if (index < 0 || index > nodes.size()) {
            throw new IllegalArgumentException(INDEX_OUT_OF_RANGE);
        }
        if (indexOf(node) >= 0) {
            throw new IllegalArgumentException("node is already in the sequence");
        }
        nodes.add(index, node);
    }

    /**
     * {@inheritDoc}
     * The known position avoids scanning the list to locate the node.
     */
    @Override
    public void move(final N node, final int fromIndex, final int toIndex) {
        if (fromIndex < 0 || fromIndex >= nodes.size() || nodes.get(fromIndex) != node) {
            throw new IllegalArgumentException("node is not at the given position");
        }
        if (toIndex < 0 || toIndex >= nodes.size()) {
            throw new IllegalArgumentException(INDEX_OUT_OF_RANGE);
        }
        nodes.remove(fromIndex);
        nodes.add(toIndex, node);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<N> toList() {
        return new ArrayList<>(nodes);
    }
}
