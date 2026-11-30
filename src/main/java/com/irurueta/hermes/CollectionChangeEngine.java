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

/**
 * Engine that detects changes between two versions of a collection, where position is irrelevant.
 *
 * @param <T> type of items.
 */
interface CollectionChangeEngine<T> {

    /**
     * Detects changes between new and old items.
     * <p>
     * The returned changes are ordered as follows: all removed items (in old order), then all inserted items (in
     * new order), then all updated items (in new order). The returned collection is a mutable list owned by the
     * caller.
     *
     * @param newItems new items.
     * @param oldItems old items.
     * @return detected changes.
     */
    Collection<CollectionItemChange> detect(final List<T> newItems, final List<T> oldItems);
}
