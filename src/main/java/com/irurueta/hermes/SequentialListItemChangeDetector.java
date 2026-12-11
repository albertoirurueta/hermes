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

import java.util.List;
import java.util.function.Function;

/**
 * Class to detect changes between two lists of items.
 * Notice that returned changes in this class indicate the positions of the items when each change is applied
 * sequentially to the old list.
 *
 * @param <T> type of items.
 */
public class SequentialListItemChangeDetector<T> extends AbstractSequentialListItemChangeDetector<T> {

    /**
     * Name of the item comparator argument, used in exception messages.
     */
    private static final String ITEM_COMPARATOR = "itemComparator";

    /**
     * Name of the item content comparator argument, used in exception messages.
     */
    private static final String ITEM_CONTENT_COMPARATOR = "itemContentComparator";

    /**
     * Comparator to determine whether two items are equal (e.g., by their id).
     */
    private final ItemComparator<T> itemComparator;

    /**
     * Comparator to determine whether the content of two items is equal.
     */
    private final ItemContentComparator<T> itemContentComparator;

    /**
     * Matcher used by the optimized engine to resolve item identities.
     */
    private final ItemMatcher<T> matcher;

    /**
     * Fallback engine comparing identity keys, used when old items contain duplicate identities; null when no
     * identity key extractor was given.
     */
    private final ListChangeEngine<T> keyFallback;

    /**
     * Constructor.
     * Identities are resolved by comparing items using the given comparator.
     *
     * @param itemComparator comparator to determine whether two items are equal.
     * @param itemContentComparator comparator to determine whether the content of two items is equal.
     * @throws IllegalArgumentException if any of the parameters is null.
     */
    public SequentialListItemChangeDetector(final ItemComparator<T> itemComparator,
                                            final ItemContentComparator<T> itemContentComparator) {
        this.itemComparator = Arguments.require(itemComparator, ITEM_COMPARATOR);
        this.itemContentComparator = Arguments.require(itemContentComparator, ITEM_CONTENT_COMPARATOR);
        matcher = new PredicateItemMatcher<>(itemComparator);
        keyFallback = null;
    }

    /**
     * Constructor.
     * Identities are resolved in linear time by hashing the key that the given function extracts from each item.
     * Key equality must be consistent with the given item comparator, and the function must not change the
     * key of an item between calls. Null keys are valid and equal to other null keys.
     *
     * @param itemComparator comparator to determine whether two items are equal (only used by subclasses overriding
     *                       the identity hooks; never consulted otherwise).
     * @param itemContentComparator comparator to determine whether the content of two items is equal.
     * @param identityKey function extracting the identity key of an item.
     * @throws IllegalArgumentException if any of the parameters is null.
     */
    public SequentialListItemChangeDetector(final ItemComparator<T> itemComparator,
                                            final ItemContentComparator<T> itemContentComparator,
                                            final Function<? super T, ?> identityKey) {
        this.itemComparator = Arguments.require(itemComparator, ITEM_COMPARATOR);
        this.itemContentComparator = Arguments.require(itemContentComparator, ITEM_CONTENT_COMPARATOR);
        matcher = new KeyItemMatcher<>(identityKey);
        final var keyHooks = new KeyHooks<T>(identityKey);
        keyFallback = new HookDrivenSequentialListEngine<>(this::hasContentChanged, keyHooks::notContains,
                keyHooks::indexOf);
    }

    /**
     * Determines whether the content of an item has changed.
     *
     * @param newItem new item.
     * @param oldItem old item.
     * @return true if the content of the item has changed, false otherwise.
     */
    @Override
    protected boolean hasContentChanged(final T newItem, final T oldItem) {
        return !itemContentComparator.equalContent(newItem, oldItem);
    }

    /**
     * Determines whether an item is not contained in a list.
     *
     * @param items list of items.
     * @param item item to be checked.
     * @return true if the item is not contained in the list, false otherwise.
     */
    @Override
    protected boolean notContains(final List<T> items, final T item) {
        // A plain loop is used instead of a stream because this runs once per item, and streams are slower here.
        for (final var other : items) {
            if (itemComparator.equals(other, item)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Determines the index of an item in a list.
     *
     * @param items list of items.
     * @param item item to be checked.
     * @return index of the item in the list, or -1 if the item is not contained in the list.
     */
    @Override
    protected int indexOf(final List<T> items, final T item) {
        for (var index = 0; index < items.size(); index++) {
            if (itemComparator.equals(item, items.get(index))) {
                return index;
            }
        }
        return -1;
    }

    /**
     * Creates the engine that detects changes. The optimized engine is used unless a subclass overrides
     * {@code notContains} or {@code indexOf}, in which case the engine driven by those hooks is kept.
     *
     * @return engine used to detect changes.
     */
    @Override
    ListChangeEngine<T> createEngine() {
        if (HookOverrides.overridesIdentityHooks(getClass(), SequentialListItemChangeDetector.class)) {
            return super.createEngine();
        }
        return new MatchingSequentialListEngine<>(matcher, this::hasContentChanged,
                keyFallback != null ? keyFallback : super.createEngine());
    }
}
