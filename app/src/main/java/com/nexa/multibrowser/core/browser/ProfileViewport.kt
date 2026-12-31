package com.nexa.multibrowser.core.browser

import android.os.Bundle

/** A profile page's bounds in the host Activity window's coordinate system. */
data class ProfileViewport(
    val x: Int = 0,
    val y: Int = 0,
    val width: Int = 1,
    val height: Int = 1
) {
    init {
        require(width > 0 && height > 0) { "Profile viewport must have a positive size" }
    }

    fun toBundle(): Bundle = Bundle().apply {
        putInt(ProfileProtocol.KEY_X, x)
        putInt(ProfileProtocol.KEY_Y, y)
        putInt(ProfileProtocol.KEY_WIDTH, width)
        putInt(ProfileProtocol.KEY_HEIGHT, height)
    }

    companion object {
        fun fromBundle(bundle: Bundle): ProfileViewport = ProfileViewport(
            x = bundle.getInt(ProfileProtocol.KEY_X),
            y = bundle.getInt(ProfileProtocol.KEY_Y),
            width = bundle.getInt(ProfileProtocol.KEY_WIDTH, 1).coerceAtLeast(1),
            height = bundle.getInt(ProfileProtocol.KEY_HEIGHT, 1).coerceAtLeast(1)
        )
    }
}
