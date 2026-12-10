package com.scamguard.app.data

import com.google.gson.JsonParseException
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.io.IOException
import java.util.concurrent.TimeUnit
import com.scamguard.app.BuildConfig

data class UrlRequest(val url: String)
data class DomainRequest(val domain: String)

data class Reputation(val status: String?, val threats: List<String>?)
data class Registration(
    val domain: String?,
    val registration: String?,
    val expiration: String?,
    val updated: String?,
    val ageDays: Long?,
    val registrar: String?,
    val statuses: List<String>?,
    val nameservers: List<String>?
)
data class RdapResult(val status: String?, val source: String?, val registration: Registration?)
data class SecurityData(val reputation: Reputation?, val rdap: RdapResult?, val checkedAt: String?)
data class SecurityEnvelope(val data: SecurityData?)

interface SecurityApi {
    @POST("api/v1/scan/url")
    suspend fun url(@Body request: UrlRequest): Response<SecurityEnvelope>

    @POST("api/v1/inspect/domain")
    suspend fun domain(@Body request: DomainRequest): Response<SecurityEnvelope>
}

sealed interface ExternalResult {
    data class Checked(val data: SecurityData) : ExternalResult
    data class Failed(val status: String) : ExternalResult
}

class SecurityRepository(private val api: SecurityApi?) {
    suspend fun inspect(value: String, domain: Boolean): ExternalResult {
        val service = api ?: return ExternalResult.Failed("NOT_CONFIGURED")
        return try {
            val response = if (domain) service.domain(DomainRequest(value)) else service.url(UrlRequest(value))
            val data = response.body()?.data
            when {
                response.code() == 429 -> ExternalResult.Failed("RATE_LIMITED")
                !response.isSuccessful -> ExternalResult.Failed(
                    if (response.code() == 400) "INVALID_INPUT" else "UNAVAILABLE")
                data == null || !valid(data, domain) -> ExternalResult.Failed("INVALID_RESPONSE")
                else -> ExternalResult.Checked(data)
            }
        } catch (_: java.io.InterruptedIOException) {
            ExternalResult.Failed("TIMEOUT")
        } catch (_: IOException) {
            ExternalResult.Failed("UNAVAILABLE")
        } catch (_: JsonParseException) {
            ExternalResult.Failed("INVALID_RESPONSE")
        }
    }

    private fun valid(data: SecurityData, domain: Boolean): Boolean {
        val timestamp = runCatching { java.time.Instant.parse(data.checkedAt) }.isSuccess
        val rdap = data.rdap ?: return false
        val registration = rdap.registration
        val rdapValid = rdap.status in failures + setOf("AVAILABLE", "UNSUPPORTED", "NOT_FOUND") &&
            (rdap.status != "AVAILABLE" || registration?.domain?.isNotBlank() == true && !rdap.source.isNullOrBlank())
        val reputation = data.reputation
        val reputationValid = reputation != null &&
            reputation.status in failures + setOf("THREAT_FOUND", "NO_MATCH") &&
            reputation.threats != null && reputation.threats.all { it in threats } &&
            (reputation.status == "THREAT_FOUND") == reputation.threats.isNotEmpty()
        return timestamp && rdapValid && (domain || reputationValid)
    }

    companion object {
        private val failures = setOf("NOT_CONFIGURED", "AUTH_ERROR", "TIMEOUT", "RATE_LIMITED", "UNAVAILABLE", "INVALID_RESPONSE")
        private val threats = setOf("MALWARE", "SOCIAL_ENGINEERING", "UNWANTED_SOFTWARE", "POTENTIALLY_HARMFUL_APPLICATION")
        val instance by lazy {
            val api = BuildConfig.API_BASE_URL.takeIf(String::isNotBlank)?.let {
                Retrofit.Builder().baseUrl(it)
                    .client(OkHttpClient.Builder().callTimeout(9, TimeUnit.SECONDS)
                        .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build())
                    .addConverterFactory(GsonConverterFactory.create())
                    .build().create(SecurityApi::class.java)
            }
            SecurityRepository(api)
        }
    }
}
