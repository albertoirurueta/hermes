# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Hermes is a Java 21 library that detects changes between two versions of a collection (inserted, removed, updated,
and — for lists — moved items). It compares items using two independent notions: **identity** (do two items
represent the same logical entity, e.g. same id) and **content equality** (has that entity's data changed). It has
no runtime dependencies; only JUnit 5 and Mockito are used, in test scope.

## Commands

Run all tests:

```bash
mvn clean test
```

Run a single test class:

```bash
mvn test -Dtest=ListItemChangeDetectorTest
```

Run a single test method:

```bash
mvn test -Dtest=ListItemChangeDetectorTest#detectChanges_whenSwap_reportsTwoMoves
```

Full local verification (package, coverage, javadoc/source jars, Maven site with Checkstyle/SpotBugs/PMD/JaCoCo/
Surefire reports):

```bash
mvn clean jacoco:prepare-agent install jacoco:report javadoc:jar source:jar -P '!build-extras'
mvn site -Djacoco.skip -DskipTests -P '!build-extras'
```

Generated reports land under `target/site` (`apidocs/index.html`, `jacoco/index.html`, `surefire-report.html`).

Build the Antora documentation (Antora 3.2.2, requires Node.js 20+, only needed for docs work):

```bash
cd docs
npm ci
npx antora antora-playbook.yml
npx pagefind --site build/site
```

Search uses Pagefind (UI overrides in `docs/ui-overrides/`) and only works when `build/site` is served over HTTP.
Validate Mermaid diagrams with `npm i --no-save mermaid@11 jsdom@31 puppeteer@25 && npm run validate:mermaid`.

Output goes to `docs/build/site`. Documentation pages live under `docs/modules/ROOT/pages`.

## Architecture

All source lives in a single package: `com.irurueta.hermes`. There are two parallel family trees of detectors that
share the same algorithmic shape but differ in what a "position" means and whether results are a `Collection` or an
ordered `List`:

1. **Collection detectors** (`AbstractCollectionItemChangeDetector`) — position-independent; only reports INSERTED,
   REMOVED, UPDATED. No move detection since there is no order to preserve.
2. **List detectors**, split into two positional semantics:
   - **Snapshot positions** (`AbstractListItemChangeDetector`, used by `ListItemChangeDetector` /
     `ComparableListItemChangeDetector`) — reported indices refer to the position in the old or new list as given,
     independent of the order changes are applied.
   - **Sequential edit positions** (`AbstractSequentialListItemChangeDetector`, used by
     `SequentialListItemChangeDetector` / `ComparableSequentialListItemChangeDetector`) — reported indices assume
     changes (remove, insert, move) are applied one after another to the old list, so each index reflects the list
     state *after* prior changes in the same detection run.

Each abstract base implements `detectChanges` by validating arguments, copying both inputs defensively, and delegating
to a package-private `createEngine()` (not visible to user subclasses). The engine produces the changes in a fixed
order: removes, inserts, (moves for lists), updates. There are two engine kinds per family:

- **Hook-driven engines** (`HookDrivenCollectionEngine`, `HookDrivenListEngine`, `HookDrivenSequentialListEngine`) — the
  original algorithm, driven by the three protected hooks `hasContentChanged`, `notContains`, `indexOf`. This is the
  default returned by `createEngine()`, so user subclasses that override hooks keep their exact behaviour. It is also
  the fallback of the sequential detector when old survivors contain duplicate identities.
- **Matching engines** (`MatchingCollectionEngine`, `MatchingListEngine`, `MatchingSequentialListEngine`) — optimized.
  The built-in concrete detectors override `createEngine()` with a `getClass() == X.class` guard and return a matching
  engine only for the exact built-in class.

Matching engines get an `IdentityMatching` (`oldToNew`, `newToOld`, `newFirst` arrays) from an `ItemMatcher`:
`PredicateItemMatcher` (single pass over the old by new matrix, still n*m, fewer comparisons than the original) or
`KeyItemMatcher` (identity key extractor; linear scan of precomputed keys below `StrategyThresholds.HASH_MATCHING_MIN_ITEMS`
= 16, `HashMap` first-index maps above it, O(n + m)). Sequential detection builds positions with `SequentialMergePlan`
(O(n + m) merge) and replays moves with `SequentialMoveReplayer` over a `MovableSequence` created by `MovableSequences`:
`ArrayListMovableSequence` for small lists and `TreapMovableSequence` (implicit treap, O(log N)) from
`StrategyThresholds.TREE_SEQUENCE_MIN_ITEMS` = 1024, giving O(N log N) moves.

Each concrete detector has an optional identity key extractor constructor (custom-comparator variants take
`(ItemComparator, ItemContentComparator, Function)`; `Comparable*` variants take `(Function)`). The key must be consistent
with identity; when present the identity comparator is not used (the sequential duplicate fallback then runs on
`KeyHooks`). The optimized engine is kept for subclasses unless they override `notContains` or `indexOf`
(`HookOverrides`). The results (items, positions, order) must stay identical
to the 1.4.0-SNAPSHOT reference implementations kept in test scope (`Reference*ItemChangeDetector`), verified by the
`*DifferentialTest` classes. Benchmarks live in `src/jmh/java` behind the non-default `benchmarks` Maven profile and are
not shipped.

There are two ways to supply the hooks, giving each abstract detector two concrete subclasses:

- **Custom-comparator variant** (e.g. `CollectionItemChangeDetector`, `ListItemChangeDetector`,
  `SequentialListItemChangeDetector`) — takes an `ItemComparator<T>` (identity) and an `ItemContentComparator<T>`
  (content equality) in its constructor, for arbitrary item types.
- **`ComparableItem` variant** (e.g. `ComparableCollectionItemChangeDetector`, `ComparableListItemChangeDetector`,
  `ComparableSequentialListItemChangeDetector`) — for item types `T extends ComparableItem<T>` that implement
  `equals` (identity) and `equalContent` (content equality) themselves; no constructor arguments needed.

When adding a new detector variant, follow this pattern: extend the appropriate `Abstract*Detector`, implement the
three hooks, override `createEngine()` with the exact-class guard if a matching engine applies, and add both a
custom-comparator and a `ComparableItem` concrete class if the new positional/ordering semantics warrants it.

Change results are modeled as small immutable value classes per action:
`Inserted/Removed/Updated(Collection|List)ItemChange` and, for lists only, `MovedListItemChange`. `CollectionItemChange`
and `ListItemChange` are the (non-generic) base types returned in the detection result collections/lists, exposing
just the `*ItemChangeAction` enum; callers downcast to the specific subtype to access item data and positions.

`BuildInfo` reads `build-info.properties`, generated at build time by the `groovy-maven-plugin` execution bound to
the `validate` phase in `pom.xml` (captures version, commit, branch, timestamp from CI env vars). Don't hand-edit
`src/main/resources/com/irurueta/hermes/build-info.properties` — it's regenerated on every Maven build.

`maven-enforcer-plugin` (`requireReleaseDeps`, `validate` phase) fails the build when the project version is a release
and any dependency, in any scope and including transitive ones, is a SNAPSHOT. `-SNAPSHOT` builds are not affected.
Replace SNAPSHOT dependencies with released versions before a release.

## Conventions

- Public API methods validate arguments and throw `IllegalArgumentException` on null/invalid input rather than
  using assertions or optional wrappers.
- Use `final var` for locals throughout (see any existing class for style). Exceptions enforced by Checkstyle
  (RedundantModifier) and PMD (UnnecessaryModifier): try-with-resources variables (`try (var x = ...)`) and parameters
  of abstract or interface methods omit `final`.
- Every public and protected member has Javadoc, including `@param`/`@return`/`@throws`; match this when adding
  API surface, since Checkstyle and the Javadoc plugin enforce documentation in the site build.
- Every source and test file starts with the Apache License 2.0 header (`Copyright (C) 2025 Alberto Irurueta Carro
  (alberto@irurueta.com)`), matching the license in the project root. Copy it verbatim from an existing file for any
  new file.
- Member ordering, in production and test code: constants, fields, constructors (lifecycle methods, in test
  classes), methods, and nested types last. Within each kind, order from public to private: public, protected,
  package-private, private. Overloads stay together, placed by the most visible one. In test classes, test methods go
  before helpers (including `@MethodSource` factories).
- Type inference: use `var` (`final var`) for locals, except lambdas assigned to locals, uninitialised locals and
  locals that need a specific supertype.
- Test names follow `methodBeingTested_whenCondition_expectedResult` (`constructor_when...` for constructors, e.g.
  `detectChanges_whenSwap_reportsTwoMoves`). Never group several
  classes into one test class, except in cross-cutting suites such as the `*DifferentialTest` classes. Public classes
  with behavior have their own test class; package-private ones may be covered through the classes that use them.
- Test sources carry Javadoc too: on the class, every test (one sentence with scenario and outcome), field, constant,
  helper and nested type. Checkstyle and PMD analyse main sources only, so these rules bind test sources by review.
- Other rules: no redundant `this.`, records for plain value holders,
  `final` for classes not designed for extension, messages in thrown exceptions (naming the invalid argument),
  `getFirst()`/`getLast()` and `toList()` where applicable, and named constants for repeated or non-obvious literals.
- Performance: do not use streams in code that runs once per item (detectors, hooks, matchers and engines). Use plain
  loops, with a comment saying why, even where the skill prefers stream predicates.
- Details live in `.claude/skills/iru-java-code-one-task/reference/`. Where it differs from this file, `CLAUDE.md`
  takes precedence (for example, no `final` on try-with-resources variables or on parameters of abstract methods).
