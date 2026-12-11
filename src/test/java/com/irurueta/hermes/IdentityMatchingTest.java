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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link IdentityMatching}.
 */
class IdentityMatchingTest {

    /**
     * Value used when there is no match.
     */
    private static final int NO_MATCH = -1;

    /**
     * Verifies that a null oldToNew array is rejected.
     */
    @Test
    void constructor_whenOldToNewIsNull_throwsIllegalArgumentException() {
        final var newToOld = new int[0];
        assertThrows(IllegalArgumentException.class, () -> new IdentityMatching(null, newToOld, null));
    }

    /**
     * Verifies that a null newToOld array is rejected.
     */
    @Test
    void constructor_whenNewToOldIsNull_throwsIllegalArgumentException() {
        final var oldToNew = new int[0];
        assertThrows(IllegalArgumentException.class, () -> new IdentityMatching(oldToNew, null, null));
    }

    /**
     * Verifies that the old size reflects the length of the oldToNew array.
     */
    @Test
    void oldSize_whenArraysProvided_returnsOldToNewLength() {
        final var matching = new IdentityMatching(new int[3], new int[2], null);

        assertEquals(3, matching.oldSize());
    }

    /**
     * Verifies that the new size reflects the length of the newToOld array.
     */
    @Test
    void newSize_whenArraysProvided_returnsNewToOldLength() {
        final var matching = new IdentityMatching(new int[3], new int[2], null);

        assertEquals(2, matching.newSize());
    }

    /**
     * Verifies that old items without a match are reported as removed.
     */
    @Test
    void isRemoved_whenSomeItemsRemoved_returnsTrueOnlyForUnmatchedOldItems() {
        // old: [A, B, C], new: [C, X, A]
        final var matching = new IdentityMatching(new int[]{2, NO_MATCH, 0}, new int[]{2, NO_MATCH, 0}, null);

        assertFalse(matching.isRemoved(0));
        assertTrue(matching.isRemoved(1));
        assertFalse(matching.isRemoved(2));
    }

    /**
     * Verifies that new items without a match are reported as inserted.
     */
    @Test
    void isInserted_whenSomeItemsInserted_returnsTrueOnlyForUnmatchedNewItems() {
        // old: [A, B, C], new: [C, X, A]
        final var matching = new IdentityMatching(new int[]{2, NO_MATCH, 0}, new int[]{2, NO_MATCH, 0}, null);

        assertFalse(matching.isInserted(0));
        assertTrue(matching.isInserted(1));
        assertFalse(matching.isInserted(2));
    }

    /**
     * Verifies that the matched new index is returned for each old item.
     */
    @Test
    void matchedNewIndex_whenSomeItemsRemoved_returnsNewIndexOrNoMatch() {
        // old: [A, B, C], new: [C, X, A]
        final var matching = new IdentityMatching(new int[]{2, NO_MATCH, 0}, new int[]{2, NO_MATCH, 0}, null);

        assertEquals(2, matching.matchedNewIndex(0));
        assertEquals(NO_MATCH, matching.matchedNewIndex(1));
        assertEquals(0, matching.matchedNewIndex(2));
    }

    /**
     * Verifies that the matched old index is returned for each new item.
     */
    @Test
    void matchedOldIndex_whenSomeItemsInserted_returnsOldIndexOrNoMatch() {
        // old: [A, B, C], new: [C, X, A]
        final var matching = new IdentityMatching(new int[]{2, NO_MATCH, 0}, new int[]{2, NO_MATCH, 0}, null);

        assertEquals(2, matching.matchedOldIndex(0));
        assertEquals(NO_MATCH, matching.matchedOldIndex(1));
        assertEquals(0, matching.matchedOldIndex(2));
    }

    /**
     * Verifies that the first new index is returned when duplicates were resolved.
     */
    @Test
    void firstNewIndex_whenResolved_returnsFirstIdenticalNewIndex() {
        final var matching = new IdentityMatching(new int[0], new int[]{NO_MATCH, NO_MATCH}, new int[]{0, 0});

        assertEquals(0, matching.firstNewIndex(0));
        assertEquals(0, matching.firstNewIndex(1));
    }

    /**
     * Verifies that asking the first new index fails when duplicates were not resolved.
     */
    @Test
    void firstNewIndex_whenNotResolved_throwsIllegalStateException() {
        final var matching = new IdentityMatching(new int[0], new int[]{NO_MATCH}, null);

        assertThrows(IllegalStateException.class, () -> matching.firstNewIndex(0));
    }

    /**
     * Verifies that distinct survivors are not reported as duplicates.
     */
    @Test
    void hasDuplicateSurvivors_whenSurvivorsAreUnique_returnsFalse() {
        final var matching = new IdentityMatching(new int[]{1, NO_MATCH, 0}, new int[]{2, 0}, null);

        assertFalse(matching.hasDuplicateSurvivors());
    }

    /**
     * Verifies that two old items matched to the same new item are reported as duplicates.
     */
    @Test
    void hasDuplicateSurvivors_whenTwoOldItemsShareNewItem_returnsTrue() {
        final var matching = new IdentityMatching(new int[]{0, NO_MATCH, 0}, new int[]{0}, null);

        assertTrue(matching.hasDuplicateSurvivors());
    }

    /**
     * Verifies that empty matchings have no duplicates.
     */
    @Test
    void hasDuplicateSurvivors_whenEmpty_returnsFalse() {
        final var matching = new IdentityMatching(new int[0], new int[0], null);

        assertFalse(matching.hasDuplicateSurvivors());
    }
}
