# Implementation plan: rewrite detectors for performance (GitHub issue #15)

## Task summary

Make the six change detectors faster while returning exactly the same changes, in the same order, as version
1.4.0-SNAPSHOT (`7c6096e`), without changing any existing public or protected API. Improvements are internal
(package-private classes called by the existing detectors) plus purely additive constructor overloads that accept an
identity key extractor and enable hash-based O(n + m) matching. The issue's confirmed scope: single-pass matching,
no positional array shifting, opt-in key extractor, order-statistic tree for sequential moves, size-based strategy,
JMH benchmarks, differential tests, full Javadoc, Antora pages explaining every algorithm, and readable code split into
small classes and methods.

Source: GitHub issue #15
Base branch: develop

Choices made on the user's behalf (challenge them during review):

- The key-extractor constructor overloads are added to all six detectors, not only the three custom-comparator ones.
  The `Comparable*` detectors get a `(Function<? super T, ?> identityKey)` constructor next to their implicit no-arg
  constructor (which is declared explicitly so it stays public).
- The optimized engine is used only when `getClass()` is exactly the built-in detector class. The concrete detectors
  are non-final public classes whose protected hooks a user subclass may override; such subclasses keep the
  hook-driven (original) engine, so their behaviour does not change.
- Duplicate identities in the old list are handled by falling back to the original algorithm for the whole sequential
  detection run (rare path), not by a second tree-based variant.
- JMH lives in a non-default Maven profile (`benchmarks`) and a separate `src/jmh/java` tree, with no change to the
  published artifact or its (empty) runtime dependencies.
- "Identical" means identical returned changes (type, referenced items by identity, positions, order) when comparators
  are side-effect free, the identity relation is a symmetric equivalence relation, and, in key mode, key equality is
  consistent with the identity comparator. The number and argument order of comparator calls may change.

Open clarifications: none

## Acceptance criteria coverage

| # | Criterion | Covered by tasks |
|---|---|---|
| 1 | "Existing API (public and protected) is source and binary compatible; only additive constructor overloads are introduced." | Task 7, Task 8, Task 9, Task 14 |
| 2 | "All existing tests pass without modification, and differential tests show identical output against the current implementation." | Task 3, Task 7, Task 8, Task 9, Task 14 |
| 3 | "Benchmarks show fewer identity comparisons / lower time for predicate-based detectors, and near-linear scaling for the key-extractor overloads (O(N log N) for sequential moves)." | Task 7.4, Task 8.4, Task 9.6, Task 10, Task 11 |
| 4 | "All new and modified code is fully documented, and the Antora site builds and explains every implemented algorithm." | Task 12, Task 13, Task 14 |
| 5 | "Logic is split into small, readable classes and methods; no large monolithic methods or duplicated pipelines." | Task 1, Task 2, Task 4, Task 5, Task 7, Task 8, Task 9, Task 14 |
| 6 | "Coverage, Checkstyle, PMD, SpotBugs and Javadoc gates stay green." | Task 14 |

## Current code state

Java 21, Maven (no wrapper), single module, single package `com.irurueta.hermes`, no runtime dependencies. Test deps:
JUnit 5.13.4 and Mockito 5.19.0. Quality in the site build: JaCoCo, Checkstyle (`checkstyle.xml`), SpotBugs, PMD.
`build-extras` profile (active by default) attaches javadoc/source jars. No `module-info.java`. Antora docs live in
`docs/` (`antora.yml`, pages in `docs/modules/ROOT/pages`, nav in `docs/modules/ROOT/nav.adoc`).

Three abstract detectors share the pipeline `copy inputs -> removes -> inserts -> (moves) -> updates` and a result list
built with `addAll`; subclasses supply three protected hooks `hasContentChanged`, `notContains`, `indexOf`:

- `AbstractCollectionItemChangeDetector` (`Collection<CollectionItemChange>`), concrete `CollectionItemChangeDetector`
  and `ComparableCollectionItemChangeDetector`.
- `AbstractListItemChangeDetector` (snapshot positions), concrete `ListItemChangeDetector` and
  `ComparableListItemChangeDetector`.
- `AbstractSequentialListItemChangeDetector` (sequential edit positions), concrete `SequentialListItemChangeDetector`
  and `ComparableSequentialListItemChangeDetector`.

Custom-comparator concrete classes implement `notContains`/`indexOf` with `Stream`/`IntStream` pipelines; `Comparable*`
classes use `List.contains`/`List.indexOf` (`probe.equals(element)`). All identity scans are O(n) per call, so every
phase is O(n * m).

