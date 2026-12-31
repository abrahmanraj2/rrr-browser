package com.nexa.multibrowser

import android.app.Application
import android.webkit.WebView

/**
 * Process-local WebView configuration.
 *
 * Android WebView permits only one data directory per process. The main process
 * never creates a WebView; each :p1..:p4 process gets its own suffix before any
 * WebView or CookieManager is touched. This is process/storage isolation, not a
 * claim of a custom Chromium BrowserContext.
 */
class NexaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Application.getProcessName() is available at our API 30 minimum and
        // avoids relying on runningAppProcesses visibility.
        val processName = getProcessName() ?: packageName
        when {
            processName.endsWith(":p1") -> WebView.setDataDirectorySuffix("nexa_p1")
            processName.endsWith(":p2") -> WebView.setDataDirectorySuffix("nexa_p2")
            processName.endsWith(":p3") -> WebView.setDataDirectorySuffix("nexa_p3")
            processName.endsWith(":p4") -> WebView.setDataDirectorySuffix("nexa_p4")
            processName == packageName -> WebView.disableWebView()
            else -> WebView.disableWebView() // fail closed
        }
    }
}
