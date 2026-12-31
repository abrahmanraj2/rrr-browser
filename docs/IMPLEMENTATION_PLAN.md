# Implementation plan and phase gates

1. **Native project and engine spike** — Kotlin/Compose/Gradle project and four
   process WebView hosts. Gate: debug APK assembles.
2. **Process/storage separation** — unique data-directory suffixes before WebView
   creation. Gate: device cookie/storage isolation tests.
3. **Fixed workspace** — 2×2 grid, selection, minimize/restore/maximize/swap.
   Gate: device session-preservation tests.
4. **Cookie/data tools** — per-process cookie and available WebView data commands.
   Gate: sensitive-operation confirmation and isolation tests.
5. **UA/language managers** — persistent per-profile configuration. Gate: verify
   engine limits; Accept-Language requires custom Chromium.
6. **Extensions** — explicit unsupported status in WebView spike. Gate: custom
   Chromium API compatibility report before implementation.
7. **Proxy manager** — encrypted credentials and explicit test-only connections.
   Gate: custom NetworkContext for browser routing and fail-closed behavior.
8. **Home/shortcuts** — Room-backed editable shortcuts and environment dashboard.
9. **Profiles** — fixed four slots, rename/homepage and configuration-only clone.
   Full backup/restore requires engine/session work.
10. **Automation architecture** — entities/UI only, disabled by default.
11. **Performance/security/device testing** — physical-device acceptance plan and
    memory/crash testing remain required.
12. **Release** — debug APK verified; production release requires protected
    signing, custom engine acceptance and a release build.

A later phase must preserve earlier work and must not replace an unimplemented
capability with a visual placeholder.
