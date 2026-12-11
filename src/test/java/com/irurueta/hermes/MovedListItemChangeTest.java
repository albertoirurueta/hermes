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
 * Tests for {@link MovedListItemChange}.
 */
class MovedListItemChangeTest {

    /**
     * Position used when the position is irrelevant to the test.
     */
    private static final int FIRST_POSITION = 0;

    /**
     * Position used to verify that positions are preserved.
     */
    private static final int POSITION = 1;

    /**
     * Verifies that a null old item is rejected by the constructor.
     */
    @Test
    void constructor_whenNullOldItem_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> new MovedListItemChange<>(null, new Object(), FIRST_POSITION, FIRST_POSITION));
    }

    /**
     * Verifies that a null new item is rejected by the constructor.
     */
    @Test
    void constructor_whenNullNewItem_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> new MovedListItemChange<>(new Object(), null, FIRST_POSITION, FIRST_POSITION));
    }

    /**
     * Verifies that the old item given at construction is returned by the accessor.
     */
    @Test
    void getOldItem_whenCreated_returnsConstructorOldItem() {
        final var item = new Object();
        final var change = new MovedListItemChange<>(item, new Object(), FIRST_POSITION, FIRST_POSITION);

        assertSame(item, change.getOldItem());
    }

    /**
     * Verifies that the new item given at construction is returned by the accessor.
     */
    @Test
    void getNewItem_whenCreated_returnsConstructorItem() {
        final var item = new Object();
        final var change = new MovedListItemChange<>(new Object(), item, FIRST_POSITION, FIRST_POSITION);

        assertSame(item, change.getNewItem());
    }

    /**
     * Verifies that the old position given at construction is returned by the accessor.
     */
    @Test
    void getOldPosition_whenCreated_returnsConstructorOldPosition() {
        final var change = new MovedListItemChange<>(new Object(), new Object(), POSITION, FIRST_POSITION);

        assertEquals(POSITION, change.getOldPosition());
    }

    /**
     * Verifies that the new position given at construction is returned by the accessor.
     */
    @Test
    void getNewPosition_whenCreated_returnsConstructorPosition() {
        final var change = new MovedListItemChange<>(new Object(), new Object(), FIRST_POSITION, POSITION);

        assertEquals(POSITION, change.getNewPosition());
    }

    /**
     * Verifies that the action of a moved change is MOVED.
     */
    @Test
    void getAction_whenCreated_returnsMoved() {
        final var change = new MovedListItemChange<>(new Object(), new Object(), FIRST_POSITION, POSITION);

        assertEquals(ListItemChangeAction.MOVED, change.getAction());
    }
}
