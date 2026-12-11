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

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests {@link TreapMovableSequence} against a plain {@link ArrayList} model.
 */
class TreapMovableSequenceTest {

    /**
     * Seed of the random operation generator.
     */
    private static final long SEED = 12345L;

    /**
     * Number of random operations per model run.
     */
    private static final int OPERATIONS = 4000;

    /**
     * Initial sizes used in randomized runs.
     */
    private static final int[] INITIAL_SIZES = {0, 1, 2, 10, 300};

    /**
     * Number of items used to build a node pool for random runs.
     */
    private static final int POOL_SIZE = 400;

    /**
     * Value returned by {@code indexOf} when a node is not in the sequence.
     */
    private static final int NOT_FOUND = -1;

    /**
     * Index lower than the first valid position.
     */
    private static final int NEGATIVE_INDEX = -1;

    /**
     * Index greater than the size of a single-element sequence.
     */
    private static final int INDEX_BEYOND_END = 2;

    /**
     * Verifies that a long random sequence of removals and insertions keeps the sequence equal to the model.
     */
    @Test
    void toList_whenRandomOperationsApplied_matchesModel() {
        for (final var initialSize : INITIAL_SIZES) {
            final var pool = nodes(POOL_SIZE);
            final var model = new ArrayList<>(pool.subList(0, initialSize));
            final var outside = new ArrayList<>(pool.subList(initialSize, pool.size()));
            final var sequence = new TreapMovableSequence<>(new ArrayList<>(model));
            final var random = new Random(SEED + initialSize);

            for (var i = 0; i < OPERATIONS; i++) {
                final var remove = !model.isEmpty() && (outside.isEmpty() || random.nextBoolean());
                if (remove) {
                    final var node = model.get(random.nextInt(model.size()));
                    model.remove(node);
                    outside.add(node);
                    sequence.remove(node);
                } else {
                    final var node = outside.remove(random.nextInt(outside.size()));
                    final var index = random.nextInt(model.size() + 1);
                    model.add(index, node);
                    sequence.insertAt(node, index);
                }
                assertEquals(model.size(), sequence.size());
            }

            assertSameOrder(model, sequence.toList());
            for (var i = 0; i < model.size(); i++) {
                assertEquals(i, sequence.indexOf(model.get(i)));
            }
            for (final var node : outside) {
                assertEquals(NOT_FOUND, sequence.indexOf(node));
            }
        }
    }

    /**
     * Verifies that an empty sequence has no nodes.
     */
    @Test
    void size_whenEmpty_returnsZero() {
        final var sequence = new TreapMovableSequence<>(List.<Node>of());

        assertEquals(0, sequence.size());
        assertEquals(List.of(), sequence.toList());
        assertEquals(NOT_FOUND, sequence.indexOf(new Node(0)));
    }

    /**
     * Verifies boundary insertions and removal of the last node.
     */
    @Test
    void insertAt_whenAtBoundaries_placesNodesAndRemoveLastWorks() {
        final var pool = nodes(4);
        final var sequence = new TreapMovableSequence<>(List.of(pool.getFirst()));

        sequence.insertAt(pool.get(1), 0);
        sequence.insertAt(pool.get(2), sequence.size());
        sequence.insertAt(pool.get(3), 1);

        assertSameOrder(List.of(pool.get(1), pool.get(3), pool.getFirst(), pool.get(2)), sequence.toList());

        sequence.remove(pool.get(2));
        sequence.remove(pool.get(1));

        assertSameOrder(List.of(pool.get(3), pool.getFirst()), sequence.toList());
        assertEquals(1, sequence.indexOf(pool.getFirst()));
    }

    /**
     * Verifies that a single-element sequence can be emptied and refilled.
     */
    @Test
    void remove_whenOneElement_leavesEmptySequence() {
        final var node = new Node(0);
        final var sequence = new TreapMovableSequence<>(List.of(node));

        sequence.remove(node);
        assertEquals(0, sequence.size());

        sequence.insertAt(node, 0);
        assertEquals(0, sequence.indexOf(node));
    }

