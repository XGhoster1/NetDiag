package com.example.netdiag

import android.content.Context
import android.net.ConnectivityManager
import android.net.ProxyInfo

data class ProxyCheckResult(
    val proxy: ProxyInfo?,
    val hasProxy: Boolean
)

object ProxyChecker {
    fun checkProxy(context: Context): ProxyCheckResult {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val active = cm.activeNetwork
        val lp = active?.let { cm.getLinkProperties(it) }
        val perNetwork = lp?.httpProxy
        val fallback = cm.defaultProxy // deprecated but still useful as fallback
        val proxy = perNetwork ?: fallback
        return ProxyCheckResult(proxy = proxy, hasProxy = proxy != null)
    }
}