### Exact semantics to preserve

Let `old` have n items, `new` have m items, `oldToNew[i]` = first index `j` with `old[i]` identical to `new[j]` (or
-1), `newToOld[j]` = first index `i` with `new[j]` identical to `old[i]` (or -1), and for a new item that is
unmatched (`newToOld[j] == -1`) let `newFirst[j]` = first index `j'` with `new[j']` identical to `new[j]`.

- **Collection detector** (output order: removes, inserts, updates; ArrayList result):
  - Removed(`old[i]`) for every `i` with `oldToNew[i] == -1`, in old order.
  - Inserted(`new[j]`) for every `j` with `newToOld[j] == -1` and `newFirst[j] == j` (a later new item identical to an
    earlier inserted one is not inserted again because the old copy already holds it).
  - For every `j` in new order: matched old item = `newToOld[j] >= 0 ? old[newToOld[j]] : new[newFirst[j]]`; emit
    Updated(matchedOld, `new[j]`) when `hasContentChanged(new[j], matchedOld)`. This holds even with duplicates, so
    the collection detector needs no fallback.
- **Snapshot list detector** (output order: removes, inserts, moves, updates; no mutation between phases):
  - Removed(`old[i]`, `i`) when `oldToNew[i] == -1`.
  - Inserted(`new[j]`, `j`) when `newToOld[j] == -1` (no de-duplication of repeated new items).
  - Moved(`old[i]`, `new[oldToNew[i]]`, `i`, `oldToNew[i]`) when `oldToNew[i] >= 0 && oldToNew[i] != i` (so `[A, A]` ->
    `[A, A]` reports a move 1 -> 0; keep it).
  - Updated(`old[newToOld[j]]`, `new[j]`, `j`) when `newToOld[j] >= 0` and `hasContentChanged(new[j], old[newToOld[j]])`.
- **Sequential list detector** (output order: removes, inserts, moves, updates):
  - Removes: Removed(`old[k]`, `k - removedBefore`) for `oldToNew[k] == -1`, i.e. the position is the rank among the
    surviving items. `survivors` = old items with `oldToNew[k] >= 0`, in order.
  - Inserts: same insert set as the collection detector. Walking inserted indices `j` ascending, the position is
    `min(j, currentSize)` where `currentSize` is survivors-so-far plus inserts-so-far. Equivalent O(n + m) merge: keep
    `out` (empty) and a survivor pointer; for each insert, move survivors into `out` while `out.size() < j` and
    survivors remain, report `pos = out.size()`, then append the new item; finally append the remaining survivors.
    The result is the post-insert list `merged` (size N).
  - Moves: iterate the snapshot of `merged` in order (index `i`, item `x`); `pos1` = current index of `x` in the
    evolving list; `pos2` = first index of `x` in `new` (survivor: `oldToNew[k]`; inserted item `new[j]`: `j`). If
    `pos2 < N && pos1 != pos2`: emit Moved(`x`, `new[pos2]`, `pos1`, `pos2`), remove `x` from the evolving list and
    re-insert it at `min(pos2, size)`. With unique identities in `merged`, `pos1` is simply the rank of `x`'s node.
    The cascading moves (e.g. `[A,B,C,D]` -> `[D,A,B,C]` gives 4 moves) must be kept.
  - Updates: for every `j` in new order, matched item = `newToOld[j] >= 0 ? old[newToOld[j]] : new[newFirst[j]]`; emit
    Updated(matched, `new[j]`, `j`) when `hasContentChanged(new[j], matched)`. The final order of the list is not
    needed here when identities in `merged` are unique.
  - Duplicate detection (free): two survivors with the same `oldToNew` value are duplicate identities in `merged`
    (inserted items are never duplicates of survivors or of each other). In that case fall back to the original
    algorithm (hook-driven engine) for the whole run.
- Detectors must stay stateless per call (thread safety is exactly that of the comparators), keep the defensive copy to
  `ArrayList` of both inputs (inputs may be `LinkedList` or a non-list `Collection`), keep validating null arguments with
  `IllegalArgumentException`, and keep returning a mutable `ArrayList`.

### Target design (all new classes package-private, `final`, Apache header, full Javadoc)

