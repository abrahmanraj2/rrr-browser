# Device acceptance test plan — NOT RUN in this environment

Run on an Android 11+ physical device/emulator with WebView installed. The
primary target for this follow-up is Android 13/API 33; every API level now uses
the same renderer-owned Activity-token window path, so also test API 30–32 and
a current API level. Record device, Android/API, WebView version, APK SHA-256
and timestamps. Do not infer a pass from compilation.

`adb devices` returned no devices during this work. Every row below is pending.

## Native input and window matrix

For **each** of W1/P01, W2/P02, W3/P03 and W4/P04 independently:

| Test | Procedure | Expected result / evidence |
|---|---|---|
| Field types | Tap text, password, email, number, tel, search, textarea and contenteditable fields | The explicit custom PageInputDialog opens for the intended field; Apply updates that field. Native IME behavior is recorded separately |
| Custom editor privacy | Open the custom editor on a password field and inspect IPC/logcat | Existing password value is not read, sent to the UI, or logged; no automatic login or CAPTCHA filling occurs |
| Link navigation | Tap ordinary HTTP(S) links and buttons in every profile | Links navigate in the intended profile WebView and do not open the custom editor |
| Login/registration/search/OTP | Use Facebook Mobile login, Google Login, Gmail, Google Search, a normal HTML form and a JavaScript-created form; enter an OTP manually | Focus, typing, delete, submit and navigation reach the intended profile/form; no credentials are logged |
| Native callbacks | With logcat tag `NexaNativeInput`, focus fields and inspect `onCheckIsTextEditor` / `onCreateInputConnection`; inspect `dumpsys input_method` | Debug logs show the real WebView superclass callback results and a non-null native connection where expected; no `BaseInputConnection` substitute is present |
| Touch gestures | Perform DOWN/UP taps, drags, long-press and selection-handle drags | Native WebView receives the original gesture stream; scrolling, long-press and selection are not duplicated or consumed by Compose |
| Selection/clipboard | Select text and use Copy, Cut, Paste and Select All | Handles and floating toolbar appear; operations use Android's system clipboard and affect only the focused field |
| Password privacy | Focus password fields and use the system password manager/autofill UI | Existing values are never copied into an app dialog or debug log; the custom editor starts with a blank password value; manager behavior is recorded separately, not assumed |
| Special inputs | Test date, number, decimal, tel and file inputs | Native input types and pickers behave correctly; file-upload success is reported only if actually completed |
| Address bar | Edit an address, then tap a page field; repeat in the other direction | Address-bar IME and page IME hand off without losing the address text, page value or 2×2 layout |
| Keyboard/layout | Open and close the IME, minimize/restore, maximize and swap W1/W2 | All four cells retain their layout and independent profile state; no black screen or stale window bounds |
| Insets | Repeat with the keyboard open in portrait and landscape | Address bar and active page remain visible above the IME; renderer bounds follow host layout without covering other profiles |
| Back/navigation | Press Back while a page window owns focus | Browser history/navigation is handled by the intended profile, not by dismissing its session |

Also test Facebook Mobile, Google Login, Gmail and Google Search on the actual
device with manual credentials. Do not use or log real passwords in test notes.

## Isolation and existing features

| Test | Procedure | Expected result |
|---|---|---|
| P01/P02 cookie isolation | Set different test cookies through P01 and P02 cookie tools; read each back | Each process returns only its own value |
| Clear isolation | Clear P01 cookies; read P01 and P02 | P01 empty; P02 unchanged |
| Website-data clear | Use Clear website data in P01, wait for completion, then inspect P01/P02 | Asynchronous cookie clearing completes before state update; P01 available data is cleared and P02 remains unchanged |
| UA isolation | Assign different UAs to P01 and P02 and inspect each page's navigator.userAgent | Values remain profile-specific |
| Proxy isolation/fail-closed | Configure P01 proxy and P03 differently in the future engine; force P01 proxy failure | P03 unaffected; P01 errors without a direct request. This build does not claim proxy routing |
| History/navigation isolation | Navigate different pages in all four windows | Back/forward/history remains per profile |
| Window swap | Swap W1/W2 and interact with both | UI slots change; profile data, focus and sessions do not exchange |
| Close/minimize one window | Close/minimize one profile surface | Other three processes/sessions remain alive |
| Restart recovery | Navigate a profile, restart app, restore | Last saved URL returns; full Chromium history/form state is not claimed |
| Certificate errors | Open a site with an invalid certificate | Error is shown; no silent proceed |
| Page zoom | Set 50%, 100%, 200% in one profile and apply 125% to all four | CSS page scaling is bounded, persisted per profile, and other profiles retain their own values until apply-all |
| Compact navigation | Enter a bare domain and a search phrase using IME Go and the Go button | Both navigate correctly without clipping readable URL text |
| App Home | Open Tabs immediately after launch and use each tab Home button | Every tab uses the built-in RRR Browser Home with Room shortcuts, working search and assigned-window routing |
| One-tap cookie copy | Use the profile menu cookie-copy action | Only the intended profile's cookies are copied after explicit user action |
| Apply-all settings | Change UA, language, homepage and zoom for one profile and apply to all four | Room and all four controllers receive the requested configuration; website data is not copied |
| Extension entry points | Open the store in a tab/external browser and select a test file | Store navigation works as a navigation action only; no extension is installed/executed or reported as installed |
| Automation | Attempt to enable/run the initial automation UI | Execution remains disabled |

The current spike has JVM unit tests for URL normalization and workspace state.
Those tests do not cover Android window tokens, Chromium InputConnection, IME,
selection, clipboard, file upload or process isolation. Native input/IME,
rendering, zoom and isolation must be verified on a device before any acceptance
claim is made.
