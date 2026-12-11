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
import java.util.List;
import java.util.Objects;

/**
 * Test helper providing the random scenarios shared by the differential tests of the detector families, and a
 * {@link ComparableItem} implementation of the scenario items.
 */
final class DetectorScenarios {

    /**
     * Sizes to be used with every seed. Larger sizes only run with the first two seeds to keep tests fast.
     */
    private static final int LARGE_SIZE = 255;

    /**
     * Constructor.
     */
    private DetectorScenarios() {
    }

    /**
     * Converts scenario items to comparable items, keeping order and duplicates.
     *
     * @param items items to be converted.
     * @return comparable items.
     */
    static List<ComparableScenarioItem> toComparable(final List<RandomListScenarios.Item> items) {
        final var result = new ArrayList<ComparableScenarioItem>(items.size());
        for (final var item : items) {
            result.add(new ComparableScenarioItem(item.id(), item.content()));
        }
        return result;
    }

    /**
     * Builds all scenarios used by differential tests.
     *
     * @param withDuplicates true to include scenarios with duplicate identities.
     * @return scenarios.
     */
    static List<RandomListScenarios.Scenario> scenarios(final boolean withDuplicates) {
        final var result = new ArrayList<RandomListScenarios.Scenario>();
        for (var s = 0; s < RandomListScenarios.SEEDS.length; s++) {
            for (final var size : RandomListScenarios.SIZES) {
                if (size >= LARGE_SIZE && s > 1) {
                    continue;
                }
                for (final var config : configs(size, withDuplicates)) {
                    result.add(RandomListScenarios.generate(RandomListScenarios.SEEDS[s], config));
                }
            }
        }
        return result;
    }

    /**
     * Builds the scenario configurations for a given list size.
     *
     * @param size size of the old list.
     * @param withDuplicates true to include configurations with duplicate identities.
     * @return configurations.
     */
    private static List<RandomListScenarios.Config> configs(final int size, final boolean withDuplicates) {
        final var configs = new ArrayList<RandomListScenarios.Config>();
        // unchanged, content only, mixed, shuffled, reversed-like heavy shuffle, mostly changed, all removed
        configs.add(RandomListScenarios.Config.withoutDuplicates(size, 0.0, 0.0, 0.0, 0.0));
        configs.add(RandomListScenarios.Config.withoutDuplicates(size, 0.0, 0.0, 0.0, 0.5));
        configs.add(RandomListScenarios.Config.withoutDuplicates(size, 0.1, 0.1, 0.1, 0.1));
        configs.add(RandomListScenarios.Config.withoutDuplicates(size, 0.0, 0.0, 0.5, 0.1));
        configs.add(RandomListScenarios.Config.withoutDuplicates(size, 0.0, 0.0, 1.0, 0.0));
        configs.add(RandomListScenarios.Config.withoutDuplicates(size, 0.6, 0.6, 0.3, 0.5));
        configs.add(RandomListScenarios.Config.withoutDuplicates(size, 1.0, 1.0, 0.0, 0.0));
        if (withDuplicates) {
            final var mixed = RandomListScenarios.Config.withoutDuplicates(size, 0.1, 0.1, 0.1, 0.1);
            configs.add(mixed.withDuplicates(0.1, 0.0));
            configs.add(mixed.withDuplicates(0.0, 0.1));
            configs.add(mixed.withDuplicates(0.1, 0.1));
            configs.add(RandomListScenarios.Config.withoutDuplicates(size, 0.3, 0.3, 0.5, 0.2)
                    .withDuplicates(0.2, 0.2));
        }
        return configs;
    }

    /**
     * Comparable counterpart of {@link RandomListScenarios.Item}: identity is the id, content is the text.
     */
    static final class ComparableScenarioItem implements ComparableItem<ComparableScenarioItem> {

        /**
         * Identity of the item.
         */
        private final int id;

        /**
         * Content of the item.
         */
        private final String content;

        /**
         * Constructor.
         *
         * @param id identity of the item.
         * @param content content of the item.
         */
        ComparableScenarioItem(final int id, final String content) {
            this.id = id;
            this.content = content;
        }

        /**
         * Determines whether another object is an item having the same identity.
         *
         * @param other object to compare to.
         * @return true if the other object is an item with the same id.
         */
        @Override
        public boolean equals(final Object other) {
            return other instanceof ComparableScenarioItem item && item.id == id;
        }

        /**
         * Computes the hash code, which depends only on the identity.
         *
         * @return hash code.
         */
        @Override
        public int hashCode() {
            return Integer.hashCode(id);
        }

        /**
         * Determines whether another item has the same content.
         *
         * @param other item to compare to.
         * @return true if both contents are equal.
         */
        @Override
        public boolean equalContent(final ComparableScenarioItem other) {
            return Objects.equals(content, other.content);
        }

        /**
         * Gets the identity of the item.
         *
         * @return identity of the item.
         */
        int id() {
            return id;
        }
    }
}
