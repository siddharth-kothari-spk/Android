# Android from Zero: a Swift developer's build & verify guide

This is the actual path taken to get a Compose + Kotlin reference app from an
empty folder to a verified-running app on an Apple Silicon Mac, including the
install failures that cost time and how each was fixed.

Everything here assumes:

- macOS on Apple Silicon (arm64), so the emulator uses an arm64 system image.
- No Android Studio needed — the command line is enough. If you already have
  Android Studio installed, its bundled JDK is reused below.
- The project lives at `~/Documents/Projects/Android` (call it `$PROJECT`).

Time budget: ~20 minutes of downloads (the system image alone is 5.3 GB), a few
seconds per build after that.

---

## Part 1 — Install the toolchain

Set the environment once per shell. Put these lines in `~/.zshrc` to make them
permanent.

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/emulator:$PATH"
```

`JAVA_HOME` is the Android Studio JBR (JDK 25) — AGP 9.x needs JDK 17 or newer,
and this avoids installing a separate JDK. Verify before going further:

```bash
"$JAVA_HOME/bin/java" -version     # 17+ required, 25 is fine
```

### Install the command-line tools

Download `commandlinetools-mac-*.zip` from
<https://developer.android.com/studio#command-line-tools-only> and unzip it so
that the inner `cmdline-tools` directory becomes `$ANDROID_HOME/cmdline-tools/latest`.
It must be named `latest` — `sdkmanager` refuses to run from any other directory
name.

```bash
mkdir -p "$ANDROID_HOME/cmdline-tools"
# after unzipping and moving the contents:
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --version
```

### Install the SDK packages

```bash
sdkmanager "platform-tools" "platforms;android-37.1" "build-tools;36.0.0" \
           "emulator" "system-images;android-37.0;google_apis;arm64-v8a"
```

Three notes, all learned the hard way:

1. **Accept the licences.** `sdkmanager --licenses` and answer `y`. The build
   fails with a licence error otherwise.
2. **Install `emulator` before creating any AVD.** `avdmanager create avd` fails
   with `Error: "hardware-properties.ini" could not be read` when the emulator
   package (which ships the device profiles) is missing or broken.
3. **Never interrupt this download.** If `$ANDROID_HOME/emulator` ends up with
   only `package.xml` and no `emulator` binary, `sdkmanager` will report it
   "installed" and skip it forever. Check and repair:

```bash
ls "$ANDROID_HOME/emulator/emulator" || {      # no binary?
  rm -rf "$ANDROID_HOME/emulator"
  sdkmanager "emulator"                        # 401 MB zip -> 1.2 GB unzipped
}
```

`compileSdk` 37.1 means `platforms;android-37.1` (`release(37) { minorApiLevel = 1 }`);
compiling against 37.0 instead fails with an AAR metadata error, because the
androidx libraries are built against 37.1.

### Point Gradle at the SDK

`$PROJECT/local.properties` (not committed):

```properties
sdk.dir=/Users/<you>/Library/Android/sdk
```

---

## Part 2 — Know the scaffold

Thirteen Kotlin/XML files across two modules, deliberately small. Each one has a
Swift counterpart — that mapping is what [`README.md`](../README.md) in the
project is for.

Two modules, and the split is the whole point:

- **`shared/`** is a Kotlin Multiplatform library. Everything about the data and
  the loading rules lives here, written once, compiled for Android *and* for the
  iOS framework. It knows nothing about Compose, `ViewModel` or `UIViewController`.
- **`app/`** is the Android UI. It depends on `shared` and adds only what is
  Android-specific.

```
shared/src/commonMain/kotlin/com/example/repobrowser/    <- also built for iOS
├── data/Repo.kt                       struct Repo: Decodable
├── data/GitHubApi.kt                  protocol GitHubAPI (async throws)
├── data/ApiClient.kt                  static let session + shared JSONDecoder
├── data/RepoRepository.kt             struct RepoService
├── ui/UiState.kt                      enum ViewState<T>
└── ui/HomeStore.kt                    @Observable store: load, retry, errors

