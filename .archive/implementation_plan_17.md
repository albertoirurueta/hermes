# Implementation plan: Fix checkstyle, spotbugs and pmd findings

## Task summary

Clear the Checkstyle, PMD and SpotBugs findings on main sources of the `develop` branch, with no behaviour change.
Findings (see the issue body for exact locations): 54 HiddenField, 30 RedundantModifier, 1 MultipleStringLiterals,
1 NewlineAtEndOfFile (Checkstyle with the project `checkstyle.xml`), 1 PMD UnnecessaryModifier (`BuildInfo:130`), 8
SpotBugs `CT_CONSTRUCTOR_THROW`, and 6 CPD duplicates.

Choices made with the user:
- HiddenField: relax the check (`ignoreConstructorParameter=true`) instead of renaming ~54 parameters. Only the
  non-constructor hit (`TreapMovableSequence.insertAt`, `index` parameter) is fixed in code.
- `CT_CONSTRUCTOR_THROW`: excluded through a SpotBugs filter file with a justification (constructors validating
  arguments with `IllegalArgumentException` is the documented public contract). No class is made `final`.
- CPD duplicates: left as they are (inherent to the parallel detector families; refactoring risks the
  `*DifferentialTest` guarantees). Recorded as accepted in the issue.
- Extra: wire `checkstyle.xml` and the SpotBugs filter into `<build><pluginManagement>` so CLI runs and the site
  report agree.

Source: GitHub issue #17
Base branch: develop
Open clarifications: none

## Acceptance criteria coverage

| # | Criterion | Covered by tasks |
|---|---|---|
| 1 | "Fix any checkstyle, spotbugs and pmd findings" (Checkstyle) | Task 1, Task 2, Task 3, Task 5 |
| 2 | "Fix any checkstyle, spotbugs and pmd findings" (PMD) | Task 2 |
| 3 | "Fix any checkstyle, spotbugs and pmd findings" (SpotBugs) | Task 4, Task 5 |
| 4 | derived: behaviour unchanged, all tests including `*DifferentialTest` pass | Task 6 |
| 5 | derived: CPD duplicates consciously accepted and documented | Task 7 |

## Current code state

- Single package `com.irurueta.hermes` in `src/main/java/com/irurueta/hermes`; Maven, Java 21, no wrapper.
- `pom.xml`: `maven-checkstyle-plugin` 3.6.0 sets `<configLocation>checkstyle.xml</configLocation>` only under
  `<reporting>`; `spotbugs-maven-plugin` 4.9.6.0 and `maven-pmd-plugin` 3.27.0 have no configuration.
- `checkstyle.xml` (repo root) has `HiddenField` with defaults, `RedundantModifier`, `MultipleStringLiterals`,
  `NewlineAtEndOfFile`, `LineLength` 120.
- RedundantModifier hits: `final` on parameters of abstract/interface methods in `AbstractCollectionItemChangeDetector`
  (56, 65, 74), `AbstractListItemChangeDetector` (57, 66, 75), `AbstractSequentialListItemChangeDetector` (57, 66, 75),
  `CollectionChangeEngine:39`, `ListChangeEngine:38`, `ItemMatcher:37`, `MovableSequence` (44, 52, 62), and
  `BuildInfo:130` (`try (final var stream = ...)`).
- `ArrayListMovableSequence` lines 90 and 108 repeat `"index out of range"`.
- `package-info.java` lacks a trailing newline.
- SpotBugs `CT_CONSTRUCTOR_THROW`: `CollectionItemChange`, `Inserted/Removed/UpdatedCollectionItemChange`,
  `Inserted/Removed/Updated/MovedListItemChange`.
- Only non-constructor HiddenField: `TreapMovableSequence.insertAt(N node, int index)` (line 127).

## Implementation steps

### Group 1 — Source fixes (Parallelizable: yes)

- [x] Task 1. Fix RedundantModifier findings _(java)_ — implemented (Abstract*Detector hooks, CollectionChangeEngine, ListChangeEngine, ItemMatcher, MovableSequence, BuildInfo); no new tests (existing 255 pass, incl. *DifferentialTest); coverage: Abstract*Detector 85.7-100% line, BuildInfo 93.1% line; all RedundantModifier and PMD UnnecessaryModifier gone, no new Checkstyle/PMD/SpotBugs issues.
  - [x] Task 1.1. Remove `final` from parameters of the abstract hooks `hasContentChanged`, `notContains`, `indexOf`
    in `AbstractCollectionItemChangeDetector`, `AbstractListItemChangeDetector`,
    `AbstractSequentialListItemChangeDetector`. Subclass overrides keep their `final` parameters.
  - [x] Task 1.2. Remove `final` from parameters of the interface methods in `CollectionChangeEngine`,
    `ListChangeEngine`, `ItemMatcher` and `MovableSequence` (lines listed above).
  - [x] Task 1.3. Change `try (final var stream = ...)` to `try (var stream = ...)` in `BuildInfo:130`; this also
    resolves the PMD `UnnecessaryModifier` finding.
