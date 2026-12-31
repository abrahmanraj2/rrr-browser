# Security notes

- Web certificate errors are cancelled, never silently bypassed.
- File/content access from WebView is disabled in the spike.
- Camera/microphone and other WebView permission requests are denied by default.
- Proxy credentials are encrypted with Android Keystore AES/GCM. Plaintext is
  kept only in memory for an explicit save/test operation.
- Proxy testing makes one explicit proxied request and has no direct fallback.
  It is not evidence of browser proxy enforcement.
- Cookie copy/clear requires explicit user action. Cookie export can expose
  authentication tokens and must be treated as sensitive data.
- Configuration cloning excludes cookies, passwords, tabs and website storage.
- Automation is disabled. No universal default-credential auto-login, CAPTCHA
  auto-fill/bypass, credential theft, unauthorized account creation, security
  evasion or platform abuse is implemented.
- Device ID/fingerprint spoofing or hardware-identifier changes are not
  implemented. User-Agent metadata does not change device identity.
- Release signing is opt-in through `keystore.properties`. Without that file the
  release variant remains unsigned; it never silently uses the debug key. The
  debug APK is for installation testing only, not production distribution.
- Native WebView input remains available through Chromium's InputConnection and
  system IME. The optional custom `PageInputDialog` opens only after an explicit
  page tap and applies text only after Apply; it uses keyed renderer metadata,
  not a custom InputConnection. Password values are not read, sent to the UI, or
  logged. No automatic login or CAPTCHA filling is performed.
- `ProfileWebView` diagnostics delegate to the WebView superclass and log only
  callback presence and input type in debug builds. They do not log passwords,
  field values, OTPs or other credentials.
- The renderer window on every API level uses the host Activity's top-level
  token. It does not request `SYSTEM_ALERT_WINDOW`, bypass token validation, or
  hide attach failures. Invalid/stale tokens surface as attach errors for device
  diagnosis.
- Copy/Paste/Cut/Select All are left to Chromium and Android's system clipboard;
  the app does not simulate clipboard success. Cookie copying remains a separate
  explicit action and does not reveal cookie values in a dialog.
- Password-manager, file-upload, autofill and selection behavior must be tested
  on the target device/WebView version. Their presence in a test plan is not a
  claim that they work in this build.
- Renderer-window touch/IME, placement and clipboard behavior still require
  device security testing. No runtime acceptance is inferred from a successful
  compile or APK assembly.
