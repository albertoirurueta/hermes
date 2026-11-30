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
import java.util.Objects;
import java.util.function.Function;

/**
 * Class to detect changes between two lists of comparable items.
 * Notice that returned changes in this class indicate the positions of the items with respect to the old or the new
 * list (regardless of the order in which the change is applied).
 *
 * @param <T> type of items (which must extend from {@link ComparableItem}).
 */
public class ComparableListItemChangeDetector<T extends ComparableItem<T>> extends AbstractListItemChangeDetector<T> {

    /**
     * Matcher used by the optimized engine to resolve item identities.
     */
    private final ItemMatcher<T> matcher;

    /**
     * Constructor.
     * Identities are resolved using {@link Object#equals(Object)} of items.
     */
    public ComparableListItemChangeDetector() {
        matcher = new PredicateItemMatcher<>(Objects::equals);
    }

    /**
     * Constructor.
     * Identities are resolved in linear time by hashing the key that the given function extracts from each item.
     * Key equality must be consistent with {@link Object#equals(Object)} of items, and the function must not
     * change the key of an item between calls. Null keys are valid and equal to other null keys.
     *
     * @param identityKey function extracting the identity key of an item.
     * @throws IllegalArgumentException if identityKey is null.
     */
    public ComparableListItemChangeDetector(final Function<? super T, ?> identityKey) {
        matcher = new KeyItemMatcher<>(identityKey);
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
        return !newItem.equalContent(oldItem);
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
        return !items.contains(item);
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
        return items.indexOf(item);
    }

    /**
     * Creates the engine that detects changes. The optimized engine is used unless a subclass overrides
     * {@code notContains} or {@code indexOf}, in which case the engine driven by those hooks is kept.
     *
     * @return engine used to detect changes.
     */
    @Override
    ListChangeEngine<T> createEngine() {
        if (HookOverrides.overridesIdentityHooks(getClass(), ComparableListItemChangeDetector.class)) {
            return super.createEngine();
        }
        return new MatchingListEngine<>(matcher, this::hasContentChanged);
    }
}
