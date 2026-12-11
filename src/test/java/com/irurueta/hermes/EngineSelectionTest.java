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
import com.irurueta.hermes.RandomListScenarios.Item;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests which engine each detector uses: key extractor detectors never consult the identity comparator, subclasses
 * keep the optimized engine unless they override an identity hook, and null items fail as they did originally.
 */
class EngineSelectionTest {

    /**
     * Identity comparator by item id.
     */
    private static final ItemComparator<Item> BY_ID = (a, b) -> a.id() == b.id();

    /**
     * Identity comparator which fails if consulted.
     */
    private static final ItemComparator<Item> FAILING = (a, b) -> {
        throw new AssertionError("identity comparator must not be consulted");
    };

    /**
     * Content comparator by item content.
     */
    private static final ItemContentComparator<Item> BY_CONTENT =
            (a, b) -> Objects.equals(a.content(), b.content());

    /**
     * Checks that a keyed sequential detector with duplicate survivors never consults the comparator and matches the reference.
     */
    @Test
    void detectChanges_whenSequentialKeyDetectorHasDuplicateSurvivors_neverConsultsComparatorAndMatchesReference() {
        final var reference = new ReferenceSequentialListItemChangeDetector<>(BY_ID, BY_CONTENT);
        final var keyed = new SequentialListItemChangeDetector<>(FAILING, BY_CONTENT, Item::id);

        final var oldItems = List.of(new Item(1, "a"), new Item(2, "b"), new Item(1, "c"), new Item(3, "d"));
        final var newItems = List.of(new Item(3, "d"), new Item(1, "x"), new Item(4, "e"), new Item(2, "b"));

        ChangeAssertions.assertListChangesEqual(reference.detectChanges(newItems, oldItems),
                keyed.detectChanges(newItems, oldItems));
    }

    /**
     * Checks that keyed sequential detectors never consult the comparator on random scenarios with duplicates.
     */
    @Test
    void detectChanges_whenRandomScenariosWithDuplicates_neverConsultsComparator() {
        final var reference = new ReferenceSequentialListItemChangeDetector<>(BY_ID, BY_CONTENT);
        final var keyed = new SequentialListItemChangeDetector<>(FAILING, BY_CONTENT, Item::id);

        for (final var scenario : DetectorScenarios.scenarios(true)) {
            ChangeAssertions.assertListChangesEqual(reference.detectChanges(scenario.newItems(), scenario.oldItems()),
                    keyed.detectChanges(scenario.newItems(), scenario.oldItems()));
        }
    }

    /**
     * Checks that subclasses without overridden hooks keep the key-based optimized engine.
     */
    @Test
    void detectChanges_whenSubclassWithoutOverriddenHooks_keepsOptimizedEngine() {
        final var oldItems = List.of(new Item(1, "a"), new Item(2, "b"));
        final var newItems = List.of(new Item(2, "b"), new Item(1, "z"));

        // the failing comparator proves the key-based optimized engine is the one running
        final var list = new ListItemChangeDetector<>(FAILING, BY_CONTENT, Item::id) { };
        final var sequential = new SequentialListItemChangeDetector<>(FAILING, BY_CONTENT, Item::id) { };
        final var collection = new CollectionItemChangeDetector<>(FAILING, BY_CONTENT, Item::id) { };

        ChangeAssertions.assertListChangesEqual(
                new ReferenceListItemChangeDetector<>(BY_ID, BY_CONTENT).detectChanges(newItems, oldItems),
                list.detectChanges(newItems, oldItems));
        ChangeAssertions.assertListChangesEqual(
                new ReferenceSequentialListItemChangeDetector<>(BY_ID, BY_CONTENT).detectChanges(newItems, oldItems),
                sequential.detectChanges(newItems, oldItems));
        assertEquals(1, collection.detectChanges(newItems, oldItems).size());
    }

    /**
     * Checks that a subclass overriding an identity hook uses the hook-driven engine and consults the comparator.
     */
    @Test
    void detectChanges_whenSubclassOverridesIdentityHook_usesHookDrivenEngine() {
        final var oldItems = List.of(new Item(1, "a"));
        final var newItems = List.of(new Item(1, "a"));
        final var detector = new ListItemChangeDetector<>(FAILING, BY_CONTENT, Item::id) {
            @Override
            protected int indexOf(final List<Item> items, final Item item) {
                return super.indexOf(items, item);
            }
        };

        // the overridden hook is honored, so the (failing) comparator is consulted
        assertThrows(AssertionError.class, () -> detector.detectChanges(newItems, oldItems));
    }

    /**
     * Checks that comparable detectors reject an old list containing a null item.
     */
    @Test
    void detectChanges_whenOldListHasNullItem_throwsIllegalArgumentException() {
        final var item = new ComparableScenarioItem(1, "a");
        final var oldItems = new ArrayList<>(Arrays.asList(null, item));
        final var newItems = List.of(item);

        assertThrows(IllegalArgumentException.class,
                () -> new ComparableListItemChangeDetector<ComparableScenarioItem>().detectChanges(newItems, oldItems));
        assertThrows(IllegalArgumentException.class,
                () -> new ComparableSequentialListItemChangeDetector<ComparableScenarioItem>()
                        .detectChanges(newItems, oldItems));
        assertThrows(IllegalArgumentException.class,
                () -> new ComparableCollectionItemChangeDetector<ComparableScenarioItem>()
                        .detectChanges(newItems, oldItems));
    }
}