- `IdentityMatching`: value class holding `int[] oldToNew`, `int[] newToOld`, `int[] newFirst` plus readable accessors
  (`isRemoved(i)`, `isInserted(j)`, `matchedNewIndex(i)`, `matchedOldIndex(j)`, `firstNewIndex(j)`, `hasDuplicateSurvivors()`).
- `ItemMatcher<T>`: `IdentityMatching match(List<T> newItems, List<T> oldItems, boolean resolveNewDuplicates)`.
  Implementations: `PredicateItemMatcher` (comparator based single matrix pass), `KeyItemMatcher` (identity key
  based; precomputed key arrays, linear scan below a threshold, `HashMap.putIfAbsent` first-index maps above it).
- `CollectionChangeEngine<T>` and `ListChangeEngine<T>`: `detect(newItems, oldItems)` interfaces. Per family one
  `HookDriven*Engine` (the original pipeline, moved verbatim and split into small methods; drives the protected hooks,
  used by user subclasses and as the duplicate fallback) and one `Matching*Engine` (optimized, driven by an
  `ItemMatcher` and a `hasContentChanged` function).
- Abstract detectors: `detectChanges` validates, copies, then delegates to `createEngine()`, a new package-private
  method (not visible to user subclasses) whose default returns the hook-driven engine. Built-in concrete detectors
  override it: `getClass() == X.class ? optimizedEngine : super.createEngine()`.
- `MovableSequence<N>` interface (size, rank of node, remove node, insert node at index) with `ArrayListMovableSequence`
  (small N) and `TreapMovableSequence` (implicit treap with subtree sizes and parent pointers, fixed-seed priorities,
  or an equivalent balanced tree), selected by `StrategyThresholds`.
- `StrategyThresholds`: named constants (`HASH_MATCHING_MIN_ITEMS`, `TREE_SEQUENCE_MIN_ITEMS`) with initial
  conservative values, tuned in Task 11.

## Implementation steps

### Group 1: foundations (Parallelizable: yes)

Tasks 1, 2 and 3 create independent new files and do not read each other's output.

- [x] Task 1. Matching value class and engine contracts _(java)_ — IdentityMatchingTest (9 tests), IdentityMatching 100% line/branch (interfaces have no code); PMD/SpotBugs clean; Checkstyle only the project-wide 80-col LineLength/HiddenField/RedundantModifier pattern already present in all existing classes (left in place for consistency with the 120-col style).
  - [x] Task 1.1. Create `IdentityMatching.java` with the three arrays, accessors from the design section and the
    `hasDuplicateSurvivors()` check (boolean array over new indices; documented as free duplicate detection).
  - [x] Task 1.2. Create `ItemMatcher.java` (interface with `match(newItems, oldItems, resolveNewDuplicates)`),
    `CollectionChangeEngine.java` and `ListChangeEngine.java` (single `detect` method each, Javadoc stating the
    ordering contract of the returned changes).
  - [x] Task 1.3. Add `IdentityMatchingTest` covering accessors, removed/inserted flags and duplicate-survivor detection.
- [x] Task 2. Movable sequences and strategy thresholds _(java)_ — MovableSequenceTest (21 tests); ArrayListMovableSequence, TreapMovableSequence, MovableSequences 100% line/branch (StrategyThresholds holds only constants); PMD/SpotBugs clean; Checkstyle same accepted pre-existing pattern as above.
  - [x] Task 2.1. Create `MovableSequence.java`: generic over the node type, operations `size()`, `indexOf(node)`
    (rank, O(1)/O(log N) by identity, never by `equals`), `remove(node)`, `insertAt(node, index)`, `toList()`.
  - [x] Task 2.2. Create `ArrayListMovableSequence.java` (backed by `ArrayList`, identity-based `indexOf` via `==`).
  - [x] Task 2.3. Create `TreapMovableSequence.java` (nodes with left, right, parent, priority, subtree size; rank by
    climbing parents; remove and insertAt by rotations or split/merge; O(log N) expected; linear-time build from an
    initial list). Split into small private methods (rotate, update size, rank, detach, attach). Document the algorithm
    and complexity in the class Javadoc.
  - [x] Task 2.4. Create `StrategyThresholds.java` (private constructor, constants with Javadoc explaining that values are
    tuned in Task 11) and a small factory `MovableSequences.create(List<N> initial)` choosing the implementation by size.
  - [x] Task 2.5. Add `MovableSequenceTest`, a randomized model test comparing both implementations (and the factory)
    against a plain `ArrayList` through thousands of random remove/insert operations, plus empty/one-element/boundary
    cases (insert at 0, at size, remove last).
