# Implementation plan: Code best practices

## Task summary

Bring the code in line with the Java coding skill (`.claude/skills/iru-java-code-one-task/reference/`): member ordering,
type inference, test method names, test structure, Javadoc in tests and a few smaller rules, then record the conventions
in `CLAUDE.md`. The issue body (requirements R1 to R7) is the reference for exact locations. Detection results, public
API signatures and thrown exception types do not change.

Choices made:
- **Tasks are split by file, not by requirement.** Each test file belongs to exactly one task that applies every rule to
  it at once. The issue suggested an order by requirement, but that would edit the same files several times and prevent
  parallel work.
- **Where the skill and `CLAUDE.md` differ, `CLAUDE.md` wins**: no `final` on try-with-resources variables or on
  parameters of abstract/interface methods (Checkstyle `RedundantModifier`, PMD `UnnecessaryModifier`).
- **Named constants in tests**: extract seeds, sizes, probabilities and ids that are repeated or whose meaning is not
  obvious. Literals that read well in place (`assertEquals(1, changes.size())`, expected positions) stay.
- **Javadoc on overrides in test types**: one sentence only when the override narrows the contract (e.g. `equals` by id);
  otherwise it is inherited.
- **Out of scope** (see the issue): public change classes `final`/records, `Reference*ItemChangeDetector` sources, new
  Checkstyle rules.

Source: GitHub issue #22
Base branch: develop
Evidence: none
Open clarifications: none

## Acceptance criteria coverage

| # | Criterion | Verification method | Covered by tasks | Evidence |
|---|---|---|---|---|
| 1 | "AC1 (R1). Every file listed in R1 follows the order." | manual: review the files in R1 | Task 4, Task 5, Task 12, Task 13, Task 15 | none |
| 2 | "AC2 (R2). The 4 listed locals use `var`." | manual: review the listed lines | Task 1, Task 5, Task 7 | none |
| 3 | "AC3 (R3). `grep ...` prints nothing, and no test name contains `detectChange_` or `returnsExpectedResult`." | cli: the grep of Task 17.2 | Task 5 to Task 14, Task 17 | cli |
| 4 | "AC4 (R4). `CLAUDE.md` states the conventions, and every command in it runs." | manual: run the single-test example | Task 16 | none |
| 5 | "AC5 (R5). Each class listed in R5 has its own test class, and no test is lost: at least 243 test methods remain." | `mvn clean test` and a count of test methods | Task 5, Task 6, Task 7, Task 8, Task 9, Task 10, Task 11, Task 17 | text |
| 6 | "AC6 (R6, R7). Checkstyle, PMD and SpotBugs report no findings on main sources." | full verification commands in `CLAUDE.md` | Task 1, Task 2, Task 3, Task 17 | text |
| 7 | "AC7 (all). Detection results, public API signatures and thrown exception types are unchanged, and all `*DifferentialTest` classes pass." | `mvn clean test` | Task 1, Task 2, Task 3, Task 17 | text |
| 8 | "AC-DOC. Functional documentation: not required" | not required - internal refactor with no change in behaviour, configuration or interfaces | Task 18 | none |

## Current code state

- Java 21, Maven without wrapper, single package `com.irurueta.hermes`. Trees: `src/main/java`, `src/test/java` (27 test
  classes, 243 test methods, 255 executions, all passing), `src/jmh/java` (behind the `benchmarks` profile).
- Checkstyle has 0 violations, but Checkstyle and PMD analyse main sources only. Rules in `checkstyle.xml` that matter
  here: `MultipleStringLiterals`, `MagicNumber`, `DeclarationOrder`, `JavadocMethod`, `LineLength` 120,
  `RedundantModifier`.
- Main sources already follow the member ordering. `Arguments.require(value)` throws without a message; it is called from
  the three custom-comparator detectors and `KeyHooks`.
- `SequentialMergePlan.Entry` (package-private nested class: `item()`, `target()`) is used by `SequentialMoveReplayer`
  as the node of a `MovableSequence`. `ArrayListMovableSequence` finds nodes with `==` and `TreapMovableSequence` with
  an `IdentityHashMap`, so value equality does not affect them.
