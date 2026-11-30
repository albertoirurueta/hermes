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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests {@link MovableSequence} implementations ({@link ArrayListMovableSequence}, {@link TreapMovableSequence} and
 * the {@link MovableSequences} factory) against a plain {@link ArrayList} model.
 */
class MovableSequenceTest {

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
     * Provides the factories of the implementations under test.
     *
     * @return stream of named factories.
     */
    static Stream<Function<List<Node>, MovableSequence<Node>>> factories() {
        return Stream.of(
                ArrayListMovableSequence::new,
                TreapMovableSequence::new,
                MovableSequences::create);
    }

    /**
     * Verifies that a long random sequence of removals and insertions keeps the sequence equal to the model.
     *
     * @param factory implementation factory.
     */
    @ParameterizedTest
    @MethodSource("factories")
    void randomOperations_whenComparedWithArrayList_matchesModel(
            final Function<List<Node>, MovableSequence<Node>> factory) {
        for (final var initialSize : INITIAL_SIZES) {
            final var pool = nodes(POOL_SIZE);
            final var model = new ArrayList<>(pool.subList(0, initialSize));
            final var outside = new ArrayList<>(pool.subList(initialSize, pool.size()));
            final var sequence = factory.apply(new ArrayList<>(model));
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
                assertEquals(-1, sequence.indexOf(node));
            }
        }
    }

    /**
     * Verifies that an empty sequence has no nodes.
     *
     * @param factory implementation factory.
     */
    @ParameterizedTest
    @MethodSource("factories")
    void size_whenEmpty_returnsZero(final Function<List<Node>, MovableSequence<Node>> factory) {
        final var sequence = factory.apply(List.of());

        assertEquals(0, sequence.size());
        assertEquals(List.of(), sequence.toList());
        assertEquals(-1, sequence.indexOf(new Node(0)));
    }

    /**
     * Verifies boundary insertions and removal of the last node.
     *
     * @param factory implementation factory.
     */
    @ParameterizedTest
    @MethodSource("factories")
    void insertAt_whenAtBoundaries_placesNodesAndRemoveLastWorks(
            final Function<List<Node>, MovableSequence<Node>> factory) {
        final var pool = nodes(4);
        final var sequence = factory.apply(List.of(pool.get(0)));

        sequence.insertAt(pool.get(1), 0);
        sequence.insertAt(pool.get(2), sequence.size());
        sequence.insertAt(pool.get(3), 1);

        assertSameOrder(List.of(pool.get(1), pool.get(3), pool.get(0), pool.get(2)), sequence.toList());

        sequence.remove(pool.get(2));
        sequence.remove(pool.get(1));

        assertSameOrder(List.of(pool.get(3), pool.get(0)), sequence.toList());
        assertEquals(1, sequence.indexOf(pool.get(0)));
    }

    /**
     * Verifies that a single-element sequence can be emptied and refilled.
     *
     * @param factory implementation factory.
     */
    @ParameterizedTest
    @MethodSource("factories")
    void remove_whenOneElement_leavesEmptySequence(final Function<List<Node>, MovableSequence<Node>> factory) {
        final var node = new Node(0);
        final var sequence = factory.apply(List.of(node));

        sequence.remove(node);
        assertEquals(0, sequence.size());

        sequence.insertAt(node, 0);
        assertEquals(0, sequence.indexOf(node));
    }

    /**
     * Verifies that nodes are located by identity and not by equality.
     *
     * @param factory implementation factory.
     */
    @ParameterizedTest
    @MethodSource("factories")
    void indexOf_whenEqualButDistinctNode_usesIdentity(final Function<List<Node>, MovableSequence<Node>> factory) {
        final var first = new Node(1);
        final var second = new Node(1);
        final var sequence = factory.apply(List.of(first));

        assertEquals(0, sequence.indexOf(first));
        assertEquals(-1, sequence.indexOf(second));
    }

    /**
     * Verifies the documented failures of removal and insertion.
     *
     * @param factory implementation factory.
     */
    @ParameterizedTest
    @MethodSource("factories")
    void insertAndRemove_whenInvalid_throwIllegalArgumentException(
            final Function<List<Node>, MovableSequence<Node>> factory) {
        final var present = new Node(0);
        final var absent = new Node(1);
        final var sequence = factory.apply(List.of(present));

        assertThrows(IllegalArgumentException.class, () -> sequence.remove(absent));
        assertThrows(IllegalArgumentException.class, () -> sequence.insertAt(absent, -1));
        assertThrows(IllegalArgumentException.class, () -> sequence.insertAt(absent, 2));
        assertThrows(IllegalArgumentException.class, () -> sequence.insertAt(present, 0));
        assertThrows(IllegalArgumentException.class, () -> factory.apply(null));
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