- [x] Task 3. Reference oracles and differential-test helpers (test scope) _(java)_ — implemented, tests added (Reference*, ChangeAssertions, RandomListScenarios, ReferenceDetectorsSanityTest); ReferenceDetectorsSanityTest (12 tests) passes; test-scope files are not covered by the Maven Checkstyle/PMD/SpotBugs goals.
  - [x] Task 3.1. Copy the three 1.4.0 pipelines verbatim into `src/test/java/com/irurueta/hermes/`:
    `ReferenceCollectionItemChangeDetector`, `ReferenceListItemChangeDetector`,
    `ReferenceSequentialListItemChangeDetector`, each taking an `ItemComparator` and an `ItemContentComparator` and using
    the original stream-based `notContains`/`indexOf`. They must not share code with production classes, so they stay a
    true oracle for the new engines (including the duplicate fallback).
  - [x] Task 3.2. Create `ChangeAssertions.java` (test helper) that asserts two change lists are equal: same size, same
    runtime class and action per index, referentially identical items (`assertSame`) and equal positions.
  - [x] Task 3.3. Create `RandomListScenarios.java` (test helper): deterministic generator (fixed seed list) producing
    old/new lists of `Item(id, content)` with configurable sizes (including 0, 1 and sizes around the strategy
    thresholds), shuffle (moves), removal, insertion, content mutation and duplicate-identity probabilities for old, new
    or both. Also add a counting comparator wrapper to count identity and content comparisons.
  - [x] Task 3.4. Add `ReferenceDetectorsSanityTest` checking the reference classes against a few hand-written
    expectations copied from the existing detector tests, so the oracle itself is validated.

### Group 2: matchers (Parallelizable: yes)

Depends on Group 1. Tasks 4 and 5 add separate new classes against the `ItemMatcher` contract and `StrategyThresholds`.

- [x] Task 4. `PredicateItemMatcher` (single matrix pass) _(java)_ — PredicateItemMatcherTest (10 tests), 100% line / 100% branch; PMD/SpotBugs clean; Checkstyle only the accepted project-wide 80-col LineLength/HiddenField pattern. Note: matched new items get `newFirst[j] = j` (not needed); skipping saves comparisons only when identities repeat (unchanged lists still need the full matrix, as the plan algorithm specifies).
  - [x] Task 4.1. Create `PredicateItemMatcher.java` taking an `ItemComparator<T>` (the `Comparable*` detectors will pass
    `(a, b) -> a.equals(b)`). Algorithm: for each old `i` and new `j`, skip the pair when both `oldToNew[i]` and
    `newToOld[j]` are already resolved; otherwise compare `comparator.equals(old[i], new[j])` and on a match set
    `oldToNew[i]` and `newToOld[j]` only if unset (rows and columns ascending guarantee first-match semantics). Add a
    one-line comment on why skipping is exact for an equivalence relation.
  - [x] Task 4.2. When `resolveNewDuplicates` is true, compute `newFirst[j]` for unmatched new items only, comparing each
    unmatched item against the earlier unmatched items (`new[j]` takes the `newFirst` of the first identical earlier one,
    else itself). Keep this in its own private method.
  - [x] Task 4.3. Add `PredicateItemMatcherTest`: empty inputs, identical, reordered, all different, duplicates in old,
    in new and in both, and a randomized check against a naive first-match computation using `indexOf` semantics.
- [x] Task 5. `KeyItemMatcher` (identity key) _(java)_ — KeyItemMatcherTest (13 tests), 100% line / 97% branch; PMD/SpotBugs clean; Checkstyle same accepted pattern. `newFirst` is exact for all new items in both linear and hash paths.
  - [x] Task 5.1. Create `KeyItemMatcher.java` taking `Function<? super T, ?> identityKey`; compute each item's key once
    (n + m calls). Below `StrategyThresholds.HASH_MATCHING_MIN_ITEMS` use a linear scan over the precomputed key arrays
    with `Objects.equals`; above it build `HashMap<Object, Integer>` first-index maps with `putIfAbsent` for old and new
    and resolve the arrays in O(n + m). A null key is a valid key equal to other null keys.
  - [x] Task 5.2. `newFirst[j]` for unmatched new items comes from the new-side first-index map (or the linear scan).
  - [x] Task 5.3. Add `KeyItemMatcherTest`: same scenarios as Task 4.3, run on both sides of the threshold, null keys, and
    a check that results equal `PredicateItemMatcher` results for a key-consistent comparator.

