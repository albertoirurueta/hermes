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
 * Tests for {@link UpdatedCollectionItemChange}.
 */
class UpdatedCollectionItemChangeTest {

    /**
     * Verifies that a null old item is rejected by the constructor.
     */
    @Test
    void constructor_whenNullOldItem_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new UpdatedCollectionItemChange<>(null,
                new Object()));
    }

    /**
     * Verifies that a null new item is rejected by the constructor.
     */
    @Test
    void constructor_whenNullNewItem_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new UpdatedCollectionItemChange<>(new Object(),
                null));
    }

    /**
     * Verifies that the old item given at construction is returned by the accessor.
     */
    @Test
    void getOldItem_whenCreated_returnsConstructorOldItem() {
        final var item = new Object();
        final var change = new UpdatedCollectionItemChange<>(item, new Object());

        assertSame(item, change.getOldItem());
    }

    /**
     * Verifies that the new item given at construction is returned by the accessor.
     */
    @Test
    void getNewItem_whenCreated_returnsConstructorItem() {
        final var item = new Object();
        final var change = new UpdatedCollectionItemChange<>(new Object(), item);

        assertSame(item, change.getNewItem());
    }

    /**
     * Verifies that the action of an updated change is UPDATED.
     */
    @Test
    void getAction_whenCreated_returnsUpdated() {
        final var change = new UpdatedCollectionItemChange<>(new Object(), new Object());

        assertEquals(CollectionItemChangeAction.UPDATED, change.getAction());
    }
}