app/src/main/
├── AndroidManifest.xml                Info.plist + @main registration
├── res/values/{strings,themes}.xml    Localizable.strings + theme
└── java/com/example/repobrowser/
    ├── MainActivity.kt                @main App + root UIHostingController
    ├── navigation/AppNavHost.kt       NavigationStack + navigationDestination
    ├── ui/home/HomeViewModel.kt       thin wrapper that owns the store
    ├── ui/home/HomeScreen.kt          HomeView: View
    ├── ui/detail/DetailScreen.kt      DetailView: View
    └── ui/theme/Theme.kt              preferredColorScheme wrapper
```

Three deliberate consequences of that split, all of them visible in the files
above:

1. **No Retrofit.** Retrofit generates its implementation from an annotated
   interface on the JVM, which is impossible in `commonMain`, so `GitHubApi` is
   an ordinary class calling Ktor's `HttpClient`. `suspend fun` is unchanged and
   still reads like an `async throws` method at the call site.
2. **No engine in shared code.** `ApiClient` never names OkHttp or Darwin; Ktor
   picks one from whichever platform's dependency is on the classpath.
3. **No `viewModelScope` in the store.** It is an Android-only extension, so
   `HomeStore` takes a `CoroutineScope` as a parameter. `HomeViewModel` passes
   its own `viewModelScope`; the iOS app passes a scope it owns. The ViewModel
   keeps no business rules — it is a wrapper.

`gradle/libs.versions.toml` is `Package.swift`; `app/build.gradle.kts` is the
target + deployment target + linked frameworks; `shared/build.gradle.kts` is the
`Package.swift` target list for the same code compiled a second time, plus the
framework Xcode will link.

---

## Part 3 — Build

```bash
cd "$PROJECT"
./gradlew installDebug --no-watch-fs --console=plain
```

`--no-watch-fs` matters on this machine: Gradle's native FSEvents watcher hung
the first build indefinitely. The same thing is pinned permanently in
`gradle.properties`:

```properties
org.gradle.vfs.watch=false
```

A correct build ends with:

```
BUILD SUCCESSFUL in 39s
Installed on 1 device.
```

Benign warning you can ignore: `Unable to strip ... libandroidx.graphics.path.so`.

### The automated check

`:shared` has a test source set that needs no device at all — no emulator, no
simulator window, no network:

```bash
./gradlew :shared:allTests --no-watch-fs --console=plain
```

One `commonTest` file runs twice, on the JVM (`testAndroidHostTest`) and on the
iOS simulator (`iosSimulatorArm64Test`), because it covers logic that is
compiled for both. Ktor's `MockEngine` answers the requests, so the suite cannot
flake on GitHub being slow or rate limiting.

Everything else in this guide is manual proof: a green build only proves the
code compiles, not that the screen fills.

---

## Part 4 — Create the emulator

On Apple Silicon use an `arm64-v8a` image. An x86_64 image technically runs
under translation but is slow enough that the loading spinner becomes hard to
tell apart from a slow render.

```bash
avdmanager create avd \
  --name repobrowser_api37 \
  --package "system-images;android-37.0;google_apis;arm64-v8a" \
  --device "pixel_5"
```

Answer `no` to "Do you wish to create a custom hardware profile?". The AVD lives
at `~/.android/avd/repobrowser_api37.avd` and is created once, not per build.

### Boot it

```bash
"$ANDROID_HOME/emulator/emulator" -avd repobrowser_api37 &
```

Add these flags to run it headless (no window — everything below is driven over
`adb`, which is also how you would script it in CI):

```bash
"$ANDROID_HOME/emulator/emulator" -avd repobrowser_api37 \
  -no-window -no-audio -no-snapshot -no-boot-anim -gpu swiftshader_indirect &
