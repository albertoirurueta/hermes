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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link SequentialMoveReplayer}. Items are strings whose identity is their first character.
 */
class SequentialMoveReplayerTest {

    /**
     * Identity comparator using the first character of each item.
     */
    private static final ItemComparator<String> BY_FIRST_CHAR = (a, b) -> a.charAt(0) == b.charAt(0);

    /**
     * Content comparator using value equality.
     */
    private static final ItemContentComparator<String> BY_VALUE = String::equals;

    /**
     * Verifies that null arguments are rejected.
     */
    @Test
    void replay_whenNullArguments_throwsIllegalArgumentException() {
        final var replayer = new SequentialMoveReplayer<String>();

        assertThrows(IllegalArgumentException.class, () -> replayer.replay(null, List.of()));
        assertThrows(IllegalArgumentException.class, () -> replayer.replay(List.of(), null));
    }

    /**
     * Verifies that no moves are returned when the order is unchanged.
     */
    @Test
    void replay_whenSameOrder_returnsNoMoves() {
        assertEquals(0, replay(List.of("A", "B", "C"), List.of("A", "B", "C")).size());
    }

    /**
     * Verifies that moving the last item to the front reports the same moves as the reference detector.
     */
    @Test
    void replay_whenLastItemMovedToFront_reportsCascadingMoves() {
        final var oldItems = List.of("A", "B", "C", "D");
        final var newItems = List.of("D", "A", "B", "C");

        final var moves = replay(newItems, oldItems);

        assertEquals(4, moves.size());
        final var expected = new ReferenceSequentialListItemChangeDetector<>(BY_FIRST_CHAR, BY_VALUE)
                .detectChanges(newItems, oldItems);
        ChangeAssertions.assertListChangesEqual(expected, new ArrayList<ListItemChange>(moves));
    }

    /**
     * Verifies that an item targeting the last position is moved to the end.
     */
    @Test
    void replay_whenTargetIsLastPosition_movesItemToEnd() {
        final var oldItems = List.of("A", "B", "C");
        final var newItems = List.of("B", "C", "A");

        final var moves = replay(newItems, oldItems);

        final var expected = new ReferenceSequentialListItemChangeDetector<>(BY_FIRST_CHAR, BY_VALUE)
                .detectChanges(newItems, oldItems);
        ChangeAssertions.assertListChangesEqual(expected, new ArrayList<ListItemChange>(moves));
        assertEquals(2, moves.getFirst().getNewPosition());
    }

    /**
     * Verifies that a target beyond the merged size is ignored.
     */
    @Test
    void replay_whenTargetBeyondMergedSize_isIgnored() {
        // identity B is repeated in the new list, so A has target 3, which is outside of the merged list (size 2)
        final var oldItems = List.of("A", "B");
        final var newItems = List.of("B1", "B2", "B3", "A");

        final var moves = replay(newItems, oldItems);

        assertEquals(1, moves.size());
        assertSame(oldItems.get(1), moves.getFirst().getOldItem());
        assertSame(newItems.getFirst(), moves.getFirst().getNewItem());
        assertEquals(1, moves.getFirst().getOldPosition());
        assertEquals(0, moves.getFirst().getNewPosition());
    }

    /**
     * Verifies that large lists, handled with the treap sequence, match the reference detector.
     */
    @Test
    void detectChanges_whenLargeLists_matchesReferenceUsingTreapSequence() {
        final var configs = List.of(
                RandomListScenarios.Config.withoutDuplicates(1500, 0.0, 0.0, 1.0, 0.1),
                RandomListScenarios.Config.withoutDuplicates(2000, 0.1, 0.1, 0.2, 0.1),
                RandomListScenarios.Config.withoutDuplicates(StrategyThresholds.TREE_SEQUENCE_MIN_ITEMS, 0.0, 0.0,
                        0.05, 0.0));
        final var reference = new ReferenceSequentialListItemChangeDetector<RandomListScenarios.Item>(
                (a, b) -> a.id() == b.id(), (a, b) -> a.content().equals(b.content()));
        final var detector = new SequentialListItemChangeDetector<RandomListScenarios.Item>(
                (a, b) -> a.id() == b.id(), (a, b) -> a.content().equals(b.content()),
                RandomListScenarios.Item::id);

        for (final var config : configs) {
            final var scenario = RandomListScenarios.generate(RandomListScenarios.SEEDS[2], config);

            ChangeAssertions.assertListChangesEqual(
                    reference.detectChanges(scenario.newItems(), scenario.oldItems()),
                    detector.detectChanges(scenario.newItems(), scenario.oldItems()));
        }
    }

    /**
     * Verifies that the returned changes have the moved action.
     */
    @Test
    void replay_whenItemsReordered_returnsMovedActions() {
        final var moves = replay(List.of("B", "A"), List.of("A", "B"));

        assertEquals(List.of(ListItemChangeAction.MOVED),
                moves.stream().limit(1).map(ListItemChange::getAction).toList());
    }

    /**
     * Replays the moves needed to transform the old list into the new one.
     *
     * @param newItems new items.
     * @param oldItems old items.
     * @return moves.
     */
    private static List<MovedListItemChange<String>> replay(final List<String> newItems, final List<String> oldItems) {
        final var matching = new PredicateItemMatcher<>(BY_FIRST_CHAR).match(newItems, oldItems, true);
        final var plan = new SequentialMergePlan<>(matching, newItems, oldItems);
        return new SequentialMoveReplayer<String>().replay(plan.merged(), newItems);
    }
}
