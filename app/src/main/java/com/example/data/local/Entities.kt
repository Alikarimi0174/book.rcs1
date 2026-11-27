package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "lessons")
data class LessonEntity(
    @PrimaryKey val id: String,
    val title: String,
    val shortDesc: String,
    val category: String,
    val iconName: String,
    val points: Int,
    val overview: String,
    val stepsJson: String,
    val dosJson: String,
    val dontsJson: String,
    val emergencyTipsJson: String,
    val videoTutorialJson: String? = null,
    val quizJson: String? = null,
    val isDownloaded: Boolean = false,
    val isCompleted: Boolean = false,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Entity(tableName = "emergency_scenarios")
data class EmergencyScenarioEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val category: String = "فوریت حیاتی",
    val targetGroup: String,
    val iconName: String,
    val severity: String,
    val priorityAction: String,
    val overview: String,
    val stepsJson: String,
    val warningNotesJson: String,
    val callNumber: String = "112",
    val isAvailableOffline: Boolean = true,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "registered_users",
    indices = [Index(value = ["mobileNumber"], unique = true)]
)
data class RegisteredUserEntity(
    @PrimaryKey val nationalCode: String,
    val mobileNumber: String,
    val fullName: String,
    val birthPlace: String,
    val activityProvince: String,
    val role: String, // "STUDENT" or "INSTRUCTOR"
    val licenseId: String = "",
    val registeredAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_resources")
data class CachedResourceEntity(
    @PrimaryKey val id: String,
    val instructorId: String = "",
    val instructorName: String = "",
    val instructorNationalCode: String,
    val province: String,
    val scope: String, // "PROVINCIAL" or "NATIONWIDE"
    val title: String,
    val description: String,
    val fileType: String,
    val fileName: String,
    val fileSize: String,
    val fileRemoteUrl: String = "",
    val localFilePath: String = "",
    val mimeType: String = "",
    val allowDownload: Boolean = true,
    val downloadCount: Int = 0,
    val uploadDate: String,
    val isCachedLocally: Boolean = false
)

@Entity(tableName = "cached_exams")
data class CachedExamEntity(
    @PrimaryKey val id: String,
    val instructorId: String,
    val instructorName: String,
    val instructorProvince: String,
    val scope: String,
    val title: String,
    val description: String,
    val timeLimitMinutes: Int,
    val questionsJson: String,
    val isActive: Boolean,
    val isPremium: Boolean,
    val priceRials: Long
)

@Entity(
    tableName = "first_aid_articles",
    indices = [
        Index(value = ["category"]),
        Index(value = ["isOfflineSaved"])
    ]
)
data class FirstAidArticleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val summary: String,
    val contentBody: String,
    val keyStepsJson: String,
    val keywords: String = "",
    val readingMinutes: Int = 3,
    val isOfflineSaved: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "saved_emergency_protocols",
    indices = [
        Index(value = ["category"]),
        Index(value = ["isSaved"])
    ]
)
data class SavedEmergencyProtocolEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val targetGroup: String,
    val severity: String,
    val criticalAction: String,
    val stepsJson: String,
    val emergencyTip: String,
    val callNumber: String = "112",
    val isSaved: Boolean = true,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "red_crescent_centers",
    indices = [
        Index(value = ["province"]),
        Index(value = ["city"])
    ]
)
data class RedCrescentCenterEntity(
    @PrimaryKey val id: String,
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
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "emergency_sms_templates",
    indices = [
        Index(value = ["category"]),
        Index(value = ["usageCount"])
    ]
)
data class EmergencySmsTemplateEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val severity: String = "CRITICAL", // "CRITICAL" or "HIGH"
    val messageBody: String,
    val victimStatusHint: String = "۱ مصدوم",
    val targetNumber: String = "112",
    val isCustom: Boolean = false,
    val usageCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

