package com.example.netdiag

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import android.os.SystemClock

data class TimeCheckResult (
    val deviceNowMs: Long,
    val serverNowMs: Long?,
    val skewMs : Long?,
    val isWithinTolerance: Boolean
) {

    object TimeChecker {
        private const val DEFAULT_TOLERANCE_MS = 5 * 60 * 1000L // This is equivalent to 5 minutes

        suspend fun checkTime(toleranceMs: Long = DEFAULT_TOLERANCE_MS): TimeCheckResult =
            withContext(Dispatchers.IO) {
                val url = URL("https://www.google.com/generate_204") // We make a request to visit the website and extract the Date Header to conclude actual date
                val t0 = SystemClock.elapsedRealtime()
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "HEAD"
                    connectTimeout = 4000 // 4s
                    readTimeout = 4000
                }
                return@withContext try {
                    conn.connect()
                    val t1 = SystemClock.elapsedRealtime()
                    val rtt = (t1 - t0)
                    val serverDateMs = conn.date.takeIf { it > 0} // The date extracted from header
                    val serverNowMs = serverDateMs?.let { it + rtt / 2 } // We approximate the present time
                    val deviceNowMs = System.currentTimeMillis()
                    val skew = serverNowMs?.let { deviceNowMs - it }
                    TimeCheckResult(
                        deviceNowMs = deviceNowMs,
                        serverNowMs = serverNowMs,
                        skewMs = skew,
                        isWithinTolerance = skew?.let { kotlin.math.abs(it) <= toleranceMs } ?: false
                    )
                } catch (_: Exception) {
                    TimeCheckResult(
                        deviceNowMs = System.currentTimeMillis(),
                        serverNowMs = null,
                        skewMs = null,
                        isWithinTolerance = false
                    )
                } finally {
                    conn.disconnect()
                }
            }
    }


}