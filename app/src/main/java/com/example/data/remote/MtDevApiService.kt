package com.example.data.remote

import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface MtDevApiService {

    @GET("health")
    suspend fun checkServerHealth(): Response<ServerHealthDto>

    // Auth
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

    @POST("auth/refresh")
    suspend fun refreshToken(
        @Body request: RefreshTokenRequestDto
    ): Response<AuthResponseDto>

    @GET("auth/me")
    suspend fun getCurrentUser(): Response<RegisteredUserDto>

    @PUT("auth/profile")
    suspend fun updateProfile(
        @Body request: UpdateProfileRequestDto
    ): Response<RegisteredUserDto>

    // Content (Read)
    @GET("topics")
    suspend fun getTopics(): Response<List<TopicDto>>

    @GET("courses")
    suspend fun getCourses(): Response<List<TopicDto>>

    @GET("courses/{id}")
    suspend fun getCourseById(@Path("id") id: String): Response<TopicDto>

    @GET("emergencies")
    suspend fun getEmergencies(): Response<List<EmergencyDto>>

    @GET("scenarios")
    suspend fun getScenarios(): Response<List<EmergencyDto>>

    @GET("scenarios/{id}")
    suspend fun getScenarioById(@Path("id") id: String): Response<EmergencyDto>

    @GET("categories")
    suspend fun getCategories(): Response<List<CategoryDto>>

    @GET("resources")
    suspend fun getClassResources(
        @Query("province") province: String? = null
    ): Response<List<ClassResourceDto>>

    @GET("centres")
    suspend fun getCentres(): Response<List<RedCrescentCenterDto>>

    // Content (Write - Instructor / Admin)
    @POST("courses")
    suspend fun createCourse(@Body course: TopicDto): Response<TopicDto>

    @PUT("courses/{id}")
    suspend fun updateCourse(@Path("id") id: String, @Body course: TopicDto): Response<TopicDto>

    @DELETE("courses/{id}")
    suspend fun deleteCourse(@Path("id") id: String): Response<Unit>

    @POST("scenarios")
    suspend fun createScenario(@Body scenario: EmergencyDto): Response<EmergencyDto>

    @PUT("scenarios/{id}")
    suspend fun updateScenario(@Path("id") id: String, @Body scenario: EmergencyDto): Response<EmergencyDto>

    @DELETE("scenarios/{id}")
    suspend fun deleteScenario(@Path("id") id: String): Response<Unit>

    @Multipart
    @POST("resources")
    suspend fun uploadResource(
        @Part("metadata") metadataJson: RequestBody,
        @Part file: MultipartBody.Part?
    ): Response<ClassResourceDto>

    @POST("quizzes")
    suspend fun createQuiz(@Body quiz: QuizDto): Response<QuizDto>

    @PUT("quizzes/{id}")
    suspend fun updateQuiz(@Path("id") id: String, @Body quiz: QuizDto): Response<QuizDto>

    // Exams
    @GET("quizzes/{id}")
    suspend fun getQuizById(@Path("id") id: String): Response<QuizDto>

    @POST("quizzes/{id}/submit")
    suspend fun submitQuizAttempt(
        @Path("id") quizId: String,
        @Body attempt: QuizSubmitRequestDto
    ): Response<QuizAttemptDto>

    @GET("users/{id}/attempts")
    suspend fun getUserAttempts(@Path("id") userId: String): Response<List<QuizAttemptDto>>

    // Bidirectional Sync
    @GET("sync/version")
    suspend fun getSyncVersion(): Response<SyncVersionResponseDto>

    @GET("sync/pull")
    suspend fun pullSyncChanges(
        @Query("since") sinceTimestamp: Long
    ): Response<SyncPullResponseDto>

    @POST("sync/push")
    suspend fun pushSyncChanges(
        @Body request: SyncPushRequestDto
    ): Response<SyncPushResponseDto>

    // File Metadata & Download
    @GET("files/{id}/metadata")
    suspend fun getFileMetadata(@Path("id") fileId: String): Response<FileMetadataDto>

    @GET("files/{id}/download")
    @Streaming
    suspend fun downloadFile(
        @Path("id") fileId: String,
        @Query("token") signedToken: String? = null
    ): Response<ResponseBody>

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
