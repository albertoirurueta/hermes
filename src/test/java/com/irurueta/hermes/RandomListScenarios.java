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
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Test helper that deterministically generates old/new list pairs of {@link Item} to be used in differential tests
 * against the reference detectors.
 */
public final class RandomListScenarios {

    /**
     * Fixed list of seeds so that generated scenarios are reproducible.
     */
    public static final long[] SEEDS = {1L, 7L, 42L, 1234L, 987654321L};

    /**
     * Sizes including empty, single item, a few mid-range values and sizes just below, at and just above both
     * {@link StrategyThresholds#HASH_MATCHING_MIN_ITEMS} and {@link StrategyThresholds#TREE_SEQUENCE_MIN_ITEMS}.
     */
    public static final int[] SIZES = {0, 1, 2, 63, 64, 65, 255, 256, 257,
            StrategyThresholds.HASH_MATCHING_MIN_ITEMS - 1,
            StrategyThresholds.HASH_MATCHING_MIN_ITEMS,
            StrategyThresholds.HASH_MATCHING_MIN_ITEMS + 1,
            StrategyThresholds.TREE_SEQUENCE_MIN_ITEMS - 1,
            StrategyThresholds.TREE_SEQUENCE_MIN_ITEMS,
            StrategyThresholds.TREE_SEQUENCE_MIN_ITEMS + 1};

    /**
     * Constructor.
     */
    private RandomListScenarios() {
    }

    /**
     * Generates a scenario.
     *
     * @param seed seed of the random generator.
     * @param config scenario configuration.
     * @return generated scenario.
     */
    public static Scenario generate(final long seed, final Config config) {
        final var random = new Random(seed);

        final var oldItems = new ArrayList<Item>(config.oldSize());
        for (var i = 0; i < config.oldSize(); i++) {
            oldItems.add(new Item(i, "content" + i));
        }

        final var newItems = new ArrayList<Item>(oldItems.size());
        var nextId = config.oldSize();

        // removals and content mutations
        for (final var item : oldItems) {
            if (random.nextDouble() < config.removeProbability()) {
                continue;
            }
            if (random.nextDouble() < config.mutateProbability()) {
                newItems.add(new Item(item.id(), item.content() + "-mutated"));
            } else {
                newItems.add(item);
            }
        }

        // insertions
        final var insertions = (int) Math.round(config.oldSize() * config.insertProbability());
        for (var i = 0; i < insertions; i++) {
            final var pos = random.nextInt(newItems.size() + 1);
            newItems.add(pos, new Item(nextId, "content" + nextId));
            nextId++;
        }

        // shuffle (moves)
        if (config.shuffleProbability() > 0.0) {
            for (var i = 0; i < newItems.size(); i++) {
                if (random.nextDouble() < config.shuffleProbability()) {
                    Collections.swap(newItems, i, random.nextInt(newItems.size()));
                }
            }
        }

        // duplicate identities
        addDuplicates(random, oldItems, config.duplicateOldProbability());
        addDuplicates(random, newItems, config.duplicateNewProbability());

        return new Scenario(List.copyOf(oldItems), List.copyOf(newItems));
    }

    /**
     * Adds, for each existing item and with the given probability, another item having the same identity but
     * different content at a random position.
     *
     * @param random random generator.
     * @param items list to be modified.
     * @param probability probability of duplicating each item.
     */
    private static void addDuplicates(final Random random, final List<Item> items, final double probability) {
        if (probability <= 0.0) {
            return;
        }
        final var originals = new ArrayList<>(items);
        for (final var item : originals) {
            if (random.nextDouble() < probability) {
                final var pos = random.nextInt(items.size() + 1);
                items.add(pos, new Item(item.id(), item.content() + "-dup"));
            }
        }
    }

    /**
     * Item used in scenarios. Identity is its id, content is its content.
     *
     * @param id identity of the item.
     * @param content content of the item.
     */
    public record Item(int id, String content) {
    }

    /**
     * Generated old and new lists.
     *
     * @param oldItems old items.
     * @param newItems new items.
     */
    public record Scenario(List<Item> oldItems, List<Item> newItems) {
    }

    /**
     * Scenario configuration.
     *
     * @param oldSize size of the old list before duplicates are added.
     * @param removeProbability probability of removing each old item from the new list.
     * @param insertProbability number of inserted items as a fraction of the old size.
     * @param shuffleProbability probability of swapping each position of the new list with a random one.
     * @param mutateProbability probability of mutating the content of each kept item.
     * @param duplicateOldProbability probability of adding a duplicate-identity item for each old item.
     * @param duplicateNewProbability probability of adding a duplicate-identity item for each new item.
     */
    public record Config(int oldSize, double removeProbability, double insertProbability, double shuffleProbability,
                         double mutateProbability, double duplicateOldProbability, double duplicateNewProbability) {

        /**
         * Creates a configuration without duplicates.
         *
         * @param oldSize size of the old list.
         * @param removeProbability probability of removing each old item.
         * @param insertProbability inserted items as a fraction of the old size.
         * @param shuffleProbability probability of swapping each position.
         * @param mutateProbability probability of mutating each kept item.
         * @return configuration.
         */
        public static Config withoutDuplicates(final int oldSize, final double removeProbability,
                                               final double insertProbability, final double shuffleProbability,
                                               final double mutateProbability) {
            return new Config(oldSize, removeProbability, insertProbability, shuffleProbability, mutateProbability,
                    0.0, 0.0);
        }

        /**
         * Returns a copy of this configuration with the given duplicate probabilities.
         *
         * @param oldProbability duplicate probability for the old list.
         * @param newProbability duplicate probability for the new list.
         * @return new configuration.
         */
        public Config withDuplicates(final double oldProbability, final double newProbability) {
            return new Config(oldSize, removeProbability, insertProbability, shuffleProbability, mutateProbability,
                    oldProbability, newProbability);
        }
    }

    /**
     * Item comparator that counts the number of identity and content comparisons it performs.
     * It compares by {@link Item#id()} and {@link Item#content()}.
     */
    public static final class CountingComparator
            implements ItemComparator<Item>, ItemContentComparator<Item> {

        /**
         * Number of identity comparisons.
         */
        private final AtomicLong identityComparisons = new AtomicLong();

        /**
         * Number of content comparisons.
         */
        private final AtomicLong contentComparisons = new AtomicLong();

        /**
         * Determines whether two items have the same identity, counting the comparison.
         *
         * @param item1 first item.
         * @param item2 second item.
         * @return true if both ids are equal.
         */
        @Override
        public boolean equals(final Item item1, final Item item2) {
            identityComparisons.incrementAndGet();
            return item1.id() == item2.id();
        }

        /**
         * Determines whether two items have the same content, counting the comparison.
         *
         * @param item1 first item.
         * @param item2 second item.
         * @return true if both contents are equal.
         */
        @Override
        public boolean equalContent(final Item item1, final Item item2) {
            contentComparisons.incrementAndGet();
            return Objects.equals(item1.content(), item2.content());
        }

        /**
         * Gets the number of identity comparisons performed so far.
         *
         * @return identity comparisons count.
         */
        public long getIdentityComparisons() {
            return identityComparisons.get();
        }

        /**
         * Gets the number of content comparisons performed so far.
         *
         * @return content comparisons count.
         */
        public long getContentComparisons() {
            return contentComparisons.get();
        }

        /**
         * Resets both counters to zero.
         */
        public void reset() {
            identityComparisons.set(0);
            contentComparisons.set(0);
        }
    }
}
