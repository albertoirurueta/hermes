# Implementation plan: Fail release builds that depend on SNAPSHOT versions

## Task summary

Add `maven-enforcer-plugin` to the build so that a release version (one without `-SNAPSHOT`) cannot be built while any
of its dependencies is a SNAPSHOT. Development builds keep working with SNAPSHOT dependencies. The change is
preventive: no dependency is a SNAPSHOT today.

Source: GitHub issue #27 (https://github.com/albertoirurueta/hermes/issues/27)
Base branch: develop
Evidence: cli; target: pr
Open clarifications: none

Choices made on the user's behalf (challenge them in review):

- **The plugin goes first in `<build><plugins>`.** Both it and `groovy-maven-plugin` run in the `validate` phase, in
  POM order, so a rejected release build stops before `build-info.properties` is regenerated.
- **Every dependency scope and transitive dependencies are checked** (the rule's defaults), so a test-scoped SNAPSHOT
  also blocks a release.
- **No workflow changes.** The CI `install` and `deploy` commands already run the `validate` phase.
- **`whats-new.adoc` is not changed.** The rule does not affect library users, the ticket does not ask for it, and the
  page has no unreleased section.
- **No JUnit test.** The behaviour belongs to the Maven build, so it is verified by running Maven on scratch copies.

## Acceptance criteria coverage

| # | Criterion | Verification method | Covered by tasks | Evidence |
|---|---|---|---|---|
| 1 | "With the current `-SNAPSHOT` project version, the build passes, even with a SNAPSHOT dependency." | `mvn validate` on scratch copies, with and without a SNAPSHOT dependency; full `mvn clean install` on the project | Task 1, Task 3.1, Task 3.2 | cli |
| 2 | "With the project version set to `1.5.0` and a SNAPSHOT dependency, the build fails and names that dependency." | `mvn validate` on scratch copies (direct, test-scoped and transitive SNAPSHOT): non-zero exit and the dependency in the output | Task 1, Task 3.1 | cli |
| 3 | "With the project version set to `1.5.0` and only released dependencies, the build passes." | `mvn validate` on a scratch copy | Task 1, Task 3.1 | cli |
| 4 | "`CHANGELOG.md` and `CLAUDE.md` mention the rule." | `grep -n enforcer CHANGELOG.md CLAUDE.md` | Task 2, Task 3.3 | none |

## Current code state

- `pom.xml`: single-module Maven build, version `1.5.0-SNAPSHOT`, two-space indentation. The default `<build><plugins>`
  follows the `<!-- default profile -->` comment and starts with `<!-- unit tests plugins -->`. There is no enforcer
  plugin. All four dependencies are released and test-scoped; the `benchmarks` profile adds two released JMH ones.
- `groovy-maven-plugin` runs in `validate` and rewrites the git-ignored `build-info.properties`.
- `.github/scripts/sync_versions.py` only rewrites the `<version>` that follows `<artifactId>hermes</artifactId>`, so
  the new plugin does not interfere with it.
- `CHANGELOG.md`: `## [Unreleased]` is empty.
- `CLAUDE.md`: the `BuildInfo` paragraph closes `## Architecture` and is the only text about POM plugins.
- Trial already done in a scratch copy with the snippet below (Maven 3.9.16, plugin 3.7.0, the latest release): every
  case in Task 3.1 gave the expected result.
- Precedent: albertoirurueta/irurueta-numerical#74 uses the same configuration.

## Implementation steps

### Group 1 — `Parallelizable: yes`

- [x] Task 1. Add `maven-enforcer-plugin` to `pom.xml` — implemented in pom.xml; `mvn clean test` passed (302 tests, `RequireReleaseDeps` passed). No tests added; coverage and Java quality analysis not applicable (no Java changes).
  - [x] Task 1.1. Insert this as the first entry of the default `<build><plugins>`, before `<!-- unit tests plugins -->`:
    ```xml
      <!-- fails the build of a release version that depends on SNAPSHOT versions -->
      <plugin>
        <groupId>org.apache.maven.plugins</groupId>
        <artifactId>maven-enforcer-plugin</artifactId>
        <version>3.7.0</version>
        <executions>
          <execution>
            <id>enforce-release-dependencies</id>
            <goals>
              <goal>enforce</goal>
            </goals>
            <configuration>
              <rules>
                <requireReleaseDeps>
                  <onlyWhenRelease>true</onlyWhenRelease>
                  <message>A release version must not depend on SNAPSHOT versions.</message>
                </requireReleaseDeps>
              </rules>
            </configuration>
          </execution>
        </executions>
      </plugin>
    ```
- [x] Task 2. Document the rule — `CHANGELOG.md` and `CLAUDE.md` updated (documentation only, no tests); group validation passed.
  - [x] Task 2.1. `CHANGELOG.md`: under `## [Unreleased]`, add a `### Changed` section with one bullet: the build of a
    release version now fails if it depends on SNAPSHOT versions (`maven-enforcer-plugin`) (#27)
  - [x] Task 2.2. `CLAUDE.md`: after the `BuildInfo` paragraph, add a short paragraph: `maven-enforcer-plugin`
    (`requireReleaseDeps`, `validate` phase) fails the build when the project version is a release and any dependency,
    in any scope and including transitive ones, is a SNAPSHOT; `-SNAPSHOT` builds are not affected; replace SNAPSHOT
    dependencies with released versions before a release

### Group 2 — `Parallelizable: no — verifies the result of Group 1`

- [x] Task 3. Verify the change — verification only, no files changed. All six scratch cases gave the expected result; CI build passed (302 tests, 96.56% line coverage, `RequireReleaseDeps passed`); only `CHANGELOG.md`, `CLAUDE.md` and `pom.xml` are modified. No Java changes, so license, Javadoc and quality checks did not apply.
  - [x] Task 3.1. Run `mvn -B -ntp validate` on scratch copies of the edited `pom.xml`, outside the repository and
    never changing the project's own version. Use a throwaway local repository
    (`-Dmaven.repo.local=<scratch>/repo -Dmaven.repo.local.tail=$HOME/.m2/repository`) holding two dummy artifacts:
    `probe:snap:1.0-SNAPSHOT`, and `probe:rel:1.0`, which depends on it. Give each case its own directory and, once
    the dummies are installed, run the cases at the same time:

    | Project version | Added dependency | Expected |
    |---|---|---|
    | `1.5.0-SNAPSHOT` | none | passes |
    | `1.5.0-SNAPSHOT` | `probe:snap` | passes |
    | `1.5.0` | none | passes |
    | `1.5.0` | `probe:snap`, compile scope | fails, names `probe:snap:jar:1.0-SNAPSHOT` |
    | `1.5.0` | `probe:snap`, test scope | fails, names `probe:snap:jar:1.0-SNAPSHOT` |
    | `1.5.0` | `probe:rel` (transitive SNAPSHOT) | fails, names `probe:snap:jar:1.0-SNAPSHOT` |
  - [x] Task 3.2. Through the `iru-gate-runner` agent, run the CI build on the project:
    `mvn clean jacoco:prepare-agent install jacoco:report javadoc:jar source:jar -P '!build-extras'`; expect success,
    the full test suite passing, and `RequireReleaseDeps passed` in the output
  - [x] Task 3.3. Run `grep -n enforcer CHANGELOG.md CLAUDE.md` and check `git diff --stat`: only `pom.xml`,
    `CHANGELOG.md` and `CLAUDE.md` change, besides the plan files
