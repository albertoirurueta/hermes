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

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Identity hooks that compare items by their identity key instead of an identity comparator.
 * <p>
 * They drive the hook-driven fallback engine of detectors created with an identity key extractor, so that such
 * detectors never consult the identity comparator (or {@link Object#equals(Object)} of items), not even when the
 * fallback is needed. Lookups are linear scans, exactly like the original hooks.
 *
 * @param <T> type of items.
 */
final class KeyHooks<T> {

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
    KeyHooks(final Function<? super T, ?> identityKey) {
        this.identityKey = Arguments.require(identityKey, "identityKey");
    }

    /**
     * Determines whether no item of a collection has the same identity key as the given item.
     *
     * @param items items to search in.
     * @param item  item to look for.
     * @return true if no item with the same key is found, false otherwise.
     */
    boolean notContains(final Collection<T> items, final T item) {
        final var key = identityKey.apply(item);
        // A plain loop is used instead of a stream because this runs once per item, and streams are slower here.
        for (final var other : items) {
            if (Objects.equals(identityKey.apply(other), key)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Finds the first item of a list having the same identity key as the given item.
     *
     * @param items items to search in.
     * @param item  item to look for.
     * @return position of the first item with the same key, or -1 if there is none.
     */
    int indexOf(final List<T> items, final T item) {
        final var key = identityKey.apply(item);
        for (var index = 0; index < items.size(); index++) {
            if (Objects.equals(identityKey.apply(items.get(index)), key)) {
                return index;
            }
        }
        return -1;
    }
}
