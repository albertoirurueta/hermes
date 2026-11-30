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

import java.util.ArrayList;
import java.util.List;

/**
 * Sequential removes and inserts computed from an {@link IdentityMatching} in O(n + m).
 * <p>
 * The original algorithm removes unmatched old items one by one and then inserts unmatched new items one by one at
 * position {@code min(j, currentSize)}, shifting an array each time. This plan produces the same positions without
 * shifting: a removed item's position is its index minus the number of removes before it (its rank among the items
 * kept so far), and inserts are produced by merging the surviving old items with the inserted new items: for each
 * inserted new index {@code j}, survivors are moved to the output until it holds {@code j} items (or survivors run
 * out), the insert position is the current output size (which equals {@code min(j, currentSize)}), and the
 * inserted item is appended. Remaining survivors are appended last.
 * <p>
 * The merged list is made of {@link Entry} objects, which are distinct instances and carry the item and the position
 * the item has in the new list.
 * Requires that surviving identities are unique (see {@link IdentityMatching#hasDuplicateSurvivors()}).
 *
 * @param <T> type of items.
 */
final class SequentialMergePlan<T> {

    /**
     * Removed changes with sequential positions.
     */
    private final List<RemovedListItemChange<T>> removes = new ArrayList<>();

    /**
     * Inserted changes with sequential positions.
     */
    private final List<InsertedListItemChange<T>> inserts = new ArrayList<>();

    /**
     * Old items kept, merged with inserted new items, after removes and inserts.
     */
    private final List<Entry<T>> merged = new ArrayList<>();

    /**
     * Computes removes, inserts and merged list.
     *
     * @param matching identity matching with new duplicates resolved.
     * @param newItems new items.
     * @param oldItems old items.
     */
    SequentialMergePlan(final IdentityMatching matching, final List<T> newItems, final List<T> oldItems) {
        final var survivors = buildRemoves(matching, oldItems);
        buildInserts(matching, newItems, survivors);
    }

    /**
     * Gets removed changes.
     *
     * @return removed changes in old order.
     */
    List<RemovedListItemChange<T>> removes() {
        return removes;
    }

    /**
     * Gets inserted changes.
     *
     * @return inserted changes in new order.
     */
    List<InsertedListItemChange<T>> inserts() {
        return inserts;
    }

    /**
     * Gets the merged list.
     *
     * @return old items kept merged with inserted new items, as it is after removes and inserts.
     */
    List<Entry<T>> merged() {
        return merged;
    }

    /**
     * Builds removed changes and collects surviving old items.
     *
     * @param matching identity matching.
     * @param oldItems old items.
     * @return surviving old items, in old order.
     */
    private List<Entry<T>> buildRemoves(final IdentityMatching matching, final List<T> oldItems) {
        final var survivors = new ArrayList<Entry<T>>(oldItems.size());
        var removedBefore = 0;
        for (var i = 0; i < oldItems.size(); i++) {
            final var oldItem = oldItems.get(i);
            if (matching.isRemoved(i)) {
                removes.add(new RemovedListItemChange<>(oldItem, i - removedBefore));
                removedBefore++;
            } else {
                survivors.add(new Entry<>(oldItem, matching.matchedNewIndex(i)));
            }
        }
        return survivors;
    }

    /**
     * Builds inserted changes by merging survivors with inserted new items.
     *
     * @param matching identity matching with new duplicates resolved.
     * @param newItems new items.
     * @param survivors surviving old items, in old order.
     */
    private void buildInserts(final IdentityMatching matching, final List<T> newItems,
                              final List<Entry<T>> survivors) {
        var next = 0;
        for (var j = 0; j < newItems.size(); j++) {
            if (!matching.isInserted(j) || matching.firstNewIndex(j) != j) {
                continue;
            }
            while (merged.size() < j && next < survivors.size()) {
                merged.add(survivors.get(next++));
            }
            final var newItem = newItems.get(j);
            inserts.add(new InsertedListItemChange<>(newItem, merged.size()));
            merged.add(new Entry<>(newItem, j));
        }
        while (next < survivors.size()) {
            merged.add(survivors.get(next++));
        }
    }

    /**
     * Item of the merged list together with its target position in the new list.
     *
     * @param <T> type of items.
     */
    static final class Entry<T> {

        /**
         * Item kept (old item) or inserted (new item).
         */
        private final T item;

        /**
         * First position of the item identity in the new list.
         */
        private final int target;

        /**
         * Constructor.
         *
         * @param item item kept or inserted.
         * @param target first position of the item identity in the new list.
         */
        Entry(final T item, final int target) {
            this.item = item;
            this.target = target;
        }

        /**
         * Gets the item.
         *
         * @return item kept or inserted.
         */
        T item() {
            return item;
        }

        /**
         * Gets the target position in the new list.
         *
         * @return first position of the item identity in the new list.
         */
        int target() {
            return target;
        }
    }
}