```

### Wait for boot properly

A running process is not a booted device. Poll the property instead of sleeping:

```bash
adb wait-for-device
until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ]; do sleep 3; done
adb devices          # emulator-5554   device
```

If a long download or the emulator needs to outlive your shell, start it as a
background process: a plain `nohup ... &` inside a one-shot command does not
survive.

---

## Part 5 — Install and prove the success state

```bash
cd "$PROJECT"
./gradlew installDebug --no-watch-fs --console=plain
adb shell am start -n com.example.repobrowser/.MainActivity
```

`installDebug` builds and installs in one step; `Installed on 1 device` is the
proof. Confirm the package is really there:

```bash
adb shell pm list packages | grep repobrowser
# package:com.example.repobrowser
```

### Read the screen without looking at it

`uiautomator` dumps the view hierarchy as XML, so screen state becomes text you
can assert on:

```bash
adb shell uiautomator dump /sdcard/ui.xml >/dev/null
adb shell cat /sdcard/ui.xml | tr '>' '>\n' | grep -oE 'text="[^"]+"' | head -8
```

A loaded list looks like:

```
text="2dust/v2rayNG"
text="A V2Ray client for Android, support Xray core and v2fly core"
text="★ 67234  ·  Kotlin"
text="topjohnwu/Magisk"
```

Numbers that move between runs are the cheapest evidence the data is live rather
than bundled. For pixels, `adb exec-out screencap -p > /tmp/shot.png` writes a
PNG you can open.

---

## Part 6 — Prove the error state

Kill connectivity at the OS level, then cold-launch so the first fetch happens
while the network is already gone:

```bash
adb shell am force-stop com.example.repobrowser
adb shell svc wifi disable
adb shell svc data disable
adb shell ping -c 1 -W 2 8.8.8.8          # expect: Network is unreachable
adb shell am start -n com.example.repobrowser/.MainActivity
sleep 10
```

Re-dump the hierarchy and you should get the DNS failure plus the Retry button:

```
text="Unable to resolve host "api.github.com": No address associated with hostname"
text="Retry"
```

That message is the `IOException` branch of `HomeStore.fetch()` in `:shared`; the
button calls the same `HomeStore.load()` that the screen calls on first show. Note the escaping trap: that text contains quotes of its
own, so a naive `grep 'text="[^"]+"'` can miss it — read the screenshot when the
dump looks empty.

### Then restore and tap Retry

```bash
adb shell svc wifi enable
adb shell svc data enable
# pull the button's own bounds out of the dump rather than guessing coordinates
grep -o 'text="Retry"[^/]*bounds="\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]"' ui.xml
adb shell input tap 540 1381
sleep 8
```

Nothing else in the app reloads from the error screen, so the list coming back is
what proves the button works — not merely that the network recovered.

---

## Part 7 — Prove the loading state

The emulator console throttles the radio, which is how you make a state that
normally lasts 2 seconds stay on screen long enough to photograph:

```bash
adb emu network speed edge          # 57.8 KB/s
adb emu network delay 2500:3000     # per-hop latency in ms
adb emu network status
adb shell am force-stop com.example.repobrowser
adb shell am start -n com.example.repobrowser/.MainActivity
for i in 1 2 3 4; do sleep 1.3; adb exec-out screencap -p > /tmp/f$i.png; done
adb emu network delay none          # restore
adb emu network speed full
```

Burst-capture, because the first frame is the launcher splash, not your UI. In
this app: frame 1 = splash, frame 2 = app bar with a centred indeterminate
spinner (33 KB PNG, almost no content), frames 3–4 = the populated list (204 KB).
File size alone tells you which state you caught.

Without throttling, 1 second is *not* enough — the real fetch finished in about
two, and an unthrottled screenshot at 1 s still shows the splash.

---

## Part 8 — Read it like a Swift developer

With all three states witnessed, the code is the artifact worth studying. Open
[`README.md`](../README.md) beside the sources; the file map pairs each Kotlin
file with the file you would already have in an iOS project, and the concept map
covers the idioms:

| Android / Compose | Swift / SwiftUI |
| --- | --- |
| `@Composable fun Foo()` | a `View`'s `body` |
| `StateFlow` + `collectAsStateWithLifecycle()` | `@Observable` + `@State` |
| `sealed interface` | `enum` with associated values |
| `suspend fun` | `async throws` |
| `viewModelScope.launch { }` | `.task { }` |
| `@Preview` | `#Preview` |

Two habits worth keeping from the review that made this scaffold smaller than
its first draft:

