package com.nexa.multibrowser.core.browser

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import android.view.View
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

/**
 * UI-process handle for one profile process.
 *
 * A controller belongs to a profile ID, never to a grid slot. Swapping two
 * windows therefore changes only their presentation, not their WebView/session.
 */
class ProfileController(context: Context, val profileId: Int) {

    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(BrowserState(profileId))
    val state: StateFlow<BrowserState> = _state.asStateFlow()
    var onHomeShortcut: ((url: String, targetWindow: Int) -> Unit)? = null
    var onUrlChanged: ((url: String) -> Unit)? = null
    var onPageTouched: (() -> Unit)? = null
    var onEditableField: ((EditableField) -> Unit)? = null

    private val serviceClass = when (profileId) {
        1 -> P1ProfileService::class.java
        2 -> P2ProfileService::class.java
        3 -> P3ProfileService::class.java
        4 -> P4ProfileService::class.java
        else -> throw IllegalArgumentException("Profile ID must be 1..4")
    }

    private var service: Messenger? = null
    private var bound = false
    private var hostView: View? = null
    private var attachedView: View? = null
    private var attachedToken: IBinder? = null
    private var attachedDisplayId: Int? = null
    private var attachRetryPosted = false
    private val pendingMessages = mutableListOf<Message>()
    private val cookieCallbacks = mutableMapOf<String, (String) -> Unit>()
    // Replayed when a killed profile process comes back.
    private val settings = mutableMapOf<Int, Bundle>()
    private var lostUrl: String? = null

