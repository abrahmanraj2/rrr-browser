# Nexa Multi Browser

Native Android/Kotlin/Compose project for a four-profile browser workspace.

> **Status: native WebView engine spike, not a complete custom-Chromium release.**
> A debug APK can be built and signed with the Android debug key. The four
> WebView host processes use separate data directories, but this is not a custom
> Chromium `BrowserContext` implementation. Extension support, browser proxy
> enforcement, Accept-Language headers and full Chromium session/storage APIs
> remain engine work. See `docs/ARCHITECTURE.md` before distributing or claiming
> feature completion.

## Implemented in this spike

- Native Android application with Kotlin, Jetpack Compose, Room, Coroutines and
  StateFlow; no Python/web-server substitute.
- Four manifest-declared profile processes (`:p1`–`:p4`) and unique WebView
  data-directory suffixes, configured before WebView creation.
- Renderer-owned Activity-token windows for each process's WebView on every
  supported API level, positioned in a fixed 2×2 Compose workspace.
- Window selection, minimize/restore/maximize and slot swap without changing the
  profile controller.
- Compact address/search field with readable 11sp text, IME Go/Done and an explicit Go button.
- Back, forward, reload, stop, built-in app Home, configured homepage, go and loading/title/HTTPS state.
- Built-in local Home document with working shortcut links and a search form in each profile process.
- Native WebView input through the renderer-owned Activity-token Dialog on all API levels, plus an explicitly user-invoked custom `PageInputDialog` for editable fields. The custom editor uses keyed renderer metadata and a separate Apply action; it is not automatic login or CAPTCHA automation. Ordinary HTTP(S) links remain in the profile WebView, and no synthetic InputConnection is created. Debug callback diagnostics are available for device testing.
- Per-profile page zoom (50–200%) with CSS page scaling, reset and apply-to-all-four controls; individual zoom is persisted in Room.
- Apply-to-all-four actions for User Agent, language, homepage and page zoom in addition to individual profile controls.
- Additional Android tablet, iPhone, iPad and desktop User-Agent presets; labels still do not change hardware identity.
- Per-process cookie reveal/import/copy/clear with confirmation warnings and
  available WebView website-data/history clearing.
- Room metadata for profiles, tabs, UA presets, proxies, shortcuts, bookmarks,
  downloads, extension metadata/permissions, settings and automation records,
  including migrations 1 → 2 → 3.
- Persistent quick shortcuts with add/edit/delete and profile/window assignment;
  shortcut window targets follow the current 2×2 slot arrangement.
- Preset/custom User-Agent manager with search, per-profile assignment and
  text import/export. UA labels do not imply hardware/device identity changes.
- 75 language/regional choices with per-profile saved metadata and a
  JavaScript locale override. Accept-Language header enforcement is not claimed.
- Android Keystore AES/GCM proxy credential encryption and explicit proxy
  connectivity testing with no direct fallback. Saved proxies do **not** route
  WebView traffic in this spike.
- Configuration-only profile clone (no cookies, passwords, tabs or web storage).
- Automation Room architecture and UI with execution disabled.

## Explicit limitations

- Device ID/fingerprint spoofing or changing hardware identifiers is not implemented. User-Agent labels remain metadata only and do not change device identity.
- No Chromium source build, custom `BrowserContext`, `StoragePartition`,
  `NetworkContext`, JNI engine or native Chromium AAR is included.
- Android WebView does not support desktop Chrome WebExtensions. The Extensions
  screen provides an external Web Store link and a file-selection inspection
  entry point only; neither installs nor executes an extension.
- Browser proxy routing/fail-closed networking and consistent Accept-Language
  require the custom Chromium engine.
- Public WebView APIs do not cover every Chromium storage, permission, extension
  or session-restore requirement.
- The uploaded screenshot `/home/user/uploads/Screenshot_20261229_223006.jpg`
  was inspected as the four-window/form-input design reference. No reference
  video was available in the workspace.
- Runtime behavior, native touch/IME, selection/clipboard, renderer-window
  placement and the mandatory isolation tests still require a physical Android
  11+ device/emulator. No device was connected during this build; source
  compilation is not a runtime pass. `ProfileWebView` logs native callback
  diagnostics in debug builds, but those logs must be checked on the device.

## Build

Requirements: JDK 17+ (JDK 21 was used for the verified build), Android SDK 34,
and Android Gradle plugin dependencies from Google/Maven Central.

```bash
export ANDROID_HOME="$HOME/Android/Sdk"       # or your SDK location
export JAVA_HOME="/path/to/jdk-21"
cd NexaMultiBrowser
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

The debug APK is:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Install on an Android 11+ device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Debug package: `com.nexa.multibrowser.debug`  
Minimum Android: API 30 (Android 11)

## Release signing

Copy `keystore.properties.example` to `keystore.properties`, fill in your own
protected release key, and keep that file/keystore out of source control. Without
those properties the release variant is unsigned; it never silently uses the
debug key.

```bash
./gradlew assembleRelease
```

## Verification performed in the build environment

- `./gradlew assembleDebug` — build result is recorded in `BUILD_REPORT.md`.
- `./gradlew testDebugUnitTest` — URL normalization and workspace-state tests.
- `apksigner verify --verbose app-debug.apk` — APK Signature Scheme v2 verified.
- `adb devices` — no device was attached, so installation and runtime isolation
  tests are **not** claimed as passed.

## Device acceptance tests still required

See `docs/DEVICE_TEST_PLAN.md` for the cookie, UA, proxy, history, extension,
window lifecycle and restart tests. Do not mark them passed without running them
on a device with the corresponding engine capability.

## Project layout

```text
app/src/main/java/com/nexa/multibrowser/
├── NexaApp.kt                 # process-local WebView data-directory setup
├── NexaRoot.kt                # Compose navigation and profile synchronization
├── core/
│   ├── browser/               # profile processes, Messenger and SurfaceHost
│   ├── database/              # Room database and DAOs
│   ├── model/                 # entities and safe defaults
│   ├── network/               # explicit proxy connectivity tester
│   ├── repository/            # persistent metadata operations
│   └── security/              # Android Keystore AES/GCM
└── feature/                   # home, workspace, UA, language, proxy, etc.

docs/                          # architecture, engine port and security boundaries
engine/chromium/               # reserved for a real future Chromium AAR/JNI port
```
