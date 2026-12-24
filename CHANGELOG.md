# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed

- The build of a release version now fails if it depends on SNAPSHOT versions (`maven-enforcer-plugin`) (#27).

## [1.4.1] - 2026-12-11

### Changed

- Argument validation errors now name the required arguments (for example `itemComparator is required`) in the
  `IllegalArgumentException` message of detectors and item change classes.
- `BuildInfo` is now a `final` class.
- Internal cleanup of the sequential detectors with no change in reported results.

## [1.4.0] - 2026-11-30

### Added

- Constructors on all six detectors that accept an identity key extractor (`Function<? super T, ?>`) and enable
  hash-based O(n + m) matching. The key must be consistent with the identity comparator.
- Antora page "Algorithms and Performance" and JMH benchmarks (non-default `benchmarks` Maven profile, not shipped).

### Changed

- Internal algorithms rewritten for performance: single-pass identity matching, no positional array shifting, and an
  order-statistic tree for sequential move replay (O(N log N)). Returned changes, order and positions are unchanged.
- Comparator-based detectors perform fewer identity comparisons but remain O(n * m) on large unchanged input.
  Sequential detection with duplicate identities falls back to the original algorithm and can perform more
  comparisons than before.
- Checkstyle, PMD and SpotBugs findings cleared with no behavior change. Command-line `mvn checkstyle:check` and
  `spotbugs:check` now use the project rules (`checkstyle.xml`, `spotbugs-exclude.xml`) like the site reports.

## [1.3.1] - 2026-11-12

### Changed

- Minimum required Java version raised from 17 to 21.
- Test dependencies updated (JUnit Jupiter 5.13.4, Mockito 5.19.0); still no runtime dependencies.
- Build and quality plugins updated, and SonarCloud scanner plugin added.
- Documentation site: Pagefind search, validated Mermaid diagrams, class/source/Javadoc reference tables, and
  improved page descriptions.

## [1.3.0] - 2026-06-29

### Added

- Antora documentation site, published to GitHub Pages alongside the Maven site report.
- SonarCloud analysis wired into the `develop` and release CI builds.

## [1.2.0] - 2025-09-17

### Changed

- Maven build and CI workflow updates (build plugins, GitHub Actions).

## [1.1.0] - 2025-09-14

### Changed

- Javadoc refinements.

## [1.0.0] - 2025-05-14

### Added

- Initial release: detect inserted, removed, updated, and (for lists) moved items between two versions of a
  collection.
- Collection detectors (`CollectionItemChangeDetector`, `ComparableCollectionItemChangeDetector`) for
  position-independent collections.
- List detectors with snapshot positions (`ListItemChangeDetector`, `ComparableListItemChangeDetector`), where
  reported indices refer to the original old/new list.
- List detectors with sequential edit positions (`SequentialListItemChangeDetector`,
  `ComparableSequentialListItemChangeDetector`), where reported indices assume changes are applied one after
  another.
- `ComparableItem` interface for item types that implement identity and content equality themselves, as an
  alternative to supplying custom `ItemComparator`/`ItemContentComparator` instances.

[Unreleased]: https://github.com/albertoirurueta/hermes/compare/1.4.1...HEAD
[1.4.1]: https://github.com/albertoirurueta/hermes/compare/1.4.0...1.4.1
[1.4.0]: https://github.com/albertoirurueta/hermes/compare/1.3.1...1.4.0
[1.3.1]: https://github.com/albertoirurueta/hermes/compare/1.3.0...1.3.1
[1.3.0]: https://github.com/albertoirurueta/hermes/compare/1.2.0...1.3.0
[1.2.0]: https://github.com/albertoirurueta/hermes/compare/1.1.0...1.2.0
[1.1.0]: https://github.com/albertoirurueta/hermes/compare/1.0.0...1.1.0
[1.0.0]: https://github.com/albertoirurueta/hermes/releases/tag/1.0.0
