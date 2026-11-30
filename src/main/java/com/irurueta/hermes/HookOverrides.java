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

import java.util.Arrays;

/**
 * Tells whether a subclass of a built-in detector replaces the hooks that resolve item identities.
 * <p>
 * Built-in detectors use their optimized engine unless a subclass overrides {@code notContains} or {@code indexOf}:
 * only then the original hook-driven engine is needed to honor the overridden behavior. Subclasses that override
 * nothing (anonymous subclasses, proxies) or only {@code hasContentChanged} keep the optimized engine.
 */
final class HookOverrides {

    /**
     * Name of the hook that tells whether an item is missing from a collection.
     */
    private static final String NOT_CONTAINS = "notContains";

    /**
     * Name of the hook that finds the position of an item in a list.
     */
    private static final String INDEX_OF = "indexOf";

    /**
     * Prevents instantiation.
     */
    private HookOverrides() {
    }

    /**
     * Determines whether a detector type overrides any identity hook declared by a built-in detector.
     *
     * @param type    runtime type of the detector.
     * @param builtIn built-in detector class the runtime type is, or extends from.
     * @return true if any class between the runtime type (inclusive) and the built-in class (exclusive) declares
     *         {@code notContains} or {@code indexOf}, false otherwise.
     */
    static boolean overridesIdentityHooks(final Class<?> type, final Class<?> builtIn) {
        var current = type;
        while (current != null && current != builtIn) {
            if (declaresIdentityHook(current)) {
                return true;
            }
            current = current.getSuperclass();
        }
        return false;
    }

    /**
     * Determines whether a class declares any identity hook.
     *
     * @param type class to inspect.
     * @return true if the class declares {@code notContains} or {@code indexOf}, false otherwise.
     */
    private static boolean declaresIdentityHook(final Class<?> type) {
        return Arrays.stream(type.getDeclaredMethods())
                .anyMatch(method -> NOT_CONTAINS.equals(method.getName()) || INDEX_OF.equals(method.getName()));
    }
}
