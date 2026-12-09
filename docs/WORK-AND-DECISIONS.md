# RepoBrowser on two platforms: the work and the decisions

*As of 2026-12-09 · Freebuff*

This document records Phases 1 to 6 of the plan "KMP Shared-Logic Plan —
RepoBrowser". It says what each phase changed, how we proved the change worked,
and every decision we took with its pros and cons.

## The short version

The app started as one Compose app. The data layer and the loading rules now live
once, in `:shared`, a Kotlin Multiplatform library. The Android app keeps
Compose. The iOS app is native SwiftUI. No Compose Multiplatform, no shared UI.

| Area | Before Phase 1 | After Phase 6 |
| --- | --- | --- |
| Modules | `:app` only | `:app`, `:shared`, `iosApp` (Xcode) |
| HTTP | Retrofit, in `:app` | Ktor 3.6.1, in `:shared` |
| Models, repository | In `:app` | In `shared/src/commonMain` |
| State machine | Inside `HomeViewModel` | `HomeStore`, in `commonMain` |
| Tests | None | 6 `MockEngine` tests, run on the JVM and the iOS simulator |
| iOS | Did not exist | SwiftUI app that links `Shared.framework` |
| Docs | README + Android setup guide | Four-column file map, interop table, setup Part 9 for iOS |

17 commits, 28 files, about 1500 lines added and 150 removed.

## Phase by phase

| Phase | What it produced | Commits | Proof |
| --- | --- | --- | --- |
| 1 | Version catalog aliases, an empty `:shared` that builds for Android and iOS, `:app` depends on it | `adb3a93`, `d36e200`, `dd22f6c` | `:shared:assemble` and `installDebug` green |
| 2 | `Repo`, `UiState`, `GitHubApi`, `ApiClient`, `RepoRepository` in `commonMain`; Ktor replaces Retrofit; Retrofit removed | `fb6d150`, `2892f39`, `2cf629b` | Android loaded the live list; no Retrofit classes in the build |
| 3 | `HomeStore` holds the load, retry and error rules; `HomeViewModel` is a wrapper | `f6ee648`, `a3cc7e7`, README `f4c02fe`, setup `fd8ec1a` | Android list, detail, loading, error and Retry behaved as before |
| 4 | 6 `commonTest` tests with `MockEngine`, run on two targets | `137c126`, `c121aee` | `:shared:allTests` green on the JVM and on the iOS simulator |
| 5 | `iosMain` Flow bridge, the four Swift files, the Xcode project, a UI test target | `cccaf1d`, `44718d5`, `f3756ea` | `** BUILD SUCCEEDED **`, a screenshot of the loaded list, UI test passed |
| 6 | README iOS column and interop table, setup Part 9, end-to-end check of both apps | `b91975f`, `3efc3c0` | Both apps showed the same list; Android error and Retry worked |

## Decisions: architecture

### 1. Ktor 3.6.1 in `commonMain` instead of Retrofit

**Decision.** `GitHubApi` is a plain class that calls Ktor's `HttpClient`.
Retrofit and its converter are gone from the project.

**Why.** Retrofit builds its implementation from an annotated interface with a
JVM code generator. That cannot compile in `commonMain`, so Retrofit cannot be
the shared client.

**Pros**

- One HTTP client, one JSON setup and one `expectSuccess` rule for both
  platforms.
- `suspend fun` already imports into Swift as `async throws`. The call site does
  not change.
- Errors become typed: `ClientRequestException` and `ServerResponseException`
  both extend `ResponseException`, so one catch covers every non-2xx answer.
- Ktor is the client JetBrains maintains for KMP, so it stays aligned with the
  Kotlin version.

**Cons**

- A new dependency to learn for a reader who knows Retrofit.
- Ktor's API is larger than Retrofit's for simple GET requests.
- The failure types changed, so the old `retrofit2.HttpException` catch had to be
  rewritten (one edit, in Phase 2).
- Ktor's exceptions differ a little between the OkHttp and Darwin engines. The
  mock tests cover the shared path, not the real engines.

### 2. No HTTP engine named in shared code