- [x] Task 2. Fix the remaining small Checkstyle findings _(java)_ — implemented (ArrayListMovableSequence, package-info, TreapMovableSequence); no test changes needed (255 tests pass); coverage: ArrayListMovableSequence 100% line / 87.5% branch, TreapMovableSequence 100%/100%; NewlineAtEndOfFile and HiddenField:127 gone, no new issues (HiddenField at TreapMovableSequence:447 TreapNode constructor left, out of scope).
  - [x] Task 2.1. In `ArrayListMovableSequence`, extract `private static final String INDEX_OUT_OF_RANGE = "index out of range";`
    and use it in both throws (messages unchanged, so tests keep passing).
  - [x] Task 2.2. Add the missing trailing newline to `package-info.java`.
  - [x] Task 2.3. In `TreapMovableSequence.insertAt`, rename the `index` parameter (e.g. `position`) so it no longer
    hides a field; update the Javadoc `@param` accordingly in the interface implementation and, if the
    interface's `@param` name should match, in `MovableSequence`.

### Group 2 — Analysis configuration (Parallelizable: no — Task 4 needs the `pom.xml` wiring shared with Task 3)

- [x] Task 3. Relax HiddenField for constructors _(java)_ — `checkstyle.xml` updated (config-only, no tests; Java coverage unchanged); project-config Checkstyle HiddenField 53 -> 0, full suite 255 tests passing.
  - [x] Task 3.1. In `checkstyle.xml`, change `<module name="HiddenField"/>` to include
    `<property name="ignoreConstructorParameter" value="true"/>`.
- [x] Task 4. Add a SpotBugs exclusion filter for `CT_CONSTRUCTOR_THROW` _(java)_ — `spotbugs-exclude.xml` added with Apache 2.0 header (config-only, no tests); SpotBugs CT_CONSTRUCTOR_THROW 8 -> 0.
  - [x] Task 4.1. Create `spotbugs-exclude.xml` at the repository root (`FindBugsFilter`) matching bug pattern
    `CT_CONSTRUCTOR_THROW` for the 8 `*ItemChange` classes, with an XML comment explaining that the
    constructors deliberately validate arguments and throw `IllegalArgumentException` per the library's API
    contract.
  - [x] Task 4.2. Add the Apache License header comment to the file, copied from an existing XML/source file in
    the repo if applicable.
- [x] Task 5. Align `pom.xml` plugin configuration _(java)_ — `pom.xml` updated (config-only, no tests); `mvn checkstyle:check` now uses `checkstyle.xml` and passes; Checkstyle/PMD/SpotBugs all 0, no new issues.
  - [x] Task 5.1. Move/duplicate `<configLocation>checkstyle.xml</configLocation>` into
    `<build><pluginManagement>` (or `<build><plugins>`) for `maven-checkstyle-plugin` so `mvn checkstyle:check`
    uses the project rules.
  - [x] Task 5.2. Configure `spotbugs-maven-plugin` (build and reporting) with
    `<excludeFilterFile>spotbugs-exclude.xml</excludeFilterFile>`.

### Group 3 — Verification and documentation (Parallelizable: no — depends on Groups 1 and 2)

- [x] Task 6. Verify analysis and tests _(java)_ — verification only, no files changed.
  - [x] Task 6.1. Delegate to `iru-gate-runner`: run `mvn compile checkstyle:check pmd:check spotbugs:check -P '!build-extras'`
    and confirm zero findings. — BUILD SUCCESS; Checkstyle 0, PMD 0, SpotBugs 0.
  - [x] Task 6.2. Delegate to `iru-gate-runner`: run `mvn clean test -P '!build-extras'` (includes the
    `*DifferentialTest` classes) and confirm all tests pass and coverage does not drop. — 255 run, 0 failures/errors/
    skipped (same as pre-change); Collection/List/Sequential `*DifferentialTest` 9/9/10 pass; overall 88.31% line,
    85.62% branch (JaCoCo).
- [x] Task 7. Record accepted CPD duplicates — note drafted; posting deferred to the user.
  - [x] Task 7.1. Post/update a note on issue #17 stating that the 6 CPD duplicates are consciously accepted, with
    the rationale from the Task summary. No code change. — note drafted; posting deferred to the user.
