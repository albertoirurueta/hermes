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

/**
 * Result of matching the identities of the items of a new list against the items of an old list.
 * <p>
 * Let {@code n} be the number of old items and {@code m} the number of new items. Two items are identical when
 * they represent the same logical entity (regardless of their content). Matching is always resolved to the
 * <b>first</b> identical item on the opposite side:
 * <ul>
 *     <li>{@code oldToNew[i]} is the first index {@code j} such that old item {@code i} is identical to new item
 *     {@code j}, or {@code -1} if there is none (the old item has been removed).</li>
 *     <li>{@code newToOld[j]} is the first index {@code i} such that new item {@code j} is identical to old item
 *     {@code i}, or {@code -1} if there is none (the new item has been inserted).</li>
 *     <li>{@code newFirst[j]}, only meaningful for inserted new items, is the first index {@code j'} such that new
 *     item {@code j'} is identical to new item {@code j}. It is {@code j} itself when the item is the first
 *     occurrence of its identity. It is optional and only available when the matcher was asked to resolve
 *     duplicates among new items.</li>
 * </ul>
 * This class is a plain holder: it takes ownership of the provided arrays and does not copy them, so callers must
 * not modify them afterwards.
 */
final class IdentityMatching {

    /**
     * Value used in the index arrays when there is no match.
     */
    private static final int NO_MATCH = -1;

    /**
     * For each old index, first identical new index or {@code -1}.
     */
    private final int[] oldToNew;

    /**
     * For each new index, first identical old index or {@code -1}.
     */
    private final int[] newToOld;

    /**
     * For each new index, first identical new index. Null when duplicates among new items were not resolved.
     */
    private final int[] newFirst;

    /**
     * Constructor.
     *
     * @param oldToNew for each old index, first identical new index or {@code -1}.
     * @param newToOld for each new index, first identical old index or {@code -1}.
     * @param newFirst for each new index, first identical new index; may be null when duplicates among new items
     *                 have not been resolved.
     * @throws IllegalArgumentException if {@code oldToNew} or {@code newToOld} is null.
     */
    IdentityMatching(final int[] oldToNew, final int[] newToOld, final int[] newFirst) {
        if (oldToNew == null || newToOld == null) {
            throw new IllegalArgumentException("oldToNew and newToOld are required");
        }
        this.oldToNew = oldToNew;
        this.newToOld = newToOld;
        this.newFirst = newFirst;
    }

    /**
     * Gets the number of old items.
     *
     * @return number of old items.
     */
    int oldSize() {
        return oldToNew.length;
    }

    /**
     * Gets the number of new items.
     *
     * @return number of new items.
     */
    int newSize() {
        return newToOld.length;
    }

    /**
     * Indicates whether an old item has no identical new item, hence it has been removed.
     *
     * @param i index of the old item.
     * @return true if the old item has been removed, false otherwise.
     */
    boolean isRemoved(final int i) {
        return oldToNew[i] == NO_MATCH;
    }

    /**
     * Indicates whether a new item has no identical old item, hence it has been inserted.
     *
     * @param j index of the new item.
     * @return true if the new item has been inserted, false otherwise.
     */
    boolean isInserted(final int j) {
        return newToOld[j] == NO_MATCH;
    }

    /**
     * Gets the first new index identical to an old item.
     *
     * @param i index of the old item.
     * @return first identical new index, or {@code -1} if the old item has been removed.
     */
    int matchedNewIndex(final int i) {
        return oldToNew[i];
    }

    /**
     * Gets the first old index identical to a new item.
     *
     * @param j index of the new item.
     * @return first identical old index, or {@code -1} if the new item has been inserted.
     */
    int matchedOldIndex(final int j) {
        return newToOld[j];
    }

    /**
     * Gets the first new index identical to a new item, which is the item itself when it is the first occurrence
     * of its identity.
     *
     * @param j index of the new item.
     * @return first new index identical to the new item.
     * @throws IllegalStateException if duplicates among new items were not resolved.
     */
    int firstNewIndex(final int j) {
        if (newFirst == null) {
            throw new IllegalStateException("Duplicates among new items were not resolved");
        }
        return newFirst[j];
    }

    /**
     * Indicates whether two or more old items are matched to the same new item.
     * <p>
     * When that happens, the identities of the items that survive (are not removed) are not unique. This is a free
     * duplicate detection: it only needs one pass over the already computed matching, without any additional
     * identity comparison.
     *
     * @return true if at least one new item is the match of several old items, false otherwise.
     */
    boolean hasDuplicateSurvivors() {
        final var seen = new boolean[newToOld.length];
        for (final var j : oldToNew) {
            if (j != NO_MATCH) {
                if (seen[j]) {
                    return true;
                }
                seen[j] = true;
            }
        }
        return false;
    }
}
