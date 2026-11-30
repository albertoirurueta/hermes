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

import java.util.List;

/**
 * Ordered sequence of distinct nodes that supports locating a node by identity and moving nodes around.
 * <p>
 * Nodes are tracked by reference identity (never by {@link Object#equals(Object)}), so the same node instance can be
 * removed and re-inserted at a different position. Every node must be a distinct instance within a sequence.
 *
 * @param <N> type of nodes.
 */
interface MovableSequence<N> {

    /**
     * Gets the number of nodes in the sequence.
     *
     * @return number of nodes.
     */
    int size();

    /**
     * Gets the current position (rank) of a node, compared by identity.
     *
     * @param node node to look for.
     * @return zero-based position of the node, or -1 if the node is not in the sequence.
     */
    int indexOf(final N node);

    /**
     * Removes a node from the sequence. Nodes after it shift one position towards the start.
     *
     * @param node node to be removed.
     * @throws IllegalArgumentException if the node is not in the sequence.
     */
    void remove(final N node);

    /**
     * Inserts a node so that it ends up at the given position. Nodes at or after that position shift one position
     * towards the end.
     *
     * @param node  node to be inserted.
     * @param index zero-based position the node will occupy once inserted, between 0 and {@link #size()}.
     * @throws IllegalArgumentException if the index is out of range or the node is already in the sequence.
     */
    void insertAt(final N node, final int index);

    /**
     * Moves a node whose current position is already known to a new position, as a removal followed by an
     * insertion.
     *
     * @param node      node to be moved.
     * @param fromIndex current zero-based position of the node, as returned by {@link #indexOf(Object)}.
     * @param toIndex   zero-based position the node will occupy once re-inserted, between 0 and
     *                  {@link #size()} - 1.
     * @throws IllegalArgumentException if the node is not at fromIndex or toIndex is out of range.
     */
    default void move(final N node, final int fromIndex, final int toIndex) {
        if (indexOf(node) != fromIndex) {
            throw new IllegalArgumentException("node is not at the given position");
        }
        remove(node);
        insertAt(node, toIndex);
    }

    /**
     * Gets a snapshot of the nodes in order.
     *
     * @return new list containing the nodes in sequence order.
     */
    List<N> toList();
}
