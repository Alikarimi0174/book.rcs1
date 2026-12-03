package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TopicDto(
    val id: String,
    val title: String,
    val shortDesc: String,
    val category: String,
    val iconName: String,
    val points: Int,
    val overview: String,
    val steps: List<String> = emptyList(),
    val dos: List<String> = emptyList(),
    val donts: List<String> = emptyList(),
    val emergencyTips: List<String> = emptyList(),
    val imageUrl: String? = null,
    val videoUrl: String? = null,
    val uuid: String = id,
    val version: Int = 1,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@JsonClass(generateAdapter = true)
data class EmergencyDto(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetGroup: String,
    val iconName: String,
    val severity: String,
    val priorityAction: String,
    val overview: String,
    val steps: List<String> = emptyList(),
    val warningNotes: List<String> = emptyList(),
    val callNumber: String = "112",
    val category: String = "فوریت حیاتی",
    val uuid: String = id,
    val version: Int = 1,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@JsonClass(generateAdapter = true)
data class CategoryDto(
    val id: String,
    val title: String,
    val description: String = "",
    val iconName: String = "kit",
    val priorityOrder: Int = 0,
    val isEmergencyCritical: Boolean = false,
    val version: Int = 1,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ClassResourceDto(
    val id: String,
    val instructorNationalCode: String,
    val instructorName: String = "",
    val province: String,
    val scope: String,
    val title: String,
    val description: String,
    val fileType: String,
    val fileName: String,
    val fileSize: String,
    val fileUrl: String = "",
    val uploadDate: String = "",
    val allowDownload: Boolean = true,
    val mimeType: String = "",
    val fileId: String = id,
    val checksumSha256: String = "",
    val downloadCount: Int = 0,
    val uuid: String = id,
    val version: Int = 1,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@JsonClass(generateAdapter = true)
data class RegisterRequestDto(
    val nationalCode: String,
    val mobileNumber: String,
    val fullName: String,
    val birthPlace: String,
    val activityProvince: String,
    val role: String,
    val licenseId: String? = null,
    val password: String? = null
)

@JsonClass(generateAdapter = true)
data class LoginRequestDto(
    val nationalCode: String,
    val mobileNumber: String,
    val role: String,
    val password: String? = null
)

@JsonClass(generateAdapter = true)
data class RefreshTokenRequestDto(
    val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class CheckDuplicateDto(
    val nationalCode: String,
    val mobileNumber: String
)

@JsonClass(generateAdapter = true)
data class DuplicateCheckResponseDto(
    val isNationalCodeDuplicate: Boolean,
    val isMobileDuplicate: Boolean,
    val message: String
)

@JsonClass(generateAdapter = true)
data class AuthResponseDto(
    val success: Boolean,
    val token: String? = null,
    val refreshToken: String? = null,
    val message: String,
    val user: RegisteredUserDto? = null
)

@JsonClass(generateAdapter = true)
data class RegisteredUserDto(
    val id: String = "",
    val nationalCode: String,
    val mobileNumber: String,
    val fullName: String,
    val birthPlace: String,
    val activityProvince: String,
    val role: String,
    val licenseId: String? = null,
    val bloodGroup: String = "نامشخص",
    val emergencyContact: String = "",
    val specialNotes: String = "",
    val totalPoints: Int = 0,
    val unlockedBadgeIds: List<String> = emptyList(),
    val completedLessonIds: List<String> = emptyList(),
    val version: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class UpdateProfileRequestDto(
    val fullName: String,
    val birthPlace: String,
    val activityProvince: String,
    val bloodGroup: String,
    val emergencyContact: String,
    val specialNotes: String,
    val licenseId: String? = null,
    val version: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class QuizQuestionDto(
    val id: Int,
    val questionText: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val explanation: String = ""
)

@JsonClass(generateAdapter = true)
data class QuizDto(
    val id: String,
    val instructorId: String = "",
    val instructorName: String = "",
    val instructorProvince: String = "",
    val scope: String = "NATIONWIDE",
    val title: String,
    val description: String = "",
    val category: String = "تخصصی",
    val timeLimitMinutes: Int = 15,
    val passThreshold: Int = 70,
    val questions: List<QuizQuestionDto> = emptyList(),
    val isActive: Boolean = true,
    val isPremium: Boolean = false,
    val priceRials: Long = 0L,
    val uuid: String = id,
    val version: Int = 1,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@JsonClass(generateAdapter = true)
data class QuizSubmitRequestDto(
    val attemptUuid: String,
    val answers: Map<String, Int>,
    val platform: String = "ANDROID",
    val completedAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class QuizAttemptDto(
    val id: String,
    val examId: String,
    val examTitle: String = "",
    val userNationalCode: String,
    val scorePercentage: Int,
    val correctCount: Int,
    val totalCount: Int,
    val passed: Boolean,
    val answersJson: String = "{}",
    val platform: String = "ANDROID",
    val completedAt: Long = System.currentTimeMillis(),
    val version: Int = 1,
    val updatedAt: Long = completedAt,
    val isDeleted: Boolean = false
)

@JsonClass(generateAdapter = true)
data class RedCrescentCenterDto(
    val id: String,
    val province: String,
    val city: String,
    val title: String,
    val address: String,
    val phone: String,
    val is24h: Boolean = true,
    val latitude: Double = 35.6892,
    val longitude: Double = 51.3890,
    val emergencyType: String = "پایگاه امداد و نجات و شعبه هلال احمر",
    val addedByInstructorCode: String = "",
    val uuid: String = id,
    val version: Int = 1,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SmsTemplateDto(
    val id: String,
    val title: String,
    val category: String,
    val severity: String = "CRITICAL",
    val messageBody: String,
    val victimStatusHint: String = "۱ مصدوم",
    val targetNumber: String = "112",
    val isCustom: Boolean = false,
    val usageCount: Int = 0,
    val uuid: String = id,
    val version: Int = 1,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SyncVersionResponseDto(
    val serverVersion: Long,
    val serverTimestamp: Long
)

@JsonClass(generateAdapter = true)
data class SyncPullResponseDto(
    val serverTimestamp: Long,
    val serverVersion: Long,
    val categories: List<CategoryDto> = emptyList(),
    val courses: List<TopicDto> = emptyList(),
    val scenarios: List<EmergencyDto> = emptyList(),
    val resources: List<ClassResourceDto> = emptyList(),
    val quizzes: List<QuizDto> = emptyList(),
    val centres: List<RedCrescentCenterDto> = emptyList(),
    val smsTemplates: List<SmsTemplateDto> = emptyList(),
    val attempts: List<QuizAttemptDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SyncChangeItemDto(
    val entityType: String, // "COURSE", "SCENARIO", "RESOURCE", "QUIZ", "CENTRE", "SMS_TEMPLATE", "ATTEMPT"
    val uuid: String,
    val operationType: String, // "INSERT", "UPDATE", "DELETE"
    val version: Int,
    val lastModified: Long,
    val payloadJson: String
)

@JsonClass(generateAdapter = true)
data class SyncPushRequestDto(
    val requestId: String,
    val clientPlatform: String = "ANDROID",
    val changes: List<SyncChangeItemDto>
)

@JsonClass(generateAdapter = true)
data class SyncAppliedItemDto(
    val entityType: String,
    val uuid: String,
    val serverId: String,
    val newVersion: Int
)

@JsonClass(generateAdapter = true)
data class SyncConflictItemDto(
    val entityType: String,
    val uuid: String,
    val title: String = "",
    val serverVersion: Int,
    val serverUpdatedAt: Long,
    val serverPayloadJson: String,
    val reason: String = "VERSION_CONFLICT"
)

@JsonClass(generateAdapter = true)
data class SyncPushResponseDto(
    val success: Boolean,
    val serverTimestamp: Long,
    val serverVersion: Long,
    val applied: List<SyncAppliedItemDto> = emptyList(),
    val conflicts: List<SyncConflictItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class FileMetadataDto(
    val fileId: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val checksumSha256: String,
    val downloadUrl: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class FileDownloadUrlDto(
    val fileId: String,
    val downloadUrl: String,
    val expiresAt: Long
)

// Iranian Bank Gateway DTOs based on github.com/ali-zahedi/az-iranian-bank-gateways
@JsonClass(generateAdapter = true)
data class PaymentRequestDto(
    val gateway: String,
    val amountRials: Long,
    val callbackUrl: String = "https://mt-dev.ir/payment/callback",
    val nationalCode: String,
    val mobileNumber: String,
    val description: String,
    val invoiceId: String
)

@JsonClass(generateAdapter = true)
data class PaymentInitResponseDto(
    val success: Boolean,
    val authority: String,
    val paymentUrl: String,
    val gatewayName: String,
    val trackingCode: String,
    val message: String
)

@JsonClass(generateAdapter = true)
data class PaymentVerifyDto(
    val authority: String,
    val amountRials: Long,
    val gateway: String,
    val trackingCode: String
)

@JsonClass(generateAdapter = true)
data class ServerHealthDto(
    val status: String,
    val host: String = "mt-dev.ir",
    val webAppUrl: String = "https://app.mt-dev.ir",
    val serverTime: Long = System.currentTimeMillis(),
    val version: String = "2.0.0"
)
