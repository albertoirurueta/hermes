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

import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Test helper to assert that two lists (or collections) of detected changes are equal.
 * Changes are equal when they have the same size and, for each index, the same runtime class, action, referentially
 * identical items and equal positions.
 */
public final class ChangeAssertions {

    /**
     * Prefix used in failure messages.
     */
    private static final String AT_INDEX = " at index ";

    /**
     * Constructor.
     */
    private ChangeAssertions() {
    }

    /**
     * Asserts that two lists of list item changes are equal.
     *
     * @param expected expected changes.
     * @param actual actual changes.
     */
    public static void assertListChangesEqual(final List<ListItemChange> expected, final List<ListItemChange> actual) {
        assertEquals(expected.size(), actual.size(), "size");
        for (var i = 0; i < expected.size(); i++) {
            assertListChangeEqual(expected.get(i), actual.get(i), i);
        }
    }

    /**
     * Asserts that two collections of collection item changes are equal (iteration order matters).
     *
     * @param expected expected changes.
     * @param actual actual changes.
     */
    public static void assertCollectionChangesEqual(final Collection<CollectionItemChange> expected,
                                                    final Collection<CollectionItemChange> actual) {
        assertEquals(expected.size(), actual.size(), "size");
        final var expectedIterator = expected.iterator();
        final var actualIterator = actual.iterator();
        var i = 0;
        while (expectedIterator.hasNext()) {
            assertCollectionChangeEqual(expectedIterator.next(), actualIterator.next(), i);
            i++;
        }
    }

    /**
     * Asserts that two list item changes are equal.
     *
     * @param expected expected change.
     * @param actual actual change.
     * @param index index of the change, used in failure messages.
     */
    private static void assertListChangeEqual(final ListItemChange expected, final ListItemChange actual,
                                              final int index) {
        assertEquals(expected.getClass(), actual.getClass(), "class" + AT_INDEX + index);
        assertEquals(expected.getAction(), actual.getAction(), "action" + AT_INDEX + index);

        switch (expected) {
            case InsertedListItemChange<?> e -> {
                final var a = (InsertedListItemChange<?>) actual;
                assertSame(e.getNewItem(), a.getNewItem(), "newItem" + AT_INDEX + index);
                assertEquals(e.getNewPosition(), a.getNewPosition(), "newPosition" + AT_INDEX + index);
            }
            case RemovedListItemChange<?> e -> {
                final var a = (RemovedListItemChange<?>) actual;
                assertSame(e.getOldItem(), a.getOldItem(), "oldItem" + AT_INDEX + index);
                assertEquals(e.getOldPosition(), a.getOldPosition(), "oldPosition" + AT_INDEX + index);
            }
            case MovedListItemChange<?> e -> {
                final var a = (MovedListItemChange<?>) actual;
                assertSame(e.getOldItem(), a.getOldItem(), "oldItem" + AT_INDEX + index);
                assertSame(e.getNewItem(), a.getNewItem(), "newItem" + AT_INDEX + index);
                assertEquals(e.getOldPosition(), a.getOldPosition(), "oldPosition" + AT_INDEX + index);
                assertEquals(e.getNewPosition(), a.getNewPosition(), "newPosition" + AT_INDEX + index);
            }
            case UpdatedListItemChange<?> e -> {
                final var a = (UpdatedListItemChange<?>) actual;
                assertSame(e.getOldItem(), a.getOldItem(), "oldItem" + AT_INDEX + index);
                assertSame(e.getNewItem(), a.getNewItem(), "newItem" + AT_INDEX + index);
                assertEquals(e.getPosition(), a.getPosition(), "position" + AT_INDEX + index);
            }
            default -> throw new AssertionError("Unexpected change type " + expected.getClass() + AT_INDEX + index);
        }
    }

    /**
     * Asserts that two collection item changes are equal.
     *
     * @param expected expected change.
     * @param actual actual change.
     * @param index index of the change, used in failure messages.
     */
    private static void assertCollectionChangeEqual(final CollectionItemChange expected,
                                                    final CollectionItemChange actual, final int index) {
        assertEquals(expected.getClass(), actual.getClass(), "class" + AT_INDEX + index);
        assertEquals(expected.getAction(), actual.getAction(), "action" + AT_INDEX + index);

        switch (expected) {
            case InsertedCollectionItemChange<?> e -> {
                final var a = (InsertedCollectionItemChange<?>) actual;
                assertSame(e.getNewItem(), a.getNewItem(), "newItem" + AT_INDEX + index);
            }
            case RemovedCollectionItemChange<?> e -> {
                final var a = (RemovedCollectionItemChange<?>) actual;
                assertSame(e.getOldItem(), a.getOldItem(), "oldItem" + AT_INDEX + index);
            }
            case UpdatedCollectionItemChange<?> e -> {
                final var a = (UpdatedCollectionItemChange<?>) actual;
                assertSame(e.getOldItem(), a.getOldItem(), "oldItem" + AT_INDEX + index);
                assertSame(e.getNewItem(), a.getNewItem(), "newItem" + AT_INDEX + index);
            }
            default -> throw new AssertionError("Unexpected change type " + expected.getClass() + AT_INDEX + index);
        }
    }
}