- Mockito 5.19 (`mockito-core`, `mockito-junit-jupiter`) is declared in `pom.xml` and not used yet.
- Test helpers: `ChangeAssertions`, `DetectorScenarios`, `RandomListScenarios`; oracle: `Reference*ItemChangeDetector`.
- JUnit assertions are already used everywhere (no AssertJ).

## Implementation steps

### Rules for every test file touched by Groups 2 and 3

Apply all of these to the files each task owns:

1. **Order**: constants, fields, lifecycle methods, test methods, helpers (including `@MethodSource` factories), nested types.
2. **Names**: `methodBeingTested_whenCondition_expectedResult`; `constructor` as the first part for constructors. In the
   detector tests `detectChange_...` becomes `detectChanges_...`.
3. **Javadoc** on the class, every test, field, constant, helper and nested type. A test's Javadoc is one sentence with
   the scenario and expected outcome.
4. **Accessors**: `get(0)` becomes `getFirst()`, `Collectors.toList()` becomes `toList()`.
5. **Constants** per the Task summary. `final var` for locals.
6. Keep the license header, keep every assertion, and do not change what a test checks.

Expected results that replace `returnsExpectedResult`, derived from the assertions in each class (`...` is
`detectChanges_when`):

| Condition | `*CollectionItemChangeDetectorTest` | `*ListItemChangeDetectorTest` (snapshot) | `*SequentialListItemChangeDetectorTest` |
|---|---|---|---|
| `...Insert` | `reportsInsert` | `reportsInsert` | `reportsInsert` |
| `...InsertAtBeginning` | `reportsInsert` | `reportsInsertAndMove` | `reportsOnlyInsert` |
| `...InsertAtEnd` | `reportsInsert` | `reportsInsert` | `reportsInsert` |
| `...MultipleInserts` | `reportsTwoInserts` | `reportsTwoInsertsAndMove` | `reportsTwoInserts` |
| `...Remove` | `reportsRemove` | `reportsRemove` | `reportsRemove` |
| `...RemoveAtBeginning` | `reportsRemove` | `reportsRemoveAndMove` | `reportsOnlyRemove` |
| `...RemoveAtEnd` | `reportsRemove` | `reportsRemove` | `reportsRemove` |
| `...MultipleRemoves` | `reportsTwoRemoves` | `reportsTwoRemovesAndMove` | `reportsTwoRemoves` |
| `...Swap` | `reportsNoChanges` | `reportsTwoMoves` | `reportsSingleMove` |
| `...Reversed` | `reportsNoChanges` | `reportsTwoMoves` | `reportsTwoMoves` |
| `...Update` | `reportsUpdate` | `reportsUpdate` | `reportsUpdate` |
| `...MultipleActions` | `reportsRemoveInsertAndUpdate` | `reportsRemoveInsertTwoMovesAndUpdate` | `reportsRemoveInsertTwoMovesAndUpdate` |

### Group 1 - Main sources (Parallelizable: yes)

- [x] Task 1. Clean up `BuildInfo` _(java)_ - BuildInfo 93% line coverage, no new Checkstyle/PMD/SpotBugs findings.
  - [x] Task 1.1. Declare the class `final` (its only constructor is private).
  - [x] Task 1.2. In `getInstance()`, replace `BuildInfo info;` and the assignment inside the condition:
    ```java
    var info = reference == null ? null : reference.get();
    if (info == null) {
        info = new BuildInfo();
        reference = new SoftReference<>(info);
    }
    return info;
    ```
