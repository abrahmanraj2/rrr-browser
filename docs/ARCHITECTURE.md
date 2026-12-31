# Nexa Multi Browser — architecture and capability boundary

## Native engine spike

This is a native Android/Kotlin/Compose application, not an HTML or Python server.
It uses four manifest-declared app processes (`:p1` through `:p4`). `NexaApp`
sets a different WebView data-directory suffix in each process before any WebView
is created. Each process owns one Android WebView (Chromium) and one
`NativeProfileWindow` presentation host. The UI process positions those native
windows in a fixed 2×2 Compose workspace through Binder/Messenger messages.

This provides process and WebView-data-directory separation on Android 11+.
It is **not** a custom Chromium `BrowserContext` implementation. The main
process calls `WebView.disableWebView()` so it cannot accidentally share a
WebView data directory.

## Native page input presentation

The native `WebView`/Chromium editor remains available. At the user's explicit
request, an optional `PageInputDialog` provides a custom page-field editor; it
uses keyed renderer metadata and a separate Apply action, not a synthetic
`InputConnection`. It does not perform automatic login or CAPTCHA automation.

- **All API levels (Android 11+):** the renderer process shows the same WebView
  in a frameless native `Dialog` anchored to the host Activity's top-level
  window token. `ProfileViewport` supplies the grid-cell bounds. The Compose
  side uses a plain placeholder `View`; no embedded surface package is involved.
  A real DecorView supplies the native IME, caret, selection handles and floating
  text toolbar. The optional custom editor is a separate explicit UI flow; no
  overlay permission is requested.
- **Focus handoff:** focusing an address bar or toolbar makes renderer windows
  non-focusable. A page tap holds the original gesture, makes its dialog
  focusable, and replays the native events only after the dialog DecorView has
  window focus. Renderer windows start touchable so ordinary links receive
  native clicks; HTTP(S) links are explicitly allowed in the profile WebView.
  Tap-like gestures schedule a 350 ms metadata request for the optional custom
  editor; moved/scroll and long-press gestures do not schedule it. Link and
  button targets are filtered out. The custom editor applies text only after
  Apply and omits password values. The dialog uses `SOFT_INPUT_ADJUST_PAN` for
  bottom-row fields. The host temporarily uses `ALWAYS_VISIBLE + adjustResize`
  for its own editor and restores normal soft-input mode.
- **Profile controls:** the workspace profile menu is an `AlertDialog`, rather
  than a Compose popup, so renderer page windows do not cover its actions.
- **Lifecycle:** duplicate attach messages for the same view/token are
  suppressed. Detach/relayout callbacks are view-identity guarded so slot swaps
  cannot detach a newer profile. Detaching hides the IME but keeps the WebView,
  its navigation and its profile session alive.
- **Diagnostics:** `ProfileWebView` delegates `onCheckIsTextEditor()` and
  `onCreateInputConnection()` to `super` and logs only callback presence and
  `EditorInfo.inputType` in debug builds. It never logs field text. The separate
  custom editor does not log passwords or perform automatic form filling. These
  logs are a device diagnostic aid, not a runtime pass.

The native input path is implemented in source and compile-checked. Actual IME,
selection, clipboard, popup and inset behavior still requires an attached
Android device/emulator; see `DEVICE_TEST_PLAN.md`.

## What is real in this spike

- Four independent WebView host processes and persistent data-directory suffixes.
- Cross-process native browsing surfaces with navigation and lifecycle state.
- Per-profile last-URL persistence in Room. Leaving a tab detaches only its
  surface; returning reattaches the existing WebView. Process recreation restores
  the saved URL, not unsupported full Chromium session state.
- Per-process cookie read/import/clear operations and available WebView data
  clearing. Website-data clearing waits for asynchronous cookie removal before
  flushing and updating profile state. One-tap cookie copying remains an
  explicit user action.
- Per-profile User-Agent commands, language metadata and JavaScript locale
  override. Saved proxy settings do not route WebView traffic in this spike.
- Room metadata for profiles, tabs, UA presets, proxies, shortcuts, bookmarks,
  downloads, extension metadata/permissions, settings and automation records.
- Room migrations 1 -> 2 -> 3, persistent shortcuts, profile configuration and
  page zoom. Saved-shortcut app Home and RRR Browser naming are preserved.
- Android Keystore AES/GCM encryption for saved proxy credentials.
- Explicit proxy connectivity testing with no direct-network retry.
- Configuration-only profile cloning (no cookies, passwords, tabs or web storage).
- Automation entities/UI with execution disabled.

## What is not claimed

- Device ID/fingerprint spoofing or hardware-identifier changes are not
  implemented. User-Agent labels do not change device identity.
- No custom Chromium `BrowserContext`, `StoragePartition`, `NetworkContext`, or
  Chromium source/JNI engine is included. Building that engine requires a pinned
  Chromium milestone and a Linux CI/build machine; see `CHROMIUM_PORT.md`.
- Android WebView does not provide desktop Chrome extension APIs. No fake
  extensions or Chrome Web Store compatibility are presented.
- A saved/tested proxy does **not** route WebView traffic in this spike.
  Per-profile browser proxy enforcement and fail-closed networking require the
  custom engine.
- A JavaScript `navigator.language` override is not an Accept-Language header.
- Public WebView APIs do not expose every Chromium storage type or a complete
  session/extension/permission manager.
- Password-manager integration, file upload, OTP/login sites, selection and
  clipboard behavior are device acceptance tests, not claims of completed
  verification in this workspace.
- Universal auto-login and CAPTCHA bypass remain unimplemented; no credentials
  or automation were supplied.

Build and test results are recorded in `BUILD_REPORT.md`. `adb devices` had no
attached device during this work, so rendering, native input/IME, selection,
clipboard, session restoration and isolation remain runtime-unverified.
