package com.nexa.multibrowser.core.browser

import android.app.Dialog
import android.app.Service
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewTreeObserver
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.webkit.WebView
import android.widget.FrameLayout
import kotlin.math.abs

/**
 * Owns the real WebView presentation for one profile process.
 *
 * Every API level uses a renderer-owned Dialog anchored to the host Activity's
 * window token. The Dialog is a native window container. Native WebView input
 * remains available; the separately requested custom editor uses renderer IPC
 * and never creates a synthetic InputConnection in this class.
 */
class NativeProfileWindow(
    private val service: Service,
    private val webViewProvider: () -> WebView,
    private val onPageTouched: () -> Unit,
    private val onPageTapped: (Float, Float) -> Unit,
    private val onPageBack: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var displayId: Int = Display.DEFAULT_DISPLAY
    private var viewport = ProfileViewport()
    private var activityToken: IBinder? = null
    private var root: FrameLayout? = null
    private var dialog: RendererDialog? = null
    private var pageFocusable = false
    private var tapRunnable: Runnable? = null

    fun displayContext(): Context {
        val displays = service.getSystemService(DisplayManager::class.java)
        val display = displays.getDisplay(displayId)
            ?: displays.getDisplay(Display.DEFAULT_DISPLAY)
        return if (display == null) service else service.createDisplayContext(display)
    }

    /** Attach or reattach the existing WebView without recreating its session. */
    fun attach(
        activityToken: IBinder?,
        displayId: Int,
        viewport: ProfileViewport
    ) {
        detach()
        this.displayId = displayId
        this.viewport = viewport
        this.activityToken = activityToken
        // Start with a touchable renderer window so ordinary links receive
        // their native click. The host URL bar explicitly yields focus later.
        this.pageFocusable = true

        val token = activityToken
            ?: throw IllegalArgumentException("The host Activity window token is missing")
        showDialog(token)
    }

    fun relayout(viewport: ProfileViewport, newActivityToken: IBinder?) {
        this.viewport = viewport
        val currentDialog = dialog ?: return
        val token = newActivityToken ?: activityToken
        if (token == null) return
        if (token != activityToken) {
            activityToken = token
            showDialog(token)
        } else {
            applyDialogViewport(currentDialog)
        }
    }

    /** Hide only the presentation; the WebView and its session stay alive. */
    fun detach() {
        cancelPageEditor()
        hideKeyboard()
        removeDialog()
    }

    fun release() {
        detach()
        root = null
    }

    /** Called by the host Activity when its own editor/toolbars take focus. */
    fun setPageFocusable(focusable: Boolean) {
        pageFocusable = focusable
        dialog?.updateFocusable(focusable)
    }

    private fun hideKeyboard() {
        val focused = root?.findFocus() ?: return
        val inputMethod = service.getSystemService(Context.INPUT_METHOD_SERVICE)
            as? InputMethodManager
        inputMethod?.hideSoftInputFromWindow(focused.windowToken, 0)
    }

    private fun root(): FrameLayout {
        root?.let { return it }
        val container = FrameLayout(displayContext())
        val webView = webViewProvider()
        (webView.parent as? ViewGroup)?.removeView(webView)
        container.addView(
            webView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        root = container
        return container
    }

    private fun showDialog(token: IBinder) {
        removeDialog()
        activityToken = token
        val newDialog = RendererDialog(displayContext(), token)
        try {
            newDialog.setContentView(
                root(),
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
            applyDialogViewport(newDialog)
            newDialog.show()
            // Some WindowManager implementations need the attributes after the
            // DecorView has been added as well as before show().
            applyDialogViewport(newDialog)
            dialog = newDialog
            newDialog.registerWindowFocusListener()
            if (pageFocusable) newDialog.updateFocusable(true)
        } catch (error: Throwable) {
            newDialog.dispose()
            runCatching { newDialog.dismiss() }
            (root().parent as? ViewGroup)?.removeView(root())
            throw error
        }
    }

    private fun removeDialog() {
        val current = dialog
        dialog = null
        current?.dispose()
        if (current != null) runCatching { current.dismiss() }
        (root?.parent as? ViewGroup)?.removeView(root)
    }

    private fun applyDialogViewport(target: RendererDialog) {
        val window = target.window ?: return
        val params = window.attributes
        params.gravity = Gravity.TOP or Gravity.START
        params.x = viewport.x
        params.y = viewport.y
        params.width = viewport.width
        params.height = viewport.height
        params.type = WindowManager.LayoutParams.TYPE_APPLICATION
        params.token = activityToken
        window.attributes = params
    }

    /**
     * After a tap-like gesture, let Chromium finish focusing its editor and
     * ask the profile service for metadata for the explicitly requested custom
     * editor. Scrolls and long-presses do not schedule this callback.
     */
    private fun schedulePageEditorAfterTap(x: Float, y: Float) {
        cancelPageEditor()
        val runnable = Runnable {
            tapRunnable = null
            // The renderer inspects the tapped element itself. Do not make the
            // custom editor depend on the native text-editor callback that may
            // be unavailable in this window configuration.
            runCatching { onPageTapped(x, y) }
        }
        tapRunnable = runnable
        mainHandler.postDelayed(runnable, 350L)
    }

    private fun cancelPageEditor() {
        tapRunnable?.let { mainHandler.removeCallbacks(it) }
        tapRunnable = null
    }

    /**
     * A frameless native window anchored to the host Activity. It supplies the
     * real DecorView needed by WebView's IME, caret, selection handles and
     * floating text toolbar. ADJUST_PAN keeps bottom-row fields visible when
     * the IME opens.
     */
    private inner class RendererDialog(
        context: Context,
        token: IBinder
    ) : Dialog(context) {
        private var heldTouch: MutableList<MotionEvent>? = null
        private var fallback: Runnable? = null
        private var focusListenerRegistered = false
        private var focusRetryCount = 0
        private var tapDownX = 0f
        private var tapDownY = 0f
        private var tapDownTime = 0L
        private var tapCandidate = false
        private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

        private val windowFocusListener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (hasFocus && pageFocusable && heldTouch != null) {
                // Replay after the focus change has finished, so the input
                // method already serves this window when the tap arrives.
                window?.decorView?.post { releaseHeldTouch() }
            }
        }

        init {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            window?.let { window ->
                window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                window.addFlags(
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                )
                window.setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN or
                        WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
                )
                @Suppress("DEPRECATION")
                window.setWindowAnimations(0)
                val params = window.attributes
                params.type = WindowManager.LayoutParams.TYPE_APPLICATION
                params.token = token
                window.attributes = params
                if (!pageFocusable) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
                }
            }
            setCancelable(false)
            setCanceledOnTouchOutside(false)
            setOnDismissListener { dispose() }
        }

        fun registerWindowFocusListener() {
            val decor = window?.decorView ?: return
            if (!focusListenerRegistered && decor.viewTreeObserver.isAlive) {
                decor.viewTreeObserver.addOnWindowFocusChangeListener(windowFocusListener)
                focusListenerRegistered = true
            }
            if (pageFocusable && heldTouch != null && decor.hasWindowFocus()) {
                releaseHeldTouch()
            }
        }

        private fun unregisterWindowFocusListener() {
            if (!focusListenerRegistered) return
            val decor = window?.decorView
            if (decor != null && decor.viewTreeObserver.isAlive) {
                decor.viewTreeObserver.removeOnWindowFocusChangeListener(windowFocusListener)
            }
            focusListenerRegistered = false
        }

        fun updateFocusable(focusable: Boolean) {
            pageFocusable = focusable
            val window = window ?: return
            if (focusable) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
                registerWindowFocusListener()
                if (window.decorView.hasWindowFocus()) releaseHeldTouch()
            } else {
                window.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
                clearHeldTouch()
                tapCandidate = false
                cancelPageEditor()
            }
        }

        override fun dispatchTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    cancelPageEditor()
                    clearHeldTouch()
                    beginTap(event)
                    runCatching { onPageTouched() }
                    if (!pageFocusable || window?.decorView?.hasWindowFocus() != true) {
                        // Hold the original gesture. The focus listener, not a
                        // timer alone, authorizes replay into WebView.
                        heldTouch = mutableListOf(MotionEvent.obtain(event))
                        scheduleFallback()
                        makeWindowFocusable()
                        return true
                    }
                    // Do not consume or rewrite an already-focused page gesture.
                    return super.dispatchTouchEvent(event)
                }

                MotionEvent.ACTION_MOVE -> {
                    updateTapForMove(event)
                    val pending = heldTouch
                    if (pending != null) {
                        pending.add(MotionEvent.obtain(event))
                        return true
                    }
                    return if (pageFocusable) super.dispatchTouchEvent(event) else true
                }

                MotionEvent.ACTION_UP -> {
                    val isTap = isTap(event)
                    val pending = heldTouch
                    if (pending != null) {
                        pending.add(MotionEvent.obtain(event))
                        if (pageFocusable && window?.decorView?.hasWindowFocus() == true) {
                            releaseHeldTouch()
                        }
                        return true
                    }
                    val handled = if (pageFocusable) super.dispatchTouchEvent(event) else true
                    if (isTap && pageFocusable) schedulePageEditorAfterTap(event.x, event.y)
                    tapCandidate = false
                    return handled
                }

                MotionEvent.ACTION_CANCEL -> {
                    tapCandidate = false
                    if (heldTouch != null) {
                        clearHeldTouch()
                        return true
                    }
                    return if (pageFocusable) super.dispatchTouchEvent(event) else true
                }

                else -> {
                    if (event.actionMasked == MotionEvent.ACTION_POINTER_DOWN) {
                        tapCandidate = false
                    }
                    val pending = heldTouch
                    if (pending != null) {
                        pending.add(MotionEvent.obtain(event))
                        return true
                    }
                    return if (pageFocusable) super.dispatchTouchEvent(event) else true
                }
            }
        }

        override fun onBackPressed() {
            // Back belongs to the browser host/history, not to dismissing the
            // profile window and losing its native input state.
            runCatching { onPageBack() }
        }

        private fun beginTap(event: MotionEvent) {
            tapDownX = event.x
            tapDownY = event.y
            tapDownTime = event.eventTime
            tapCandidate = true
            focusRetryCount = 0
        }

        private fun updateTapForMove(event: MotionEvent) {
            if (!tapCandidate) return
            if (abs(event.x - tapDownX) > touchSlop || abs(event.y - tapDownY) > touchSlop) {
                tapCandidate = false
            }
        }

        private fun isTap(event: MotionEvent): Boolean {
            val duration = event.eventTime - tapDownTime
            val moved = abs(event.x - tapDownX) > touchSlop || abs(event.y - tapDownY) > touchSlop
            return tapCandidate && !moved &&
                duration in 0L..ViewConfiguration.getLongPressTimeout().toLong()
        }

        private fun makeWindowFocusable() {
            pageFocusable = true
            val window = window ?: return
            window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            registerWindowFocusListener()
            val decor = window.decorView
            if (!decor.hasWindowFocus()) {
                // Request window focus as well as clearing FLAG_NOT_FOCUSABLE.
                // Replay remains gated on hasWindowFocus().
                decor.requestFocus()
            } else {
                releaseHeldTouch()
            }
        }

        private fun scheduleFallback() {
            fallback?.let { mainHandler.removeCallbacks(it) }
            val runnable = Runnable {
                fallback = null
                if (heldTouch == null) return@Runnable
                val decor = window?.decorView ?: return@Runnable
                if (pageFocusable && decor.hasWindowFocus()) {
                    releaseHeldTouch()
                    return@Runnable
                }
                if (focusRetryCount >= 2) {
                    // Never replay into an unfocused window. Drop only this held
                    // gesture after bounded retries; the next tap starts cleanly.
                    clearHeldTouch()
                    tapCandidate = false
                    return@Runnable
                }
                focusRetryCount++
                if (pageFocusable) decor.requestFocus()
                scheduleFallback()
            }
            fallback = runnable
            mainHandler.postDelayed(runnable, 400L)
        }

        private fun releaseHeldTouch() {
            val pending = heldTouch ?: return
            val decor = window?.decorView ?: return
            if (!decor.hasWindowFocus()) return
            if (pending.isEmpty()) {
                clearHeldTouch()
                return
            }

            heldTouch = null
            cancelFallback()
            val last = pending.last()
            val endedWithUp = last.actionMasked == MotionEvent.ACTION_UP
            val endedWithCancel = last.actionMasked == MotionEvent.ACTION_CANCEL
            val isTap = endedWithUp && isTap(last)
            pending.forEach { event ->
                try {
                    // Replay the original native events through Dialog/WebView;
                    // no synthetic MotionEvent is sent to another window.
                    super.dispatchTouchEvent(event)
                } finally {
                    event.recycle()
                }
            }
            if (endedWithUp || endedWithCancel) {
                if (isTap) schedulePageEditorAfterTap(last.x, last.y)
                tapCandidate = false
            }
        }

        private fun cancelFallback() {
            fallback?.let { mainHandler.removeCallbacks(it) }
            fallback = null
        }

        private fun clearHeldTouch() {
            cancelFallback()
            heldTouch?.forEach { it.recycle() }
            heldTouch = null
        }

        fun dispose() {
            unregisterWindowFocusListener()
            clearHeldTouch()
            tapCandidate = false
            cancelPageEditor()
        }
    }
}
