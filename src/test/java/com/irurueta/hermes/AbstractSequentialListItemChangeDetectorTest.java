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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.withSettings;

/**
 * Tests for {@link AbstractSequentialListItemChangeDetector} using a mock whose three hooks are stubbed with identity based on string equality.
 */
class AbstractSequentialListItemChangeDetectorTest {

    /**
     * Item present in both lists.
     */
    private static final String ITEM_A = "a";

    /**
     * Second item.
     */
    private static final String ITEM_B = "b";

    /**
     * Verifies that a null new items argument is rejected.
     */
    @Test
    void detectChanges_whenNullNewItems_throwsIllegalArgumentException() {
        final var detector = createDetector(false);
        final var oldItems = List.of(ITEM_A);

        assertThrows(IllegalArgumentException.class, () -> detector.detectChanges(null, oldItems));
    }

    /**
     * Verifies that a null old items argument is rejected.
     */
    @Test
    void detectChanges_whenNullOldItems_throwsIllegalArgumentException() {
        final var detector = createDetector(false);
        final var newItems = List.of(ITEM_A);

        assertThrows(IllegalArgumentException.class, () -> detector.detectChanges(newItems, null));
    }

    /**
     * Verifies that empty inputs produce no changes.
     */
    @Test
    void detectChanges_whenEmptyInputs_reportsNoChanges() {
        final var detector = createDetector(false);

        final var result = detector.detectChanges(new ArrayList<>(), new ArrayList<>());

        assertTrue(result.isEmpty());
    }

    /**
     * Verifies that an item only present in the new items is reported as inserted.
     */
    @Test
    void detectChanges_whenItemInserted_reportsInsert() {
        final var detector = createDetector(false);

        final var result = detector.detectChanges(List.of(ITEM_A, ITEM_B), List.of(ITEM_A));

        assertEquals(1, result.size());
        final var change = assertInstanceOf(InsertedListItemChange.class, result.iterator().next());
        assertEquals(ITEM_B, change.getNewItem());
    }

    /**
     * Verifies that an item only present in the old items is reported as removed.
     */
    @Test
    void detectChanges_whenItemRemoved_reportsRemove() {
        final var detector = createDetector(false);

        final var result = detector.detectChanges(List.of(ITEM_A), List.of(ITEM_A, ITEM_B));

        assertEquals(1, result.size());
        final var change = assertInstanceOf(RemovedListItemChange.class, result.iterator().next());
        assertEquals(ITEM_B, change.getOldItem());
    }

    /**
     * Verifies that an item whose content changed according to the hook is reported as updated.
     */
    @Test
    void detectChanges_whenContentChanged_reportsUpdate() {
        final var detector = createDetector(true);

        final var result = detector.detectChanges(List.of(ITEM_A), List.of(ITEM_A));

        assertEquals(1, result.size());
        final var change = assertInstanceOf(UpdatedListItemChange.class, result.iterator().next());
        assertEquals(ITEM_A, change.getOldItem());
        assertEquals(ITEM_A, change.getNewItem());
    }

    /**
     * Verifies that swapped items are reported as moved.
     */
    @Test
    void detectChanges_whenItemsSwapped_reportsMoves() {
        final var detector = createDetector(false);

        final var result = detector.detectChanges(List.of(ITEM_B, ITEM_A), List.of(ITEM_A, ITEM_B));

        assertFalse(result.isEmpty());
        for (final var change : result) {
            assertEquals(ListItemChangeAction.MOVED, change.getAction());
            assertInstanceOf(MovedListItemChange.class, change);
        }
    }
    /**
     * Verifies that the provided inputs are not modified.
     */
    @Test
    void detectChanges_whenCalled_doesNotModifyInputs() {
        final var detector = createDetector(true);
        final var newItems = new ArrayList<>(List.of(ITEM_B, ITEM_A));
        final var oldItems = new ArrayList<>(List.of(ITEM_A, "c"));

        detector.detectChanges(newItems, oldItems);

        assertEquals(List.of(ITEM_B, ITEM_A), newItems);
        assertEquals(List.of(ITEM_A, "c"), oldItems);
    }

    /**
     * Creates a mock detector with the three hooks stubbed.
     *
     * @param contentChanged value returned by the content hook.
     * @return mock detector.
     */
    @SuppressWarnings("unchecked")
    private static AbstractSequentialListItemChangeDetector<String> createDetector(final boolean contentChanged) {
        final var detector = ((AbstractSequentialListItemChangeDetector<String>) mock(AbstractSequentialListItemChangeDetector.class,
                withSettings().useConstructor().defaultAnswer(CALLS_REAL_METHODS)));
        doAnswer(invocation -> contentChanged).when(detector).hasContentChanged(any(), any());
        doAnswer(invocation -> !invocation.<List<String>>getArgument(0).contains(invocation.<String>getArgument(1)))
                .when(detector).notContains(any(), any());
        doAnswer(invocation -> invocation.<List<String>>getArgument(0).indexOf(invocation.<String>getArgument(1)))
                .when(detector).indexOf(any(), any());
        return detector;
    }
}
