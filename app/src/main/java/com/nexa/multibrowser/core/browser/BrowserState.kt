package com.nexa.multibrowser.core.browser

import android.os.Bundle

data class BrowserState(
    val profileId: Int,
    val url: String = "about:blank",
    val title: String = "New tab",
    val loading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val secure: Boolean = false,
    val pageZoom: Int = 100,
    val error: String? = null
) {
    companion object {
        fun fromBundle(bundle: Bundle, profileId: Int): BrowserState = BrowserState(
            profileId = profileId,
            url = bundle.getString(ProfileProtocol.KEY_URL) ?: "about:blank",
            title = bundle.getString(ProfileProtocol.KEY_TITLE) ?: "New tab",
            loading = bundle.getBoolean(ProfileProtocol.KEY_LOADING),
            progress = bundle.getInt(ProfileProtocol.KEY_PROGRESS),
            canGoBack = bundle.getBoolean(ProfileProtocol.KEY_CAN_GO_BACK),
            canGoForward = bundle.getBoolean(ProfileProtocol.KEY_CAN_GO_FORWARD),
            secure = bundle.getBoolean(ProfileProtocol.KEY_SECURE),
            pageZoom = bundle.getInt(ProfileProtocol.KEY_ZOOM, 100).coerceIn(50, 200),
            error = bundle.getString(ProfileProtocol.KEY_MESSAGE)
        )
    }
}