    /**
     * Verifies that nodes are located by identity and not by equality.
     */
    @Test
    void indexOf_whenEqualButDistinctNode_usesIdentity() {
        final var first = new Node(1);
        final var second = new Node(1);
        final var sequence = new TreapMovableSequence<>(List.of(first));

        assertEquals(0, sequence.indexOf(first));
        assertEquals(NOT_FOUND, sequence.indexOf(second));
    }

    /**
     * Verifies that removing a node that is not in the sequence is rejected.
     */
    @Test
    void remove_whenNodeIsAbsent_throwsIllegalArgumentException() {
        final var sequence = new TreapMovableSequence<>(List.of(new Node(0)));
        final var absent = new Node(1);

        assertThrows(IllegalArgumentException.class, () -> sequence.remove(absent));
    }

    /**
     * Verifies that inserting at a position outside the valid range is rejected.
     */
    @Test
    void insertAt_whenPositionIsInvalid_throwsIllegalArgumentException() {
        final var sequence = new TreapMovableSequence<>(List.of(new Node(0)));
        final var absent = new Node(1);

        assertThrows(IllegalArgumentException.class, () -> sequence.insertAt(absent, NEGATIVE_INDEX));
        assertThrows(IllegalArgumentException.class, () -> sequence.insertAt(absent, INDEX_BEYOND_END));
    }

    /**
     * Verifies that inserting a node that is already in the sequence is rejected.
     */
    @Test
    void insertAt_whenNodeIsPresent_throwsIllegalArgumentException() {
        final var present = new Node(0);
        final var sequence = new TreapMovableSequence<>(List.of(present));

        assertThrows(IllegalArgumentException.class, () -> sequence.insertAt(present, 0));
    }

    /**
     * Verifies that a null initial list is rejected.
     */
    @Test
    void constructor_whenNull_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new TreapMovableSequence<Node>(null));
    }

    /**
     * Verifies that moving a node from its known position behaves like removing and inserting it.
     */
    @Test
    void move_whenPositionIsKnown_behavesLikeRemoveAndInsert() {
        final var nodes = nodes(4);
        final var sequence = new TreapMovableSequence<>(nodes);

        sequence.move(nodes.getFirst(), 0, 3);
        sequence.move(nodes.get(2), 1, 0);

        assertSameOrder(List.of(nodes.get(2), nodes.get(1), nodes.get(3), nodes.getFirst()), sequence.toList());
    }

    /**
     * Verifies that moving a node from a position it does not occupy is rejected.
     */
    @Test
    void move_whenPositionIsInvalid_throwsIllegalArgumentException() {
        final var nodes = nodes(4);
        final var sequence = new TreapMovableSequence<>(nodes);
        final var node = nodes.getFirst();
        sequence.move(node, 0, 3);
        sequence.move(nodes.get(2), 1, 0);

        assertThrows(IllegalArgumentException.class, () -> sequence.move(node, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> sequence.move(node, 3, 4));
    }

    /**
     * Verifies that the treap rejects the same instance twice in its initial list.
     */
    @Test
    void constructor_whenDuplicateInstance_throwsIllegalArgumentException() {
        final var node = new Node(0);
        final var initial = List.of(node, node);

        assertThrows(IllegalArgumentException.class, () -> new TreapMovableSequence<>(initial));
    }

    /**
     * Verifies that a large treap built in linear time keeps ranks right after random moves.
     */
    @Test
    void indexOf_whenLargeTreapBuiltFromList_returnsPositions() {
        final var initial = nodes(StrategyThresholds.TREE_SEQUENCE_MIN_ITEMS * 4);
        final var sequence = new TreapMovableSequence<>(initial);

        for (var i = 0; i < initial.size(); i++) {
            assertEquals(i, sequence.indexOf(initial.get(i)));
        }
        assertSameOrder(initial, sequence.toList());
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
     * Asserts two lists contain the same instances in the same order.
     *
     * @param expected expected nodes.
     * @param actual   actual nodes.
     */
    private static void assertSameOrder(final List<Node> expected, final List<Node> actual) {
        assertEquals(expected.size(), actual.size());
        for (var i = 0; i < expected.size(); i++) {
            assertSame(expected.get(i), actual.get(i));
        }
    }

    /**
     * Test node whose equality is by value, so identity handling can be verified.
     *
     * @param id value used for equality.
     */
    record Node(int id) {
    }
}
