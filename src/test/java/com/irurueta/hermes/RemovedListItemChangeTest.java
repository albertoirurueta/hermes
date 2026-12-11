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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link RemovedListItemChange}.
 */
class RemovedListItemChangeTest {

    /**
     * Position used when the position is irrelevant to the test.
     */
    private static final int FIRST_POSITION = 0;

    /**
     * Position used to verify that positions are preserved.
     */
    private static final int POSITION = 1;

    /**
     * Verifies that a null item is rejected by the constructor.
     */
    @Test
    void constructor_whenNullItem_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new RemovedListItemChange<>(null, FIRST_POSITION));
    }

    /**
     * Verifies that the item given at construction is returned by the accessor.
     */
    @Test
    void getOldItem_whenCreated_returnsConstructorItem() {
        final var item = new Object();
        final var change = new RemovedListItemChange<>(item, FIRST_POSITION);

        assertSame(item, change.getOldItem());
    }

    /**
     * Verifies that the position given at construction is returned by the accessor.
     */
    @Test
    void getOldPosition_whenCreated_returnsConstructorPosition() {
        final var change = new RemovedListItemChange<>(new Object(), POSITION);

        assertEquals(POSITION, change.getOldPosition());
    }

    /**
     * Verifies that the action of a removed change is REMOVED.
     */
    @Test
    void getAction_whenCreated_returnsRemoved() {
        final var change = new RemovedListItemChange<>(new Object(), FIRST_POSITION);

        assertEquals(ListItemChangeAction.REMOVED, change.getAction());
    }
}