**Decision.** `ApiClient` never says OkHttp or Darwin. Each platform declares its
own engine in its source set: `ktor-client-okhttp` in `androidMain`,
`ktor-client-darwin` in `iosMain`.

**Why.** Naming an engine in `commonMain` would make the shared code fail on the
other platform. Ktor finds the engine on the classpath at runtime.

**Pros**

- The same client code compiles for both platforms with no `expect`/`actual`
  pair.
- Each platform uses its natural networking stack (NSURLSession on iOS), so
  system proxy, TLS and caching settings still apply.
- Replacing an engine later is a one-line dependency change.

**Cons**

- The engine is invisible at the call site. A reader must look at the source sets
  to know what runs.
- Engine behaviour can drift: a timeout or a certificate error may arrive as a
  different exception on each platform.
- Tests use `MockEngine`, so they prove the shared path and not the real engine.

### 3. `HomeStore` is a plain class with an injected `CoroutineScope`, not an `androidx` ViewModel

**Decision.** `HomeStore(repository, scope)` lives in `commonMain`. Android
passes `viewModelScope`. iOS passes a `MainScope()` that the app owns.

**Why.** `viewModelScope` is an Android-only extension, so shared code cannot
name it. `androidx.lifecycle.ViewModel` is multiplatform now, but iOS would then
have to own a `ViewModelStore` and clear it by hand.

**Pros**

- The store has no Android or Apple dependency, so it builds for both targets
  from one file.
- Lifecycle stays with each platform: Android cancels on `onCleared`, iOS cancels
  the scope it made.
- It is a good teaching seam: the constructor is the place where a dependency
  injection container would plug in later.
- Tests can pass `runTest`'s own scope, so no framework is needed to test it.

**Cons**

- One extra parameter that every caller must supply, and a wrong scope is a real
  bug (work that never cancels).
- A reader must know that the store does no clearing itself; the owner does.
- The ViewModel and the Swift model both look like thin wrappers, which can read
  as duplication until the reason is clear.

### 4. `UiState` stays a Kotlin `sealed interface`; Swift restates the cases in an enum

**Decision.** `UiState.Loading`, `UiState.Success<T>` and `UiState.Error` stay
sealed in Kotlin. Swift matches them with `as?` casts inside one `convert(_:)`
function.

**Why.** Objective-C interop cannot carry sealed classes. Swift receives a
protocol with no members, so an exhaustive `switch` is not possible.

**Pros**

- Android keeps its exhaustive `when`, which is one of the reasons the Kotlin
  code is pleasant.
- Swift gets a normal enum with an exhaustive `switch` in the view, which is the
  SwiftUI idiom.
- The cost is one function of about 10 lines in `HomeModel`.

**Cons**

- The cases are written twice: once in Kotlin, once in the Swift enum. Adding a
  state means editing both files, and the compiler will not tell you.
- `as?` casts are unchecked. A new case that no cast matches silently falls to
  `loading`.
- `UiStateSuccess<T>` arrives as a generic class, so the Swift side needs a cast
  on the payload as well.

### 5. Catch only `IOException` and `ResponseException`

**Decision.** `HomeStore.fetch()` catches `kotlinx.io.IOException` and Ktor's
`ResponseException`. There is no `catch (Exception)`.

**Why.** A blanket catch in a coroutine also catches `CancellationException`,
which breaks cancellation. It also hides real bugs such as a decoding mismatch.

**Pros**

- Cancelling the scope (view goes away, process ends) continues to work.
- Bugs in our own code crash loudly instead of showing a fake network error.
- The two catches map to two honest user messages: a network problem and an HTTP
  status.

**Cons**

- Any other exception type reaches the app as a crash. That is the intent, but it
  is a hard failure for a reference app.
- The author must know that `java.io.IOException` does not compile in
  `commonMain`; the catch must name `kotlinx.io.IOException`.
- A new failure that is not one of these two will not produce a Retry screen.

## Decisions: build and Gradle

### 6. Keep the `:app` module name and the Kotlin package names

**Decision.** The Android module stays `:app` (not `androidApp`), and the shared
classes keep `com.example.repobrowser.data` and `com.example.repobrowser.ui`.

