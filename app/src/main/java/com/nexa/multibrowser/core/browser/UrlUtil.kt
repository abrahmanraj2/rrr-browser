package com.nexa.multibrowser.core.browser

import java.net.URI
import java.net.URLEncoder

/** URL/search normalization shared by the UI and profile processes. */
object UrlUtil {
    private val scheme = Regex("^[A-Za-z][A-Za-z0-9+.-]*:")

    fun normalizeUrl(input: String): String {
        val value = input.trim()
        if (value.isEmpty()) return "about:blank"
        if (value == "about:blank") return value
        val withScheme = if (scheme.containsMatchIn(value)) value else "https://$value"
        return try {
            val uri = URI(withScheme)
            val validScheme = uri.scheme.equals("https", true) || uri.scheme.equals("http", true)
            if (validScheme && !uri.host.isNullOrBlank()) withScheme else search(value)
        } catch (_: Exception) {
            search(value)
        }
    }

    fun search(query: String): String =
        "https://www.google.com/search?q=" + URLEncoder.encode(query.trim(), "UTF-8")

    fun isWebUrl(value: String): Boolean = try {
        val uri = URI(value)
        (uri.scheme == "https" || uri.scheme == "http") && !uri.host.isNullOrBlank()
    } catch (_: Exception) {
        false
    }
}
