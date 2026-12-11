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

/**
 * Argument validation helper. Throwing from a helper method (instead of from constructor bodies) keeps constructors
 * of non-final public detectors free of explicit throws, which avoids partially constructed object hazards
 * flagged by static analysis, while still rejecting invalid arguments with {@link IllegalArgumentException}.
 */
final class Arguments {

    /**
     * Constructor. Prevents instantiation of this utility class.
     */
    private Arguments() {
    }

    /**
     * Requires that a value is not null.
     *
     * @param value value to be checked.
     * @param name  name of the value, used in the exception message.
     * @param <V> type of value.
     * @return the same value.
     * @throws IllegalArgumentException if value is null, with a message naming it.
     */
    static <V> V require(final V value, final String name) {
        if (value == null) {
            throw new IllegalArgumentException(name + " is required");
        }
        return value;
    }
}