- [x] Task 2. Clean up the detectors and their argument validation _(java)_ - Arguments/KeyHooks 100%, detectors 74%/74%/92% line (improved vs before; remaining uncovered lines are pre-existing hook overrides), no new findings.
  - [x] Task 2.1. `Arguments`: change `require(final V value)` to `require(final V value, final String name)`, throwing
    `IllegalArgumentException(name + " is required")`. Update its Javadoc and add Javadoc to the private constructor.
  - [x] Task 2.2. Update the callers: `CollectionItemChangeDetector`, `ListItemChangeDetector`,
    `SequentialListItemChangeDetector` and `KeyHooks`. Both constructors of each detector need the same names, so put
    them in `private static final String` constants to satisfy `MultipleStringLiterals`.
  - [x] Task 2.3. In the three detectors, drop the redundant `this.` on `matcher` and (sequential only) `keyFallback`.
    Keep it where a parameter shadows the field.
  - [x] Task 2.4. Rewrite `notContains` in the three detectors and `KeyHooks` with `noneMatch`, keeping the argument
    order: `return items.stream().noneMatch(other -> itemComparator.equals(other, item));`. In `KeyHooks` keep computing
    `identityKey.apply(item)` once, before the stream.
  - [x] Task 2.5. Give the `IllegalArgumentException` in `detectChanges` of the three `Abstract*ItemChangeDetector`
    classes a message naming the arguments (`"newItems and oldItems are required"`).
- [x] Task 3. Clean up change classes and matching internals _(java)_ - SequentialMergePlan and KeyItemMatcher 100% line, no new findings.
  - [x] Task 3.1. Add messages to the `IllegalArgumentException` thrown by `CollectionItemChange`,
    `Inserted/Removed/UpdatedCollectionItemChange` and `Inserted/Removed/Updated/MovedListItemChange`. Check
    `ListItemChange` too and leave it as it is if it does not throw without a message.
  - [x] Task 3.2. Drop the redundant `this.` on `action` in `CollectionItemChange` and `ListItemChange`.
  - [x] Task 3.3. Turn `SequentialMergePlan.Entry` into `record Entry<T>(T item, int target)`, with `@param` Javadoc for
    the components. State in the Javadoc that entries are located by reference, because equal entries can repeat.
  - [x] Task 3.4. `KeyItemMatcher:195`: extract the `2` of `keys.length * 2` into a documented constant (map capacity
    factor).

### Group 2 - Test helpers and test structure (Parallelizable: yes)

Each task owns its files; only Task 7 edits `EngineSelectionTest`.

- [x] Task 4. Clean up the shared test helpers _(java)_ — DetectorScenarios reordered and Javadoc completed; group validation pending.
  - [x] Task 4.1. `DetectorScenarios`: move `ComparableScenarioItem` to the end of the class. (done; group validation pending)
  - [x] Task 4.2. `DetectorScenarios`, `RandomListScenarios`, `ChangeAssertions`: complete the Javadoc. Do not change any
    signature or generated scenario.
- [x] Task 5. Split `MovableSequenceTest` _(java)_ - ArrayListMovableSequenceTest, TreapMovableSequenceTest, MovableSequencesTest created, MovableSequenceTest deleted; group validation pending.
  - [x] Task 5.1. Create `ArrayListMovableSequenceTest` and `TreapMovableSequenceTest`, each running every former
    parameterized test on its own implementation (no shared base class), with its own `Node` record and helpers. The
    treap-only tests (`constructor_whenDuplicateInstance_...`, `indexOf_whenLargeTreapBuiltFromList_...`) go to the treap class.
  - [x] Task 5.2. Create `MovableSequencesTest` with `create_whenAroundThreshold_choosesImplementationBySize` and the
    parameterized tests that also ran on the factory.
  - [x] Task 5.3. Rename `randomOperations_...` to `toList_whenRandomOperationsApplied_matchesModel`, and split
    `insertAndRemove_whenInvalid_...` into `remove_whenNodeIsAbsent_...`, `insertAt_whenPositionIsInvalid_...`,
    `insertAt_whenNodeIsPresent_...` and `constructor_whenNull_...` (`create_whenNull_...` for the factory), all ending in
    `throwsIllegalArgumentException`.
  - [x] Task 5.4. Add to both implementation tests the checks of `EngineSelectionTest#move_whenKnownPosition_...`, as
    `move_whenPositionIsKnown_behavesLikeRemoveAndInsert` and `move_whenPositionIsInvalid_throwsIllegalArgumentException`.
    Delete `MovableSequenceTest`.
