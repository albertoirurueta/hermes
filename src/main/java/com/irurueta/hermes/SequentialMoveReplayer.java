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
 * Replays the sequential moves of a merged list using a {@link MovableSequence}.
 * <p>
 * Each entry of the merged list (taken in its initial order) is moved to the first position its identity has in
 * the new list, provided that position is inside the list and differs from its current position. A move removes the
 * entry and re-inserts it at {@code min(target, size)}, which can displace the entries visited later, so cascading
 * moves are reported exactly as the original array based algorithm does. Current positions are ranks in the
 * sequence, so every step costs O(1) (small lists) or O(log N) (large lists) instead of O(N).
 *
 * @param <T> type of items.
 */
final class SequentialMoveReplayer<T> {

    /**
     * Constructor.
     */
    SequentialMoveReplayer() {
        // stateless
    }

    /**
     * Replays moves.
     *
     * @param merged merged list entries; must be distinct instances.
     * @param newItems new items.
     * @return moved changes in replay order.
     * @throws IllegalArgumentException if any parameter is null.
     */
    List<MovedListItemChange<T>> replay(final List<SequentialMergePlan.Entry<T>> merged, final List<T> newItems) {
        if (merged == null || newItems == null) {
            throw new IllegalArgumentException("merged and newItems are required");
        }
        final var moves = new ArrayList<MovedListItemChange<T>>();
        final var size = merged.size();
        final var sequence = MovableSequences.create(merged);
        for (final var entry : merged) {
            final var pos1 = sequence.indexOf(entry);
            final var pos2 = entry.target();
            if (pos2 < size && pos1 != pos2) {
                moves.add(new MovedListItemChange<>(entry.item(), newItems.get(pos2), pos1, pos2));
                sequence.remove(entry);
                sequence.insertAt(entry, Math.min(pos2, sequence.size()));
            }
        }
        return moves;
    }
}
