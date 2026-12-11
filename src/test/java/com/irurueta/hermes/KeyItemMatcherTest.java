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
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link KeyItemMatcher}.
 */
class KeyItemMatcherTest {

    /**
     * Verifies that a null argument is rejected.
     */
    @Test
    void constructor_whenNull_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new KeyItemMatcher<RandomListScenarios.Item>(null));
    }

    /**
     * Verifies empty inputs.
     */
    @Test
    void match_whenEmpty_returnsEmptyMatching() {
        final var matching = matcher().match(items(), items(), true);

        assertEquals(0, matching.oldSize());
        assertEquals(0, matching.newSize());
        assertFalse(matching.hasDuplicateSurvivors());
    }

    /**
     * Verifies identical inputs.
     */
    @Test
    void match_whenIdentical_matchesSameIndices() {
        final var matching = matcher().match(items(1, 2, 3), items(1, 2, 3), true);

        for (var i = 0; i < 3; i++) {
            assertEquals(i, matching.matchedNewIndex(i));
            assertEquals(i, matching.matchedOldIndex(i));
            assertEquals(i, matching.firstNewIndex(i));
        }
    }

    /**
     * Verifies reordered inputs.
     */
    @Test
    void match_whenReordered_matchesByIdentity() {
        final var matching = matcher().match(items(3, 1, 2), items(1, 2, 3), false);

        assertEquals(1, matching.matchedNewIndex(0));
        assertEquals(2, matching.matchedNewIndex(1));
        assertEquals(0, matching.matchedNewIndex(2));
        assertEquals(2, matching.matchedOldIndex(0));
        assertThrows(IllegalStateException.class, () -> matching.firstNewIndex(0));
    }

    /**
     * Verifies that nothing matches when all items differ.
     */
    @Test
    void match_whenAllDifferent_marksRemovedAndInserted() {
        final var matching = matcher().match(items(4, 5), items(1, 2, 3), true);

        for (var i = 0; i < 3; i++) {
            assertTrue(matching.isRemoved(i));
        }
        for (var j = 0; j < 2; j++) {
            assertTrue(matching.isInserted(j));
            assertEquals(j, matching.firstNewIndex(j));
        }
    }

    /**
     * Verifies duplicates in the old list.
     */
    @Test
    void match_whenDuplicatesInOld_matchesFirstNewAndDetectsDuplicateSurvivors() {
        final var matching = matcher().match(items(1, 2), items(1, 1, 2), false);

        assertEquals(0, matching.matchedNewIndex(0));
        assertEquals(0, matching.matchedNewIndex(1));
        assertEquals(1, matching.matchedNewIndex(2));
        assertEquals(0, matching.matchedOldIndex(0));
        assertTrue(matching.hasDuplicateSurvivors());
    }

    /**
     * Verifies duplicates in the new list.
     */
    @Test
    void match_whenDuplicatesInNew_resolvesFirstNewIndexOfInsertedItems() {
        final var matching = matcher().match(items(1, 7, 2, 7, 1, 7), items(1, 2), true);

        assertEquals(0, matching.matchedOldIndex(0));
        assertEquals(0, matching.matchedOldIndex(4));
        assertTrue(matching.isInserted(1));
        assertEquals(1, matching.firstNewIndex(1));
        assertEquals(1, matching.firstNewIndex(3));
        assertEquals(1, matching.firstNewIndex(5));
        assertFalse(matching.hasDuplicateSurvivors());
    }

    /**
     * Verifies duplicates on both sides.
     */
    @Test
    void match_whenDuplicatesInBoth_matchesFirstIndices() {
        final var matching = matcher().match(items(2, 2, 1), items(1, 1, 2, 2), true);

        assertEquals(2, matching.matchedNewIndex(0));
        assertEquals(2, matching.matchedNewIndex(1));
        assertEquals(0, matching.matchedNewIndex(2));
        assertEquals(0, matching.matchedNewIndex(3));
        assertEquals(2, matching.matchedOldIndex(0));
        assertEquals(2, matching.matchedOldIndex(1));
        assertEquals(0, matching.matchedOldIndex(2));
        assertTrue(matching.hasDuplicateSurvivors());
    }

    /**
     * Verifies matching against a naive first-match computation over random scenarios.
     */
    @Test
    void match_whenRandomScenarios_equalsNaiveFirstMatch() {
        for (final var seed : RandomListScenarios.SEEDS) {
            for (final var size : RandomListScenarios.SIZES) {
                for (final var withDuplicates : new boolean[]{false, true}) {
                    var config = RandomListScenarios.Config.withoutDuplicates(size, 0.2, 0.2, 0.3, 0.3);
                    if (withDuplicates) {
                        config = config.withDuplicates(0.1, 0.1);
                    }
                    final var scenario = RandomListScenarios.generate(seed, config);
                    assertNaive(scenario.newItems(), scenario.oldItems());
                }
            }
        }
    }

    /**
     * Verifies matching on both sides of the hash threshold, including duplicates.
     */
    @Test
    void match_whenSizesAroundThreshold_matchesNaive() {
        final var threshold = StrategyThresholds.HASH_MATCHING_MIN_ITEMS;
        for (final var size : new int[]{threshold - 1, threshold, threshold + 1}) {
            final var ids = new int[size];
            for (var i = 0; i < size; i++) {
                ids[i] = i % 10 == 9 ? i - 1 : i;
            }
            final var reversed = new int[size];
            for (var i = 0; i < size; i++) {
                reversed[i] = ids[size - 1 - i] + (i % 7 == 0 ? 1000 : 0);
            }
            assertNaive(items(reversed), items(ids));
            assertNaive(items(ids), items(reversed));
        }
    }

    /**
     * Verifies that keys are computed once per item.
     */
    @Test
    void match_whenCalled_computesEachKeyOnce() {
        for (final var size : new int[]{5, StrategyThresholds.HASH_MATCHING_MIN_ITEMS + 5}) {
            final var count = new int[1];
            final Function<RandomListScenarios.Item, Object> key = item -> {
                count[0]++;
                return item.id();
            };
            final var ids = new int[size];
            Arrays.setAll(ids, i -> i);

            new KeyItemMatcher<>(key).match(items(ids), items(ids), true);

            assertEquals(2 * size, count[0]);
        }
    }

    /**
     * Verifies that null keys are valid and equal to each other, on both sides of the threshold.
     */
    @Test
    void match_whenNullKeys_treatsThemAsEqual() {
        for (final var size : new int[]{3, StrategyThresholds.HASH_MATCHING_MIN_ITEMS + 3}) {
            final var oldItems = new ArrayList<RandomListScenarios.Item>();
            final var newItems = new ArrayList<RandomListScenarios.Item>();
            for (var i = 0; i < size; i++) {
                oldItems.add(new RandomListScenarios.Item(i, "o" + i));
                newItems.add(new RandomListScenarios.Item(i, "n" + i));
            }
            final var matcher = new KeyItemMatcher<RandomListScenarios.Item>(
                    item -> item.id() < 2 ? null : item.id());

            final var matching = matcher.match(newItems, oldItems, true);

            assertEquals(0, matching.matchedNewIndex(0));
            assertEquals(0, matching.matchedNewIndex(1));
            assertEquals(0, matching.matchedOldIndex(1));
            assertEquals(0, matching.firstNewIndex(1));
            assertEquals(2, matching.matchedNewIndex(2));
        }
    }

    /**
     * Verifies that results equal those of the predicate matcher for a key-consistent comparator.
     */
    @Test
    void match_whenKeyConsistentComparator_equalsPredicateMatcher() {
        final var predicate = new PredicateItemMatcher<RandomListScenarios.Item>(
                (a, b) -> Objects.equals(a.id(), b.id()));
        for (final var seed : RandomListScenarios.SEEDS) {
            for (final var size : RandomListScenarios.SIZES) {
                final var config = RandomListScenarios.Config.withoutDuplicates(size, 0.2, 0.2, 0.3, 0.3)
                        .withDuplicates(0.1, 0.1);
                final var scenario = RandomListScenarios.generate(seed, config);

                final var expected = predicate.match(scenario.newItems(), scenario.oldItems(), true);
                final var actual = matcher().match(scenario.newItems(), scenario.oldItems(), true);

                assertSameMatching(expected, actual);
            }
        }
    }

    /**
     * Creates the matcher under test for items identified by their id.
     *
     * @return matcher.
     */
    private static ItemMatcher<RandomListScenarios.Item> matcher() {
        return new KeyItemMatcher<>(RandomListScenarios.Item::id);
    }

    /**
     * Creates items with the given ids.
     *
     * @param ids ids.
     * @return items.
     */
    private static List<RandomListScenarios.Item> items(final int... ids) {
        final var result = new ArrayList<RandomListScenarios.Item>();
        for (final var id : ids) {
            result.add(new RandomListScenarios.Item(id, "c" + id));
        }
        return result;
    }

    /**
     * Asserts two matchings are equal on removed/inserted indices and first indices.
     *
     * @param expected expected matching.
     * @param actual   actual matching.
     */
    private static void assertSameMatching(final IdentityMatching expected, final IdentityMatching actual) {
        assertEquals(expected.oldSize(), actual.oldSize());
        assertEquals(expected.newSize(), actual.newSize());
        final var oldToNew = new int[expected.oldSize()];
        final var actualOldToNew = new int[actual.oldSize()];
        for (var i = 0; i < oldToNew.length; i++) {
            oldToNew[i] = expected.matchedNewIndex(i);
            actualOldToNew[i] = actual.matchedNewIndex(i);
        }
        assertArrayEquals(oldToNew, actualOldToNew);
        for (var j = 0; j < expected.newSize(); j++) {
            assertEquals(expected.matchedOldIndex(j), actual.matchedOldIndex(j));
            if (expected.isInserted(j)) {
                assertEquals(expected.firstNewIndex(j), actual.firstNewIndex(j));
            }
        }
    }

    /**
     * Asserts that the matcher result equals a naive indexOf based computation.
     *
     * @param newItems new items.
     * @param oldItems old items.
     */
    private static void assertNaive(final List<RandomListScenarios.Item> newItems,
                                    final List<RandomListScenarios.Item> oldItems) {
        final var matching = matcher().match(newItems, oldItems, true);

        for (var i = 0; i < oldItems.size(); i++) {
            assertEquals(naiveIndexOf(newItems, oldItems.get(i)), matching.matchedNewIndex(i));
        }
        for (var j = 0; j < newItems.size(); j++) {
            assertEquals(naiveIndexOf(oldItems, newItems.get(j)), matching.matchedOldIndex(j));
            if (matching.isInserted(j)) {
                assertEquals(naiveIndexOf(newItems, newItems.get(j)), matching.firstNewIndex(j));
            }
        }
    }

    /**
     * Naive first index of an item by identity.
     *
     * @param items items.
     * @param item  item.
     * @return first index with the same id, or -1.
     */
    private static int naiveIndexOf(final List<RandomListScenarios.Item> items,
                                    final RandomListScenarios.Item item) {
        for (var k = 0; k < items.size(); k++) {
            if (items.get(k).id() == item.id()) {
                return k;
            }
        }
        return -1;
    }
}
