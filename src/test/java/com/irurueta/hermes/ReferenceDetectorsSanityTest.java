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

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Validates the reference (oracle) detectors against hand-written expectations taken from the existing detector
 * tests, so that the oracle itself is trusted.
 */
class ReferenceDetectorsSanityTest {

    /**
     * Number of items of the generated scenario.
     */
    private static final int SCENARIO_SIZE = 16;

    /**
     * Identity comparator by id.
     */
    private static final ItemComparator<RandomListScenarios.Item> BY_ID =
            (item1, item2) -> item1.id() == item2.id();

    /**
     * Content comparator by content.
     */
    private static final ItemContentComparator<RandomListScenarios.Item> BY_CONTENT =
            (item1, item2) -> item1.content().equals(item2.content());

    /**
     * Item with id 1.
     */
    private final RandomListScenarios.Item item1 = new RandomListScenarios.Item(1, "item1");

    /**
     * Item with id 2.
     */
    private final RandomListScenarios.Item item2 = new RandomListScenarios.Item(2, "item2");

    /**
     * Item with id 2 and modified content.
     */
    private final RandomListScenarios.Item item2b = new RandomListScenarios.Item(2, "item2b");

    /**
     * Item with id 3.
     */
    private final RandomListScenarios.Item item3 = new RandomListScenarios.Item(3, "item3");

    /**
     * Item with id 4.
     */
    private final RandomListScenarios.Item item4 = new RandomListScenarios.Item(4, "item4");

    /**
     * Item with id 5.
     */
    private final RandomListScenarios.Item item5 = new RandomListScenarios.Item(5, "item5");

    /**
     * Collection detector under test.
     */
    private final ReferenceCollectionItemChangeDetector<RandomListScenarios.Item> collectionDetector =
            new ReferenceCollectionItemChangeDetector<>(BY_ID, BY_CONTENT);

    /**
     * Snapshot list detector under test.
     */
    private final ReferenceListItemChangeDetector<RandomListScenarios.Item> listDetector =
            new ReferenceListItemChangeDetector<>(BY_ID, BY_CONTENT);

    /**
     * Sequential list detector under test.
     */
    private final ReferenceSequentialListItemChangeDetector<RandomListScenarios.Item> sequentialDetector =
            new ReferenceSequentialListItemChangeDetector<>(BY_ID, BY_CONTENT);

    /**
     * Checks that null arguments are rejected by all reference detectors.
     */
    @Test
    void detectChanges_whenNullArguments_throwsIllegalArgumentException() {
        final var empty = Collections.<RandomListScenarios.Item>emptyList();
        assertThrows(IllegalArgumentException.class, () -> collectionDetector.detectChanges(null, empty));
        assertThrows(IllegalArgumentException.class, () -> collectionDetector.detectChanges(empty, null));
        assertThrows(IllegalArgumentException.class, () -> listDetector.detectChanges(null, empty));
        assertThrows(IllegalArgumentException.class, () -> listDetector.detectChanges(empty, null));
        assertThrows(IllegalArgumentException.class, () -> sequentialDetector.detectChanges(null, empty));
        assertThrows(IllegalArgumentException.class, () -> sequentialDetector.detectChanges(empty, null));
    }

    /**
     * Checks that equal lists produce no changes.
     */
    @Test
    void detectChanges_whenEqualLists_returnsEmpty() {
        final var list = List.of(item1);

        assertTrue(collectionDetector.detectChanges(list, list).isEmpty());
        assertTrue(listDetector.detectChanges(list, list).isEmpty());
        assertTrue(sequentialDetector.detectChanges(list, list).isEmpty());
    }

    /**
     * Checks insertion at the beginning: the sequential detector reports only the insert.
     */
    @Test
    void detectChanges_whenInsertAtBeginningInSequentialDetector_returnsOnlyInsert() {
        final var changes = sequentialDetector.detectChanges(List.of(item2, item1), List.of(item1));

        assertEquals(1, changes.size());
        final var inserted = assertInstanceOf(InsertedListItemChange.class, changes.getFirst());
        assertEquals(ListItemChangeAction.INSERTED, inserted.getAction());
        assertSame(item2, inserted.getNewItem());
        assertEquals(0, inserted.getNewPosition());
    }

