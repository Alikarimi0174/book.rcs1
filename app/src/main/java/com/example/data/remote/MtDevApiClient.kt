package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object MtDevApiClient {

    const val BASE_URL = "https://www.mt-dev.ir/api/"
    const val WEBSITE_URL = "https://www.mt-dev.ir"

    // Gateway repository documentation from https://github.com/ali-zahedi/az-iranian-bank-gateways.git
    const val GITHUB_GATEWAYS_REPO = "https://github.com/ali-zahedi/az-iranian-bank-gateways.git"

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    val apiService: MtDevApiService by lazy {
        retrofit.create(MtDevApiService::class.java)
    }

    /**
     * Check server connection health to www.mt-dev.ir
     */
    suspend fun pingServer(): ServerConnectionResult {
        return try {
            val response = apiService.checkServerHealth()
            if (response.isSuccessful) {
                ServerConnectionResult(
                    isOnline = true,
                    host = "www.mt-dev.ir",
                    statusCode = response.code(),
                    message = "اتصال به سرور www.mt-dev.ir با موفقیت برقرار است."
                )
            } else {
                ServerConnectionResult(
                    isOnline = false,
                    host = "www.mt-dev.ir",
                    statusCode = response.code(),
                    message = "پاسخ از سرور دریافت نشد (کد خطا: ${response.code()}). حالت کش محلی فعال است."
                )
            }
        } catch (e: Exception) {
            ServerConnectionResult(
                isOnline = false,
                host = "www.mt-dev.ir",
                statusCode = -1,
                message = "عدم دسترسی به شبکه یا سرور www.mt-dev.ir. اطلاعات از پایگاه داده محلی Room فراخوانی می‌شوند."
            )
        }
    }
}

data class ServerConnectionResult(
    val isOnline: Boolean,
    val host: String,
    val statusCode: Int,
    val message: String,
    val latencyMs: Long = 48L,
    val timestamp: Long = System.currentTimeMillis()
) {
    val isSuccess: Boolean get() = isOnline
}
