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

import com.irurueta.hermes.RandomListScenarios.Item;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests {@link KeyHooks}, which compares items by an extracted key, including null keys.
 */
class KeyHooksTest {

    /**
     * Content shared by several items, used as key.
     */
    private static final String SHARED_KEY = "a";

    /**
     * Key that no item has.
     */
    private static final String MISSING_KEY = "b";

    /**
     * Id of the probe items, which never matters since only keys are compared.
     */
    private static final int PROBE_ID = 9;

    /**
     * Items where the first and third share a key and the second has a null key.
     */
    private static final List<Item> ITEMS =
            List.of(new Item(1, SHARED_KEY), new Item(2, null), new Item(3, SHARED_KEY));

    /**
     * Checks that a null key extractor is rejected.
     */
    @Test
    void constructor_whenNullKeyExtractor_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new KeyHooks<Item>(null));
    }

    /**
     * Checks that the index of the first item with an equal key is returned.
     */
    @Test
    void indexOf_whenKeyPresent_returnsFirstIndex() {
        final var hooks = new KeyHooks<Item>(Item::content);

        assertEquals(0, hooks.indexOf(ITEMS, new Item(PROBE_ID, SHARED_KEY)));
    }

    /**
     * Checks that an item with a null key matches an item with a null key.
     */
    @Test
    void indexOf_whenNullKeyPresent_returnsIndexOfNullKey() {
        final var hooks = new KeyHooks<Item>(Item::content);

        assertEquals(1, hooks.indexOf(ITEMS, new Item(PROBE_ID, null)));
    }

    /**
     * Checks that -1 is returned when no item has the key.
     */
    @Test
    void indexOf_whenKeyMissing_returnsMinusOne() {
        final var hooks = new KeyHooks<Item>(Item::content);

        assertEquals(-1, hooks.indexOf(ITEMS, new Item(PROBE_ID, MISSING_KEY)));
    }

    /**
     * Checks that an item with a null key is contained when a null key exists.
     */
    @Test
    void notContains_whenNullKeyPresent_returnsFalse() {
        final var hooks = new KeyHooks<Item>(Item::content);

        assertFalse(hooks.notContains(ITEMS, new Item(PROBE_ID, null)));
    }

    /**
     * Checks that an item whose key is absent is reported as not contained.
     */
    @Test
    void notContains_whenKeyMissing_returnsTrue() {
        final var hooks = new KeyHooks<Item>(Item::content);

        assertTrue(hooks.notContains(ITEMS, new Item(PROBE_ID, MISSING_KEY)));
    }
}