    /**
     * Checks insertion at the beginning: the snapshot detector reports the insert and the shifted item as moved.
     */
    @Test
    void detectChanges_whenInsertAtBeginningInSnapshotDetector_returnsInsertAndMove() {
        final var changes = listDetector.detectChanges(List.of(item2, item1), List.of(item1));

        assertEquals(2, changes.size());
        final var inserted = assertInstanceOf(InsertedListItemChange.class, changes.getFirst());
        assertSame(item2, inserted.getNewItem());
        assertEquals(0, inserted.getNewPosition());
        final var moved = assertInstanceOf(MovedListItemChange.class, changes.get(1));
        assertSame(item1, moved.getOldItem());
        assertEquals(0, moved.getOldPosition());
        assertEquals(1, moved.getNewPosition());
    }

    /**
     * Checks removal at the beginning: the sequential detector reports only the remove.
     */
    @Test
    void detectChanges_whenRemoveAtBeginningInSequentialDetector_returnsOnlyRemove() {
        final var changes = sequentialDetector.detectChanges(List.of(item2), List.of(item1, item2));

        assertEquals(1, changes.size());
        final var removed = assertInstanceOf(RemovedListItemChange.class, changes.getFirst());
        assertSame(item1, removed.getOldItem());
        assertEquals(0, removed.getOldPosition());
    }

    /**
     * Checks removal at the beginning: the snapshot detector reports the remove and the shifted item as moved.
     */
    @Test
    void detectChanges_whenRemoveAtBeginningInSnapshotDetector_returnsRemoveAndMove() {
        final var changes = listDetector.detectChanges(List.of(item2), List.of(item1, item2));

        assertEquals(2, changes.size());
        final var removed = assertInstanceOf(RemovedListItemChange.class, changes.getFirst());
        assertSame(item1, removed.getOldItem());
        assertEquals(0, removed.getOldPosition());
        final var moved = assertInstanceOf(MovedListItemChange.class, changes.get(1));
        assertSame(item2, moved.getOldItem());
        assertEquals(1, moved.getOldPosition());
        assertEquals(0, moved.getNewPosition());
    }

    /**
     * Checks insert, remove and update for the collection detector.
     */
    @Test
    void detectChanges_whenCollectionHasMultipleActions_reportsRemoveInsertAndUpdate() {
        final var oldList = List.of(item1, item2, item3);
        final var newList = List.of(item1, item2b, item4);

        final var changes = List.copyOf(collectionDetector.detectChanges(newList, oldList));

        assertEquals(3, changes.size());
        final var removed = assertInstanceOf(RemovedCollectionItemChange.class, changes.getFirst());
        assertSame(item3, removed.getOldItem());
        final var inserted = assertInstanceOf(InsertedCollectionItemChange.class, changes.get(1));
        assertSame(item4, inserted.getNewItem());
        final var updated = assertInstanceOf(UpdatedCollectionItemChange.class, changes.get(2));
        assertSame(item2, updated.getOldItem());
        assertSame(item2b, updated.getNewItem());
    }

    /**
     * Checks the swap scenario with snapshot positions: both items are reported as moved.
     */
    @Test
    void detectChanges_whenSwapInSnapshotDetector_reportsTwoMoves() {
        final var changes = listDetector.detectChanges(List.of(item2, item1), List.of(item1, item2));

        assertEquals(2, changes.size());
        final var move1 = assertInstanceOf(MovedListItemChange.class, changes.getFirst());
        assertSame(item1, move1.getOldItem());
        assertEquals(0, move1.getOldPosition());
        assertEquals(1, move1.getNewPosition());
        final var move2 = assertInstanceOf(MovedListItemChange.class, changes.get(1));
        assertSame(item2, move2.getOldItem());
        assertEquals(1, move2.getOldPosition());
        assertEquals(0, move2.getNewPosition());
    }

