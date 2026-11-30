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
 * Tests for {@link PredicateItemMatcher}.
 */
class PredicateItemMatcherTest {

    /**
     * Creates the matcher under test for items identified by their id.
     *
     * @return matcher.
     */
    private static ItemMatcher<RandomListScenarios.Item> matcher() {
        return new PredicateItemMatcher<>((a, b) -> a.id() == b.id());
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
     * Verifies that a null argument is rejected.
     */
    @Test
    void constructor_whenNull_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new PredicateItemMatcher<RandomListScenarios.Item>(null));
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
     * Verifies that skipping already matched pairs saves comparisons when identities repeat.
     */
    @Test
    void match_whenRepeatedIdentities_skipsResolvedPairs() {
        final var count = new int[1];
        final var matcher = new PredicateItemMatcher<RandomListScenarios.Item>((a, b) -> {
            count[0]++;
            return a.id() == b.id();
        });
        final var list = items(new int[50]);

        matcher.match(list, list, false);

        assertTrue(count[0] < 50 * 50);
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
