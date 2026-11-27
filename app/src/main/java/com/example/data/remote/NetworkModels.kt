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
    val videoUrl: String? = null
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
    val callNumber: String = "112"
)

@JsonClass(generateAdapter = true)
data class ClassResourceDto(
    val id: String,
    val instructorNationalCode: String,
    val province: String,
    val scope: String,
    val title: String,
    val description: String,
    val fileType: String,
    val fileName: String,
    val fileSize: String,
    val fileUrl: String,
    val uploadDate: String
)

@JsonClass(generateAdapter = true)
data class RegisterRequestDto(
    val nationalCode: String,
    val mobileNumber: String,
    val fullName: String,
    val birthPlace: String,
    val activityProvince: String,
    val role: String,
    val licenseId: String? = null
)

@JsonClass(generateAdapter = true)
data class LoginRequestDto(
    val nationalCode: String,
    val mobileNumber: String,
    val role: String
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
    val message: String,
    val user: RegisteredUserDto? = null
)

@JsonClass(generateAdapter = true)
data class RegisteredUserDto(
    val nationalCode: String,
    val mobileNumber: String,
    val fullName: String,
    val birthPlace: String,
    val activityProvince: String,
    val role: String,
    val licenseId: String? = null
)

// Iranian Bank Gateway DTOs based on github.com/ali-zahedi/az-iranian-bank-gateways
@JsonClass(generateAdapter = true)
data class PaymentRequestDto(
    val gateway: String, // "ZARINPAL", "MELLAT", "SAMAN", "PARSIAN", "SADAD", "PASARGAD", "ASAN_PARDAKHT"
    val amountRials: Long,
    val callbackUrl: String = "https://www.mt-dev.ir/payment/callback",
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
    val host: String = "www.mt-dev.ir",
    val serverTime: Long = System.currentTimeMillis(),
    val version: String = "1.0.0"
)
