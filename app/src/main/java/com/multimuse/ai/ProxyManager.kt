package com.multimuse.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object ProxyManager {
    private const val PREFS = "muse_multi_settings"
    private val executor = Executors.newSingleThreadExecutor()

    fun savedHost(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("proxy_host", "") ?: ""

    fun savedPort(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("proxy_port", "") ?: ""

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("proxy_enabled", false)

    fun applySaved(context: Context) {
        if (isEnabled(context)) apply(context, savedHost(context), savedPort(context))
    }

    fun apply(context: Context, host: String, port: String): Boolean {
        if (host.isBlank() || port.toIntOrNull() == null) return false
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) return false
        val config = ProxyConfig.Builder()
            .addProxyRule("$host:$port")
            .addDirect()
            .build()
        ProxyController.getInstance().setProxyOverride(config, executor) {}
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("proxy_host", host)
            .putString("proxy_port", port)
            .putBoolean("proxy_enabled", true)
            .apply()
        return true
    }

    fun clear(context: Context) {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            ProxyController.getInstance().clearProxyOverride(executor) {}
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("proxy_enabled", false)
            .apply()
    }

    fun isVpnActive(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return@runCatching false
        val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
        caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    }.getOrDefault(false)

    fun checkIp(onResult: (String) -> Unit) {
        executor.execute {
            val result = runCatching {
                val conn = URL("https://api.ipify.org").openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                conn.inputStream.bufferedReader().readText().trim()
            }.getOrDefault("gagal cek IP")
            android.os.Handler(android.os.Looper.getMainLooper()).post { onResult(result) }
        }
    }
}
