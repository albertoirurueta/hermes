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
import java.util.function.ToIntBiFunction;

/**
 * Original collection change detection pipeline, driven by the identity and content hooks of a detector.
 * It is used for user subclasses overriding the protected hooks of a detector, so that their behaviour is preserved.
 * Pipeline: removes, then inserts, then updates. Each phase scans the other list using the hooks, so cost is
 * O(n * m) hook calls.
 * Instances are stateless, but {@link #detect(List, List)} mutates the old items list it receives.
 *
 * @param <T> type of items.
 */
final class HookDrivenCollectionEngine<T> implements CollectionChangeEngine<T> {

    /**
     * Determines whether the content of a new item differs from its matching old item.
     */
    private final BiPredicate<T, T> hasContentChanged;

    /**
     * Determines whether a collection does not contain an item (by identity).
     */
    private final BiPredicate<Collection<T>, T> notContains;

    /**
     * Finds the first index of an item (by identity) in a list.
     */
    private final ToIntBiFunction<List<T>, T> indexOf;

    /**
     * Constructor.
     *
     * @param hasContentChanged determines whether new item content differs from old item content.
     * @param notContains determines whether a collection does not contain an item.
     * @param indexOf finds the first index of an item in a list, or -1.
     */
    HookDrivenCollectionEngine(final BiPredicate<T, T> hasContentChanged,
                               final BiPredicate<Collection<T>, T> notContains,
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
    public Collection<CollectionItemChange> detect(final List<T> newItems, final List<T> oldItems) {
        final var changes = new ArrayList<CollectionItemChange>();
        changes.addAll(buildRemoves(newItems, oldItems));
        changes.addAll(buildInserts(newItems, oldItems));
        changes.addAll(buildChanges(newItems, oldItems));
        return changes;
    }

    /**
     * Builds removed changes and drops removed items from the old items list.
     *
     * @param newItems new items.
     * @param oldItems old items, modified by this method.
     * @return removed changes in old order.
     */
    private Collection<RemovedCollectionItemChange<T>> buildRemoves(final List<T> newItems, final List<T> oldItems) {
        final var removes = new ArrayList<RemovedCollectionItemChange<T>>();
        final var oldIterator = oldItems.iterator();
        while (oldIterator.hasNext()) {
            final var oldItem = oldIterator.next();
            if (notContains.test(newItems, oldItem)) {
                // removed items are dropped to avoid checking them again
                oldIterator.remove();
                removes.add(new RemovedCollectionItemChange<>(oldItem));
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
    private Collection<InsertedCollectionItemChange<T>> buildInserts(final List<T> newItems, final List<T> oldItems) {
        final var inserts = new ArrayList<InsertedCollectionItemChange<T>>();
        var i = 0;
        for (final var newItem : newItems) {
            if (notContains.test(oldItems, newItem)) {
                inserts.add(new InsertedCollectionItemChange<>(newItem));
                // old items resemble new items so that later changes are detected at proper positions
                if (i >= oldItems.size()) {
                    oldItems.add(newItem);
                } else {
                    oldItems.add(i, newItem);
                }
            }
            i++;
        }
        return inserts;
    }

    /**
     * Builds updated changes.
     *
     * @param newItems new items.
     * @param oldItems old items, after removes and inserts.
     * @return updated changes in new order.
     */
    private List<UpdatedCollectionItemChange<T>> buildChanges(final List<T> newItems, final List<T> oldItems) {
        final var changes = new ArrayList<UpdatedCollectionItemChange<T>>();
        for (final var newItem : newItems) {
            final var oldPos = indexOf.applyAsInt(oldItems, newItem);
            if (oldPos >= 0) {
                final var oldItem = oldItems.get(oldPos);
                if (hasContentChanged.test(newItem, oldItem)) {
                    changes.add(new UpdatedCollectionItemChange<>(oldItem, newItem));
                }
            }
        }
        return changes;
    }
}