**Why.** A moved class that keeps its fully qualified name needs zero import
edits in the Compose screens. Renaming the module would churn the docs for no
gain.

**Pros**

- Phase 2 and Phase 3 touched no Compose screen imports.
- The README file map stays stable and keeps its meaning.
- A reader moving the classes back or forth gets a file move, not a refactor.

**Cons**

- The layout differs from the JetBrains wizard default (`shared` + `androidApp`),
  so a reader who follows a wizard tutorial sees a different tree.
- `:app` does not say "Android" in the name. The docs have to state it.
- Two modules now share one package name, which is legal but less common in large
  projects.

### 7. `com.android.kotlin.multiplatform.library` with `kotlin { android { … } }`

**Decision.** `:shared` applies the KMP library plugin. Android settings live
inside the `kotlin` block: `namespace`, `compileSdk`, `minSdk`, `withHostTest {}`,
`jvmTarget`.

**Why.** Since AGP 9, the Kotlin Multiplatform plugin does not work in the same
module as `com.android.library` or `com.android.application`. This is the only
supported shape.

**Pros**

- It is the current, supported configuration for AGP 9.5.3, and it builds.
- Android settings sit next to the iOS targets, so one file shows both platforms.
- `:app` stays a normal application module, which AGP 9 expects.

**Cons**

- The DSL is new and differs from the old `android { }` block, so examples from
  older tutorials do not paste in.
- `androidLibrary {}` is already deprecated, so this block will move again.
- `compileSdk` inside the KMP block uses `release(37) { minorApiLevel = 1 }`,
  which is easy to get wrong and fails as an AAR metadata error rather than a
  clear message.

### 8. `withHostTest {}` to get the JVM test leg

**Decision.** The Android target opts in with `withHostTest {}`.

**Why.** With the KMP Android target, host tests are off by default. Without this
call, `commonTest` sources have no Android compilation to run in, so `allTests`
would only run the simulator leg.

**Pros**

- One test file runs twice: fast on the JVM and real on the simulator.
- The JVM leg needs no emulator, which makes the check cheap.

**Cons**

- The tests cover only each platform's *host*, not an Android device.
  Android-specific behaviour still needs the emulator.
- The task name `testAndroidHostTest` is not obvious, so the docs must spell it
  out.
- The opt-in is easy to forget in a new module.

### 9. `api` instead of `implementation` for coroutines and `ktor-client-core`

**Decision.** `kotlinx-coroutines-core` and `ktor-client-core` are declared as
`api` in `commonMain`. The rest stay `implementation`.

**Why.** `HomeStore`'s constructor takes a `CoroutineScope` and its property is a
`StateFlow`, and `GitHubApi`'s constructor takes an `HttpClient`. Those types are
part of the module's public surface, so `:app` needs them to compile. The
`ResponseException` catch in `HomeViewModel` names a Ktor type too.

**Pros**

- `:app` and the Swift framework see the types they need without extra
  declarations.
- The build does not leak Ktor into modules that do not need it.

**Cons**

- `api` widens the public surface, so a Ktor upgrade becomes a breaking change
  for `:app`.
- A reader may wonder why only two of the five dependencies are `api`. The
  comments in `shared/build.gradle.kts` explain it, but the rule is not obvious.
- The real cause is that `HttpClient` is a constructor parameter. Changing that
  (taking a factory instead) would let this go back to `implementation`.

### 10. One static `Shared.framework`, built by Gradle

**Decision.** `iosArm64` and `iosSimulatorArm64` each produce a framework named
`Shared` with `isStatic = true`. Xcode builds it with
`:shared:embedAndSignAppleFrameworkForXcode`.

**Why.** A static framework embeds nothing and needs no separate code signature,
so the Xcode side is just a search path and `-framework Shared`.

**Pros**

- Nothing to embed or sign, so no `Embed Frameworks` phase and no dylib in the
  app bundle.
- The same framework name works for the simulator and a device.
- The Gradle task handles the SDK and architecture that Xcode asks for.

**Cons**

- Every Swift-only build still pays the Kotlin compile, because the framework is
  rebuilt when sources change.
