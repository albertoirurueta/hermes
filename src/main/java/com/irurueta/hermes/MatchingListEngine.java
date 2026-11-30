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
import java.util.function.BiPredicate;

/**
 * Optimized snapshot list change detection engine driven by an {@link ItemMatcher}.
 * Identities are matched once and removes, inserts, moves and updates are derived from the resulting
 * {@link IdentityMatching}, returning exactly the same changes in the same order as the hook-driven engine.
 * Positions refer to the old or new list as given, so no list is modified between phases.
 *
 * @param <T> type of items.
 */
final class MatchingListEngine<T> implements ListChangeEngine<T> {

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
    MatchingListEngine(final ItemMatcher<T> matcher, final BiPredicate<T, T> hasContentChanged) {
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
    public List<ListItemChange> detect(final List<T> newItems, final List<T> oldItems) {
        final var matching = matcher.match(newItems, oldItems, false);
        final var changes = new ArrayList<ListItemChange>(initialCapacity(matching));
        addRemoves(changes, oldItems, matching);
        addInserts(changes, newItems, matching);
        addMoves(changes, newItems, oldItems, matching);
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
            if (matching.isInserted(j)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Adds removed changes in old order.
     *
     * @param changes result list.
     * @param oldItems old items.
     * @param matching identity matching.
     */
    private void addRemoves(final List<ListItemChange> changes, final List<T> oldItems,
                            final IdentityMatching matching) {
        for (var i = 0; i < oldItems.size(); i++) {
            if (matching.isRemoved(i)) {
                changes.add(new RemovedListItemChange<>(oldItems.get(i), i));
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
    private void addInserts(final List<ListItemChange> changes, final List<T> newItems,
                            final IdentityMatching matching) {
        for (var j = 0; j < newItems.size(); j++) {
            if (matching.isInserted(j)) {
                changes.add(new InsertedListItemChange<>(newItems.get(j), j));
            }
        }
    }

    /**
     * Adds moved changes in old order, for surviving items whose first identical new position differs.
     *
     * @param changes result list.
     * @param newItems new items.
     * @param oldItems old items.
     * @param matching identity matching.
     */
    private void addMoves(final List<ListItemChange> changes, final List<T> newItems, final List<T> oldItems,
                          final IdentityMatching matching) {
        for (var i = 0; i < oldItems.size(); i++) {
            final var pos2 = matching.matchedNewIndex(i);
            if (pos2 >= 0 && i != pos2) {
                changes.add(new MovedListItemChange<>(oldItems.get(i), newItems.get(pos2), i, pos2));
            }
        }
    }

    /**
     * Adds updated changes in new order, for matched items whose content changed.
     *
     * @param changes result list.
     * @param newItems new items.
     * @param oldItems old items.
     * @param matching identity matching.
     */
    private void addUpdates(final List<ListItemChange> changes, final List<T> newItems, final List<T> oldItems,
                            final IdentityMatching matching) {
        for (var j = 0; j < newItems.size(); j++) {
            final var oldPos = matching.matchedOldIndex(j);
            if (oldPos >= 0) {
                final var oldItem = oldItems.get(oldPos);
                final var newItem = newItems.get(j);
                if (hasContentChanged.test(newItem, oldItem)) {
                    changes.add(new UpdatedListItemChange<>(oldItem, newItem, j));
                }
            }
        }
    }
}
