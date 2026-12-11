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
import java.util.Random;
import java.util.function.BiFunction;

/**
 * Shared setup code for the JMH benchmarks: item model, data generators for each change profile and
 * factories for the detector variants of each family.
 */
public final class BenchmarkData {

    /**
     * Sizes used by the benchmarks.
     */
    public static final String[] SIZES = {"16", "128", "1024", "8192", "32768"};

    /**
     * Seed used to generate reproducible data.
     */
    private static final long SEED = 12345L;

    /**
     * Constructor to prevent instantiation.
     */
    private BenchmarkData() {
    }

    /**
     * Builds the old and new lists for a size and profile.
     *
     * @param size    number of items of the old list.
     * @param profile change profile.
     * @return generated scenario.
     */
    public static Scenario scenario(final int size, final Profile profile) {
        final var random = new Random(SEED);
        final var oldItems = new ArrayList<Item>(size);
        for (var i = 0; i < size; i++) {
            oldItems.add(new Item(profile == Profile.DUPLICATES ? i / 2 : i, 0));
        }
        final var newItems = new ArrayList<>(oldItems);
        switch (profile) {
            case ONE_PERCENT -> mutate(newItems, size, Math.max(1, size / 100), random);
            case HEAVY -> {
                mutate(newItems, size, size / 2, random);
                Collections.shuffle(newItems, random);
            }
            case REVERSED -> Collections.reverse(newItems);
            default -> {
                // unchanged or duplicates: copy as is
            }
        }
        return new Scenario(oldItems, newItems);
    }

    /**
     * Identity comparator.
     *
     * @return comparator comparing item ids.
     */
    public static ItemComparator<Item> identity() {
        return (a, b) -> a.id() == b.id();
    }

    /**
     * Content comparator.
     *
     * @return comparator comparing item versions.
     */
    public static ItemContentComparator<Item> content() {
        return (a, b) -> a.version() == b.version();
    }

    /**
     * Creates a collection detector.
     *
     * @param variant variant to create.
     * @return function taking (new items, old items).
     */
    public static BiFunction<List<Item>, List<Item>, Object> collectionDetector(final Variant variant) {
        return switch (variant) {
            case REFERENCE -> {
                final var d = new ReferenceCollectionItemChangeDetector<>(identity(), content());
                yield d::detectChanges;
            }
            case PREDICATE -> {
                final var d = new CollectionItemChangeDetector<>(identity(), content());
                yield d::detectChanges;
            }
            case KEY -> {
                final var d = new CollectionItemChangeDetector<>(identity(), content(), Item::id);
                yield d::detectChanges;
            }
        };
    }

    /**
     * Creates a snapshot-position list detector.
     *
     * @param variant variant to create.
     * @return function taking (new items, old items).
     */
    public static BiFunction<List<Item>, List<Item>, Object> listDetector(final Variant variant) {
        return switch (variant) {
            case REFERENCE -> {
                final var d = new ReferenceListItemChangeDetector<>(identity(), content());
                yield d::detectChanges;
            }
            case PREDICATE -> {
                final var d = new ListItemChangeDetector<>(identity(), content());
                yield d::detectChanges;
            }
            case KEY -> {
                final var d = new ListItemChangeDetector<>(identity(), content(), Item::id);
                yield d::detectChanges;
            }
        };
    }

    /**
     * Creates a sequential-position list detector.
     *
     * @param variant variant to create.
     * @return function taking (new items, old items).
     */
    public static BiFunction<List<Item>, List<Item>, Object> sequentialDetector(final Variant variant) {
        return switch (variant) {
            case REFERENCE -> {
                final var d = new ReferenceSequentialListItemChangeDetector<>(identity(), content());
                yield d::detectChanges;
            }
            case PREDICATE -> {
                final var d = new SequentialListItemChangeDetector<>(identity(), content());
                yield d::detectChanges;
            }
            case KEY -> {
                final var d = new SequentialListItemChangeDetector<>(identity(), content(), Item::id);
                yield d::detectChanges;
            }
        };
    }

    /**
     * Updates, removes and inserts items in place.
     *
     * @param items   list to modify.
     * @param size    number of items of the original list, used to generate new ids.
     * @param updates number of items to update; half of it (at least one) is removed and inserted.
     * @param random  random generator.
     */
    private static void mutate(final List<Item> items, final int size, final int updates, final Random random) {
        final var removals = Math.max(1, updates / 2);
        for (var i = 0; i < updates && !items.isEmpty(); i++) {
            final var index = random.nextInt(items.size());
            final var item = items.get(index);
            items.set(index, new Item(item.id(), item.version() + 1));
        }
        for (var i = 0; i < removals && !items.isEmpty(); i++) {
            items.remove(random.nextInt(items.size()));
        }
        for (var i = 0; i < removals; i++) {
            items.add(random.nextInt(items.size() + 1), new Item(size + i, 0));
        }
    }

    /**
     * Benchmark item.
     *
     * @param id      identity of the item.
     * @param version content version of the item.
     */
    public record Item(int id, int version) {
    }

    /**
     * Change profile describing how the new list differs from the old one.
     */
    public enum Profile {
        /** Both lists are equal. */
        UNCHANGED,
        /** About 1% of items updated, removed or inserted. */
        ONE_PERCENT,
        /** Half of items updated, a quarter removed and a quarter inserted, in shuffled order. */
        HEAVY,
        /** Same items in reversed order. */
        REVERSED,
        /** Both lists contain repeated identities. */
        DUPLICATES
    }

    /**
     * Detector implementation variant.
     */
    public enum Variant {
        /** Copy of the original implementation (oracle). */
        REFERENCE,
        /** Optimized implementation using the built-in identity predicate. */
        PREDICATE,
        /** Optimized implementation using a key extractor. */
        KEY
    }

    /**
     * Old and new lists of a scenario.
     *
     * @param oldItems old version.
     * @param newItems new version.
     */
    public record Scenario(List<Item> oldItems, List<Item> newItems) {
    }
}