- A static framework means there is no hot reload of shared code.
- The build fails if `JAVA_HOME` is wrong inside Xcode, because Xcode does not
  read the shell profile. The script exports it explicitly.

## Decisions: iOS integration

### 11. Xcode runs Gradle in a Run Script build phase

**Decision.** A Run Script phase, placed before Compile Sources, runs
`./gradlew :shared:embedAndSignAppleFrameworkForXcode`. There is no CocoaPods, no
SwiftPM package and no Gradle plugin inside Xcode.

**Why.** It is the standard Kotlin way to hand a framework to Xcode. It uses the
same Gradle build the Android side uses, with the SDK and architecture Xcode is
building for.

**Pros**

- One build graph for the shared code. A Gradle change behaves the same for both
  platforms.
- No extra tool to install or keep up to date.
- The output path is predictable, so `FRAMEWORK_SEARCH_PATHS` is one line.

**Cons**

- Xcode must be told about the environment. `JAVA_HOME` does not come from the
  shell profile, so the script exports it.
- User script sandboxing must be off, or the script cannot read the project
  folder.
- A Gradle failure appears as a script error in Xcode with less context than a
  Gradle console.
- The framework is rebuilt instead of being a cached artifact.

### 12. The Xcode project file is written by hand

**Decision.** `iosApp/iosApp.xcodeproj/project.pbxproj` is written directly: one
app target, one UI test target, the build phase and the four build settings.

**Why.** The work ran from the command line, so clicking through the Xcode
template was not an option. Neither XcodeGen nor Tuist is installed on this
machine, and adding a generator for one small project adds a tool and a generated
file to explain.

**Pros**

- No new tool dependency. The project file is the source of truth and is
  committed as plain text.
- Every setting the app needs is visible in one file, which suits a reference
  project.
- Nothing to regenerate, so a fresh clone opens and builds.

**Cons**

- A `.pbxproj` is verbose and easy to break by hand. A missing reference shows up
  as a link error, not as a clear message.
- Adding a file needs a matching file reference and build phase entry.
- Xcode may rewrite parts of the file when the project is saved in the GUI, which
  creates diff noise.

### 13. No SKIE; a hand-written `observe(onChange:)` bridge in `iosMain`

**Decision.** `shared/src/iosMain/.../ui/HomeStoreIos.kt` adds `Cancellable` and
`HomeStore.observe(onChange:)`, about twenty lines that turn the `StateFlow` into
a callback on the main thread.

**Why.** Kotlin `StateFlow` imports into Swift as an opaque protocol, and SwiftUI
cannot observe it. SKIE does this automatically, but SKIE supports Kotlin up to
2.4.10 and this project pins 2.4.21. Swift export is still alpha.

**Pros**

- No compiler plugin, so the build stays on the stable Kotlin path.
- The bridge has the shape of a Combine `AnyCancellable`, which an iOS reader
  already knows.
- Twenty lines are easy to read and to replace when SKIE catches up.

**Cons**

- It is interop code written by hand, so it is code we must maintain.
- Only `StateFlow` is bridged. A second flow, or a `Flow` with errors, would need
  more work.
- The bridge is not a general solution, so it teaches a pattern that a production
  app would replace.

### 14. `@Observable` with an iOS 17 deployment target

**Decision.** `HomeModel` is an `@Observable @MainActor final class`. The
deployment target is 17.0.

**Why.** `@Observable` is the modern observation API and needs iOS 17. The
simulator available here runs iOS 27.2, and 17.0 is a reasonable floor for a new
app.

**Pros**

- Less boilerplate than `ObservableObject` plus `@Published`: no
  `objectWillChange`, no `@ObservedObject` plumbing.
- Observation follows what the view reads, so a state change redraws only what
  depends on it.
- The name matches Kotlin's `StateFlow` role, so the two sides read alike.

**Cons**

- The app cannot run on iOS 16 or older.
- `@MainActor` on the model meets `deinit`, which cannot read an isolated
  property. The observation handle is `@ObservationIgnored nonisolated(unsafe)`
  as a result.
- Readers who know `ObservableObject` must learn a second observation API.

### 15. A UI test target instead of tapping the simulator from outside

