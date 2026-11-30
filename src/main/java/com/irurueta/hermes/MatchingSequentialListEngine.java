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
 * Optimized sequential list change detection engine driven by an {@link ItemMatcher}.
 * Identities are matched once; removes and inserts come from a {@link SequentialMergePlan}, moves from a
 * {@link SequentialMoveReplayer} and updates from the matching, returning exactly the same changes in the same
 * order as the hook-driven engine. When surviving identities are duplicated, the whole run is delegated to a
 * fallback engine (the hook-driven one).
 *
 * @param <T> type of items.
 */
final class MatchingSequentialListEngine<T> implements ListChangeEngine<T> {

    /**
     * Matcher resolving identities between old and new items.
     */
    private final ItemMatcher<T> matcher;

    /**
     * Determines whether the content of a new item differs from its matching old item.
     */
    private final BiPredicate<T, T> hasContentChanged;

    /**
     * Engine used when surviving identities are duplicated.
     */
    private final ListChangeEngine<T> fallback;

    /**
     * Constructor.
     *
     * @param matcher matcher resolving identities.
     * @param hasContentChanged determines whether new item content differs from old item content.
     * @param fallback engine used when surviving identities are duplicated.
     * @throws IllegalArgumentException if any parameter is null.
     */
    MatchingSequentialListEngine(final ItemMatcher<T> matcher, final BiPredicate<T, T> hasContentChanged,
                                 final ListChangeEngine<T> fallback) {
        if (matcher == null || hasContentChanged == null || fallback == null) {
            throw new IllegalArgumentException("matcher, hasContentChanged and fallback are required");
        }
        this.matcher = matcher;
        this.hasContentChanged = hasContentChanged;
        this.fallback = fallback;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ListItemChange> detect(final List<T> newItems, final List<T> oldItems) {
        final var matching = matcher.match(newItems, oldItems, true);
        if (matching.hasDuplicateSurvivors()) {
            return fallback.detect(newItems, oldItems);
        }
        final var plan = new SequentialMergePlan<>(matching, newItems, oldItems);
        final var changes = new ArrayList<ListItemChange>();
        changes.addAll(plan.removes());
        changes.addAll(plan.inserts());
        changes.addAll(new SequentialMoveReplayer<T>().replay(plan.merged(), newItems));
        addUpdates(changes, newItems, oldItems, matching);
        return changes;
    }

    /**
     * Adds updated changes in new order. The matching item of an inserted item is its first identical new item.
     *
     * @param changes result list.
     * @param newItems new items.
     * @param oldItems old items.
     * @param matching identity matching.
     */
    private void addUpdates(final List<ListItemChange> changes, final List<T> newItems, final List<T> oldItems,
                            final IdentityMatching matching) {
        for (var j = 0; j < newItems.size(); j++) {
            final var newItem = newItems.get(j);
            final var matchedItem = matching.isInserted(j)
                    ? newItems.get(matching.firstNewIndex(j))
                    : oldItems.get(matching.matchedOldIndex(j));
            if (hasContentChanged.test(newItem, matchedItem)) {
                changes.add(new UpdatedListItemChange<>(matchedItem, newItem, j));
            }
        }
    }
}
