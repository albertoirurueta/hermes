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

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests the {@link MovableSequences} factory.
 */
class MovableSequencesTest {

    /**
     * Verifies that a null initial list is rejected.
     */
    @Test
    void create_whenNull_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> MovableSequences.create(null));
    }

    /**
     * Verifies that the factory picks the implementation by size.
     */
    @Test
    void create_whenAroundThreshold_choosesImplementationBySize() {
        final var small = MovableSequences.create(nodes(StrategyThresholds.TREE_SEQUENCE_MIN_ITEMS - 1));
        final var large = MovableSequences.create(nodes(StrategyThresholds.TREE_SEQUENCE_MIN_ITEMS));

        assertInstanceOf(ArrayListMovableSequence.class, small);
        assertInstanceOf(TreapMovableSequence.class, large);
    }

    /**
     * Creates distinct nodes.
     *
     * @param count number of nodes.
     * @return new list of nodes.
     */
    private static List<Node> nodes(final int count) {
        return IntStream.range(0, count).mapToObj(Node::new).toList();
    }

    /**
     * Test node.
     *
     * @param id identifier of the node.
     */
    record Node(int id) {
    }
}