### Group 3: detector families (Parallelizable: yes)

Depends on Groups 1 and 2. Tasks 7, 8 and 9 touch disjoint files (one family each, including its two concrete classes and
its test files). Each family follows the same recipe so the three look alike.

- [x] Task 6. Shared recipe (applies to Tasks 7, 8, 9; no separate code) _(java)_ — recipe applied: small single-purpose methods, `final var`, headers and full Javadoc on all new files.
  - [x] Task 6.1. Keep each method short and single-purpose (one method per phase, named after what it produces); no
    method should mix matching with change building. Use `final var`, validate constructor arguments with
    `IllegalArgumentException`, add the Apache header and full Javadoc (including private members) to every new file.
- [x] Task 7. Collection family _(java)_ — HookDrivenCollectionEngine, MatchingCollectionEngine, Arguments (new); CollectionDetectorDifferentialTest (8 tests) + MatchingEnginesTest; engines 100% line, detectors 96-100%; no new Checkstyle/PMD/SpotBugs issues (main totals now Checkstyle 84, PMD 1, SpotBugs 8). Existing tests untouched: new-constructor tests live in the new differential test class. Comparison-count: no-more-than-reference on unchanged input, strictly fewer on shuffled/mostly-changed/duplicates and 0 identity comparisons in key mode.
  - [x] Task 7.1. Create `HookDrivenCollectionEngine.java`: the original `buildRemoves`/`buildInserts`/`buildChanges`
    logic moved from `AbstractCollectionItemChangeDetector` unchanged in behaviour, driven by the three protected hooks
    (passed through a small package-private hooks interface or method references).
  - [x] Task 7.2. Create `MatchingCollectionEngine.java` implementing the collection semantics from "Exact semantics to
    preserve" using an `ItemMatcher` (with `resolveNewDuplicates = true`) and a content-change predicate; one private
    method each for removes, inserts and updates; append into a single presized result list.
  - [x] Task 7.3. Refactor `AbstractCollectionItemChangeDetector.detectChanges` to validate, copy, and call
    `createEngine().detect(...)` (new package-private `createEngine()` returning the hook-driven engine). Do not change
    any public or protected signature or Javadoc contract.
  - [x] Task 7.4. `CollectionItemChangeDetector`: replace stream-based hooks with plain loops (same `ItemComparator`
    argument order), override `createEngine()` with the `getClass()` guard, add the constructor
    `(ItemComparator<T>, ItemContentComparator<T>, Function<? super T, ?> identityKey)` (IAE on null arguments) which
    selects `KeyItemMatcher`. `ComparableCollectionItemChangeDetector`: declare the public no-arg constructor explicitly,
    add `(Function<? super T, ?> identityKey)`, override `createEngine()` (predicate `a.equals(b)` or key matcher).
  - [x] Task 7.5. Tests: extend `CollectionItemChangeDetectorTest` and `ComparableCollectionItemChangeDetectorTest` with
    the new constructors (null arguments, results equal to the predicate constructors); add
    `CollectionDetectorDifferentialTest` comparing all four constructor variants against
    `ReferenceCollectionItemChangeDetector` over `RandomListScenarios` (including duplicates and thresholds), plus a test
    that a user subclass overriding a hook still uses the hook-driven engine, plus a comparison-count test showing fewer
    identity comparisons than the reference on unchanged, shuffled and mostly-changed inputs. Run only these tests via
    the `iru-gate-runner` agent (selector `*CollectionItemChangeDetectorTest,CollectionDetectorDifferentialTest,...`).
- [x] Task 8. Snapshot list family _(java)_ — HookDrivenListEngine, MatchingListEngine; ListDetectorDifferentialTest (8 tests); 100% line/branch on engines; same comparison-count policy as Task 7; no new quality issues.
  - [x] Task 8.1. Create `HookDrivenListEngine.java`: the original pipeline of `AbstractListItemChangeDetector` moved
    unchanged in behaviour, split into `removes`, `inserts`, `moves`, `updates` methods.
  - [x] Task 8.2. Create `MatchingListEngine.java` implementing the snapshot semantics (matcher called with
    `resolveNewDuplicates = false`); one private method per change type, presized result list.
  - [x] Task 8.3. Refactor `AbstractListItemChangeDetector.detectChanges` to delegate to `createEngine()` as in Task 7.3.
  - [x] Task 8.4. `ListItemChangeDetector` and `ComparableListItemChangeDetector`: same changes as Task 7.4 (loops, guarded
    `createEngine()`, key-extractor constructors, explicit public no-arg constructor for the `Comparable` one).
  - [x] Task 8.5. Tests: extend `ListItemChangeDetectorTest` and `ComparableListItemChangeDetectorTest`; add
    `ListDetectorDifferentialTest` against `ReferenceListItemChangeDetector` (pay attention to duplicates, e.g. `[A, A]` ->
    `[A, A]`), subclass-hook test and comparison-count test as in Task 7.5.
