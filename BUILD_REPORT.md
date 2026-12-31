# Build report — 2026-12-29

## Verified build result

- Project: `NexaMultiBrowser` (display name: **RRR Browser**)
- Variant: `debug`
- APK: `app/build/outputs/apk/debug/app-debug.apk`
- Delivered copy: `/home/user/NexaMultiBrowser-debug.apk`
- Package: `com.nexa.multibrowser.debug`
- Version: `1.0.0-webview-spike` (versionCode 1)
- Application label: **RRR Browser** (verified with `aapt`)
- Minimum SDK: 30 (Android 11)
- Target/compile SDK: 34
- APK size: **24,096,713 bytes**
- APK SHA-256: `073ca5a728e70acd702e632cde2a843fef00ca5af689ea0500ee3ab352149503`
- APK Signature Scheme v2: **verified** with Android build-tools 34.0.0
  `apksigner`; one signer. The delivered copy is byte-identical to the build
  output.

### Final build commands and results

JDK 21 and Android SDK 34 were used from `/home/user/.tools`. Compile, unit
tests and APK assembly were separate offline Gradle invocations with a 512 MB
Gradle heap:

```bash
export JAVA_HOME=/home/user/.tools/jdk21
export PATH=/home/user/.tools/jdk21/bin:$PATH
export ANDROID_HOME=/home/user/.tools/android-sdk
export ANDROID_SDK_ROOT=/home/user/.tools/android-sdk
export GRADLE_OPTS='-Xmx512m -Dfile.encoding=UTF-8'

./gradlew :app:compileDebugKotlin --offline --no-daemon \
  -Dorg.gradle.jvmargs='-Xmx512m -Dfile.encoding=UTF-8' \
  -Dkotlin.daemon.jvmargs='-Xmx384m'
# BUILD SUCCESSFUL in 1m 56s

./gradlew :app:testDebugUnitTest --offline --no-daemon \
  -Dorg.gradle.jvmargs='-Xmx512m -Dfile.encoding=UTF-8' \
  -Dkotlin.daemon.jvmargs='-Xmx384m'
# BUILD SUCCESSFUL in 3m 25s

./gradlew :app:assembleDebug --offline --no-daemon \
  -Dorg.gradle.jvmargs='-Xmx512m -Dfile.encoding=UTF-8' \
  -Dkotlin.daemon.jvmargs='-Xmx384m'
# BUILD SUCCESSFUL in 2m 51s; 39 actionable tasks
```

Unit tests: **6 tests, 0 failures, 0 errors, 0 skipped** (`UrlUtilTest` 3,
`WorkspaceStateTest` 3), verified from the test XML files. The test worker heap
remains configured at 256 MB in `app/build.gradle.kts`.

## Native input follow-up implemented in source

- At the user's explicit request, recreated the custom `PageInputDialog` and
  `EditableField` metadata/apply IPC. It is manual tap/Apply editing only; no
  automatic login, CAPTCHA filling or synthetic InputConnection is implemented.
- Every API level uses the renderer-owned native `Dialog` anchored to the host
  Activity's top-level window token. Renderer windows start touchable for link
  navigation, and ordinary HTTP(S) links are explicitly allowed in the profile
  WebView. Native WebView input remains available alongside the custom editor.
- A non-focusable page tap holds the original touch, makes the dialog focusable,
  and replays it only after window focus. Tap-like gestures request field
  metadata after 350 ms; link/button targets are filtered and scroll/long-press
  gestures do not open the editor. Password values are omitted. The dialog uses
  `SOFT_INPUT_ADJUST_PAN`.
- Website-data clearing waits for asynchronous cookie removal before flushing
  and updating state. The Compose profile menu remains an `AlertDialog`; the
  host keyboard handoff no longer skips API 33+. Profile processes, WebView data
  directories, cookies, User Agent, shortcuts and Room 2.6.1 were preserved.
- Device ID/fingerprint spoofing or hardware-identifier changes are not
  implemented.
- `ProfileWebView` logs only debug `super.onCheckIsTextEditor()` and
  `super.onCreateInputConnection()` results/input type for device diagnosis. It
  does not log field values or credentials.
- Updated `docs/ARCHITECTURE.md`, `docs/SECURITY.md`,
  `docs/DEVICE_TEST_PLAN.md`, `README.md` and `INSTALL.txt` to describe the
  implementation and its verification boundary.

## Capability boundaries / not verified

- `adb devices` returned no attached devices. Installation, rendering, native
  touch/IME, `InputConnection`, selection, clipboard, renderer-window placement,
  keyboard insets, cookie behavior, session recovery and isolation were **not
  runtime-tested** and are not claimed as passed.
- Facebook Mobile, Google Login, Gmail, Google Search, OTP, password managers,
  file upload and date/number inputs remain device acceptance tests. The test
  plan is in `docs/DEVICE_TEST_PLAN.md`; it is not a result report.
- Android WebView does not provide desktop Chrome WebExtension APIs. This build
  does **not** install or execute extensions or provide independent per-tab
  extension execution.
- A saved/tested proxy does **not** route WebView traffic in this spike.
  Per-profile proxy enforcement and fail-closed networking require the custom
  engine.
- This remains a native Android **WebView engine spike**, not a genuine
  independent-Chromium `BrowserContext` implementation. Complete Chromium
  session/storage APIs remain engine work.
- Automatic CAPTCHA solving/filling or CAPTCHA bypass is **not implemented**.
  Universal default-username/password auto-login is also not implemented. Users
  must log in and solve challenges manually; no API or simulated success is used.
- No release-signed APK exists; release signing remains opt-in through
  `keystore.properties`.

See `docs/ARCHITECTURE.md`, `docs/DEVICE_TEST_PLAN.md`,
`docs/EXTENSION_COMPATIBILITY.md` and `docs/SECURITY.md`.

## Reproduce

Use JDK 17+ and Android SDK 34, then run `./gradlew assembleDebug` and
`./gradlew testDebugUnitTest`. The wrapper and Gradle 8.7 configuration are
included. Use the offline/512 MB settings above in memory-constrained environments.
