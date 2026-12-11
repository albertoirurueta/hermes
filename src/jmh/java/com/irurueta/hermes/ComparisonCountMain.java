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
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiFunction;

/**
 * Prints how many identity comparisons the reference and the optimized predicate detectors perform,
 * to measure the "fewer comparisons" claim. Run with
 * {@code mvn -P benchmarks test-compile exec:java -Dexec.classpathScope=test
 * -Dexec.mainClass=com.irurueta.hermes.ComparisonCountMain}.
 */
public final class ComparisonCountMain {

    /**
     * Constructor to prevent instantiation.
     */
    private ComparisonCountMain() {
    }

    /**
     * Entry point.
     *
     * @param args ignored.
     */
    public static void main(final String[] args) {
        System.out.printf("%-12s %-8s %-12s %14s %14s %8s%n",
                "family", "size", "profile", "reference", "optimized", "ratio");
        final var sizes = new int[]{16, 128, 1024, 8192};
        for (final var size : sizes) {
            for (final var profile : BenchmarkData.Profile.values()) {
                final var scenario = BenchmarkData.scenario(size, profile);
                print("collection", size, profile, scenario, true, false);
                print("list", size, profile, scenario, false, false);
                print("sequential", size, profile, scenario, false, true);
            }
        }
    }

    /**
     * Prints the comparison counts of one scenario.
     *
     * @param family     family name to print.
     * @param size       number of items of the old list.
     * @param profile    change profile.
     * @param scenario   old and new lists.
     * @param collection true to use collection detectors.
     * @param sequential true to use sequential list detectors (ignored for collections).
     */
    private static void print(final String family, final int size, final BenchmarkData.Profile profile,
                              final BenchmarkData.Scenario scenario, final boolean collection,
                              final boolean sequential) {
        final var reference = count(scenario, BenchmarkData.Variant.REFERENCE, collection, sequential);
        final var optimized = count(scenario, BenchmarkData.Variant.PREDICATE, collection, sequential);
        System.out.printf("%-12s %-8d %-12s %14d %14d %8.2f%n", family, size, profile, reference, optimized,
                optimized == 0 ? Double.NaN : (double) reference / optimized);
    }

    /**
     * Counts the identity comparisons made by a detector.
     *
     * @param scenario   old and new lists.
     * @param variant    detector variant (reference or optimized predicate).
     * @param collection true to use collection detectors.
     * @param sequential true to use sequential list detectors (ignored for collections).
     * @return number of identity comparisons.
     */
    private static long count(final BenchmarkData.Scenario scenario, final BenchmarkData.Variant variant,
                              final boolean collection, final boolean sequential) {
        final var counter = new AtomicLong();
        final ItemComparator<BenchmarkData.Item> counting = (a, b) -> {
            counter.incrementAndGet();
            return a.id() == b.id();
        };
        final var content = BenchmarkData.content();
        final BiFunction<List<BenchmarkData.Item>, List<BenchmarkData.Item>, Object> detector;
        final var reference = variant == BenchmarkData.Variant.REFERENCE;
        if (collection) {
            detector = reference
                    ? new ReferenceCollectionItemChangeDetector<>(counting, content)::detectChanges
                    : new CollectionItemChangeDetector<>(counting, content)::detectChanges;
        } else if (sequential) {
            detector = reference
                    ? new ReferenceSequentialListItemChangeDetector<>(counting, content)::detectChanges
                    : new SequentialListItemChangeDetector<>(counting, content)::detectChanges;
        } else {
            detector = reference
                    ? new ReferenceListItemChangeDetector<>(counting, content)::detectChanges
                    : new ListItemChangeDetector<>(counting, content)::detectChanges;
        }
        detector.apply(scenario.newItems(), scenario.oldItems());
        return counter.get();
    }
}