1. **Delete config you cannot observe.** `explicitNulls = false` in the `Json`
   setup only affects encoding; a decode-only app cannot tell whether it is
   there. Same for a `BuildConfig` flag added for a logging interceptor no screen
   shows.
2. **Never `catch (e: Exception)` in a coroutine.** It swallows
   `CancellationException` and breaks cancellation — the equivalent of catching a
   Swift `Task`'s cancellation and reporting it as a network failure. Catch
   `IOException` and Ktor's `ResponseException` — that is exactly what
   `HomeStore.fetch()` does — and let real bugs crash loudly.

---

## Troubleshooting: the failures actually hit

| Symptom | Cause | Fix |
| --- | --- | --- |
| `avdmanager create avd` → `"hardware-properties.ini" could not be read` | emulator package missing or broken, so no device profiles | Install `emulator` first; repair per Part 1 note 3 |
| `sdkmanager` says `emulator` is installed but there is no binary | interrupted download left `package.xml` and a partial file | `rm -rf $ANDROID_HOME/emulator` and reinstall |
| Gradle hangs with no output on the first build | native FSEvents watcher | `--no-watch-fs`, or `org.gradle.vfs.watch=false` |
| AAR metadata error about SDK 37.1 | compiling against `platforms;android-37.0` | install `platforms;android-37.1`, use `minorApiLevel = 1` |
| `ping` on the emulator never returns | ICMP is unreliable over the virtual NIC | wrap in `timeout 5 ...`; trust the app's own request instead |
| `nohup ... &` dies when the shell command ends | background process not owned by a supervisor | start it as a managed background process |
| `JAVA_HOME is not set` in an Xcode build | Xcode does not read your shell profile | export `JAVA_HOME` in the Run Script phase, as Part 9 shows |
| Xcode script fails with `Sandbox: bash(...) deny file-read-data` | user script sandboxing is on by default in recent Xcode | `ENABLE_USER_SCRIPT_SANDBOXING = NO` |
| `error: main actor-isolated property ... can not be referenced from a nonisolated context` at `deinit` | `@MainActor` isolation meets `deinit` | mark the observation handle `@ObservationIgnored nonisolated(unsafe)` |
| UI test cannot find a SwiftUI `Text` that you can see | the literal was parsed as Markdown, so styled characters are styling, not label text | match a substring with an `NSPredicate` |

Downloads from `dl.google.com` ran at roughly 2 MB/s here; the 2.0 GB image took
about 12 minutes, so plan for it once.

---

## Part 9 — The iOS app

Same `:shared` module, native SwiftUI on top. No CocoaPods, no Gradle plugin
inside Xcode: a Run Script build phase builds the framework and the app links it
like any other framework.

The four Swift files in `iosApp/iosApp/` are the whole app — the entry point, the
adapter, the list and the detail screen. Everything about loading, retrying and
reporting a failure is in Kotlin.

```
iosApp/
├── iosApp.xcodeproj/project.pbxproj        app target + UI test target + build phase
├── iosApp/
│   ├── RepoBrowserApp.swift               @main, one WindowGroup
│   ├── HomeModel.swift                    the adapter (see below)
│   ├── HomeView.swift                     list, loading, error + Retry
│   └── DetailView.swift                   the pushed destination
└── iosAppUITests/RepoBrowserUITests.swift tap through and back
```

### The build phase and the four settings that matter

Add a Run Script phase *before* Compile Sources, with
`ENABLE_USER_SCRIPT_SANDBOXING = NO`:

```bash
if [ -z "$JAVA_HOME" ]; then
  export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
fi
cd "$SRCROOT/.."
exec ./gradlew :shared:embedAndSignAppleFrameworkForXcode --no-watch-fs --console=plain
```

| Setting | Value | Why |
| --- | --- | --- |
| Build phase, before Compile Sources | the script above | builds `Shared.framework` for whichever SDK and architecture Xcode is building |
| `ENABLE_USER_SCRIPT_SANDBOXING` | `NO` | otherwise the script cannot read `$SRCROOT/..` and fails with a permission error |
| `FRAMEWORK_SEARCH_PATHS` | `$(SRCROOT)/../shared/build/xcode-frameworks/$(CONFIGURATION)/$(SDK_NAME)` | where that Gradle task puts the framework |
| `OTHER_LDFLAGS` | `-framework Shared` | links it without a file reference for Xcode to maintain |

