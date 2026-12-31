# Custom Chromium engine port plan

The current APK deliberately uses Android WebView in four isolated app processes.
It does not silently substitute that for a custom Chromium engine.

## Required engine work

1. Pin a Chromium milestone and Android NDK/SDK combination; record the exact
   revision and patch set in CI.
2. Build `content_shell`/the required Android WebView or Content View artifacts on
   a Linux x64 runner with depot_tools, GN, Ninja, C++ toolchain, Android SDK/NDK.
   Allow substantial disk, RAM and build time; do not attempt this in a small
   Android Studio client container.
3. Create and persist one BrowserContext and StoragePartition per P01–P04. Give
   each profile its own cookie database, cache, Local Storage, IndexedDB,
   Service Workers, permissions, history and extension storage.
4. Create a NetworkContext per profile. Apply profile UA and Accept-Language at
   the network stack, not only in JavaScript. Enforce proxy failure as closed;
   never retry directly after a proxy failure.
5. Expose a small JNI/Kotlin engine API for navigation, cookies, storage clearing,
   session state and crash recovery. Keep Room for metadata only.
6. Integrate Compose surfaces through the engine's Android view/surface API.
   Window swap must change only the UI slot, never the native profile controller.
7. Implement extension API compatibility separately. Test each WebExtension API;
   do not promise desktop Chrome Web Store compatibility without that work.

## Engine acceptance gate

Before replacing the WebView spike, run on a physical Android device/emulator:

- A cookie created in P01 is absent in P02; clearing P01 leaves P02 intact.
- P01 UA/proxy/language changes do not affect P02/P03.
- P01 proxy failure produces an error and no direct request.
- Four different pages render simultaneously and retain their own history.
- Extension storage is independent per profile (when extension support exists).
- Minimize/restore/swap preserve the same native session.
- Closing one window leaves the other three sessions alive.
- App restart restores the supported saved sessions.
