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
 * Notice that returned changes in this class indicate the positions of the items when each change is applied
 * sequentially to the old list.
 *
 * @param <T> type of items (which must extend from {@link ComparableItem}).
 */
public class ComparableSequentialListItemChangeDetector<T extends ComparableItem<T>>
        extends AbstractSequentialListItemChangeDetector<T> {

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
     * Identities are resolved using {@link Object#equals(Object)} of items.
     */
    public ComparableSequentialListItemChangeDetector() {
        matcher = new PredicateItemMatcher<>(Objects::equals);
        keyFallback = null;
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
    public ComparableSequentialListItemChangeDetector(final Function<? super T, ?> identityKey) {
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
        if (HookOverrides.overridesIdentityHooks(getClass(), ComparableSequentialListItemChangeDetector.class)) {
            return super.createEngine();
        }
        return new MatchingSequentialListEngine<>(matcher, this::hasContentChanged,
                keyFallback != null ? keyFallback : super.createEngine());
    }
}