**Decision.** `iosAppUITests` waits for the list, taps the first row, asserts the
detail and taps Back. `simctl` is used only to build, install, launch and
screenshot.

**Why.** `simctl` has no tap command. Driving the desktop's mouse or keyboard is
user input, which we must not do on a machine someone is using.

**Pros**

- The test proves navigation, not only that the first screen drew.
- It runs in CI with one `xcodebuild test` command.
- It found a real problem: SwiftUI parses string literals as Markdown, so
  backticks are styling and not part of the accessibility label.

**Cons**

- A second target and more project file to keep correct.
- A UI test is slower and more fragile than a unit test; one run took about 12
  seconds.
- It needs the simulator booted, so it cannot run on a plain Linux CI machine.

## Decisions: process and verification

### 16. The shared test waits for the first state that is not `Loading`

**Decision.** `HomeStoreTest` collects the state flow and waits for a value that
is not `Loading`. It does not use `advanceUntilIdle`.

**Why.** The first run failed 5 of 6 tests with `advanceUntilIdle`. `MockEngine`
answers on its own dispatcher, outside the test scheduler, so the test advanced
time but the response had not arrived yet.

**Pros**

- The test asserts the real behaviour and does not depend on dispatcher
  internals.
- It is stable on both the JVM and the simulator.
- No assertions were weakened to make it pass.

**Cons**

- The wait is a small helper that a reader must understand.
- A test that really needs virtual time (a timeout, a delay) would need
  `advanceUntilIdle` and a controlled dispatcher instead.
- A hung request would wait until the test times out rather than failing fast.

### 17. The docs are part of the deliverable

**Decision.** Phase 6 adds an iOS column and an interop table to `README.md`, and
Part 9 (the iOS app) to `docs/SETUP.md`, with Part 10 renumbered for clean up.

**Why.** This is a reference project. The code is only useful if a reader can map
it to the other platform and can rebuild the result from an empty machine.

**Pros**

- Every Kotlin file now has a Swift counterpart in the same table, which is the
  stated purpose of the repo.
- The setup guide covers failures that cost real time: sandboxing, `JAVA_HOME`,
  the AAR metadata error.
- The verification table gives one command per check on each platform.

**Cons**

- Two documents to keep in step with the code, and a stale table is worse than no
  table.
- The setup guide is long and now covers two platforms.
- The plan asked for "Part 10 — iOS app". The guide already had a Part 9, so the
  iOS part became 9 and clean up moved to 10. The numbers do not match the plan.

### 18. One commit per step, with no push

**Decision.** 17 commits, each one step: catalog, module, dependency, move, Ktor,
tests, bridge, app, UI test, docs.

**Why.** The request was to commit after every step so each change is easy to
trace. Nothing was pushed, because a push was not asked for.

**Pros**

- Each commit can be read alone and reverted alone.
- A bisect over the migration finds the exact step that broke something.
- The history tells the same story as this document.

**Cons**

- More commits than the change needs, and some are documentation-only.
- Intermediate commits are not all independently verified, so a checkout of the
  middle of the series is not a known good state.

### 19. Verification means a running app, not a green build

**Decision.** Each phase ended with a check on a device or a simulator:
`uiautomator` dumps read as text, screenshots, airplane mode for the error state,
and a UI test for navigation.

**Why.** A build proves the code compiles. It does not prove the list fills, that
Retry works, or that a tap opens a screen.

**Pros**

- The error path was exercised for real: airplane mode, then a cold launch, then
  a DNS failure on screen.
- Retry was proven: connectivity came back and the list reloaded, so the button
  worked and not just the network.
- The iOS screenshot showed the same list as Android, which is the claim the
  project makes.

**Cons**

- Slow. Each check costs a build, an install and a launch.
- The screen text changes as stars move, so the checks are manual.
- One path stayed unverified, see below.

### 20. No turning off the user's Wi-Fi to test the iOS error state

**Decision.** The iOS error and Retry path was left unverified.

**Why.** The simulator shares the Mac's network, so the only way to force a
failure is to disable the host's Wi-Fi. That would cut the network of the person
using the computer.

