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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests which engine each detector uses: key extractor detectors never consult the identity comparator, subclasses
 * keep the optimized engine unless they override an identity hook, and null items fail as they did originally.
 */
class EngineSelectionTest {

    private static final ItemComparator<Item> BY_ID = (a, b) -> a.id() == b.id();

    private static final ItemComparator<Item> FAILING = (a, b) -> {
        throw new AssertionError("identity comparator must not be consulted");
    };

    private static final ItemContentComparator<Item> BY_CONTENT =
            (a, b) -> Objects.equals(a.content(), b.content());

    @Test
    void sequentialKeyDetector_whenDuplicateSurvivors_neverConsultsComparatorAndMatchesReference() {
        final var reference = new ReferenceSequentialListItemChangeDetector<>(BY_ID, BY_CONTENT);
        final var keyed = new SequentialListItemChangeDetector<>(FAILING, BY_CONTENT, Item::id);

        final var oldItems = List.of(new Item(1, "a"), new Item(2, "b"), new Item(1, "c"), new Item(3, "d"));
        final var newItems = List.of(new Item(3, "d"), new Item(1, "x"), new Item(4, "e"), new Item(2, "b"));

        ChangeAssertions.assertListChangesEqual(reference.detectChanges(newItems, oldItems),
                keyed.detectChanges(newItems, oldItems));
    }

    @Test
    void sequentialKeyDetectors_whenRandomScenariosWithDuplicates_neverConsultComparator() {
        final var reference = new ReferenceSequentialListItemChangeDetector<>(BY_ID, BY_CONTENT);
        final var keyed = new SequentialListItemChangeDetector<>(FAILING, BY_CONTENT, Item::id);

        for (final var scenario : DetectorScenarios.scenarios(true)) {
            ChangeAssertions.assertListChangesEqual(reference.detectChanges(scenario.newItems(), scenario.oldItems()),
                    keyed.detectChanges(scenario.newItems(), scenario.oldItems()));
        }
    }

    @Test
    void subclassWithoutOverriddenHooks_keepsOptimizedEngine() {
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

    @Test
    void subclassOverridingIdentityHook_usesHookDrivenEngine() {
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

    @Test
    void overridesIdentityHooks_distinguishesOverridingSubclasses() {
        final var plain = new ListItemChangeDetector<>(BY_ID, BY_CONTENT);
        final var anonymous = new ListItemChangeDetector<>(BY_ID, BY_CONTENT) { };
        final var contentOnly = new ListItemChangeDetector<>(BY_ID, BY_CONTENT) {
            @Override
            protected boolean hasContentChanged(final Item newItem, final Item oldItem) {
                return false;
            }
        };
        final var notContains = new ListItemChangeDetector<>(BY_ID, BY_CONTENT) {
            @Override
            protected boolean notContains(final List<Item> items, final Item item) {
                return true;
            }
        };

        assertFalse(HookOverrides.overridesIdentityHooks(plain.getClass(), ListItemChangeDetector.class));
        assertFalse(HookOverrides.overridesIdentityHooks(anonymous.getClass(), ListItemChangeDetector.class));
        assertFalse(HookOverrides.overridesIdentityHooks(contentOnly.getClass(), ListItemChangeDetector.class));
        assertTrue(HookOverrides.overridesIdentityHooks(notContains.getClass(), ListItemChangeDetector.class));
    }

    @Test
    void keyHooks_compareItemsByKeyIncludingNullKeys() {
        final var hooks = new KeyHooks<Item>(Item::content);
        final var items = List.of(new Item(1, "a"), new Item(2, null), new Item(3, "a"));

        assertEquals(0, hooks.indexOf(items, new Item(9, "a")));
        assertEquals(1, hooks.indexOf(items, new Item(9, null)));
        assertEquals(-1, hooks.indexOf(items, new Item(9, "b")));
        assertFalse(hooks.notContains(items, new Item(9, null)));
        assertTrue(hooks.notContains(items, new Item(9, "b")));
        assertThrows(IllegalArgumentException.class, () -> new KeyHooks<Item>(null));
    }

    @Test
    void comparableDetectors_whenOldListHasNullItem_throwIllegalArgumentExceptionAsBefore() {
        final var item = new ComparableScenarioItem(1, "a");
        final List<ComparableScenarioItem> oldItems = new ArrayList<>(Arrays.asList(null, item));
        final List<ComparableScenarioItem> newItems = List.of(item);

        assertThrows(IllegalArgumentException.class,
                () -> new ComparableListItemChangeDetector<ComparableScenarioItem>().detectChanges(newItems, oldItems));
        assertThrows(IllegalArgumentException.class,
                () -> new ComparableSequentialListItemChangeDetector<ComparableScenarioItem>()
                        .detectChanges(newItems, oldItems));
        assertThrows(IllegalArgumentException.class,
                () -> new ComparableCollectionItemChangeDetector<ComparableScenarioItem>()
                        .detectChanges(newItems, oldItems));
    }

    @Test
    void move_whenKnownPosition_behavesLikeRemoveAndInsertInBothSequences() {
        final var nodes = List.of(new Object(), new Object(), new Object(), new Object());
        final List<MovableSequence<Object>> sequences =
                List.of(new ArrayListMovableSequence<>(nodes), new TreapMovableSequence<>(nodes));

        for (final var sequence : sequences) {
            sequence.move(nodes.get(0), 0, 3);
            sequence.move(nodes.get(2), 1, 0);

            assertEquals(List.of(nodes.get(2), nodes.get(1), nodes.get(3), nodes.get(0)), sequence.toList());
            assertThrows(IllegalArgumentException.class, () -> sequence.move(nodes.get(0), 0, 1));
            assertThrows(IllegalArgumentException.class, () -> sequence.move(nodes.get(0), 3, 4));
        }
    }
}
