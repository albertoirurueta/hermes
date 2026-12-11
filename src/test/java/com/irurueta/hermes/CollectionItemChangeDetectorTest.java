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
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link CollectionItemChangeDetector}.
 */
class CollectionItemChangeDetectorTest {

    /**
     * Content of the first item.
     */
    private static final String CONTENT_1 = "item1";

    /**
     * Content of the second item.
     */
    private static final String CONTENT_2 = "item2";

    /**
     * Content of the second item after being updated.
     */
    private static final String CONTENT_2B = "item2b";

    /**
     * Content of the third item.
     */
    private static final String CONTENT_3 = "item3";

    /**
     * Content of the fourth item.
     */
    private static final String CONTENT_4 = "item4";

    /**
     * Content of the fifth item.
     */
    private static final String CONTENT_5 = "item5";

    /**
     * Detector using custom identity and content comparators.
     */
    private final CollectionItemChangeDetector<Item> detector = new CollectionItemChangeDetector<>(
            (item1, item2) -> item1.id() == item2.id(),
            (item1, item2) -> Objects.equals(item1.content(), item2.content()));

    /**
     * Verifies that a null identity comparator is rejected with an {@link IllegalArgumentException}.
     */
    @Test
    void constructor_whenNullComparator_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new CollectionItemChangeDetector<Item>(null,
                (item1, item2) -> Objects.equals(item1.content(), item2.content())));
    }

    /**
     * Verifies that a null content comparator is rejected with an {@link IllegalArgumentException}.
     */
    @Test
    void constructor_whenNullContentComparator_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new CollectionItemChangeDetector<Item>(
                (item1, item2) -> item1.id() == item2.id(), null));
    }

    /**
     * Verifies that null new items are rejected with an {@link IllegalArgumentException}.
     */
    @Test
    void detectChanges_whenNullNewItems_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> detector.detectChanges(null,
                Collections.emptyList()));
    }

    /**
     * Verifies that null old items are rejected with an {@link IllegalArgumentException}.
     */
    @Test
    void detectChanges_whenNullOldItems_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> detector.detectChanges(Collections.emptyList(),
                null));
    }

    /**
     * Verifies that two empty collections produce no changes.
     */
    @Test
    void detectChanges_whenEmpty_returnsEmpty() {
        final var oldList = Collections.<Item>emptyList();
        final var newList = Collections.<Item>emptyList();

        final var changes = detector.detectChanges(newList, oldList);

        assertTrue(changes.isEmpty());
    }

    /**
     * Verifies that identical collections produce no changes.
     */
    @Test
    void detectChanges_whenEqualLists_returnsEmpty() {
        final var list = List.of(new Item(1, CONTENT_1));

        final var changes = detector.detectChanges(list, list);

        assertTrue(changes.isEmpty());
    }

    /**
     * Verifies that an item added to an empty collection is reported as inserted.
     */
    @Test
    void detectChanges_whenInsert_reportsInsert() {
        final var oldList = Collections.<Item>emptyList();
        final var item = new Item(1, CONTENT_1);
        final var newList = List.of(item);

        final var changes = new ArrayList<>(detector.detectChanges(newList, oldList));

        assertEquals(1, changes.size());
        final var change = changes.getFirst();
        assertEquals(CollectionItemChangeAction.INSERTED, change.getAction());
        final var insertedChange = assertInstanceOf(InsertedCollectionItemChange.class, change);
        assertSame(item, insertedChange.getNewItem());
    }

    /**
     * Verifies that an item added at the beginning is reported as a single insert.
     */
    @Test
    void detectChanges_whenInsertAtBeginning_reportsInsert() {
        final var item1 = new Item(1, CONTENT_1);
        final var item2 = new Item(2, CONTENT_2);
        final var oldList = List.of(item1);
        final var newList = List.of(item2, item1);

        final var changes = new ArrayList<>(detector.detectChanges(newList, oldList));

        assertEquals(1, changes.size());
        final var change = changes.getFirst();
        assertEquals(CollectionItemChangeAction.INSERTED, change.getAction());
        final var insertedChange = assertInstanceOf(InsertedCollectionItemChange.class, change);
        assertSame(item2, insertedChange.getNewItem());
    }

    /**
     * Verifies that an item added at the end is reported as a single insert.
     */
    @Test
    void detectChanges_whenInsertAtEnd_reportsInsert() {
        final var item1 = new Item(1, CONTENT_1);
        final var item2 = new Item(2, CONTENT_2);
        final var oldList = List.of(item1);
        final var newList = List.of(item1, item2);

        final var changes = new ArrayList<>(detector.detectChanges(newList, oldList));

        assertEquals(1, changes.size());
        final var change = changes.getFirst();
        assertEquals(CollectionItemChangeAction.INSERTED, change.getAction());
        final var insertedChange = assertInstanceOf(InsertedCollectionItemChange.class, change);
        assertSame(item2, insertedChange.getNewItem());
    }

    /**
     * Verifies that two added items are reported as two inserts.
     */
    @Test
    void detectChanges_whenMultipleInserts_reportsTwoInserts() {
        final var item1 = new Item(1, CONTENT_1);
        final var item2 = new Item(2, CONTENT_2);
        final var item3 = new Item(3, CONTENT_3);

        final var oldList = List.of(item1);
        final var newList = List.of(item3, item1, item2);

        final var changes = new ArrayList<>(detector.detectChanges(newList, oldList));

        assertEquals(2, changes.size());

        final var change1 = changes.getFirst();
        assertEquals(CollectionItemChangeAction.INSERTED, change1.getAction());
        final var insertedChange1 = assertInstanceOf(InsertedCollectionItemChange.class, change1);
        assertSame(item3, insertedChange1.getNewItem());

        final var change2 = changes.get(1);
        assertEquals(CollectionItemChangeAction.INSERTED, change2.getAction());
        final var insertedChange2 = assertInstanceOf(InsertedCollectionItemChange.class, change2);
        assertSame(item2, insertedChange2.getNewItem());
    }

    /**
     * Verifies that the only item being removed is reported as removed.
     */
    @Test
    void detectChanges_whenRemove_reportsRemove() {
        final var item = new Item(1, CONTENT_1);
        final var oldList = List.of(item);
        final var newList = Collections.<Item>emptyList();

        final var changes = new ArrayList<>(detector.detectChanges(newList, oldList));

        assertEquals(1, changes.size());
        final var change = changes.getFirst();
        assertEquals(CollectionItemChangeAction.REMOVED, change.getAction());
        final var removedChange = assertInstanceOf(RemovedCollectionItemChange.class, change);
        assertSame(item, removedChange.getOldItem());
    }

    /**
     * Verifies that an item removed from the beginning is reported as a single remove.
     */
    @Test
    void detectChanges_whenRemoveAtBeginning_reportsRemove() {
        final var item1 = new Item(1, CONTENT_1);
        final var item2 = new Item(2, CONTENT_2);
        final var oldList = List.of(item2, item1);
        final var newList = List.of(item1);

        final var changes = new ArrayList<>(detector.detectChanges(newList, oldList));

        assertEquals(1, changes.size());
        final var change = changes.getFirst();
        assertEquals(CollectionItemChangeAction.REMOVED, change.getAction());
        final var removedChange = assertInstanceOf(RemovedCollectionItemChange.class, change);
        assertSame(item2, removedChange.getOldItem());
    }

    /**
     * Verifies that an item removed from the end is reported as a single remove.
     */
    @Test
    void detectChanges_whenRemoveAtEnd_reportsRemove() {
        final var item1 = new Item(1, CONTENT_1);
        final var item2 = new Item(2, CONTENT_2);
        final var oldList = List.of(item1, item2);
        final var newList = List.of(item1);

        final var changes = new ArrayList<>(detector.detectChanges(newList, oldList));

        assertEquals(1, changes.size());
        final var change = changes.getFirst();
        assertEquals(CollectionItemChangeAction.REMOVED, change.getAction());
        final var removedChange = assertInstanceOf(RemovedCollectionItemChange.class, change);
        assertSame(item2, removedChange.getOldItem());
    }

    /**
     * Verifies that two removed items are reported as two removes.
     */
    @Test
    void detectChanges_whenMultipleRemoves_reportsTwoRemoves() {
        final var item1 = new Item(1, CONTENT_1);
        final var item2 = new Item(2, CONTENT_2);
        final var item3 = new Item(3, CONTENT_3);

        final var oldList = List.of(item3, item1, item2);
        final var newList = List.of(item1);

        final var changes = new ArrayList<>(detector.detectChanges(newList, oldList));

        assertEquals(2, changes.size());

        final var change1 = changes.getFirst();
        assertEquals(CollectionItemChangeAction.REMOVED, change1.getAction());
        final var removedChange1 = assertInstanceOf(RemovedCollectionItemChange.class, change1);
        assertSame(item3, removedChange1.getOldItem());

        final var change2 = changes.get(1);
        assertEquals(CollectionItemChangeAction.REMOVED, change2.getAction());
        final var removedChange2 = assertInstanceOf(RemovedCollectionItemChange.class, change2);
        assertSame(item2, removedChange2.getOldItem());
    }

    /**
     * Verifies that swapping two items reports no changes because order is ignored.
     */
    @Test
    void detectChanges_whenSwap_reportsNoChanges() {
        final var item1 = new Item(1, CONTENT_1);
        final var item2 = new Item(2, CONTENT_2);
        final var oldList = List.of(item1, item2);
        final var newList = List.of(item2, item1);

        final var changes = detector.detectChanges(newList, oldList);

        assertTrue(changes.isEmpty());
    }

    /**
     * Verifies that reversing the items reports no changes because order is ignored.
     */
    @Test
    void detectChanges_whenReversed_reportsNoChanges() {
        final var item1 = new Item(1, CONTENT_1);
        final var item2 = new Item(2, CONTENT_2);
        final var item3 = new Item(3, CONTENT_3);
        final var oldList = List.of(item1, item2, item3);
        final var newList = List.of(item3, item2, item1);

        final var changes = detector.detectChanges(newList, oldList);

        assertTrue(changes.isEmpty());
    }

    /**
     * Verifies that an item with the same identity and different content is reported as updated.
     */
    @Test
    void detectChanges_whenUpdate_reportsUpdate() {
        final var item1 = new Item(1, CONTENT_1);
        final var item2 = new Item(2, CONTENT_2);
        final var item2b = new Item(2, CONTENT_2B);

        final var oldList = List.of(item1, item2);
        final var newList = List.of(item1, item2b);

        final var changes = new ArrayList<>(detector.detectChanges(newList, oldList));

        assertEquals(1, changes.size());

        final var change = changes.getFirst();
        assertEquals(CollectionItemChangeAction.UPDATED, change.getAction());
        final var updateChange = assertInstanceOf(UpdatedCollectionItemChange.class, change);
        assertSame(item2, updateChange.getOldItem());
        assertSame(item2b, updateChange.getNewItem());
    }

    /**
     * Verifies that a remove, an insert and an update are reported in that order.
     */
    @Test
    void detectChanges_whenMultipleActions_reportsRemoveInsertAndUpdate() {
        final var item1 = new Item(1, CONTENT_1);
        final var item2 = new Item(2, CONTENT_2);
        final var item2b = new Item(2, CONTENT_2B);
        final var item3 = new Item(3, CONTENT_3);
        final var item4 = new Item(4, CONTENT_4);
        final var item5 = new Item(5, CONTENT_5);
        final var oldList = List.of(item1, item2, item3, item4);
        final var newList = List.of(item3, item2b, item1, item5);

        final var changes = new ArrayList<>(detector.detectChanges(newList, oldList));

        assertEquals(3, changes.size());

        final var change1 = changes.getFirst();
        assertEquals(CollectionItemChangeAction.REMOVED, change1.getAction());
        final var removedChange = assertInstanceOf(RemovedCollectionItemChange.class, change1);
        assertSame(item4, removedChange.getOldItem());

        final var change2 = changes.get(1);
        assertEquals(CollectionItemChangeAction.INSERTED, change2.getAction());
        final var insertedChange = assertInstanceOf(InsertedCollectionItemChange.class, change2);
        assertSame(item5, insertedChange.getNewItem());

        final var change3 = changes.get(2);
        assertEquals(CollectionItemChangeAction.UPDATED, change3.getAction());
        final var updatedChange = assertInstanceOf(UpdatedCollectionItemChange.class, change3);
        assertSame(item2, updatedChange.getOldItem());
        assertSame(item2b, updatedChange.getNewItem());
    }

    /**
     * Item used to test the detector, identified by its id and compared by its content.
     *
     * @param id      identity of the item.
     * @param content content of the item.
     */
    private record Item(int id, String content) {
    }
}