    /**
     * Checks the swap scenario with sequential positions: a single move is reported.
     */
    @Test
    void detectChanges_whenSwapInSequentialDetector_reportsSingleMove() {
        final var changes = sequentialDetector.detectChanges(List.of(item2, item1), List.of(item1, item2));

        assertEquals(1, changes.size());
        final var move = assertInstanceOf(MovedListItemChange.class, changes.getFirst());
        assertSame(item1, move.getOldItem());
        assertEquals(0, move.getOldPosition());
        assertEquals(1, move.getNewPosition());
    }

    /**
     * Checks the reversed scenario with sequential positions (copied from the sequential detector test).
     */
    @Test
    void detectChanges_whenReversedInSequentialDetector_reportsTwoMoves() {
        final var changes = sequentialDetector.detectChanges(
                List.of(item3, item2, item1), List.of(item1, item2, item3));

        assertEquals(2, changes.size());
        final var move1 = assertInstanceOf(MovedListItemChange.class, changes.getFirst());
        assertSame(item1, move1.getOldItem());
        assertEquals(0, move1.getOldPosition());
        assertEquals(2, move1.getNewPosition());
        final var move2 = assertInstanceOf(MovedListItemChange.class, changes.get(1));
        assertSame(item2, move2.getOldItem());
        assertEquals(0, move2.getOldPosition());
        assertEquals(1, move2.getNewPosition());
    }

    /**
     * Checks the multiple actions scenario with sequential positions (copied from the sequential detector test).
     */
    @Test
    void detectChanges_whenMultipleActionsInSequentialDetector_reportsRemoveInsertTwoMovesAndUpdate() {
        final var oldList = List.of(item1, item2, item3, item4);
        final var newList = List.of(item3, item2b, item1, item5);

        final var changes = sequentialDetector.detectChanges(newList, oldList);

        assertEquals(5, changes.size());
        final var removed = assertInstanceOf(RemovedListItemChange.class, changes.getFirst());
        assertSame(item4, removed.getOldItem());
        assertEquals(3, removed.getOldPosition());
        final var inserted = assertInstanceOf(InsertedListItemChange.class, changes.get(1));
        assertSame(item5, inserted.getNewItem());
        assertEquals(3, inserted.getNewPosition());
        final var moved1 = assertInstanceOf(MovedListItemChange.class, changes.get(2));
        assertSame(item1, moved1.getOldItem());
        assertEquals(0, moved1.getOldPosition());
        assertEquals(2, moved1.getNewPosition());
        final var moved2 = assertInstanceOf(MovedListItemChange.class, changes.get(3));
        assertSame(item2, moved2.getOldItem());
        assertSame(item2b, moved2.getNewItem());
        assertEquals(0, moved2.getOldPosition());
        assertEquals(1, moved2.getNewPosition());
        final var updated = assertInstanceOf(UpdatedListItemChange.class, changes.get(4));
        assertSame(item2, updated.getOldItem());
        assertSame(item2b, updated.getNewItem());
        assertEquals(1, updated.getPosition());
    }

    /**
     * Checks that scenario generation is deterministic and that the counting comparator counts comparisons.
     */
    @Test
    void detectChanges_whenCountingComparatorUsed_countsComparisons() {
        final var counting = new RandomListScenarios.CountingComparator();
        final var detector = new ReferenceListItemChangeDetector<>(counting, counting);
        final var config = RandomListScenarios.Config.withoutDuplicates(SCENARIO_SIZE, 0.2, 0.2, 0.3, 0.3);
        final var scenario1 = RandomListScenarios.generate(RandomListScenarios.SEEDS[0], config);
        final var scenario2 = RandomListScenarios.generate(RandomListScenarios.SEEDS[0], config);
        assertEquals(scenario1, scenario2);

        final var changes = detector.detectChanges(scenario1.newItems(), scenario1.oldItems());

        assertFalse(changes.isEmpty());
        assertTrue(counting.getIdentityComparisons() > 0);
        counting.reset();
        assertEquals(0, counting.getIdentityComparisons());
        assertEquals(0, counting.getContentComparisons());
    }
}
