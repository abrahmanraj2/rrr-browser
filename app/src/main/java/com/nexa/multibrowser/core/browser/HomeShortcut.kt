package com.nexa.multibrowser.core.browser

/** A Room shortcut projected to a profile process's built-in Home document. */
data class HomeShortcut(
    val name: String,
    val url: String,
    val targetWindow: Int
)
