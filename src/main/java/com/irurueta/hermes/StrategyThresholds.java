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
 * Size thresholds used to choose between alternative algorithm strategies.
 * <p>
 * Values were tuned with the JMH benchmarks in {@code src/jmh/java} (profile {@code benchmarks}), run with a reduced
 * configuration ({@code -f 1 -wi 2 -i 3 -w 1 -r 1}, JDK 21, a single laptop, unrelated load not controlled), so
 * differences below roughly 30% are within noise. Both values are deliberately simple round numbers: the crossovers are
 * shallow, so a nearby value performs almost identically.
 * <p>
 * Measurements (key-extractor detectors, microseconds per call, average of 3 iterations):
 * <pre>
 * Hash vs linear key matching (collection and list detectors, UNCHANGED and HEAVY profiles)
 *   items      8     16     32     64    128    256
 *   linear  0.32   1.18   4.3   16.5   64.0  250.7   (grows quadratically)
 *   hash    0.31   0.51   1.1    2.5    4.6   10.0   (grows linearly)
 *
 * Array vs treap movable sequence (sequential detector, REVERSED profile)
 *   items      64    256   1024   4096   16384
 *   array     6.5   44.2  513.0  7707  124827
 *   treap    15.3   79.5  351.2  1414    6754
 * </pre>
 * The hash path is equal at 8 items (within noise) and clearly faster from 16 on, so
 * {@link #HASH_MATCHING_MIN_ITEMS} is 16. The array sequence wins at 256 items and the treap wins from 1024 on
 * (HEAVY profile shows the same ordering: 725 vs 521 us at 1024), so {@link #TREE_SEQUENCE_MIN_ITEMS} is 1024. The
 * real crossover lies somewhere between 256 and 1024; 1024 was chosen because it is the first measured size where the
 * treap wins.
 * <p>
 * Overall results (reference oracle vs optimized, 1024 and 8192 items, and the 32768 key-mode runs) and identity
 * comparison counts are recorded in the "Task 11" note of {@code implementation_plan.md} and should be copied to the
 * pull request description. Limitations: the predicate-based matcher still compares every old/new pair when nothing
 * matches early (n * m on unchanged input, still 0.4 to 0.67 of the reference comparisons), and the sequential detector
 * with duplicate identities falls back to the original algorithm after one extra matching pass, so it performs about
 * 1.4 times the reference comparisons on that profile.
 */
final class StrategyThresholds {

    /**
     * Minimum number of items (the larger of the old and new sizes) from which hash-based key matching is used
     * instead of a linear scan over precomputed keys. Tuned with benchmarks, see the class documentation.
     */
    static final int HASH_MATCHING_MIN_ITEMS = 16;

    /**
     * Minimum number of items from which a tree-based movable sequence is used instead of an array-based one.
     * Tuned with benchmarks, see the class documentation.
     */
    static final int TREE_SEQUENCE_MIN_ITEMS = 1024;

    /**
     * Utility class, not instantiable.
     */
    private StrategyThresholds() {
    }
}