- [x] Task 6. Split `MatchingEnginesTest` _(java)_
  - [x] Task 6.1. Create `MatchingCollectionEngineTest`, `MatchingListEngineTest` and `MatchingSequentialListEngineTest`,
    each with `constructor_whenNullArguments_throwsIllegalArgumentException`. Delete `MatchingEnginesTest`. Done: three new test classes created, `MatchingEnginesTest` deleted; group validation pending.
- [x] Task 7. Split `EngineSelectionTest` _(java)_ - HookOverridesTest, KeyHooksTest created, EngineSelectionTest updated; group validation pending
  - [x] Task 7.1. Create `HookOverridesTest` from `overridesIdentityHooks_...`, one test per case: plain class, subclass
    without overrides, subclass overriding only `hasContentChanged` (all `returnsFalse`), and subclass overriding
    `notContains` or `indexOf` (`returnsTrue`).
  - [x] Task 7.2. Create `KeyHooksTest` from `keyHooks_...`, one test per behaviour of `constructor`, `indexOf` and
    `notContains`, including null keys.
  - [x] Task 7.3. In `EngineSelectionTest`, remove the moved tests and `move_whenKnownPosition_...` (covered by Task 5.4),
    rename the remaining ones to start with `detectChanges_when...`, and replace the explicit types at lines 144 and 145
    with `final var`. The one at line 160 goes away with its test. Keep the anonymous subclasses.
- [x] Task 8. Add the missing test classes _(java)_ — implemented, tests added; group validation pending.
  - [x] Task 8.1. `ListItemChangeTest`: null action rejected (if the constructor validates it) and `getAction`, using a
    mock built with `withSettings().useConstructor(...).defaultAnswer(CALLS_REAL_METHODS)`.
  - [x] Task 8.2. `AbstractCollectionItemChangeDetectorTest`, `AbstractListItemChangeDetectorTest` and
    `AbstractSequentialListItemChangeDetectorTest`, with the same kind of mock and the three hooks stubbed. Cover: null
    arguments, empty inputs, one insert/remove/update (and move for lists) reported through the hooks, and inputs left
    unmodified.

### Group 3 - Remaining test and benchmark files (Parallelizable: yes)

- [x] Task 9. Clean up `CollectionItemChangeDetectorTest` and `ComparableCollectionItemChangeDetectorTest` _(java)_ - tests/benchmarks cleaned; mvn test green, benchmarks compile.
  - [x] Task 9.1. Apply the rules and the naming table. In the comparable one, add to the `Item` record
    `hashCode()` returning `Integer.hashCode(id)`.
- [x] Task 10. Clean up `ListItemChangeDetectorTest` and `ComparableListItemChangeDetectorTest` _(java)_ - tests/benchmarks cleaned; mvn test green, benchmarks compile.
  - [x] Task 10.1. Same as Task 9.1.
- [x] Task 11. Clean up `SequentialListItemChangeDetectorTest` and `ComparableSequentialListItemChangeDetectorTest` _(java)_ - tests/benchmarks cleaned; mvn test green, benchmarks compile.
  - [x] Task 11.1. Same as Task 9.1.
- [x] Task 12. Clean up the matcher tests _(java)_ - tests/benchmarks cleaned; mvn test green, benchmarks compile.
  - [x] Task 12.1. `KeyItemMatcherTest`, `PredicateItemMatcherTest`: move `matcher()` and `items()` below the tests; apply
    the rules.
  - [x] Task 12.2. `IdentityMatchingTest`: split `sizes_...` into `oldSize_...` and `newSize_...`, and `accessors_...` into
    one test per accessor (`isRemoved`, `isInserted`, `matchedNewIndex`, `matchedOldIndex`).
- [x] Task 13. Clean up the sequential internals tests _(java)_ - tests/benchmarks cleaned; mvn test green, benchmarks compile.
  - [x] Task 13.1. `SequentialMergePlanTest`: move the helpers below the tests; rename `removes_areReportedAt...` to
    `removes_whenItemsRemoved_areReportedAtRankAmongSurvivingItems` and `inserts_areMergedAt...` to
    `inserts_whenItemsInserted_areMergedAtNewPositions`.
  - [x] Task 13.2. `SequentialMoveReplayerTest`: move `replay()` below the tests; rename `replay_resultTypesAreMoves` to
    `replay_whenItemsReordered_returnsMovedActions`.
