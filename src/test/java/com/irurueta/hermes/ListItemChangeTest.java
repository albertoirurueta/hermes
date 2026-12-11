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
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.withSettings;

/**
 * Tests for {@link ListItemChange}.
 */
class ListItemChangeTest {

    /**
     * Verifies that the action given at construction is returned by the accessor.
     */
    @Test
    void getAction_whenActionProvided_returnsProvidedAction() {
        for (final var action : ListItemChangeAction.values()) {
            final var change = createChange(action);

            assertEquals(action, change.getAction());
        }
    }

    /**
     * Creates a mock of the abstract class that calls real methods and is built through its constructor.
     *
     * @param action action given to the constructor.
     * @return created change.
     */
    private static ListItemChange createChange(final ListItemChangeAction action) {
        return mock(ListItemChange.class,
                withSettings().useConstructor(action).defaultAnswer(CALLS_REAL_METHODS));
    }
}
