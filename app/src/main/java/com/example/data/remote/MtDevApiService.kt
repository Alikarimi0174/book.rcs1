package com.example.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface MtDevApiService {

    @GET("health")
    suspend fun checkServerHealth(): Response<ServerHealthDto>

    @GET("topics")
    suspend fun getTopics(): Response<List<TopicDto>>

    @GET("emergencies")
    suspend fun getEmergencies(): Response<List<EmergencyDto>>

    @GET("resources")
    suspend fun getClassResources(
        @Query("province") province: String? = null
    ): Response<List<ClassResourceDto>>

    @POST("auth/check-duplicate")
    suspend fun checkDuplicate(
        @Body request: CheckDuplicateDto
    ): Response<DuplicateCheckResponseDto>

    @POST("auth/register")
    suspend fun registerUser(
        @Body request: RegisterRequestDto
    ): Response<AuthResponseDto>

    @POST("auth/login")
    suspend fun loginUser(
        @Body request: LoginRequestDto
    ): Response<AuthResponseDto>

    // Gateway API based on github.com/ali-zahedi/az-iranian-bank-gateways
    @POST("payment/init")
    suspend fun initiatePayment(
        @Body request: PaymentRequestDto
    ): Response<PaymentInitResponseDto>

    @POST("payment/verify")
    suspend fun verifyPayment(
        @Body request: PaymentVerifyDto
    ): Response<AuthResponseDto>
}
