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
 * Factory of {@link MovableSequence} instances choosing the implementation by size.
 */
final class MovableSequences {

    /**
     * Utility class, not instantiable.
     */
    private MovableSequences() {
    }

    /**
     * Creates a sequence holding the given nodes, array-based for small inputs and tree-based from
     * {@link StrategyThresholds#TREE_SEQUENCE_MIN_ITEMS} nodes.
     *
     * @param initial initial nodes in order; copied.
     * @param <N>     type of nodes.
     * @return new movable sequence.
     * @throws IllegalArgumentException if the list is null.
     */
    static <N> MovableSequence<N> create(final List<N> initial) {
        if (initial == null) {
            throw new IllegalArgumentException("initial list must not be null");
        }
        if (initial.size() >= StrategyThresholds.TREE_SEQUENCE_MIN_ITEMS) {
            return new TreapMovableSequence<>(initial);
        }
        return new ArrayListMovableSequence<>(initial);
    }
}
