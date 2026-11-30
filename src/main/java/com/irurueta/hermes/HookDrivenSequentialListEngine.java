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
import java.util.function.ToIntBiFunction;

/**
 * Original sequential list change detection pipeline, driven by the identity and content hooks of a detector.
 * It is used for user subclasses overriding the protected hooks of a detector, and as the fallback of the optimized
 * engine when identities are duplicated.
 * Pipeline: removes, inserts, moves and updates. Reported positions assume changes are applied one after another to
 * the old list, so the old items list received by {@link #detect(List, List)} is modified.
 * Each phase scans lists using the hooks, so cost is O(n * m) hook calls plus positional shifting.
 *
 * @param <T> type of items.
 */
final class HookDrivenSequentialListEngine<T> implements ListChangeEngine<T> {

    /**
     * Determines whether the content of a new item differs from its matching old item.
     */
    private final BiPredicate<T, T> hasContentChanged;

    /**
     * Determines whether a list does not contain an item (by identity).
     */
    private final BiPredicate<List<T>, T> notContains;

    /**
     * Finds the first index of an item (by identity) in a list.
     */
    private final ToIntBiFunction<List<T>, T> indexOf;

    /**
     * Constructor.
     *
     * @param hasContentChanged determines whether new item content differs from old item content.
     * @param notContains determines whether a list does not contain an item.
     * @param indexOf finds the first index of an item in a list, or -1.
     */
    HookDrivenSequentialListEngine(final BiPredicate<T, T> hasContentChanged,
                                   final BiPredicate<List<T>, T> notContains,
                                   final ToIntBiFunction<List<T>, T> indexOf) {
        this.hasContentChanged = hasContentChanged;
        this.notContains = notContains;
        this.indexOf = indexOf;
    }

    /**
     * {@inheritDoc}
     * The given old items list is modified while detecting changes.
     */
    @Override
    public List<ListItemChange> detect(final List<T> newItems, final List<T> oldItems) {
        final var changes = new ArrayList<ListItemChange>();
        changes.addAll(removes(newItems, oldItems));
        changes.addAll(inserts(newItems, oldItems));
        changes.addAll(moves(newItems, oldItems));
        changes.addAll(updates(newItems, oldItems));
        return changes;
    }

    /**
     * Builds removed changes and drops removed items from the old items list.
     *
     * @param newItems new items.
     * @param oldItems old items, modified by this method.
     * @return removed changes in old order.
     */
    private List<RemovedListItemChange<T>> removes(final List<T> newItems, final List<T> oldItems) {
        final var removes = new ArrayList<RemovedListItemChange<T>>();
        var i = 0;
        while (i < oldItems.size()) {
            final var oldItem = oldItems.get(i);
            if (notContains.test(newItems, oldItem)) {
                // removed items are dropped to avoid checking them again; same position is checked next
                oldItems.remove(i);
                removes.add(new RemovedListItemChange<>(oldItem, i));
            } else {
                i++;
            }
        }
        return removes;
    }

    /**
     * Builds inserted changes and adds inserted items to the old items list.
     *
     * @param newItems new items.
     * @param oldItems old items, modified by this method.
     * @return inserted changes in new order.
     */
    private List<InsertedListItemChange<T>> inserts(final List<T> newItems, final List<T> oldItems) {
        final var inserts = new ArrayList<InsertedListItemChange<T>>();
        for (var i = 0; i < newItems.size(); i++) {
            final var newItem = newItems.get(i);
            if (notContains.test(oldItems, newItem)) {
                final var pos = Math.min(i, oldItems.size());
                inserts.add(new InsertedListItemChange<>(newItem, pos));
                // old items resemble new items so that later moves and changes are detected at proper positions
                oldItems.add(pos, newItem);
            }
        }
        return inserts;
    }

    /**
     * Builds moved changes, applying every move to the old items list.
     *
     * @param newItems new items.
     * @param oldItems old items, modified by this method.
     * @return moved changes.
     */
    private List<MovedListItemChange<T>> moves(final List<T> newItems, final List<T> oldItems) {
        final var moves = new ArrayList<MovedListItemChange<T>>();
        final var itemsToMove = new ArrayList<>(oldItems);
        for (final var item : itemsToMove) {
            final var pos1 = indexOf.applyAsInt(oldItems, item);
            final var pos2 = indexOf.applyAsInt(newItems, item);
            if (pos2 >= 0 && pos2 < itemsToMove.size() && pos1 != pos2) {
                moves.add(new MovedListItemChange<>(oldItems.get(pos1), newItems.get(pos2), pos1, pos2));
                final var removedItem = oldItems.remove(pos1);
                oldItems.add(Math.min(pos2, oldItems.size()), removedItem);
            }
        }
        return moves;
    }

    /**
     * Builds updated changes.
     *
     * @param newItems new items.
     * @param oldItems old items, after removes, inserts and moves.
     * @return updated changes in new order.
     */
    private List<UpdatedListItemChange<T>> updates(final List<T> newItems, final List<T> oldItems) {
        final var changes = new ArrayList<UpdatedListItemChange<T>>();
        for (var pos = 0; pos < newItems.size(); pos++) {
            final var newItem = newItems.get(pos);
            final var oldPos = indexOf.applyAsInt(oldItems, newItem);
            if (oldPos >= 0) {
                final var oldItem = oldItems.get(oldPos);
                if (hasContentChanged.test(newItem, oldItem)) {
                    changes.add(new UpdatedListItemChange<>(oldItem, newItem, pos));
                }
            }
        }
        return changes;
    }
}
