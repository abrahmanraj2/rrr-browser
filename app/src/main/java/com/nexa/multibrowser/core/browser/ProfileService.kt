package com.nexa.multibrowser.core.browser

import android.app.Service
import android.content.Intent
import android.view.ContextThemeWrapper
import android.net.http.SslError
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebSettings
import android.util.Log
import org.json.JSONObject
import org.json.JSONArray
import org.json.JSONTokener

/**
 * Hosts exactly one WebView in one app process.
 *
 * The process is declared as :p1..:p4 in the manifest. NexaApp has already set
 * a unique WebView data directory suffix in that process. NativeProfileWindow
 * renders the real WebView in a renderer-owned Activity-token Dialog on every
 * API level. Native WebView input remains available; the optional custom editor
 * is explicitly user-invoked and does not create a synthetic InputConnection.
 */
abstract class ProfileService : Service() {
    abstract val profileId: Int

    private val tag = "NexaProfile$profileId"
    private var webView: WebView? = null
    private val nativeWindow by lazy(LazyThreadSafetyMode.NONE) {
        NativeProfileWindow(
            service = this,
            webViewProvider = { ensureWebView() },
            onPageTouched = ::sendPageTouched,
            onPageTapped = { _, _ -> }, // Page fields use the native keyboard.
            onPageBack = ::sendPageBack
        )
    }
    private var client: Messenger? = null
    private var loading = false
    private var progress = 0
    private var lastError: String? = null
    private var attachError: String? = null
    private var currentLanguage = "en-US"
    private var homeUrl = "https://www.google.com"
    private var pageZoom = 100
    private var homeShortcuts = listOf<HomeShortcut>()

    private val mainHandler = Handler(Looper.getMainLooper())
    private val incomingHandler = Handler(Looper.getMainLooper()) { message ->
        handleMessage(message)
        true
    }
    private val messenger = Messenger(incomingHandler)

    override fun onBind(intent: Intent?): IBinder = messenger.binder

    override fun onDestroy() {
        nativeWindow.release()
        webView?.stopLoading()
        webView?.destroy()
        webView = null
        client = null
        super.onDestroy()
    }

