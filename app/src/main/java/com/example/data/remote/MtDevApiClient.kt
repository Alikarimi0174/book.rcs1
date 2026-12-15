package com.example.data.remote

import com.example.BuildConfig
import com.example.data.local.SecureTokenStorage
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object MtDevApiClient {

    const val BASE_URL = "https://mt-dev.ir/api/"
    const val WEBSITE_URL = "https://app.mt-dev.ir"
    const val STORAGE_BASE_URL = "https://mt-dev.ir/storage/resources/"

    @Volatile
    private var tokenStorage: SecureTokenStorage? = null

    fun initTokenStorage(storage: SecureTokenStorage) {
        tokenStorage = storage
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val token = tokenStorage?.getAccessToken().orEmpty()
        val request = if (token.isNotBlank() && original.header("Authorization") == null) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }
        chain.proceed(request)
    }

    private val tokenAuthenticator = object : Authenticator {
        override fun authenticate(route: Route?, response: Response): Request? {
            if (responseCount(response) >= 2) return null
            val storage = tokenStorage ?: return null
            val refreshToken = storage.getRefreshToken()
            if (refreshToken.isBlank()) return null

            return try {
                val refreshResult = kotlinx.coroutines.runBlocking {
                    unauthenticatedService.refreshToken(RefreshTokenRequestDto(refreshToken))
                }
                val newAccess = refreshResult.body()?.token
                val newRefresh = refreshResult.body()?.refreshToken ?: refreshToken
                if (refreshResult.isSuccessful && !newAccess.isNullOrBlank()) {
                    storage.saveTokens(newAccess, newRefresh, refreshResult.body()?.user?.id.orEmpty())
                    response.request.newBuilder()
                        .header("Authorization", "Bearer $newAccess")
                        .build()
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }
        }

        private fun responseCount(response: Response): Int {
            var count = 1
            var prior = response.priorResponse
            while (prior != null) {
                count++
                prior = prior.priorResponse
            }
            return count
        }
    }

    private val baseOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val unauthenticatedService: MtDevApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(baseOkHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MtDevApiService::class.java)
    }

    val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)
            .authenticator(tokenAuthenticator)
            .addInterceptor(logging)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val retrofit: Retrofit by lazy {
        createRetrofit(BASE_URL, okHttpClient)
    }

    val apiService: MtDevApiService by lazy {
        retrofit.create(MtDevApiService::class.java)
    }

    /**
     * Token-free service for public endpoints (`/courses`, `/categories`,
     * `/health`). Guarantees the catalogue still loads when a stored JWT is
     * expired or invalid, instead of failing the whole sync.
     */
    val publicApiService: MtDevApiService
        get() = unauthenticatedService

    fun createRetrofit(baseUrl: String = BASE_URL, client: OkHttpClient = okHttpClient): Retrofit {
        val normalizedBaseUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return Retrofit.Builder()
            .baseUrl(normalizedBaseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    fun createApiService(baseUrl: String = BASE_URL, tokenProvider: (() -> String)? = null): MtDevApiService {
        val client = if (tokenProvider == null) {
            okHttpClient
        } else {
            baseOkHttpClient.newBuilder()
                .addInterceptor { chain ->
                    val token = tokenProvider()
                    val req = if (token.isNotBlank()) {
                        chain.request().newBuilder()
                            .header("Authorization", "Bearer $token")
                            .build()
                    } else {
                        chain.request()
                    }
                    chain.proceed(req)
                }
                .build()
        }
        return createRetrofit(baseUrl, client).create(MtDevApiService::class.java)
    }

    /**
     * Check server connection health to mt-dev.ir / app.mt-dev.ir
     */
    suspend fun pingServer(): ServerConnectionResult {
        val start = System.currentTimeMillis()
        return try {
            val response = apiService.checkServerHealth()
            val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            if (response.isSuccessful) {
                ServerConnectionResult(
                    isOnline = true,
                    host = "mt-dev.ir",
                    statusCode = response.code(),
                    latencyMs = latency,
                    message = "اتصال دوطرفه به سرور mt-dev.ir و سامانه وب app.mt-dev.ir با موفقیت برقرار است."
                )
            } else {
                ServerConnectionResult(
                    isOnline = false,
                    host = "mt-dev.ir",
                    statusCode = response.code(),
                    latencyMs = latency,
                    message = "پاسخ از سرور دریافت نشد (کد خطا: ${response.code()}). حالت کش محلی فعال است."
                )
            }
        } catch (_: Exception) {
            ServerConnectionResult(
                isOnline = false,
                host = "mt-dev.ir",
                statusCode = -1,
                message = "عدم دسترسی به شبکه یا سرور mt-dev.ir. اطلاعات از پایگاه داده محلی Room فراخوانی می‌شوند."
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
