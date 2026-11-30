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

import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests argument validation of the matching engines.
 */
class MatchingEnginesTest {

    private static final ItemMatcher<String> MATCHER = new PredicateItemMatcher<>(String::equals);

    @Test
    void collectionEngine_whenNullArguments_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new MatchingCollectionEngine<String>(null, (a, b) -> true));
        assertThrows(IllegalArgumentException.class, () -> new MatchingCollectionEngine<>(MATCHER, null));
    }

    @Test
    void listEngine_whenNullArguments_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new MatchingListEngine<String>(null, (a, b) -> true));
        assertThrows(IllegalArgumentException.class, () -> new MatchingListEngine<>(MATCHER, null));
    }

    @Test
    void sequentialEngine_whenNullArguments_throwsIllegalArgumentException() {
        final ListChangeEngine<String> fallback = (newItems, oldItems) -> null;

        assertThrows(IllegalArgumentException.class,
                () -> new MatchingSequentialListEngine<String>(null, (a, b) -> true, fallback));
        assertThrows(IllegalArgumentException.class,
                () -> new MatchingSequentialListEngine<>(MATCHER, null, fallback));
        assertThrows(IllegalArgumentException.class,
                () -> new MatchingSequentialListEngine<>(MATCHER, (a, b) -> true, null));
    }
}
