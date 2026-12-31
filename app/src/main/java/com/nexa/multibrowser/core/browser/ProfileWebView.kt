package com.nexa.multibrowser.core.browser

import android.content.Context
import android.util.Log
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.webkit.WebView
import com.nexa.multibrowser.BuildConfig

/**
 * WebView with non-invasive native-input diagnostics.
 *
 * Both methods delegate to Chromium's implementation. In particular, no
 * BaseInputConnection or DOM editor is created here; the returned connection
 * remains WebView's own InputConnection.
 */
class ProfileWebView(context: Context) : WebView(context) {
    override fun onCheckIsTextEditor(): Boolean {
        val result = super.onCheckIsTextEditor()
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "WebView onCheckIsTextEditor=$result")
        }
        return result
    }

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? {
        val connection = super.onCreateInputConnection(outAttrs)
        if (BuildConfig.DEBUG) {
            Log.d(
                TAG,
                "WebView onCreateInputConnection present=${connection != null}, " +
                    "inputType=${outAttrs.inputType}"
            )
        }
        return connection
    }

    private companion object {
        const val TAG = "NexaNativeInput"
    }
}
