package com.scamguard.app.data

import com.google.gson.JsonParseException
import com.scamguard.app.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import java.io.IOException
import java.util.concurrent.TimeUnit

data class HealthResponse(val service: String?, val status: String?)

interface HealthApi {
    @GET("api/v1/health")
    suspend fun health(): Response<HealthResponse>
}

enum class ServiceStatus { Connected, Unavailable, Unconfigured }

class HealthRepository(private val api: HealthApi?) {
    suspend fun check(): ServiceStatus {
        if (api == null) return ServiceStatus.Unconfigured
        return try {
            val response = api.health()
            val body = response.body()
            if (response.isSuccessful && body?.service == "scamguard" && body.status == "ok") {
                ServiceStatus.Connected
            } else {
                ServiceStatus.Unavailable
            }
        } catch (_: IOException) {
            ServiceStatus.Unavailable
        } catch (_: JsonParseException) {
            ServiceStatus.Unavailable
        }
    }

    companion object {
        val instance: HealthRepository by lazy {
            val url = BuildConfig.API_BASE_URL
            val api = if (url.isBlank()) null else Retrofit.Builder()
                .baseUrl(url)
                .client(OkHttpClient.Builder().callTimeout(8, TimeUnit.SECONDS)
                    .followRedirects(false).followSslRedirects(false).build())
                .addConverterFactory(GsonConverterFactory.create())
                .build().create(HealthApi::class.java)
            HealthRepository(api)
        }
    }
}
