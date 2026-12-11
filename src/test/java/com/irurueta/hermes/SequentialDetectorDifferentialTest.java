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

import com.irurueta.hermes.DetectorScenarios.ComparableScenarioItem;
import com.irurueta.hermes.RandomListScenarios.CountingComparator;
import com.irurueta.hermes.RandomListScenarios.Item;
import com.irurueta.hermes.RandomListScenarios.Config;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Differential tests of the Sequential detectors (all constructor variants) against the 1.4.0 reference oracle.
 */
class SequentialDetectorDifferentialTest {

    /**
     * Seed shared by the generated scenarios.
     */
    private static final long SEED = 1L;

    /**
     * Seed of the scenario used with inputs that are not lists.
     */
    private static final long NOT_A_LIST_SEED = 7L;

    /**
     * Number of items of the large generated scenarios.
     */
    private static final int LARGE_SIZE = 100;

    /**
     * Number of items of the small generated scenario.
     */
    private static final int SMALL_SIZE = 30;

    /**
     * Maximum number of old items of the scenarios checked with plain subclasses.
     */
    private static final int MAX_OLD_ITEMS = 70;

    /**
     * Identity comparator by item id.
     */
    private static final ItemComparator<Item> BY_ID = (a, b) -> a.id() == b.id();

    /**
     * Content comparator by item content.
     */
    private static final ItemContentComparator<Item> BY_CONTENT = (a, b) -> Objects.equals(a.content(), b.content());

    /**
     * Identity comparator by id equivalent to the one of {@link ComparableScenarioItem}.
     */
    private static final ItemComparator<ComparableScenarioItem> COMPARABLE_BY_ID = (a, b) -> a.id() == b.id();

    /**
     * Content comparator equivalent to the one of {@link ComparableScenarioItem}.
     */
    private static final ItemContentComparator<ComparableScenarioItem> COMPARABLE_BY_CONTENT =
            ComparableScenarioItem::equalContent;

