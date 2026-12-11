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
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests {@link HookOverrides}, which detects whether a detector subclass overrides identity hooks.
 */
class HookOverridesTest {

    /**
     * Identity comparator by item id.
     */
    private static final ItemComparator<Item> BY_ID = (a, b) -> a.id() == b.id();

    /**
     * Content comparator by item content.
     */
    private static final ItemContentComparator<Item> BY_CONTENT =
            (a, b) -> Objects.equals(a.content(), b.content());

    /**
     * Checks that the built-in class itself does not override identity hooks.
     */
    @Test
    void overridesIdentityHooks_whenPlainClass_returnsFalse() {
        final var detector = new ListItemChangeDetector<>(BY_ID, BY_CONTENT);

        assertFalse(HookOverrides.overridesIdentityHooks(detector.getClass(), ListItemChangeDetector.class));
    }

    /**
     * Checks that a subclass without any override does not override identity hooks.
     */
    @Test
    void overridesIdentityHooks_whenSubclassWithoutOverrides_returnsFalse() {
        final var detector = new ListItemChangeDetector<>(BY_ID, BY_CONTENT) { };

        assertFalse(HookOverrides.overridesIdentityHooks(detector.getClass(), ListItemChangeDetector.class));
    }

    /**
     * Checks that a subclass overriding only the content hook does not override identity hooks.
     */
    @Test
    void overridesIdentityHooks_whenSubclassOverridesOnlyHasContentChanged_returnsFalse() {
        final var detector = new ListItemChangeDetector<>(BY_ID, BY_CONTENT) {
            @Override
            protected boolean hasContentChanged(final Item newItem, final Item oldItem) {
                return false;
            }
        };

        assertFalse(HookOverrides.overridesIdentityHooks(detector.getClass(), ListItemChangeDetector.class));
    }

    /**
     * Checks that a subclass overriding notContains overrides identity hooks.
     */
    @Test
    void overridesIdentityHooks_whenSubclassOverridesNotContains_returnsTrue() {
        final var detector = new ListItemChangeDetector<>(BY_ID, BY_CONTENT) {
            @Override
            protected boolean notContains(final List<Item> items, final Item item) {
                return true;
            }
        };

        assertTrue(HookOverrides.overridesIdentityHooks(detector.getClass(), ListItemChangeDetector.class));
    }

    /**
     * Checks that a subclass overriding indexOf overrides identity hooks.
     */
    @Test
    void overridesIdentityHooks_whenSubclassOverridesIndexOf_returnsTrue() {
        final var detector = new ListItemChangeDetector<>(BY_ID, BY_CONTENT) {
            @Override
            protected int indexOf(final List<Item> items, final Item item) {
                return -1;
            }
        };

        assertTrue(HookOverrides.overridesIdentityHooks(detector.getClass(), ListItemChangeDetector.class));
    }
}