**Pros**

- No disruption to the user's machine.
- The shared error logic is already covered by `MockEngine` tests on the
  simulator.

**Cons**

- The iOS Retry button has not been seen working.
- A Darwin engine failure could look different from the mocked one, and that
  difference is untested.

## Alternatives we did not take

| Alternative | Why not | What it would have bought |
| --- | --- | --- |
| Compose Multiplatform for the iOS UI | The request was a native SwiftUI app, readable side by side with Swift | One UI codebase, less Swift to write |
| Retrofit kept in `androidMain` behind `expect`/`actual` | The HTTP layer would be duplicated, which is what the work set out to remove | Familiar annotations on Android |
| `androidx.lifecycle.ViewModel` in `commonMain` | iOS would own a `ViewModelStore` and clear it by hand, for no benefit at this size | One lifecycle model on both platforms |
| SKIE for the Flow bridge | It supports Kotlin up to 2.4.10; this project is on 2.4.21 | No hand-written bridge, better sealed-class mapping |
| Swift export | Alpha in 2.4, needs Kotlin 2.5 and iOS 18 | Real Swift API without `as?` casts |
| XcodeGen or Tuist for the project file | Neither is installed; a generator is more to explain than one small project | Reproducible project, no merge conflicts in `pbxproj` |
| Hilt or Koin for dependencies | The manual factory is one line, and the store's constructor is already the seam | Less wiring as the app grows |

## Plan versus reality

| Plan said | What happened |
| --- | --- |
| Catch `kotlinx.io.IOException`, not `java.io.IOException` | Correct. The catch compiles in `commonMain` and one catch covers both platforms. |
| Xcode script sandboxing will block the build | Correct. `ENABLE_USER_SCRIPT_SANDBOXING = NO` was needed. |
| Xcode will not find `JAVA_HOME` | Correct. The Run Script phase exports it explicitly. |
| `deinit` on a `@MainActor` class will not compile | Correct. The handle is `@ObservationIgnored nonisolated(unsafe)`. |
| Use `advanceUntilIdle` in the tests | Wrong for this code. `MockEngine` answers off the test dispatcher, so the test waits for a real state instead. |
| Create the Xcode project once in Xcode | Not possible from the command line. The `.pbxproj` was written by hand. |
| Add "Part 10 — iOS app" to the setup guide | The guide already had nine parts, so iOS became Part 9 and clean up moved to Part 10. |
| 1.5 to 2 days of work | The six phases landed in one day, in 17 commits. |

## What is verified, and what is not

| Check | Result | How |
| --- | --- | --- |
| Shared logic, JVM and simulator | Passed, 6 of 6 on both legs | `./gradlew :shared:allTests` |
| Android build and install | Passed | `./gradlew installDebug`, `Installed on 1 device` |
| Android list | Seen, live data (`2dust/v2rayNG`, `★ 67349`) | `uiautomator` dump |
| Android error state | Seen: `Unable to resolve host "api.github.com"` plus Retry | Airplane mode, then cold launch |
| Android Retry | Seen: the list returned after connectivity came back | Airplane mode off, tap Retry |
| iOS build | `** BUILD SUCCEEDED **` | `xcodebuild build` |
| iOS list | Seen, same repositories at `★ 67,350` | `simctl io booted screenshot` |
| iOS tap through and back | Passed in 12.4 s | `xcodebuild test`, `RepoBrowserUITests` |
| Crash reports, both platforms | None | Device logs after each run |
| iOS error and Retry | **Not verified** | Needs the Mac's Wi-Fi off |
| iOS loading state | **Not verified** | No throttling tool used on the simulator |

## If we did it again

- Write the shared `HttpClient` behind a factory in `GitHubApi`, so Ktor can stay
  `implementation` and the public surface stays small.
- Put the "wait for the first state" test helper in one place and use it in every
  test, since it is the only non-obvious part of the suite.
- Add the iOS UI test target in the first draft of the project file, not after
  the app target, because a second target is easier to add before the file is
  tuned.
- Turn off Wi-Fi once, at an agreed moment, to prove the iOS error and Retry
  path. It is the one claim this project cannot yet make.