    /**
     * Verifies that the constructors reject null comparators and null key extractors.
     */
    @Test
    void constructor_whenNullArguments_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> new SequentialListItemChangeDetector<Item>(null, BY_CONTENT, Item::id));
        assertThrows(IllegalArgumentException.class,
                () -> new SequentialListItemChangeDetector<Item>(BY_ID, null, Item::id));
        assertThrows(IllegalArgumentException.class,
                () -> new SequentialListItemChangeDetector<Item>(BY_ID, BY_CONTENT, null));
        assertThrows(IllegalArgumentException.class,
                () -> new ComparableSequentialListItemChangeDetector<ComparableScenarioItem>(null));
    }

    /**
     * Verifies that the custom comparator detectors (predicate and keyed) report the same changes as the reference.
     */
    @Test
    void detectChanges_whenCustomComparators_matchesReference() {
        final var reference = new ReferenceSequentialListItemChangeDetector<>(BY_ID, BY_CONTENT);
        final var predicate = new SequentialListItemChangeDetector<>(BY_ID, BY_CONTENT);
        final var keyed = new SequentialListItemChangeDetector<>(BY_ID, BY_CONTENT, Item::id);

        for (final var scenario : DetectorScenarios.scenarios(true)) {
            final var expected = reference.detectChanges(scenario.newItems(), scenario.oldItems());

            ChangeAssertions.assertListChangesEqual(expected, predicate.detectChanges(scenario.newItems(), scenario.oldItems()));
            ChangeAssertions.assertListChangesEqual(expected, keyed.detectChanges(scenario.newItems(), scenario.oldItems()));
        }
    }

    /**
     * Verifies that the comparable item detectors (predicate and keyed) report the same changes as the reference.
     */
    @Test
    void detectChanges_whenComparableItems_matchesReference() {
        final var reference = new ReferenceSequentialListItemChangeDetector<>(COMPARABLE_BY_ID, COMPARABLE_BY_CONTENT);
        final var predicate = new ComparableSequentialListItemChangeDetector<ComparableScenarioItem>();
        final var keyed = new ComparableSequentialListItemChangeDetector<>(ComparableScenarioItem::id);

        for (final var scenario : DetectorScenarios.scenarios(true)) {
            final var newItems = DetectorScenarios.toComparable(scenario.newItems());
            final var oldItems = DetectorScenarios.toComparable(scenario.oldItems());
            final var expected = reference.detectChanges(newItems, oldItems);

            ChangeAssertions.assertListChangesEqual(expected, predicate.detectChanges(newItems, oldItems));
            ChangeAssertions.assertListChangesEqual(expected, keyed.detectChanges(newItems, oldItems));
        }
    }

    /**
     * Verifies that inputs that are not array lists are handled with the same result as the reference.
     */
    @Test
    void detectChanges_whenInputIsNotAList_matchesReference() {
        final var scenario = RandomListScenarios.generate(NOT_A_LIST_SEED, Config.withoutDuplicates(SMALL_SIZE, 0.2, 0.2, 0.3, 0.3));
        final var newItems = new LinkedList<>(scenario.newItems());
        final var oldItems = new LinkedList<>(scenario.oldItems());
        final var expected = new ReferenceSequentialListItemChangeDetector<>(BY_ID, BY_CONTENT).detectChanges(newItems, new ArrayList<>(oldItems));

        ChangeAssertions.assertListChangesEqual(expected, new SequentialListItemChangeDetector<>(BY_ID, BY_CONTENT, Item::id)
                .detectChanges(newItems, new ArrayList<>(oldItems)));
    }

    /**
     * Verifies that plain subclasses use the hook driven engine and report the same changes as the reference.
     */
    @Test
    void detectChanges_whenPlainSubclasses_useHookDrivenEngineAndMatchReference() {
        final var reference = new ReferenceSequentialListItemChangeDetector<>(BY_ID, BY_CONTENT);
        final var custom = new SequentialListItemChangeDetector<Item>(BY_ID, BY_CONTENT) { };
        final var comparableReference = new ReferenceSequentialListItemChangeDetector<>(COMPARABLE_BY_ID, COMPARABLE_BY_CONTENT);
        final var comparable = new ComparableSequentialListItemChangeDetector<ComparableScenarioItem>() { };

        for (final var scenario : DetectorScenarios.scenarios(true)) {
            if (scenario.oldItems().size() > MAX_OLD_ITEMS) {
                continue;
            }
            ChangeAssertions.assertListChangesEqual(reference.detectChanges(scenario.newItems(), scenario.oldItems()),
                    custom.detectChanges(scenario.newItems(), scenario.oldItems()));

            final var newItems = DetectorScenarios.toComparable(scenario.newItems());
            final var oldItems = DetectorScenarios.toComparable(scenario.oldItems());
            ChangeAssertions.assertListChangesEqual(comparableReference.detectChanges(newItems, oldItems),
                    comparable.detectChanges(newItems, oldItems));
        }
    }

    /**
     * Verifies that an overridden hook is used by the detector instead of the optimized engine.
     */
    @Test
    void detectChanges_whenSubclassOverridesHook_usesOverriddenHook() {
        final var calls = new int[1];
        final var detector = new SequentialListItemChangeDetector<Item>(BY_ID, BY_CONTENT, Item::id) {
            @Override
            protected boolean hasContentChanged(final Item newItem, final Item oldItem) {
                calls[0]++;
                return true;
            }
        };
        final var items = List.of(new Item(1, "a"), new Item(2, "b"));

        final var changes = detector.detectChanges(items, items);

        assertEquals(2, changes.size());
        assertEquals(2, calls[0]);
    }

    /**
     * Verifies that unchanged lists never need more identity comparisons than the reference.
     */
    @Test
    void detectChanges_whenUnchangedLists_neverUsesMoreIdentityComparisonsThanReference() {
        final var scenario = RandomListScenarios.generate(SEED, Config.withoutDuplicates(LARGE_SIZE, 0.0, 0.0, 0.0, 0.0));

        final var counts = countComparisons(scenario);

        assertTrue(counts[1] <= counts[0], "optimized " + counts[1] + " reference " + counts[0]);
    }

    /**
     * Verifies that shuffled or mostly changed lists need fewer identity comparisons than the reference.
     */
    @Test
    void detectChanges_whenShuffledOrMostlyChanged_usesFewerIdentityComparisonsThanReference() {
        final var shuffled = RandomListScenarios.generate(SEED, Config.withoutDuplicates(LARGE_SIZE, 0.0, 0.0, 1.0, 0.1));
        final var changed = RandomListScenarios.generate(SEED, Config.withoutDuplicates(LARGE_SIZE, 0.6, 0.6, 0.3, 0.5));
        final var duplicates = RandomListScenarios.generate(SEED,
                Config.withoutDuplicates(LARGE_SIZE, 0.1, 0.1, 0.1, 0.1).withDuplicates(0.2, 0.2));

        for (final var scenario : List.of(shuffled, changed)) {
            final var counts = countComparisons(scenario);

            assertTrue(counts[1] < counts[0], "optimized " + counts[1] + " reference " + counts[0]);
        }
    }

    /**
     * Verifies that the identity comparator is never used when a key extractor is provided.
     */
    @Test
    void detectChanges_whenKeyExtractor_doesNotUseIdentityComparator() {
        final var scenario = RandomListScenarios.generate(SEED, Config.withoutDuplicates(LARGE_SIZE, 0.1, 0.1, 0.3, 0.1));
        final var comparator = new CountingComparator();

        new SequentialListItemChangeDetector<>(comparator, comparator, Item::id).detectChanges(scenario.newItems(), scenario.oldItems());

        assertEquals(0L, comparator.getIdentityComparisons());
    }

    /**
     * Verifies that the duplicate identities fallback costs at most one extra matching pass.
     */
    @Test
    void detectChanges_whenDuplicateIdentities_fallbackCostsAtMostOneExtraMatchingPass() {
        // duplicates among surviving old items make the engine fall back to the hook-driven pipeline, so the
        // identity matching pass is paid in addition to the original cost
        final var scenario = RandomListScenarios.generate(SEED,
                Config.withoutDuplicates(LARGE_SIZE, 0.1, 0.1, 0.1, 0.1).withDuplicates(0.2, 0.2));

        final var counts = countComparisons(scenario);
        final var matchingPass = (long) scenario.oldItems().size() * scenario.newItems().size();

        assertTrue(counts[1] <= counts[0] + matchingPass, "optimized " + counts[1] + " reference " + counts[0]);
    }

    /**
     * Counts the identity comparisons made by the reference and the optimized detectors.
     *
     * @param scenario scenario to detect changes on.
     * @return reference and optimized identity comparison counts, in that order.
     */
    private static long[] countComparisons(final RandomListScenarios.Scenario scenario) {
        final var referenceComparator = new CountingComparator();
        final var optimizedComparator = new CountingComparator();
        new ReferenceSequentialListItemChangeDetector<>(referenceComparator, referenceComparator)
                .detectChanges(scenario.newItems(), scenario.oldItems());
        new SequentialListItemChangeDetector<>(optimizedComparator, optimizedComparator)
                .detectChanges(scenario.newItems(), scenario.oldItems());
        return new long[]{referenceComparator.getIdentityComparisons(), optimizedComparator.getIdentityComparisons()};
    }
}
