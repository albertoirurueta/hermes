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

import java.util.List;

/**
 * Computes the identity matching between a new and an old list of items.
 *
 * @param <T> type of items.
 */
interface ItemMatcher<T> {

    /**
     * Matches the identities of new items against old items. Each item is matched to the first identical item on
     * the opposite side.
     *
     * @param newItems            new items.
     * @param oldItems            old items.
     * @param resolveNewDuplicates true to also resolve, for inserted new items, the first identical new item
     *                             (see {@link IdentityMatching#firstNewIndex(int)}); false to skip that work.
     * @return resulting matching.
     */
    IdentityMatching match(final List<T> newItems, final List<T> oldItems, final boolean resolveNewDuplicates);
}
