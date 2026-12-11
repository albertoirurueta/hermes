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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Item matcher based on an identity key.
 * <p>
 * Two items are identical when their keys are equal ({@link Objects#equals(Object, Object)}, so a null key is a
 * valid key equal to other null keys). The key of each item is computed once (n + m calls). Small inputs (below
 * {@link StrategyThresholds#HASH_MATCHING_MIN_ITEMS} items) are matched with a linear scan over the precomputed
 * keys; larger ones use first-index hash maps, resolving everything in O(n + m).
 * <p>
 * Key equality must be consistent with the identity comparator of the detector using this matcher.
 *
 * @param <T> type of items.
 */
final class KeyItemMatcher<T> implements ItemMatcher<T> {

    /**
     * Value used in the index arrays when there is no match.
     */
    private static final int NO_MATCH = -1;

    /**
     * Factor applied to the number of keys to obtain the initial capacity of the first-index map, so that it
     * does not need to be resized while being filled.
     */
    private static final int MAP_CAPACITY_FACTOR = 2;

    /**
     * Function extracting the identity key of an item.
     */
    private final Function<? super T, ?> identityKey;

    /**
     * Constructor.
     *
     * @param identityKey function extracting the identity key of an item.
     * @throws IllegalArgumentException if identityKey is null.
     */
    KeyItemMatcher(final Function<? super T, ?> identityKey) {
        if (identityKey == null) {
            throw new IllegalArgumentException("identityKey is required");
        }
        this.identityKey = identityKey;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public IdentityMatching match(final List<T> newItems, final List<T> oldItems,
                                  final boolean resolveNewDuplicates) {
        final var oldKeys = keysOf(oldItems);
        final var newKeys = keysOf(newItems);
        if (Math.max(oldKeys.length, newKeys.length) < StrategyThresholds.HASH_MATCHING_MIN_ITEMS) {
            return matchLinear(newKeys, oldKeys, resolveNewDuplicates);
        }
        return matchHashed(newKeys, oldKeys, resolveNewDuplicates);
    }

    /**
     * Computes the key of each item exactly once.
     *
     * @param items items.
     * @return keys, in the same order as items.
     */
    private Object[] keysOf(final List<T> items) {
        final var keys = new Object[items.size()];
        for (var i = 0; i < keys.length; i++) {
            keys[i] = identityKey.apply(items.get(i));
        }
        return keys;
    }

    /**
     * Matches using linear scans over the precomputed keys.
     *
     * @param newKeys              keys of new items.
     * @param oldKeys              keys of old items.
     * @param resolveNewDuplicates true to resolve first identical new indices of inserted items.
     * @return resulting matching.
     */
    private static IdentityMatching matchLinear(final Object[] newKeys, final Object[] oldKeys,
                                                final boolean resolveNewDuplicates) {
        final var oldToNew = new int[oldKeys.length];
        final var newToOld = new int[newKeys.length];
        for (var i = 0; i < oldKeys.length; i++) {
            oldToNew[i] = firstIndexOf(newKeys, oldKeys[i]);
        }
        for (var j = 0; j < newKeys.length; j++) {
            newToOld[j] = firstIndexOf(oldKeys, newKeys[j]);
        }
        final var newFirst = resolveNewDuplicates ? new int[newKeys.length] : null;
        if (newFirst != null) {
            for (var j = 0; j < newKeys.length; j++) {
                newFirst[j] = firstIndexUpTo(newKeys, j);
            }
        }
        return new IdentityMatching(oldToNew, newToOld, newFirst);
    }

    /**
     * Finds the first index of a key.
     *
     * @param keys keys to search.
     * @param key  key to find.
     * @return first index, or {@code -1} if not found.
     */
    private static int firstIndexOf(final Object[] keys, final Object key) {
        for (var k = 0; k < keys.length; k++) {
            if (Objects.equals(keys[k], key)) {
                return k;
            }
        }
        return NO_MATCH;
    }

    /**
     * Finds the first index of the key at position {@code j} among the keys up to and including it.
     *
     * @param keys keys.
     * @param j    position of the key.
     * @return first index with a key equal to {@code keys[j]}; at most {@code j}.
     */
    private static int firstIndexUpTo(final Object[] keys, final int j) {
        for (var k = 0; k < j; k++) {
            if (Objects.equals(keys[k], keys[j])) {
                return k;
            }
        }
        return j;
    }

    /**
     * Matches using first-index hash maps, in O(n + m).
     *
     * @param newKeys              keys of new items.
     * @param oldKeys              keys of old items.
     * @param resolveNewDuplicates true to resolve first identical new indices of inserted items.
     * @return resulting matching.
     */
    private static IdentityMatching matchHashed(final Object[] newKeys, final Object[] oldKeys,
                                                final boolean resolveNewDuplicates) {
        final var firstNew = firstIndices(newKeys);
        final var firstOld = firstIndices(oldKeys);

        final var oldToNew = new int[oldKeys.length];
        for (var i = 0; i < oldKeys.length; i++) {
            oldToNew[i] = firstNew.getOrDefault(oldKeys[i], NO_MATCH);
        }
        final var newToOld = new int[newKeys.length];
        for (var j = 0; j < newKeys.length; j++) {
            newToOld[j] = firstOld.getOrDefault(newKeys[j], NO_MATCH);
        }
        final var newFirst = resolveNewDuplicates ? firstNewIndices(newKeys, firstNew) : null;
        return new IdentityMatching(oldToNew, newToOld, newFirst);
    }

    /**
     * Resolves, for every new item, the first new index holding the same key.
     *
     * @param newKeys  keys of new items.
     * @param firstNew first index of each key among new items.
     * @return first new index with the same key, per new item.
     */
    private static int[] firstNewIndices(final Object[] newKeys, final Map<Object, Integer> firstNew) {
        final var newFirst = new int[newKeys.length];
        for (var j = 0; j < newKeys.length; j++) {
            newFirst[j] = firstNew.get(newKeys[j]);
        }
        return newFirst;
    }

    /**
     * Builds a map from each key to the first index where it appears.
     *
     * @param keys keys.
     * @return first-index map.
     */
    private static Map<Object, Integer> firstIndices(final Object[] keys) {
        final var result = new HashMap<Object, Integer>(keys.length * MAP_CAPACITY_FACTOR);
        for (var i = 0; i < keys.length; i++) {
            result.putIfAbsent(keys[i], i);
        }
        return result;
    }
}
