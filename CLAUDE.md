<!--
 ~ SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 ~ SPDX-License-Identifier: MIT
-->
# CLAUDE.md

Nextcloud Android **library** — the networking/SDK layer (`RemoteOperation`s and repositories against
Nextcloud/OCS APIs) consumed by the Nextcloud Android app. Mixed Java + Kotlin; new code is Kotlin.

## Read first

**[AGENTS.md](AGENTS.md) is the source of truth for adding or changing network endpoints** — package
layout, the `RemoteOperation` template, error handling, serialization, constants, and the detekt
thresholds that gate CI. Follow it for any endpoint work. Reference implementations:

- **Repository pattern ([#815](https://github.com/nextcloud/android-library/issues/815))** — preferred when
  migrating/adding a feature area: `…/resources/users/` (`UserRepository` interface with `suspend` funs →
  `UserRemoteRepository` + `UserMockRepository` in main). Old Java operations stay, marked `@Deprecated`.
- **Single `OCSRemoteOperation`** — `library/src/main/java/com/nextcloud/android/lib/resources/governance/`.

## Where things live

- Remote operations / repositories: `library/src/main/java/com/nextcloud/android/lib/resources/<feature>/`
- Wire models/enums: `…/resources/<feature>/model/`
- Shared OCS types: `com.owncloud.android.lib.ocs` — `OcsKotlinResponse<T>` / `OcsKotlin<T>` envelope,
  `ocsJson` (strict `Json`), `SEPARATOR` (`"/"`)
- Unit tests: `library/src/test/java/…` &nbsp;·&nbsp; instrumented tests: `library/src/androidTest/java/…`

## Commands

```bash
./gradlew :library:compileDebugKotlin
./gradlew :library:testDebugUnitTest --tests "com.nextcloud.android.lib.resources.governance.*"
./gradlew :library:detekt
./gradlew :library:spotlessKotlinCheck        # spotlessKotlinApply to fix
# instrumented tests for specific classes (needs emulator + test server, see Gotchas)
./gradlew :library:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.nextcloud.android.lib.resources.users.UserRemoteRepositoryIT
```

## Gotchas

- **kotlinx.serialization, not Gson.** The compiler plugin is applied in `library/build.gradle`; the
  `kotlinx-serialization-json` runtime dependency alone is not enough — both are required.
- **detekt (`library/detekt.yml`) is strict on operations:** `ReturnCount: max 2`,
  `TooGenericExceptionCaught` active (needs `@Suppress` on `run()`), `ThrowsCount: max 2`. AGENTS.md
  shows the two-return / single-catch pattern that satisfies these.
- **Line length 120** (`.editorconfig`); import ordering is disabled — don't reorder imports.
- **The git pre-commit hook runs `spotlessKotlinCheck`, `detekt` and compiles unit + androidTest sources.**
  A ktlint failure aborts the commit — run `./gradlew spotlessKotlinApply` (ktlint e.g. joins short
  expression bodies onto one line) and commit again.
- **`RemoteOperationResult.getResultData()` throws on a failed result.** In tests of failure paths assert
  `isSuccess`/`code`, never `resultData`.
- **Coroutines:** `kotlinx-coroutines-core` is an `api` dependency (repositories take a
  `CoroutineDispatcher`); unit tests use `kotlinx-coroutines-test` `runTest`, ITs use `runBlocking`.
- **Instrumented tests (`*IT`) hit a real server** configured via `NC_TEST_SERVER_*` in
  `~/.gradle/gradle.properties` (locally `http://10.0.2.2/nc`, users `user1`/`user2` must exist). Don't mock
  the HTTP layer. Don't assume display name == user id: save and restore the previous value instead.
- **`:library:lintDebug` may fail on `AndroidGradlePluginVersion`** (newer Gradle wrapper available) — that
  is unrelated to endpoint changes; check that no other issues are reported.
- **`RemoteOperationResult.logMessage`** is a deprecated Java accessor — suppress at the call site
  only (`@Suppress("DEPRECATION")` on the `failure(...)` helper), never globally.

## House rules

- Kotlin only for new classes; don't add Java classes. Java 17 is available for editing existing Java.
- Keep diffs minimal and focused; don't reformat or refactor unrelated code.
- Only commit or push when asked. Never add `Signed-off-by` — the user amends with `git commit --amend -s`.
  Add `Assisted-by:` (see AGENTS.md) and never run `gh pr create` yourself; hand over the command.