Deployment target 17.0, because `@Observable` is iOS 17. `JAVA_HOME` is exported
in the script because Xcode does not read your shell profile, so Gradle would
therewise fail with `JAVA_HOME is not set`.

The framework is static (`isStatic = true` in `shared/build.gradle.kts`), so there
is nothing to embed or code-sign separately; the task copies it to the search
path and links it in.

### Build, install, launch

```bash
xcodebuild -project iosApp/iosApp.xcodeproj -scheme RepoBrowser \
  -destination 'platform=iOS Simulator,name=iPhone 18 Pro' \
  -derivedDataPath /tmp/repobrowser-dd build

xcrun simctl boot 'iPhone 18 Pro'      # headless: no Simulator window required
xcrun simctl bootstatus 'iPhone 18 Pro' -b
xcrun simctl install booted \
  /tmp/repobrowser-dd/Build/Products/Debug-iphonesimulator/RepoBrowser.app
xcrun simctl launch booted com.example.repobrowser.ios
sleep 10
xcrun simctl io booted screenshot /tmp/ios.png
```

Keep `-derivedDataPath` out of the project: it keeps `DerivedData` out of the
repository and makes the `.app` path predictable for the commands above.

### Prove the navigation, not just the picture

`simctl` cannot tap, and driving the desktop's mouse is not automation. A UI test
drives the app through its own accessibility tree instead:

```bash
xcodebuild test -project iosApp/iosApp.xcodeproj -scheme RepoBrowser \
  -destination 'platform=iOS Simulator,name=iPhone 18 Pro' \
  -derivedDataPath /tmp/repobrowser-dd
```

It waits for the list, taps the first row, asserts the detail text, taps Back and
asserts the list came back. A green run reads:

```
Test Case '-[RepoBrowserUITests.RepoBrowserUITests testTappingARowOpensTheDetailAndBackReturns]' passed (9.761 seconds).
** TEST SUCCEEDED **
```

### The one piece of interop you have to write

Kotlin `StateFlow` imports into Swift as an opaque protocol, so nothing observes
it. `shared/src/iosMain/.../ui/HomeStoreIos.kt` fixes that in about twenty lines:

```kotlin
fun HomeStore.observe(onChange: (UiState<List<Repo>>) -> Unit): Cancellable {
    val job = CoroutineScope(Dispatchers.Main).launch { state.collect { onChange(it) } }
    return Cancellable(job)
}
```

`HomeModel` then does what the Compose screen does — switch on three states —
except the cases arrive as casts:

```swift
nonisolated private static func convert(_ state: any UiState) -> State {
    if let success = state as? UiStateSuccess<AnyObject> {
        return .success(success.data as? [Repo] ?? [])
    }
    if let failure = state as? UiStateError { return .failure(failure.message) }
    return .loading
}
```

That function is the entire cost of skipping SKIE, which does not yet support
Kotlin 2.4.

### Three things that bit, all visible in the code comments

1. **A Kotlin property named `description` arrives as `description_`.**
   `NSObject` already has `description`; the rename is automatic.
2. **`deinit` cannot read a `@MainActor` stored property.** The observation
   handle is marked `@ObservationIgnored nonisolated(unsafe)`, which is honest:
   the only thing done with it is `Job.cancel()`, safe from any thread.
3. **SwiftUI parses a plain string literal as Markdown.** The detail screen's
   backticks are styling, so they are absent from the accessibility label the UI
   test matches on — match a substring instead.

---

## Part 10 — Clean up

```bash
adb emu kill                 # stop the emulator; the AVD and app data persist
xcrun simctl shutdown all    # stop the simulators
rm -f /tmp/f*.png /tmp/shot.png /tmp/ios*.png
```

The AVD, the installed APK, the simulator and the SDK do not need to be rebuilt
next session — rerunning `emulator -avd repobrowser_api37`, `xcrun simctl boot`
and the launch commands is enough. Use `-wipe-data` only when you deliberately
want a factory-fresh device.
