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
 * Original snapshot list change detection pipeline, driven by the identity and content hooks of a detector.
 * It is used for user subclasses overriding the protected hooks of a detector, so that their behaviour is preserved.
 * Pipeline: removes, inserts, moves and updates. Reported positions refer to the old or new list as given.
 * Each phase scans the other list using the hooks, so cost is O(n * m) hook calls.
 * Instances are stateless and do not modify the lists they receive.
 *
 * @param <T> type of items.
 */
final class HookDrivenListEngine<T> implements ListChangeEngine<T> {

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
    HookDrivenListEngine(final BiPredicate<T, T> hasContentChanged, final BiPredicate<List<T>, T> notContains,
                         final ToIntBiFunction<List<T>, T> indexOf) {
        this.hasContentChanged = hasContentChanged;
        this.notContains = notContains;
        this.indexOf = indexOf;
    }

    /**
     * {@inheritDoc}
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
     * Builds removed changes.
     *
     * @param newItems new items.
     * @param oldItems old items.
     * @return removed changes in old order.
     */
    private List<RemovedListItemChange<T>> removes(final List<T> newItems, final List<T> oldItems) {
        final var removes = new ArrayList<RemovedListItemChange<T>>();
        for (var i = 0; i < oldItems.size(); i++) {
            final var oldItem = oldItems.get(i);
            if (notContains.test(newItems, oldItem)) {
                removes.add(new RemovedListItemChange<>(oldItem, i));
            }
        }
        return removes;
    }

    /**
     * Builds inserted changes.
     *
     * @param newItems new items.
     * @param oldItems old items.
     * @return inserted changes in new order.
     */
    private List<InsertedListItemChange<T>> inserts(final List<T> newItems, final List<T> oldItems) {
        final var inserts = new ArrayList<InsertedListItemChange<T>>();
        for (var i = 0; i < newItems.size(); i++) {
            final var newItem = newItems.get(i);
            if (notContains.test(oldItems, newItem)) {
                inserts.add(new InsertedListItemChange<>(newItem, i));
            }
        }
        return inserts;
    }

    /**
     * Builds moved changes.
     *
     * @param newItems new items.
     * @param oldItems old items.
     * @return moved changes in old order.
     */
    private List<MovedListItemChange<T>> moves(final List<T> newItems, final List<T> oldItems) {
        final var moves = new ArrayList<MovedListItemChange<T>>();
        for (var i = 0; i < oldItems.size(); i++) {
            final var oldItem = oldItems.get(i);
            final var pos2 = indexOf.applyAsInt(newItems, oldItem);
            if (pos2 >= 0 && i != pos2) {
                moves.add(new MovedListItemChange<>(oldItem, newItems.get(pos2), i, pos2));
            }
        }
        return moves;
    }

    /**
     * Builds updated changes.
     *
     * @param newItems new items.
     * @param oldItems old items.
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
