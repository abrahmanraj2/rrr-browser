# Extension compatibility

Android WebView is Chromium-based but does not implement the desktop Chrome
WebExtension platform. This project does not display fake installed extensions
and does not claim Chrome Web Store compatibility.

A future custom Chromium adapter must separately verify:

- extension install/uninstall and profile-specific enable/disable;
- extension permissions and user consent;
- content scripts and isolated worlds;
- background pages/service workers and event lifetime;
- extension popups and options pages;
- `chrome.tabs`, `chrome.cookies`, `chrome.storage`, `webRequest`,
  `declarativeNetRequest`, scripting and other requested APIs;
- per-profile extension storage and cleanup;
- renderer/service-worker crash recovery.

Unsupported APIs must be reported as unsupported, never emulated with a fake
success response.

## Entry points in this spike

The Extensions screen can open the Chrome Web Store in an external browser and
can let the user select a file for inspection. These are real Android actions,
but neither action installs or executes an extension. A selected file is not
copied into a profile and no success response is fabricated.
