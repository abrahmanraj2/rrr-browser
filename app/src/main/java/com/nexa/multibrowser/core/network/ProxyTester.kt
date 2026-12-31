package com.nexa.multibrowser.core.network

import android.util.Base64
import com.nexa.multibrowser.core.model.ProxyEntity
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URL

data class ProxyTestResult(
    val success: Boolean,
    val message: String,
    val responseCode: Int? = null
)

/**
 * Tests a saved proxy with one explicit connection. It never retries directly.
 * This is a connectivity test only; Android WebView does not expose a reliable
 * per-profile proxy API, so this class must not be used to claim browser proxying.
 */
object ProxyTester {
    fun test(proxy: ProxyEntity, username: String = "", password: String = ""): ProxyTestResult {
        if (proxy.host.isBlank() || proxy.port !in 1..65535) {
            return ProxyTestResult(false, "Invalid proxy host or port")
        }
        val type = when (proxy.type.uppercase()) {
            "HTTP", "HTTPS" -> Proxy.Type.HTTP
            "SOCKS5", "SOCKS" -> Proxy.Type.SOCKS
            else -> return ProxyTestResult(false, "Unsupported proxy type")
        }
        var connection: HttpURLConnection? = null
        return try {
            val javaProxy = Proxy(type, InetSocketAddress(proxy.host, proxy.port))
            val active = URL("https://example.com/").openConnection(javaProxy) as HttpURLConnection
            connection = active
            active.connectTimeout = 7_000
            active.readTimeout = 7_000
            active.useCaches = false
            active.instanceFollowRedirects = false
            if (username.isNotEmpty()) {
                val token = Base64.encodeToString(
                    "$username:$password".toByteArray(Charsets.UTF_8),
                    Base64.NO_WRAP
                )
                active.setRequestProperty("Proxy-Authorization", "Basic $token")
            }
            val code = active.responseCode
            ProxyTestResult(code in 200..399, "Proxy responded HTTP $code", code)
        } catch (error: Exception) {
            // Deliberately no direct-connection fallback.
            ProxyTestResult(false, error.message ?: "Proxy connection failed")
        } finally {
            connection?.disconnect()
        }
    }
}
