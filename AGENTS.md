# AGENTS.md

Guidance for coding agents working on KRis, a Kotlin library to import and export
citations in the [RIS format](https://en.wikipedia.org/wiki/RIS_(file_format)), usable from Kotlin and Java.

## Project layout

| Path | Content |
|------|---------|
| `subprojects/kris-core` | Domain (`RisRecord`, `RisTag`, `RisType`), import (`RisRecordAssembler`, `RisImport`), export, `KRis`, extensions |
| `subprojects/kris-io` | IO convenience (`KRisIO`, IO extensions), unit tests and integration tests (`src/integrationTest`) |
| `subprojects/kris-guide` | Compiled code examples (Kotlin and Java) included into the guide via asciidoc tags |
| `docs/guide` | Asciidoctor guide (`usage_from_kotlin.adoc`, `usage_from_java.adoc`) |
| `gradle-plugins` | Included build with convention plugins (detekt, jacoco, sarif, publishing) |
| `*/api/*.api` | Binary compatibility dumps of the public API |
| `CHANGELOG.adoc` | Keep a Changelog format, section `[unreleased]` |

## Workflow

- Work on a feature branch named `{feat,fix,...}/<ticket number>-<very short description>`, e.g. `feat/134-graceful-import`.
- Before implementing, write a spec with the plan into `.scratch/` (e.g. `.scratch/<ticket>-<topic>-spec.md`).
  Record decisions and progress there. For longer work, keep a `.scratch/HANDOVER.md` as entry point for the next session.
  `.scratch/` is not committed to `main`.
- Principles: SOLID, KISS, YAGNI, tracer bullet. **Ask when something is unclear** instead of guessing.
- Keep the existing public API stable (Open/Closed): add new API rather than changing signatures.
  Unreleased API (added on the current branch) may still change.

## Strict TDD micro cycles, one commit per phase

1. **RED**: a failing test. If the first RED fails because it does not compile (test of a not yet existing function),
   a second RED commit must follow that compiles but still fails (e.g. a stub).
2. **GREEN**: the minimal change that makes the test pass.
3. **REFACTOR**: zero, one or several commits, tests stay green.

- If behavior already exists and no real RED is possible, commit a pinning test as `test:` and prove its
  effectiveness by mutation: break the production code temporarily, the test must fail, then revert.
- Verify that a RED fails for the expected reason (e.g. not a mocking or setup error).

Commit messages: `<type>: [#<ticket>] <phase> - <description>`, e.g.

```
test: [#134] RED - processWithProblems reports invalid reference type (compile)
test: [#134] RED - processWithProblems reports invalid reference type
feat: [#134] GREEN - processWithProblems reports invalid reference type
refactor: [#134] Delegate import problems to a strategy
docs: [#134] Update changelog
```

Types: `test`, `feat`, `fix`, `refactor`, `docs`, `chore`.

## Build and verification

- `./gradlew check` runs compilation, unit tests, integration tests (`kris-io`), detekt, jacoco and `apiCheck`.
  Commit only after `BUILD SUCCESSFUL`. Do not rely on a filtered output that merely shows test counts:
  they may be stale results of an earlier run.
- `./gradlew :kris-io:integrationTest` runs the integration tests only.
- `./gradlew :guide:asciidoctor` builds the guide. Check `docs/guide/build/docs/asciidoc/index.html`
  for `Unresolved directive` (broken includes).
- **Public API changes:** run `./gradlew apiDump` (or `:<module>:apiDump`) and commit the updated `api/*.api` files.
  Run `apiDump` and `check` in **separate** Gradle invocations (combined, Gradle fails with an implicit dependency error).
- New or updated dependencies require updated `gradle/verification-metadata.xml` (`just write-verification-metadata`).
- detekt (`config/detekt.yml`): max line length 150, `TooManyFunctions` below 11 per class and per file,
  `ReturnCount` at most 2. Prefer small top-level private functions over suppressions.
- If Gradle reports `Could not read entry … from cache executionHistory.bin`, run `./gradlew --stop` and delete the
  affected `.gradle/<version>/executionHistory` directory (git-ignored, regenerated).

## Conventions and pitfalls

- `explicitApi()` is enabled: public declarations need explicit visibility.
- Java interoperability matters: use `@JvmStatic`/`@JvmOverloads` where Java callers need them,
  prefer plain classes with getters over sealed/`Result` types in public API, and cover new API with a Java test
  (`kris-core/src/test/java/.../usage/KRisUsageTest.java`).
- Public serializable types declare `private companion object { private const val serialVersionUID: Long = 1L }`
  (Kotlin places the field into the class, no `@JvmStatic` needed).
- mockk cannot spy JDK classes (module access). Use small subclasses instead (e.g. a close-tracking `StringReader`).
- **Invisible characters:** editing tools may turn escape sequences like `"\uFEFF"` into the literal (invisible)
  character. After such edits, check with `grep -rlP '\x{FEFF}' subprojects docs`.
- Keep guide examples in `kris-guide` compiling. They are included by tag (`// tag::name[]`) into the asciidoc pages.
- Update `CHANGELOG.adoc` (`[unreleased]`, sections Added/Changed/Fixed/...) with `{url-issues}<nr>[#<nr>]` references
  for user-visible changes.

## Versioning and release

- Versions are computed by reckon (`settings.gradle.kts`). The scope defaults to `patch`.
  A `minor`/`major` release needs a commit message starting with `minor:`/`major:` since the last tag,
  or `-Preckon.scope=minor` at release time.
- Pull requests are squash-merged. PR descriptions: English, plain language, terse.
