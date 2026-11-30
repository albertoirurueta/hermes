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

import java.util.Arrays;
import java.util.List;

/**
 * Item matcher based on an {@link ItemComparator}.
 * <p>
 * Identities are resolved with a single pass over the old x new comparison matrix. Rows (old items) and columns
 * (new items) are visited in ascending order, so the first match found for each item is its first identical item on
 * the opposite side. Pairs where both items are already matched are skipped, which saves comparisons without
 * changing the result when the comparator is an equivalence relation. Worst case (nothing matches) is
 * O(n * m) comparisons; unchanged lists need about n comparisons.
 *
 * @param <T> type of items.
 */
final class PredicateItemMatcher<T> implements ItemMatcher<T> {

    /**
     * Value used in the index arrays when there is no match.
     */
    private static final int NO_MATCH = -1;

    /**
     * Comparator that determines whether two items have the same identity.
     */
    private final ItemComparator<T> comparator;

    /**
     * Constructor.
     *
     * @param comparator comparator that determines whether two items have the same identity.
     * @throws IllegalArgumentException if comparator is null.
     */
    PredicateItemMatcher(final ItemComparator<T> comparator) {
        if (comparator == null) {
            throw new IllegalArgumentException("comparator is required");
        }
        this.comparator = comparator;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public IdentityMatching match(final List<T> newItems, final List<T> oldItems,
                                  final boolean resolveNewDuplicates) {
        final var oldToNew = new int[oldItems.size()];
        final var newToOld = new int[newItems.size()];
        Arrays.fill(oldToNew, NO_MATCH);
        Arrays.fill(newToOld, NO_MATCH);

        matchOldAgainstNew(newItems, oldItems, oldToNew, newToOld);

        final var newFirst = resolveNewDuplicates ? resolveNewDuplicates(newItems, newToOld) : null;
        return new IdentityMatching(oldToNew, newToOld, newFirst);
    }

    /**
     * Fills the old to new and new to old arrays with a single pass over the comparison matrix.
     *
     * @param newItems new items.
     * @param oldItems old items.
     * @param oldToNew array to be filled with the first identical new index of each old item.
     * @param newToOld array to be filled with the first identical old index of each new item.
     */
    private void matchOldAgainstNew(final List<T> newItems, final List<T> oldItems, final int[] oldToNew,
                                    final int[] newToOld) {
        for (var i = 0; i < oldToNew.length; i++) {
            final var oldItem = oldItems.get(i);
            for (var j = 0; j < newToOld.length; j++) {
                // Skipping is exact for an equivalence relation: if both items are already matched, a match
                // between them could not become the first one for either of them.
                if (oldToNew[i] != NO_MATCH && newToOld[j] != NO_MATCH) {
                    continue;
                }
                if (comparator.equals(oldItem, newItems.get(j))) {
                    if (oldToNew[i] == NO_MATCH) {
                        oldToNew[i] = j;
                    }
                    if (newToOld[j] == NO_MATCH) {
                        newToOld[j] = i;
                    }
                }
            }
        }
    }

    /**
     * Resolves the first identical new index of each inserted new item.
     * Each unmatched item is compared only against earlier unmatched items that are the first of their identity.
     * Matched new items are set to their own index, since their first identical item is not needed.
     *
     * @param newItems new items.
     * @param newToOld first identical old index of each new item.
     * @return array with the first identical new index of each new item.
     */
    private int[] resolveNewDuplicates(final List<T> newItems, final int[] newToOld) {
        final var newFirst = new int[newToOld.length];
        for (var j = 0; j < newFirst.length; j++) {
            newFirst[j] = j;
            if (newToOld[j] != NO_MATCH) {
                continue;
            }
            final var item = newItems.get(j);
            for (var k = 0; k < j; k++) {
                if (newToOld[k] == NO_MATCH && newFirst[k] == k && comparator.equals(newItems.get(k), item)) {
                    newFirst[j] = k;
                    break;
                }
            }
        }
        return newFirst;
    }
}