    private fun ensureWebView(): WebView {
        webView?.let { return it }
        val themedContext = ContextThemeWrapper(nativeWindow.displayContext(), android.R.style.Theme_DeviceDefault_NoActionBar)
        // ProfileWebView only logs the native superclass callbacks; Chromium
        // still supplies the real InputConnection and editor behavior.
        val view = ProfileWebView(themedContext)
        view.isFocusable = true
        view.isFocusableInTouchMode = true
        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            allowFileAccessFromFileURLs = false
            allowUniversalAccessFromFileURLs = false
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            useWideViewPort = true
            loadWithOverviewMode = true
            mediaPlaybackRequiresUserGesture = true
            cacheMode = WebSettings.LOAD_DEFAULT
            safeBrowsingEnabled = true
            // Page zoom is applied with CSS zoom below; do not scale text twice.
            textZoom = 100
        }
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                // Ordinary web links must remain in this profile's WebView.
                if (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) {
                    return false
                }
                return handleHomeShortcut(uri)
            }

            @Suppress("DEPRECATION")
            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                val uri = url?.let { Uri.parse(it) } ?: return false
                if (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) {
                    return false
                }
                return handleHomeShortcut(uri)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                loading = true
                lastError = null
                sendState()
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                loading = false
                progress = 100
                applyPageZoom()
                injectLanguage()
                sendState()
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    loading = false
                    lastError = error?.description?.toString() ?: "Page failed to load"
                    sendState()
                }
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?
            ) {
                if (request?.isForMainFrame == true) {
                    lastError = "HTTP ${errorResponse?.statusCode ?: "error"}"
                    sendState()
                }
            }

            override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                // Never bypass certificate errors silently.
                handler?.cancel()
                lastError = "Certificate error blocked"
                sendState()
            }
        }
        view.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progress = newProgress
                loading = newProgress < 100
                sendState()
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                sendState()
            }

            override fun onPermissionRequest(request: android.webkit.PermissionRequest?) {
                // Permission prompts are denied by default; no silent camera/mic access.
                request?.deny()
            }
        }
        webView = view
        view.loadUrl("about:blank")
        return view
    }

    private fun handleMessage(message: Message) {
        val data = message.data ?: Bundle()
        when (message.what) {
            ProfileProtocol.MSG_ATTACH -> attach(message)
            ProfileProtocol.MSG_DETACH -> nativeWindow.detach()
            ProfileProtocol.MSG_RELAYOUT -> nativeWindow.relayout(
                ProfileViewport.fromBundle(data),
                data.getBinder(ProfileProtocol.KEY_ACTIVITY_TOKEN)
            )
            ProfileProtocol.MSG_SET_PAGE_FOCUSABLE -> nativeWindow.setPageFocusable(
                data.getBoolean(ProfileProtocol.KEY_FOCUSABLE)
            )
            ProfileProtocol.MSG_SET_EDITABLE_VALUE -> setEditableFieldValue(
                data.getString(ProfileProtocol.KEY_FIELD_KEY).orEmpty(),
                data.getString(ProfileProtocol.KEY_FIELD_VALUE).orEmpty()
            )
            ProfileProtocol.MSG_SET_ZOOM -> setPageZoom(data.getInt(ProfileProtocol.KEY_ZOOM, 100))
            ProfileProtocol.MSG_ZOOM_IN -> setPageZoom(pageZoom + 10)
            ProfileProtocol.MSG_ZOOM_OUT -> setPageZoom(pageZoom - 10)
            ProfileProtocol.MSG_RESET_ZOOM -> setPageZoom(100)
            ProfileProtocol.MSG_NAVIGATE -> {
                val url = UrlUtil.normalizeUrl(data.getString(ProfileProtocol.KEY_URL).orEmpty())
                ensureWebView().loadUrl(url)
            }
            ProfileProtocol.MSG_BACK -> if (ensureWebView().canGoBack()) ensureWebView().goBack()
            ProfileProtocol.MSG_FORWARD -> if (ensureWebView().canGoForward()) ensureWebView().goForward()
            ProfileProtocol.MSG_RELOAD -> ensureWebView().reload()
            ProfileProtocol.MSG_STOP -> ensureWebView().stopLoading()
            ProfileProtocol.MSG_HOME -> showAppHome()
            ProfileProtocol.MSG_APP_HOME -> showAppHome()
            ProfileProtocol.MSG_RESTORE -> {
                val savedUrl = data.getString(ProfileProtocol.KEY_URL).orEmpty()
                when {
                    savedUrl == ProfileProtocol.APP_HOME_URL -> showAppHome()
                    UrlUtil.isWebUrl(savedUrl) -> ensureWebView().loadUrl(savedUrl)
                    else -> showAppHome()
                }
            }
            ProfileProtocol.MSG_SET_HOME_SHORTCUTS -> {
                readHomeShortcuts(data.getString(ProfileProtocol.KEY_SHORTCUTS).orEmpty())
            }
            ProfileProtocol.MSG_SET_HOME -> {
                homeUrl = UrlUtil.normalizeUrl(data.getString(ProfileProtocol.KEY_URL).orEmpty())
            }
            ProfileProtocol.MSG_SET_UA -> {
                val value = data.getString(ProfileProtocol.KEY_USER_AGENT).orEmpty().trim()
                if (value.isNotEmpty() && !value.any { it.code < 32 }) {
                    ensureWebView().settings.userAgentString = value
                    sendState()
                }
            }
            ProfileProtocol.MSG_SET_LANGUAGE -> {
                currentLanguage = data.getString(ProfileProtocol.KEY_LANGUAGE) ?: "en-US"
                injectLanguage()
            }
            ProfileProtocol.MSG_CLEAR_COOKIES -> CookieManager.getInstance().removeAllCookies {
                mainHandler.post {
                    CookieManager.getInstance().flush()
                    sendState()
                    message.replyTo?.let { reply -> sendSafely(reply, stateMessage()) }
                }
            }
            ProfileProtocol.MSG_CLEAR_SESSION_COOKIES -> CookieManager.getInstance().removeSessionCookies {
                mainHandler.post {
                    CookieManager.getInstance().flush()
                    sendState()
                }
            }
            ProfileProtocol.MSG_SET_COOKIE -> {
                val url = data.getString(ProfileProtocol.KEY_URL).orEmpty()
                val cookie = data.getString(ProfileProtocol.KEY_COOKIE).orEmpty()
                if (UrlUtil.isWebUrl(url) && cookie.isNotBlank()) {
                    CookieManager.getInstance().setCookie(url, cookie)
                    CookieManager.getInstance().flush()
                }
            }
            ProfileProtocol.MSG_GET_COOKIES -> {
                val url = data.getString(ProfileProtocol.KEY_URL).orEmpty()
                val cookies = if (UrlUtil.isWebUrl(url)) CookieManager.getInstance().getCookie(url).orEmpty() else ""
                val response = Message.obtain(null, ProfileProtocol.MSG_COOKIES).apply {
                    this.data = Bundle().apply {
                        putString(ProfileProtocol.KEY_COOKIES, cookies)
                        putString(ProfileProtocol.KEY_REQUEST_ID, data.getString(ProfileProtocol.KEY_REQUEST_ID))
                    }
                }
                message.replyTo?.let { reply -> sendSafely(reply, response) }
            }
            ProfileProtocol.MSG_CLEAR_DATA -> clearWebsiteData()
            ProfileProtocol.MSG_CLEAR_HISTORY -> {
                ensureWebView().clearHistory()
                ensureWebView().clearFormData()
                sendState()
            }
            else -> Log.w(tag, "Unknown message ${message.what}")
        }
    }

    private fun setPageZoom(percent: Int) {
        pageZoom = percent.coerceIn(50, 200)
        applyPageZoom()
        sendState()
    }

    private fun applyPageZoom() {
        val view = webView ?: return
        val zoom = (pageZoom / 100.0).toString()
        val quotedZoom = JSONObject.quote(zoom)
        view.evaluateJavascript(
            "document.documentElement.style.setProperty('zoom', $quotedZoom, 'important');",
            null
        )
    }

    /** A real local document whose cards come from the user's Room shortcuts. */
    private fun showAppHome() {
        val view = ensureWebView()
        view.loadDataWithBaseURL(
            ProfileProtocol.APP_HOME_URL,
            buildAppHomeHtml(),
            "text/html",
            "UTF-8",
            ProfileProtocol.APP_HOME_URL
        )
    }

    private fun readHomeShortcuts(value: String) {
        val parsed = mutableListOf<HomeShortcut>()
        try {
            val array = JSONArray(value)
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val url = item.optString("url")
                val targetWindow = item.optInt("targetWindow", 0)
                val name = item.optString("name").ifBlank { url }
                if (UrlUtil.isWebUrl(url) && targetWindow in 1..4) {
                    parsed += HomeShortcut(name, url, targetWindow)
                }
            }
            homeShortcuts = parsed
            // Refresh an already visible Home document; do not interrupt another page.
            if (visibleUrl(webView) == ProfileProtocol.APP_HOME_URL) showAppHome()
        } catch (_: Exception) {
            // Keep the last valid shortcut list if a malformed IPC payload arrives.
        }
    }

    private fun buildAppHomeHtml(): String {
        val cards = homeShortcuts.joinToString("") { item ->
            val href = "nexa://open?url=${Uri.encode(item.url)}&amp;window=${item.targetWindow}"
            "<a class=\"card\" href=\"$href\"><b>${escapeHtml(item.name)}</b>" +
                "<span>W${item.targetWindow} · ${escapeHtml(item.url)}</span></a>"
        }
        val shortcutContent = if (cards.isEmpty()) {
            "<p class=\"note\">No saved shortcuts yet. Add them in the RRR Browser Home tab.</p>"
        } else {
            "<div class=\"grid\">$cards</div>"
        }
        return """
            <!doctype html>
            <html><head><meta name="viewport" content="width=device-width,initial-scale=1">
            <style>
              body{margin:0;padding:18px;background:#0b1220;color:#eef7ff;font-family:Arial,sans-serif}
              h1{font-size:22px;margin:0 0 4px;color:#55d9ff} p{color:#a9b8ca;font-size:13px}
              .search{display:flex;gap:8px;margin:16px 0}.search input{flex:1;min-width:0;padding:11px;border:1px solid #55d9ff;border-radius:8px;background:#111d30;color:white;font-size:14px}
              .search button{padding:10px 14px;border:0;border-radius:8px;background:#55d9ff;color:#07111f;font-weight:bold}
              .grid{display:grid;grid-template-columns:1fr 1fr;gap:10px}a.card{display:block;padding:14px;border:1px solid #33415c;border-radius:10px;background:#111d30;color:#eef7ff;text-decoration:none;min-height:54px}
              a.card:hover{border-color:#55d9ff}a.card b{display:block;font-size:15px}a.card span{display:block;margin-top:5px;color:#a9b8ca;font-size:11px;word-break:break-all}
              .note{font-size:11px;margin-top:14px}
            </style></head><body>
            <h1>RRR Browser Home</h1><p>Profile P0$profileId · your saved shortcuts</p>
            <form class="search" onsubmit="event.preventDefault();var q=document.getElementById('q').value;window.location.href='https://www.google.com/search?q='+encodeURIComponent(q);">
              <input id="q" name="q" type="search" placeholder="Search the web" aria-label="Search the web">
              <button type="submit">Go</button>
            </form>
            $shortcutContent
            <p class="note">Shortcut cards open in their assigned window. Edit shortcuts in the app Home tab.</p>
            </body></html>
        """.trimIndent()
    }

    private fun escapeHtml(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    /** Validate and route only the private home-shortcut scheme to the UI process. */
    private fun handleHomeShortcut(uri: Uri): Boolean {
        if (uri.scheme != "nexa" || uri.host != "open") return false
        val targetWindow = uri.getQueryParameter("window")?.toIntOrNull()
        val url = uri.getQueryParameter("url").orEmpty()
        if (targetWindow == null || targetWindow !in 1..4 || !UrlUtil.isWebUrl(url)) return true
        val response = Message.obtain(null, ProfileProtocol.MSG_HOME_SHORTCUT).apply {
            data = Bundle().apply {
                putString(ProfileProtocol.KEY_URL, url)
                putInt(ProfileProtocol.KEY_TARGET_WINDOW, targetWindow)
            }
        }
        client?.let { target -> sendSafely(target, response) }
        return true
    }

    private fun attach(message: Message) {
        client = message.replyTo
        val data = message.data
        val displayId = data.getInt(ProfileProtocol.KEY_DISPLAY_ID, 0)
        val viewport = ProfileViewport.fromBundle(data)
        try {
            nativeWindow.attach(
                activityToken = data.getBinder(ProfileProtocol.KEY_ACTIVITY_TOKEN),
                displayId = displayId,
                viewport = viewport
            )
            attachError = null
            sendState()
        } catch (error: Throwable) {
            Log.e(tag, "attach failed", error)
            attachError = error.message ?: "Unable to attach profile surface"
            sendError(error.message ?: "Unable to attach profile surface")
        }
    }

    private fun sendPageTouched() {
        client?.let { target ->
            sendSafely(target, Message.obtain(null, ProfileProtocol.MSG_PAGE_TOUCHED))
        }
    }

    private fun sendPageTapped(x: Float, y: Float) {
        val view = webView ?: return
        view.evaluateJavascript(editableFieldScript(x, y)) { result ->
            val fieldJson = editableFieldJson(result)
            if (fieldJson != null) {
                val response = Message.obtain(null, ProfileProtocol.MSG_PAGE_EDITOR).apply {
                    data = Bundle().apply {
                        putString(ProfileProtocol.KEY_FIELD_JSON, fieldJson)
                    }
                }
                client?.let { target -> sendSafely(target, response) }
            }
        }
    }

    /** Decode both object results and JSON-string results from WebView. */
    private fun editableFieldJson(result: String?): String? {
        if (result.isNullOrBlank() || result == "null") return null
        return try {
            when (val value = JSONTokener(result).nextValue()) {
                is JSONObject -> value.toString()
                is String -> {
                    val nested = JSONTokener(value).nextValue()
                    (nested as? JSONObject)?.toString()
                }
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    /** Apply only the keyed field selected by the explicit custom editor. */
    private fun setEditableFieldValue(key: String, value: String) {
        if (key.isBlank()) return
        val view = webView ?: return
        val quotedKey = JSONObject.quote(key)
        val quotedValue = JSONObject.quote(value)
        val script = """
            (function() {
              try {
                var el = window.__nexaActiveEditableElement;
                if (!el || window.__nexaActiveEditableKey !== $quotedKey || !el.isConnected) {
                  return false;
                }
                if (el.isContentEditable) {
                  el.textContent = $quotedValue;
                } else {
                  el.value = $quotedValue;
                }
                el.dispatchEvent(new Event('input', { bubbles: true }));
                el.dispatchEvent(new Event('change', { bubbles: true }));
                window.__nexaActiveEditableElement = null;
                window.__nexaActiveEditableKey = null;
                return true;
              } catch (e) {
                return false;
              }
            })()
        """.trimIndent()
        view.evaluateJavascript(script) { result ->
            if (result == "false") {
                Log.w(tag, "Custom editor could not update the page field")
            }
        }
    }

    /** Read-only metadata capture; password values are intentionally omitted. */
    private fun editableFieldScript(x: Float, y: Float): String = """
        (function() {
          try {
            var ratio = window.devicePixelRatio || 1;
            var target = document.elementFromPoint($x / ratio, $y / ratio);
            if (target && target.closest &&
                target.closest('a, button, input[type="submit"], input[type="button"]')) {
              return null;
            }
            var el = document.activeElement;
            if (!el) return null;
            var tag = (el.tagName || '').toUpperCase();
            var type = (el.getAttribute('type') || '').toLowerCase();
            var textTypes = ['text', 'password', 'email', 'number', 'tel', 'search', 'url', 'date', 'datetime-local', 'time', 'month', 'week'];
            var editable = el.isContentEditable || tag === 'TEXTAREA' ||
              (tag === 'INPUT' && (textTypes.indexOf(type) >= 0 || type === ''));
            if (!editable) return null;
            var key = 'field_' + Date.now() + '_' + Math.floor(Math.random() * 1000000);
            window.__nexaActiveEditableElement = el;
            window.__nexaActiveEditableKey = key;
            var value = '';
            if (type !== 'password') {
              value = el.isContentEditable ? el.textContent : el.value;
            }
            return {
              key: key,
              tagName: tag,
              inputType: el.isContentEditable ? 'contenteditable' : (type || 'text'),
              value: value == null ? '' : String(value),
              placeholder: el.getAttribute('placeholder') || '',
              name: el.getAttribute('name') || '',
              id: el.id || ''
            };
          } catch (e) {
            return null;
          }
        })()
    """.trimIndent()

    private fun sendPageBack() {
        client?.let { target ->
            sendSafely(target, Message.obtain(null, ProfileProtocol.MSG_PAGE_BACK))
        }
    }

    private fun clearWebsiteData() {
        val view = ensureWebView()
        val cookies = CookieManager.getInstance()
        // Wait for CookieManager's asynchronous completion before flushing and
        // reporting the profile state. All work stays in this profile process.
        cookies.removeAllCookies {
            mainHandler.post {
                cookies.flush()
                WebStorage.getInstance().deleteAllData()
                view.clearCache(true)
                view.clearHistory()
                view.clearFormData()
                view.clearSslPreferences()
                lastError = null
                sendState()
            }
        }
    }

    private fun injectLanguage() {
        val view = webView ?: return
        val language = JSONObject.quote(currentLanguage)
        val script = """
            (function(){
              try {
                Object.defineProperty(navigator, 'language', {get:function(){return $language;}});
                Object.defineProperty(navigator, 'languages', {get:function(){return [$language];}});
              } catch (e) {}
            })();
        """.trimIndent()
        view.evaluateJavascript(script, null)
    }

    /**
     * The local Home document reports its data: URL. It is the only data: page
     * the app loads, so report it under the Home address.
     */
    private fun visibleUrl(view: WebView?): String? {
        val url = view?.url ?: return null
        return if (url.startsWith("data:text/html")) ProfileProtocol.APP_HOME_URL else url
    }

    private fun stateMessage(): Message = Message.obtain(null, ProfileProtocol.MSG_STATE).apply {
        this.data = Bundle().apply {
            val view = webView
            val url = visibleUrl(view) ?: "about:blank"
            putInt(ProfileProtocol.KEY_PROFILE_ID, profileId)
            putString(ProfileProtocol.KEY_URL, url)
            val title = view?.title?.takeUnless { it.startsWith("data:") }
            putString(ProfileProtocol.KEY_TITLE, title ?: if (url == ProfileProtocol.APP_HOME_URL) "Home" else "New tab")
            putBoolean(ProfileProtocol.KEY_LOADING, loading)
            putInt(ProfileProtocol.KEY_PROGRESS, progress)
            putBoolean(ProfileProtocol.KEY_CAN_GO_BACK, view?.canGoBack() == true)
            putBoolean(ProfileProtocol.KEY_CAN_GO_FORWARD, view?.canGoForward() == true)
            putBoolean(ProfileProtocol.KEY_SECURE, url.startsWith("https://", true))
            putInt(ProfileProtocol.KEY_ZOOM, pageZoom)
            putString(ProfileProtocol.KEY_MESSAGE, attachError ?: lastError)
        }
    }

    private fun sendState() {
        val target = client
        if (target != null) sendSafely(target, stateMessage())
    }

    private fun sendError(message: String) {
        lastError = message
        sendState()
        client?.let { target ->
            sendSafely(target, Message.obtain(null, ProfileProtocol.MSG_ERROR).apply {
                this.data = Bundle().apply { putString(ProfileProtocol.KEY_MESSAGE, message) }
            })
        }
    }

    private fun sendSafely(target: Messenger, message: Message) {
        try {
            target.send(message)
        } catch (error: RemoteException) {
            Log.w(tag, "Profile UI disconnected", error)
        }
    }


}

class P1ProfileService : ProfileService() { override val profileId: Int get() = 1 }
class P2ProfileService : ProfileService() { override val profileId: Int get() = 2 }
class P3ProfileService : ProfileService() { override val profileId: Int get() = 3 }
class P4ProfileService : ProfileService() { override val profileId: Int get() = 4 }
