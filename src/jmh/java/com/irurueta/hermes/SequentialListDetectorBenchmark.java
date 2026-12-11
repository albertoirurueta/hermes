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

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;

/**
 * Benchmarks sequential-position list detectors for every size, change profile and variant.
 * The reference variant is quadratic: exclude it for the largest sizes with {@code -p variant=PREDICATE,KEY}.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class SequentialListDetectorBenchmark {

    /**
     * Number of items of the old list.
     */
    @Param({"16", "128", "1024", "8192", "32768"})
    public int size;

    /**
     * Change profile.
     */
    @Param({"UNCHANGED", "ONE_PERCENT", "HEAVY", "REVERSED", "DUPLICATES"})
    public BenchmarkData.Profile profile;

    /**
     * Detector variant.
     */
    @Param({"REFERENCE", "PREDICATE", "KEY"})
    public BenchmarkData.Variant variant;

    /**
     * Detector under measurement.
     */
    private BiFunction<List<BenchmarkData.Item>, List<BenchmarkData.Item>, Object> detector;
    /**
     * Old and new lists to compare.
     */
    private BenchmarkData.Scenario scenario;

    /**
     * Generates the data and creates the detector.
     */
    @Setup
    public void setUp() {
        scenario = BenchmarkData.scenario(size, profile);
        detector = BenchmarkData.sequentialDetector(variant);
    }

    /**
     * Detects changes between the old and new lists.
     *
     * @return detected changes (returned so the JIT cannot discard the work).
     */
    @Benchmark
    public Object detectChanges() {
        return detector.apply(scenario.newItems(), scenario.oldItems());
    }
}