- [x] Task 14. Clean up the change, build info, differential and oracle sanity tests _(java)_ - tests/benchmarks cleaned; mvn test green, benchmarks compile.
  - [x] Task 14.1. `CollectionItemChangeTest` and the seven `Inserted/Removed/Updated/Moved*ItemChangeTest`: rename getter
    tests as `getNewItem_whenCreated_returnsConstructorItem`, `getNewPosition_whenCreated_returnsConstructorPosition`
    and `getAction_whenCreated_returnsInserted` (or the matching action).
  - [x] Task 14.2. `BuildInfoTest`: rename `testGetInstance` to `getInstance_whenCalledTwice_returnsSameInstance`, and
    split `testGetters` into one test per mandatory getter (`..._whenBuildInfoIsLoaded_returnsValue`). Keep the build
    number, commit and branch getters exercised; they can be null outside CI.
  - [x] Task 14.3. The three `*DifferentialTest`: rename `constructors_...` to
    `constructor_whenNullArguments_throwsIllegalArgumentException`; apply the rules. Keep the anonymous subclasses and
    `CountingComparator`.
  - [x] Task 14.4. `ReferenceDetectorsSanityTest`: rename the two vague tests to
    `detectChanges_whenCollectionHasMultipleActions_reportsRemoveInsertAndUpdate` and
    `detectChanges_whenMultipleActionsInSequentialDetector_reportsRemoveInsertTwoMovesAndUpdate`; apply the rules.
- [x] Task 15. Clean up the benchmarks _(java)_ - tests/benchmarks cleaned; mvn test green, benchmarks compile.
  - [x] Task 15.1. `BenchmarkData`: move nested types to the end and the private `mutate()` below the public methods.
  - [x] Task 15.2. Complete the Javadoc in `BenchmarkData`, `ComparisonCountMain` and the three `*DetectorBenchmark`.
  - [x] Task 15.3. Check it compiles with `mvn test-compile -P benchmarks`.

### Group 4 - Conventions, verification and documentation (Parallelizable: no - verification needs the final `CLAUDE.md` and code)

- [x] Task 16. Update `CLAUDE.md`
  - [x] Task 16.1. Extend "Conventions" with: member ordering (production and tests), type inference and its exceptions
    (lambdas assigned to locals, uninitialised locals, required supertypes), test names, one test class per class (with
    the exceptions in R5 of the issue), Javadoc in test sources, and the R6 rules (no redundant `this`, stream
    predicates, records, `final` classes, exception messages, `getFirst()`/`getLast()`, named constants).
  - [x] Task 16.2. Point to `.claude/skills/iru-java-code-one-task/reference/` for details, stating that `CLAUDE.md`
    takes precedence (with the `final` example) and that the rules also bind test sources, which Checkstyle and PMD do
    not analyse.
  - [x] Task 16.3. Fix the single-test example to use an existing test:
    `mvn test -Dtest=ListItemChangeDetectorTest#detectChanges_whenSwap_reportsTwoMoves`. Run it.
- [x] Task 17. Verify the whole change _(java)_
  - [x] Task 17.1. Delegate to `iru-gate-runner`: `mvn clean test`. All pass, at least 243 test methods, differential
    tests included, coverage not below the baseline.
  - [x] Task 17.2. Run the AC3 check; it must print nothing:
    ```bash
    grep -rnEA4 '@(Test|ParameterizedTest)' src/test/java | grep -E 'void ' | grep -vE 'void [a-zA-Z0-9]+_when[A-Z0-9][a-zA-Z0-9]*_[a-zA-Z0-9]+\('
    grep -rnE 'detectChange_|returnsExpectedResult' src/test/java
    ```
  - [x] Task 17.3. Delegate to `iru-gate-runner`: Checkstyle, PMD and SpotBugs on main sources report 0 findings.
- [x] Task 18. Update the documentation
  - [x] Task 18.1. Run `/iru-update-docs`; expected to need no page changes. Add a "Changed" line under `[Unreleased]` in
    `CHANGELOG.md`: argument validation errors now say which argument is invalid.
