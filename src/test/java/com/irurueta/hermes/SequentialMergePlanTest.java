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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Tests for {@link SequentialMergePlan}. Items are strings whose identity is their first character.
 */
class SequentialMergePlanTest {

    /**
     * Identity comparator using the first character of each item.
     */
    private static final ItemComparator<String> BY_FIRST_CHAR = (a, b) -> a.charAt(0) == b.charAt(0);

    /**
     * Verifies that removals are reported at their rank among the surviving items.
     */
    @Test
    void removes_whenItemsRemoved_areReportedAtRankAmongSurvivingItems() {
        final var oldItems = List.of("A", "B", "C", "D");
        final var plan = plan(List.of("B", "D"), oldItems);

        assertEquals(2, plan.removes().size());
        assertSame(oldItems.getFirst(), plan.removes().getFirst().getOldItem());
        assertEquals(0, plan.removes().getFirst().getOldPosition());
        assertSame(oldItems.get(2), plan.removes().get(1).getOldItem());
        assertEquals(1, plan.removes().get(1).getOldPosition());
        assertEquals(List.of("B", "D"), mergedItems(plan));
        assertEquals(List.of(0, 1), mergedTargets(plan));
        assertEquals(0, plan.inserts().size());
    }

    /**
     * Verifies that insertions are reported and merged at their new positions.
     */
    @Test
    void inserts_whenItemsInserted_areMergedAtNewPositions() {
        final var plan = plan(List.of("X", "A", "Y", "B", "Z"), List.of("A", "B"));

        assertEquals(List.of(0, 2, 4), plan.inserts().stream().map(InsertedListItemChange::getNewPosition).toList());
        assertEquals(List.of("X", "A", "Y", "B", "Z"), mergedItems(plan));
        assertEquals(List.of(0, 1, 2, 3, 4), mergedTargets(plan));
        assertEquals(0, plan.removes().size());
    }

    /**
     * Verifies that all items are inserted in order when there are no old items.
     */
    @Test
    void inserts_whenNoOldItems_areAppended() {
        final var plan = plan(List.of("A", "B"), List.of());

        assertEquals(List.of(0, 1), plan.inserts().stream().map(InsertedListItemChange::getNewPosition).toList());
        assertEquals(List.of("A", "B"), mergedItems(plan));
    }

    /**
     * Verifies that an insert beyond the surviving items is placed at the current merged size.
     */
    @Test
    void inserts_whenSurvivorsRunOutBeforeNewIndex_usesCurrentSize() {
        // new list repeats identity A, so the insert at new index 2 is placed at min(2, current size 1)
        final var plan = plan(List.of("A1", "A2", "X"), List.of("A"));

        assertEquals(1, plan.inserts().size());
        assertEquals(1, plan.inserts().getFirst().getNewPosition());
        assertEquals(List.of("A", "X"), mergedItems(plan));
        assertEquals(List.of(0, 2), mergedTargets(plan));
    }

    /**
     * Verifies that survivors after the last insert are appended to the merged list.
     */
    @Test
    void inserts_whenSurvivorsRemainAfterLastInsert_areAppended() {
        final var plan = plan(List.of("A", "X", "B", "C"), List.of("A", "B", "C"));

        assertEquals(List.of(1), plan.inserts().stream().map(InsertedListItemChange::getNewPosition).toList());
        assertEquals(List.of("A", "X", "B", "C"), mergedItems(plan));
        assertEquals(List.of(0, 1, 2, 3), mergedTargets(plan));
    }

    /**
     * Verifies that a repeated new identity is inserted only once.
     */
    @Test
    void inserts_whenRepeatedNewIdentity_areInsertedOnce() {
        final var plan = plan(List.of("X1", "X2"), List.of());

        assertEquals(1, plan.inserts().size());
        assertEquals(List.of("X1"), mergedItems(plan));
    }

    /**
     * Builds the merge plan for the given lists.
     *
     * @param newItems new items.
     * @param oldItems old items.
     * @return merge plan.
     */
    private static SequentialMergePlan<String> plan(final List<String> newItems, final List<String> oldItems) {
        final var matching = new PredicateItemMatcher<>(BY_FIRST_CHAR).match(newItems, oldItems, true);
        return new SequentialMergePlan<>(matching, newItems, oldItems);
    }

    /**
     * Gets the items of the merged list of a plan.
     *
     * @param plan plan.
     * @return merged items.
     */
    private static List<String> mergedItems(final SequentialMergePlan<String> plan) {
        return plan.merged().stream().map(SequentialMergePlan.Entry::item).toList();
    }

    /**
     * Gets the targets of the merged list of a plan.
     *
     * @param plan plan.
     * @return merged targets.
     */
    private static List<Integer> mergedTargets(final SequentialMergePlan<String> plan) {
        return plan.merged().stream().map(SequentialMergePlan.Entry::target).toList();
    }
}
