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

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Abstract class to detect changes in two collections of items.
 *
 * @param <T> type of items.
 */
public abstract class AbstractCollectionItemChangeDetector<T> {

    /**
     * Detects changes between two collections of items.
     *
     * @param newItems new items.
     * @param oldItems old items.
     * @return a list of found changes.
     * @throws IllegalArgumentException if any of the provided lists is null.
     */
    public Collection<CollectionItemChange> detectChanges(final Collection<T> newItems, final Collection<T> oldItems) {
        if (oldItems == null || newItems == null) {
            throw new IllegalArgumentException("newItems and oldItems are required");
        }

        final var newCopy = new ArrayList<>(newItems);
        final var oldCopy = new ArrayList<>(oldItems);

        return createEngine().detect(newCopy, oldCopy);
    }

    /**
     * Determines whether the content of an item has changed.
     *
     * @param newItem new item.
     * @param oldItem old item.
     * @return true if the content of the item has changed, false otherwise.
     */
    protected abstract boolean hasContentChanged(T newItem, T oldItem);

    /**
     * Determines whether an item is not contained in a collection.
     *
     * @param items list of items.
     * @param item item to be checked.
     * @return true if the item is not contained in the list, false otherwise.
     */
    protected abstract boolean notContains(Collection<T> items, T item);

    /**
     * Determines the index of an item in a list.
     *
     * @param items list of items.
     * @param item item to be checked.
     * @return index of the item in the list, or -1 if the item is not contained in the list.
     */
    protected abstract int indexOf(List<T> items, T item);

    /**
     * Creates the engine that detects changes. By default, the engine is driven by the protected hooks of this
     * detector, which preserves the behaviour of subclasses overriding them. Built-in detectors override this method
     * to return a faster engine. This method is not visible to subclasses outside of this package.
     *
     * @return engine used to detect changes.
     */
    CollectionChangeEngine<T> createEngine() {
        return new HookDrivenCollectionEngine<>(this::hasContentChanged, this::notContains, this::indexOf);
    }
}
