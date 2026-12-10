package com.scamguard.app.data

import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

class BreachQuery private constructor(val prefix: String, val suffix: String) {
    companion object {
        fun forPassword(password: String): BreachQuery {
            val bytes = password.toByteArray(Charsets.UTF_8)
            val digest = try { MessageDigest.getInstance("SHA-1").digest(bytes) }
            finally { bytes.fill(0) }
            val hex = digest.joinToString("") { "%02X".format(Locale.ROOT, it.toInt() and 255) }
            digest.fill(0)
            return BreachQuery(hex.take(5), hex.drop(5))
        }
    }
}

sealed interface BreachResult {
    data object NotFound : BreachResult
    data object Unavailable : BreachResult
    data class Found(val count: Long) : BreachResult
}

class BreachRepository(private val client: Call.Factory = OkHttpClient.Builder()
    .callTimeout(8, TimeUnit.SECONDS).retryOnConnectionFailure(false)
    .followRedirects(false).followSslRedirects(false).build()) {

    suspend fun check(query: BreachQuery): BreachResult = suspendCancellableCoroutine { continuation ->
        val request = Request.Builder().url("https://api.pwnedpasswords.com/range/${query.prefix}")
            .header("Add-Padding", "true").header("User-Agent", "ScamGuard Android").build()
        val call = client.newCall(request)
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                continuation.resume(BreachResult.Unavailable)
            }
            override fun onResponse(call: Call, response: Response) {
                val result = try {
                    response.use {
                        val body = it.body
                        if (!it.isSuccessful || body == null) BreachResult.Unavailable
                        else if (body.source().request(MAX_BYTES + 1L)) BreachResult.Unavailable
                        else parseRange(body.string(), query.suffix)
                    }
                } catch (_: IOException) {
                    BreachResult.Unavailable
                }
                continuation.resume(result)
            }
        })
    }

    companion object {
        private const val MAX_BYTES = 512 * 1024
        private val row = Regex("^([0-9A-Fa-f]{35}):([0-9]{1,18})$")
        fun parseRange(body: String, suffix: String): BreachResult {
            var count = 0L
            var rows = 0
            for (line in body.lineSequence().filter(String::isNotBlank)) {
                val parts = row.matchEntire(line) ?: return BreachResult.Unavailable
                rows++
                if (parts.groupValues[1].equals(suffix, ignoreCase = true)) {
                    count = maxOf(count, parts.groupValues[2].toLong())
                }
            }
            return when {
                rows == 0 -> BreachResult.Unavailable
                count > 0 -> BreachResult.Found(count)
                else -> BreachResult.NotFound
            }
        }
    }
}