- [x] Task 9. Sequential list family _(java)_ — HookDrivenSequentialListEngine, SequentialMergePlan, SequentialMoveReplayer, MatchingSequentialListEngine; SequentialMergePlanTest, SequentialMoveReplayerTest (incl. treap-size runs), SequentialDetectorDifferentialTest (9 tests); 100% line coverage on all new classes; duplicate-survivor fallback costs at most one extra matching pass (asserted); no new quality issues.
  - [x] Task 9.1. Create `HookDrivenSequentialListEngine.java`: the original pipeline of
    `AbstractSequentialListItemChangeDetector` moved unchanged in behaviour, split into `removes`, `inserts`, `moves`,
    `updates` methods; used for user subclasses and as the duplicate fallback.
  - [x] Task 9.2. Create `SequentialMergePlan.java` (or equivalent name): from an `IdentityMatching` produce the removed
    positions (rank among survivors), the inserted positions (`min(j, currentSize)` merge) and the `merged` entry list
    (item plus target index `pos2`), in O(n + m). Class Javadoc explains the merge and why it equals the original
    `remove(i)`/`add(i, item)` sequence.
  - [x] Task 9.3. Create `SequentialMoveReplayer.java`: builds a `MovableSequence` over the `merged` entries (via
    `MovableSequences.create`) and replays the exact move loop from "Exact semantics to preserve" (static iteration order,
    `pos2 < N` guard, re-insert at `min(pos2, size)`), returning the Moved changes.
  - [x] Task 9.4. Create `MatchingSequentialListEngine.java` orchestrating: match (`resolveNewDuplicates = true`); if
    `hasDuplicateSurvivors()` delegate the whole run to the fallback `ListChangeEngine` (the hook-driven engine over the
    detector's own loop-based hooks); otherwise removes, inserts (from the merge plan), moves (replayer), updates. Keep
    `detect` under ~25 lines by delegating to the helpers above.
  - [x] Task 9.5. Refactor `AbstractSequentialListItemChangeDetector.detectChanges` as in Task 7.3, and update
    `SequentialListItemChangeDetector` and `ComparableSequentialListItemChangeDetector` as in Task 7.4 (loops, guarded
    `createEngine()` that also passes the hook-driven fallback, key-extractor constructors, explicit public no-arg
    constructor for the `Comparable` one).
  - [x] Task 9.6. Tests: extend `SequentialListItemChangeDetectorTest` and `ComparableSequentialListItemChangeDetectorTest`;
    add `SequentialMergePlanTest`, `SequentialMoveReplayerTest` (cascading moves such as `[A,B,C,D]` -> `[D,A,B,C]`, moves
    near `pos2 == N - 1`, both sequence implementations) and `SequentialDetectorDifferentialTest` against
    `ReferenceSequentialListItemChangeDetector`: inserts/removes/moves/updates mixes, duplicates in old, in new and in both
    (fallback path), sizes on both sides of `StrategyThresholds`, plus subclass-hook and comparison-count tests.

### Group 4: benchmarks (Parallelizable: yes, single task)

Depends on Group 3.

- [x] Task 10. JMH benchmarks, not shipped _(java)_
  - Done: `benchmarks` profile in pom.xml (JMH 1.37, build-helper, exec plugin); src/jmh/java/com/irurueta/hermes/ has BenchmarkData, Collection/List/SequentialList DetectorBenchmark and ComparisonCountMain. `mvn -P benchmarks test-compile` OK; `mvn clean test` unchanged (247 tests pass, no jmh classes). Benchmarks not shipped, so no coverage/quality gates apply.
  - [x] Task 10.1. In `pom.xml` add a non-default profile `benchmarks` that adds `src/jmh/java` as a test source root
    (build-helper plugin), the `jmh-core` and `jmh-generator-annprocess` dependencies (pin JMH 1.37, scope `test`, annotation
    processor path configured) and a documented way to run them (for example `mvn -P benchmarks test-compile
    exec:java -Dexec.classpathScope=test -Dexec.mainClass=org.openjdk.jmh.Main`). The default build, published jars and
    `build-extras` profile must be unaffected; confirm `mvn clean test` output is unchanged without the profile.
  - [x] Task 10.2. Create `src/jmh/java/com/irurueta/hermes/` benchmarks (Apache header, Javadoc): one class per family,
    parameterized by size (16, 128, 1024, 8192, 32768), change profile (unchanged, 1% changed, heavily changed, reversed,
    duplicates) and variant (reference oracle copy, built-in predicate, key extractor). Keep the setup code in a shared
    `BenchmarkData` class and make the benchmarks short and readable.
  - [x] Task 10.3. Add a counting-comparator benchmark or main class that prints identity-comparison counts for reference vs
    optimized predicate detectors, so the "fewer comparisons" claim is measured.

### Group 5: threshold tuning (Parallelizable: yes, single task)

Depends on Group 4.

- [x] Task 11. Tune the size-based strategy _(java)_ — `HASH_MATCHING_MIN_ITEMS` 64 -> 16, `TREE_SEQUENCE_MIN_ITEMS` stays 1024; StrategyThresholds Javadoc records the sweeps; `RandomListScenarios.SIZES` now derives sizes -1/0/+1 around both thresholds; 247 tests pass, 99.5% total line coverage, no new quality issues (constants/Javadoc and test-helper only).
  - Measurements (JMH, JDK 21, `-f 1 -wi 2 -i 3 -w 1 -r 1`, one machine, error bars often 10-50%, so treat differences under ~30% as noise; microseconds per call):

    | Detector / profile | Size | Reference | Predicate | Key |
    |---|---|---|---|---|
    | Collection UNCHANGED | 1024 | 3809 | 650 | 34 |
    | Collection UNCHANGED | 8192 | 240384 | 43837 | 293 |
    | Collection HEAVY | 8192 | 344596 | 55867 | 434 |
    | List REVERSED | 8192 | 338962 | 30192 | 272 |
    | Sequential UNCHANGED | 8192 | 424667 | 45903 | 1829 |
    | Sequential HEAVY | 1024 / 8192 | 6836 / 433683 | 1423 / 60481 | 485 / 4726 |
    | Sequential HEAVY (size 32768) | 32768 | not run (quadratic) | ~1.3e6 (noisy) | 20945 |
    | Collection UNCHANGED (size 32768) | 32768 | not run | 789207 | 1292 |
    | Sequential DUPLICATES | 8192 | 424369 | 130925 | 97509 |

    Threshold sweeps (key mode): hash vs linear at 8/16/32/64/128/256 items = equal at 8, hash 2.3x faster at 16, 25x at 256 (collection UNCHANGED 1.2 vs 0.51 us at 16). Array vs treap sequence (sequential REVERSED) at 64/256/1024/4096/16384 = array wins at 64 and 256 (6.5 vs 15.3, 44 vs 80 us), treap wins from 1024 (351 vs 513), 5.5x at 4096, 18x at 16384.
  - Identity comparison counts (ComparisonCountMain, reference -> predicate matcher; ratio = reference / predicate): UNCHANGED 1.5x (collection), 2.0x (list), 2.5x (sequential); REVERSED 3.0x / 4.0x / 4.0x; HEAVY 1.9x / 2.9x / 2.8x; DUPLICATES 1.5x / 2.0x for collection/list but 0.71x for sequential (more comparisons than reference at every size, from the duplicate fallback re-running the original algorithm after one matching pass). Key mode does 0 identity comparisons.
  - Scaling: key mode 8192 -> 32768 (4x items) costs 4.4x for collection (293 -> 1292 us) and 4.4x for sequential HEAVY (4726 -> 20945 us), consistent with O(n) / O(n log n); predicate mode is quadratic (about 18x per 4x items) because the matrix pass is still n*m when little matches early, only with a smaller constant than the reference (about 5-9x faster by time).
  - Limitations: noisy single-fork runs (some 32768 predicate HEAVY results have errors larger than the score and are not trustworthy); the predicate matcher is n*m on unchanged input; the sequential duplicates profile uses more comparisons than the reference; crossover between 256 and 1024 for the tree threshold was not measured more finely; the benchmarks use a synthetic Item type.
  - [x] Task 11.1. Run the benchmarks of Task 10 (in the background; they take minutes) and record the numbers (reference vs
    optimized, key mode, per size) in a short table; choose `HASH_MATCHING_MIN_ITEMS` and `TREE_SEQUENCE_MIN_ITEMS` where
    the hash and tree paths start to win, rounded to simple values.
  - [x] Task 11.2. Update the constants and their Javadoc in `StrategyThresholds.java` with the rationale and where the
    measurements are recorded (issue comment or PR description); make sure the differential tests of Group 3 exercise
    sizes just below and just above both thresholds, adjusting the generator sizes if the values moved.
  - [x] Task 11.3. Verify with the benchmark that predicate detectors do fewer comparisons and key-mode detectors scale
    near-linearly (and sequential moves as O(N log N)); report the results to the user in the final summary.

### Group 6: documentation (Parallelizable: yes)

Depends on Group 5. The three tasks edit disjoint files. Documentation tasks are not language-tagged.

- [x] Task 12. Antora algorithm documentation — algorithms.adoc (pipeline, matching, move replay Mermaid diagrams, worked examples, complexity, thresholds), nav and cross-links in detectors/index/reference.
  - [x] Task 12.1. Create `docs/modules/ROOT/pages/algorithms.adoc` ("Algorithms and performance") and add it to
    `docs/modules/ROOT/nav.adoc` after `detectors.adoc`. Explain every implemented algorithm: identity matching (predicate
    matrix pass, key extractor linear and hash paths), how removes, inserts, moves and updates are derived per detector
    family from `oldToNew`/`newToOld`, the sequential merge for insert positions, the order-statistic sequence
    (array list for small N, treap for large N) used to replay moves, duplicate-identity behaviour and the fallback, the
    size-based strategy with the measured thresholds, complexity table per detector and variant, and guidance on which
    constructor to use. Include Mermaid diagrams (pipeline, matching, move replay) and a worked example per family.
  - [x] Task 12.2. Cross-link from `detectors.adoc`, `index.adoc` and `reference.adoc`; keep the page structure consistent
    with existing pages (page attributes, description).
- [x] Task 13. Reference docs, release notes and project guidance — detectors/examples/whats-new, CHANGELOG Unreleased, README Performance section, CLAUDE.md Architecture updated. Docs state real limits (predicate n*m, sequential duplicate fallback costs more comparisons). Antora/Mermaid validation deferred to Task 14.4.
  - [x] Task 13.1. Update `detectors.adoc`, `reference.adoc` and `examples.adoc` for the new key-extractor constructors
    (when to use them, the consistency requirement between key and identity comparator, null-key behaviour) with an example.
  - [x] Task 13.2. Update `whats-new.adoc`, `CHANGELOG.md` (`## [Unreleased]` section: Added key-extractor constructors,
    Changed internal algorithms and performance) and `README.md` where it describes features.
  - [x] Task 13.3. Update `CLAUDE.md` Architecture section so it describes the engine design (hook-driven vs matching
    engines, `createEngine()`, matchers, movable sequences, thresholds) instead of the old fixed-pipeline-only description.

### Group 7: final verification (Parallelizable: yes, single task)

Depends on Group 6.

- [x] Task 14. Gates and review
  - [x] Task 14.1. Run the whole test suite and coverage via the `iru-gate-runner` agent (`mvn clean jacoco:prepare-agent
    install jacoco:report javadoc:jar source:jar -P '!build-extras'` per `CLAUDE.md`); confirm all pre-existing tests pass
    unmodified apart from the additions, and coverage of the new classes is at least 80%.
  - [x] Task 14.2. Run the site quality build (`mvn site -Djacoco.skip -DskipTests -P '!build-extras'`) and fix Checkstyle,
    PMD, SpotBugs and Javadoc findings in new or modified code (including the `src/jmh/java` tree if the reports include it).
  - [x] Task 14.3. Check license headers on every new file (`iru-check-license`) and that no secrets were introduced
    (`iru-check-security`).
  - [x] Task 14.4. Build the Antora site (`cd docs && npm ci && npx antora antora-playbook.yml && npx pagefind --site
    build/site`) and validate Mermaid diagrams (`npm i --no-save mermaid@11 jsdom@31 puppeteer@25 && npm run
    validate:mermaid`); confirm the new page renders and is searchable.
  - [x] Task 14.5. Re-read the diff for public/protected API changes (only the new constructors and nothing removed or
    altered); confirm the default (non-`benchmarks`) build and published artifact have no new dependencies.