    private val replyMessenger = Messenger(Handler(Looper.getMainLooper()) { message ->
        handleReply(message)
        true
    })

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (binder == null) return
            service = Messenger(binder)
            val queued = pendingMessages.toList()
            pendingMessages.clear()
            // A new binder connection must reattach even if the view is unchanged.
            attachedView = null
            attachedToken = null
            attachedDisplayId = null
            if (lostUrl != null) {
                settings.forEach { (what, data) ->
                    sendNow(Message.obtain(null, what).apply { this.data = data })
                }
            }
            hostView?.let { attach(it) }
            queued.forEach { sendNow(it) }
            lostUrl?.let { restore(it) }
            lostUrl = null
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            lostUrl = _state.value.url
            service = null
            attachedView = null
            attachedToken = null
            attachedDisplayId = null
            _state.value = _state.value.copy(error = "Profile process disconnected")
        }
    }

    fun bind() {
        if (bound) return
        bound = appContext.bindService(
            Intent(appContext, serviceClass),
            connection,
            Context.BIND_AUTO_CREATE
        )
        if (!bound) {
            _state.value = _state.value.copy(error = "Unable to bind profile process")
        }
    }

    fun unbind() {
        sendNow(Message.obtain(null, ProfileProtocol.MSG_DETACH))
        pendingMessages.forEach { it.recycle() }
        pendingMessages.clear()
        if (bound) {
            try {
                appContext.unbindService(connection)
            } catch (_: IllegalArgumentException) {
                // Already unbound by the system.
            }
        }
        bound = false
        service = null
        hostView = null
        attachedView = null
        attachedToken = null
        attachedDisplayId = null
        cookieCallbacks.clear()
        onPageTouched = null
        onEditableField = null
    }

    fun attach(view: View) {
        val forceAttach = attachedView !== view
        hostView = view
        sendAttach(view, forceAttach)
    }

    fun relayout(view: View) {
        if (hostView !== view || view.width <= 0 || view.height <= 0) return
        // The first attach is skipped while the view still has no size, so the
        // first layout has to perform it. Relayout alone creates no window.
        if (attachedView !== view) {
            sendAttach(view)
            return
        }
        val data = viewportFor(view).toBundle()
        // The renderer Dialog always uses the host Activity token, including
        // when the IME changes the host layout on every API level.
        activityTokenFor(view)?.let {
            data.putBinder(ProfileProtocol.KEY_ACTIVITY_TOKEN, it)
        }
        sendMessage(Message.obtain(null, ProfileProtocol.MSG_RELAYOUT).apply { this.data = data })
    }

    fun detach(view: View? = null) {
        if (view != null && hostView !== view) return
        sendNow(Message.obtain(null, ProfileProtocol.MSG_DETACH))
        hostView = null
        attachedView = null
        attachedToken = null
        attachedDisplayId = null
    }

    /** Let the host Activity yield its editor/window focus to this profile. */
    fun setPageFocusable(focusable: Boolean) {
        // All API levels use the renderer-owned Activity-token Dialog.
        sendCommand(
            ProfileProtocol.MSG_SET_PAGE_FOCUSABLE,
            Bundle().apply { putBoolean(ProfileProtocol.KEY_FOCUSABLE, focusable) }
        )
    }

    /** Notify the Compose host that a native page surface was touched. */
    fun notifyPageTouched() {
        onPageTouched?.invoke()
    }

    fun navigate(input: String) = sendCommand(ProfileProtocol.MSG_NAVIGATE, urlBundle(UrlUtil.normalizeUrl(input)))
    fun back() = sendCommand(ProfileProtocol.MSG_BACK)
    fun forward() = sendCommand(ProfileProtocol.MSG_FORWARD)
    fun reload() = sendCommand(ProfileProtocol.MSG_RELOAD)
    fun stop() = sendCommand(ProfileProtocol.MSG_STOP)
    fun home() = sendCommand(ProfileProtocol.MSG_HOME)
    fun appHome() = sendCommand(ProfileProtocol.MSG_APP_HOME)
    fun restore(url: String) = sendCommand(ProfileProtocol.MSG_RESTORE, urlBundle(url))
    fun setHomeShortcuts(items: List<HomeShortcut>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject()
                    .put("name", item.name)
                    .put("url", item.url)
                    .put("targetWindow", item.targetWindow.coerceIn(1, 4))
            )
        }
        sendCommand(
            ProfileProtocol.MSG_SET_HOME_SHORTCUTS,
            Bundle().apply { putString(ProfileProtocol.KEY_SHORTCUTS, array.toString()) }
        )
    }
    fun setHomepage(value: String) = sendCommand(
        ProfileProtocol.MSG_SET_HOME,
        Bundle().apply { putString(ProfileProtocol.KEY_URL, UrlUtil.normalizeUrl(value)) }
    )
    fun setUserAgent(value: String) = sendCommand(
        ProfileProtocol.MSG_SET_UA,
        Bundle().apply { putString(ProfileProtocol.KEY_USER_AGENT, value) }
    )
    fun setLanguage(value: String) = sendCommand(
        ProfileProtocol.MSG_SET_LANGUAGE,
        Bundle().apply { putString(ProfileProtocol.KEY_LANGUAGE, value) }
    )
    fun setPageZoom(percent: Int) = sendCommand(
        ProfileProtocol.MSG_SET_ZOOM,
        Bundle().apply { putInt(ProfileProtocol.KEY_ZOOM, percent.coerceIn(50, 200)) }
    )
    fun zoomIn() = sendCommand(ProfileProtocol.MSG_ZOOM_IN)
    fun zoomOut() = sendCommand(ProfileProtocol.MSG_ZOOM_OUT)
    fun resetZoom() = sendCommand(ProfileProtocol.MSG_RESET_ZOOM)
    fun clearCookies() = sendCommand(ProfileProtocol.MSG_CLEAR_COOKIES)
    fun clearSessionCookies() = sendCommand(ProfileProtocol.MSG_CLEAR_SESSION_COOKIES)
    fun clearWebsiteData() = sendCommand(ProfileProtocol.MSG_CLEAR_DATA)
    fun clearHistory() = sendCommand(ProfileProtocol.MSG_CLEAR_HISTORY)

    /** Apply only the field explicitly selected by the user's custom editor. */
    fun setEditableFieldValue(key: String, value: String) = sendCommand(
        ProfileProtocol.MSG_SET_EDITABLE_VALUE,
        Bundle().apply {
            putString(ProfileProtocol.KEY_FIELD_KEY, key)
            putString(ProfileProtocol.KEY_FIELD_VALUE, value)
        }
    )

    fun setCookie(url: String, cookie: String) = sendCommand(
        ProfileProtocol.MSG_SET_COOKIE,
        Bundle().apply {
            putString(ProfileProtocol.KEY_URL, url)
            putString(ProfileProtocol.KEY_COOKIE, cookie)
        }
    )

    fun requestCookies(url: String, callback: (String) -> Unit) {
        val requestId = UUID.randomUUID().toString()
        cookieCallbacks[requestId] = callback
        sendMessage(Message.obtain(null, ProfileProtocol.MSG_GET_COOKIES).apply {
            data = Bundle().apply {
                putString(ProfileProtocol.KEY_URL, url)
                putString(ProfileProtocol.KEY_REQUEST_ID, requestId)
            }
            replyTo = replyMessenger
        })
    }

    private fun urlBundle(url: String) = Bundle().apply {
        putString(ProfileProtocol.KEY_URL, url)
    }

    private fun sendCommand(what: Int, data: Bundle = Bundle()) {
        if (what == ProfileProtocol.MSG_SET_HOME || what == ProfileProtocol.MSG_SET_UA ||
            what == ProfileProtocol.MSG_SET_LANGUAGE || what == ProfileProtocol.MSG_SET_ZOOM ||
            what == ProfileProtocol.MSG_SET_HOME_SHORTCUTS
        ) settings[what] = data
        sendMessage(Message.obtain(null, what).apply { this.data = data })
    }

    private fun viewportFor(view: View): ProfileViewport {
        val location = IntArray(2)
        view.getLocationInWindow(location)
        return ProfileViewport(
            x = location[0],
            y = location[1],
            width = view.width.coerceAtLeast(1),
            height = view.height.coerceAtLeast(1)
        )
    }

    /**
     * The Activity's own app token. A TYPE_APPLICATION window is only accepted
     * with this token; View.windowToken identifies a window and is rejected
     * with BadTokenException.
     */
    private fun activityTokenFor(view: View): IBinder? =
        findActivity(view.context)?.window?.attributes?.token

    private tailrec fun findActivity(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> findActivity(context.baseContext)
        else -> null
    }

    private fun sendAttach(view: View, force: Boolean = false) {
        if (service == null || view.width <= 0 || view.height <= 0) return
        val display = view.display ?: return
        val token = activityTokenFor(view)
        if (token == null) {
            if (!attachRetryPosted) {
                attachRetryPosted = true
                view.post {
                    attachRetryPosted = false
                    if (hostView === view && view.isAttachedToWindow) sendAttach(view, force)
                }
            }
            return
        }
        if (!force && attachedView === view && attachedToken == token &&
            attachedDisplayId == display.displayId
        ) return

        val data = viewportFor(view).toBundle()
        data.putInt(ProfileProtocol.KEY_DISPLAY_ID, display.displayId)
        data.putBinder(ProfileProtocol.KEY_ACTIVITY_TOKEN, token)
        sendNow(Message.obtain(null, ProfileProtocol.MSG_ATTACH).apply {
            this.data = data
            replyTo = replyMessenger
        })
        attachedView = view
        attachedToken = token
        attachedDisplayId = display.displayId
    }

    private fun sendMessage(message: Message) {
        val target = service
        if (target == null) {
            if (pendingMessages.size < 32) pendingMessages.add(message)
            else message.recycle()
            return
        }
        sendNow(message)
    }

    private fun sendNow(message: Message) {
        val target = service ?: return
        try {
            target.send(message)
        } catch (error: RemoteException) {
            _state.value = _state.value.copy(error = "Profile process is unavailable")
        }
    }

    @Suppress("DEPRECATION")
    private fun handleReply(message: Message) {
        when (message.what) {
            ProfileProtocol.MSG_STATE -> {
                val next = BrowserState.fromBundle(message.data, profileId)
                if (next.url != _state.value.url) onUrlChanged?.invoke(next.url)
                _state.value = next
            }
            ProfileProtocol.MSG_PAGE_TOUCHED -> notifyPageTouched()
            ProfileProtocol.MSG_PAGE_EDITOR -> {
                val raw = message.data.getString(ProfileProtocol.KEY_FIELD_JSON).orEmpty()
                val field = runCatching {
                    EditableField.fromJson(JSONObject(raw))
                }.getOrNull()
                if (field != null) onEditableField?.invoke(field)
            }
            ProfileProtocol.MSG_PAGE_BACK -> back()
            ProfileProtocol.MSG_HOME_SHORTCUT -> {
                val url = message.data.getString(ProfileProtocol.KEY_URL).orEmpty()
                val targetWindow = message.data.getInt(ProfileProtocol.KEY_TARGET_WINDOW)
                if (UrlUtil.isWebUrl(url) && targetWindow in 1..4) {
                    onHomeShortcut?.invoke(url, targetWindow)
                }
            }
            ProfileProtocol.MSG_COOKIES -> {
                val requestId = message.data.getString(ProfileProtocol.KEY_REQUEST_ID)
                val callback = requestId?.let { cookieCallbacks.remove(it) }
                callback?.invoke(message.data.getString(ProfileProtocol.KEY_COOKIES).orEmpty())
            }
            ProfileProtocol.MSG_ERROR -> {
                _state.value = _state.value.copy(
                    error = message.data.getString(ProfileProtocol.KEY_MESSAGE)
                )
            }
        }
    }
}
