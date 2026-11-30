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
import java.util.Collection;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * Optimized collection change detection engine driven by an {@link ItemMatcher}.
 * Identities are matched once (with new duplicates resolved) and removes, inserts and updates are derived from
 * the resulting {@link IdentityMatching}, returning exactly the same changes in the same order as the
 * hook-driven engine: removes (old order), inserts (new order, repeated new identities inserted once) and
 * updates (new order).
 *
 * @param <T> type of items.
 */
final class MatchingCollectionEngine<T> implements CollectionChangeEngine<T> {

    /**
     * Matcher resolving identities between old and new items.
     */
    private final ItemMatcher<T> matcher;

    /**
     * Determines whether the content of a new item differs from its matching old item.
     */
    private final BiPredicate<T, T> hasContentChanged;

    /**
     * Constructor.
     *
     * @param matcher matcher resolving identities.
     * @param hasContentChanged determines whether new item content differs from old item content.
     * @throws IllegalArgumentException if any parameter is null.
     */
    MatchingCollectionEngine(final ItemMatcher<T> matcher, final BiPredicate<T, T> hasContentChanged) {
        if (matcher == null || hasContentChanged == null) {
            throw new IllegalArgumentException("matcher and hasContentChanged are required");
        }
        this.matcher = matcher;
        this.hasContentChanged = hasContentChanged;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Collection<CollectionItemChange> detect(final List<T> newItems, final List<T> oldItems) {
        final var matching = matcher.match(newItems, oldItems, true);
        final var changes = new ArrayList<CollectionItemChange>(initialCapacity(matching));
        addRemoves(changes, oldItems, matching);
        addInserts(changes, newItems, matching);
        addUpdates(changes, newItems, oldItems, matching);
        return changes;
    }

    /**
     * Estimates the result size as the number of removes plus inserts.
     *
     * @param matching identity matching.
     * @return initial capacity of the result list.
     */
    private static int initialCapacity(final IdentityMatching matching) {
        var count = 0;
        for (var i = 0; i < matching.oldSize(); i++) {
            if (matching.isRemoved(i)) {
                count++;
            }
        }
        for (var j = 0; j < matching.newSize(); j++) {
            if (isInsertedOnce(matching, j)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Indicates whether a new item is inserted: it has no old match and is the first of its identity.
     *
     * @param matching identity matching.
     * @param j new index.
     * @return true if the item is reported as inserted.
     */
    private static boolean isInsertedOnce(final IdentityMatching matching, final int j) {
        return matching.isInserted(j) && matching.firstNewIndex(j) == j;
    }

    /**
     * Adds removed changes in old order.
     *
     * @param changes result list.
     * @param oldItems old items.
     * @param matching identity matching.
     */
    private void addRemoves(final List<CollectionItemChange> changes, final List<T> oldItems,
                            final IdentityMatching matching) {
        for (var i = 0; i < oldItems.size(); i++) {
            if (matching.isRemoved(i)) {
                changes.add(new RemovedCollectionItemChange<>(oldItems.get(i)));
            }
        }
    }

    /**
     * Adds inserted changes in new order.
     *
     * @param changes result list.
     * @param newItems new items.
     * @param matching identity matching.
     */
    private void addInserts(final List<CollectionItemChange> changes, final List<T> newItems,
                            final IdentityMatching matching) {
        for (var j = 0; j < newItems.size(); j++) {
            if (isInsertedOnce(matching, j)) {
                changes.add(new InsertedCollectionItemChange<>(newItems.get(j)));
            }
        }
    }

    /**
     * Adds updated changes in new order. The matching old item of an inserted item is its first identical new item.
     *
     * @param changes result list.
     * @param newItems new items.
     * @param oldItems old items.
     * @param matching identity matching.
     */
    private void addUpdates(final List<CollectionItemChange> changes, final List<T> newItems,
                            final List<T> oldItems, final IdentityMatching matching) {
        for (var j = 0; j < newItems.size(); j++) {
            final var newItem = newItems.get(j);
            final var matchedItem = matching.isInserted(j)
                    ? newItems.get(matching.firstNewIndex(j))
                    : oldItems.get(matching.matchedOldIndex(j));
            if (hasContentChanged.test(newItem, matchedItem)) {
                changes.add(new UpdatedCollectionItemChange<>(matchedItem, newItem));
            }
        }
    }
}
