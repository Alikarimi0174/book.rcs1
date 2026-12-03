package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.util.UUID

object SyncStatus {
    const val PENDING = "PENDING"
    const val SYNCED = "SYNCED"
    const val FAILED = "FAILED"
}

object SyncOperation {
    const val INSERT = "INSERT"
    const val UPDATE = "UPDATE"
    const val DELETE = "DELETE"
}

object ConflictStatus {
    const val OPEN = "OPEN"
    const val RESOLVED_SERVER = "RESOLVED_SERVER"
    const val RESOLVED_LOCAL = "RESOLVED_LOCAL"
}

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
    val lastUpdated: Long = System.currentTimeMillis(),
    val uuid: String = id,
    val syncStatus: String = SyncStatus.SYNCED,
    val operationType: String = SyncOperation.INSERT,
    val lastModified: Long = lastUpdated,
    val serverId: String = "",
    val version: Int = 1,
    val isDeleted: Boolean = false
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
    val lastUpdated: Long = System.currentTimeMillis(),
    val uuid: String = id,
    val syncStatus: String = SyncStatus.SYNCED,
    val operationType: String = SyncOperation.INSERT,
    val lastModified: Long = lastUpdated,
    val serverId: String = "",
    val version: Int = 1,
    val isDeleted: Boolean = false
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
    val role: String, // "STUDENT" or "INSTRUCTOR" or "ADMIN"
    val licenseId: String = "",
    val registeredAt: Long = System.currentTimeMillis(),
    val uuid: String = UUID.nameUUIDFromBytes(nationalCode.toByteArray()).toString(),
    val syncStatus: String = SyncStatus.SYNCED,
    val operationType: String = SyncOperation.INSERT,
    val lastModified: Long = registeredAt,
    val serverId: String = "",
    val version: Int = 1,
    val isDeleted: Boolean = false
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
    val isCachedLocally: Boolean = false,
    val fileId: String = id,
    val checksumSha256: String = "",
    val uuid: String = id,
    val syncStatus: String = SyncStatus.SYNCED,
    val operationType: String = SyncOperation.INSERT,
    val lastModified: Long = System.currentTimeMillis(),
    val serverId: String = "",
    val version: Int = 1,
    val isDeleted: Boolean = false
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
    val priceRials: Long,
    val category: String = "تخصصی",
    val passThreshold: Int = 70,
    val uuid: String = id,
    val syncStatus: String = SyncStatus.SYNCED,
    val operationType: String = SyncOperation.INSERT,
    val lastModified: Long = System.currentTimeMillis(),
    val serverId: String = "",
    val version: Int = 1,
    val isDeleted: Boolean = false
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
    val updatedAt: Long = System.currentTimeMillis(),
    val uuid: String = id,
    val syncStatus: String = SyncStatus.SYNCED,
    val operationType: String = SyncOperation.INSERT,
    val lastModified: Long = updatedAt,
    val serverId: String = "",
    val version: Int = 1,
    val isDeleted: Boolean = false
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
    val savedAt: Long = System.currentTimeMillis(),
    val uuid: String = id,
    val syncStatus: String = SyncStatus.SYNCED,
    val operationType: String = SyncOperation.INSERT,
    val lastModified: Long = savedAt,
    val serverId: String = "",
    val version: Int = 1,
    val isDeleted: Boolean = false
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
    val createdAt: Long = System.currentTimeMillis(),
    val uuid: String = id,
    val syncStatus: String = SyncStatus.SYNCED,
    val operationType: String = SyncOperation.INSERT,
    val lastModified: Long = createdAt,
    val serverId: String = "",
    val version: Int = 1,
    val isDeleted: Boolean = false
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
    val updatedAt: Long = System.currentTimeMillis(),
    val uuid: String = id,
    val syncStatus: String = SyncStatus.SYNCED,
    val operationType: String = SyncOperation.INSERT,
    val lastModified: Long = updatedAt,
    val serverId: String = "",
    val version: Int = 1,
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "procedure_categories",
    indices = [
        Index(value = ["title"]),
        Index(value = ["priorityOrder"])
    ]
)
data class ProcedureCategoryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val iconName: String,
    val priorityOrder: Int = 0,
    val isEmergencyCritical: Boolean = false,
    val lastUpdated: Long = System.currentTimeMillis(),
    val uuid: String = id,
    val syncStatus: String = SyncStatus.SYNCED,
    val operationType: String = SyncOperation.INSERT,
    val lastModified: Long = lastUpdated,
    val serverId: String = "",
    val version: Int = 1,
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "first_aid_procedures",
    foreignKeys = [
        ForeignKey(
            entity = ProcedureCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["severity"]),
        Index(value = ["isPinnedQuickAccess"])
    ]
)
data class FirstAidProcedureEntity(
    @PrimaryKey val id: String,
    val categoryId: String,
    val title: String,
    val summary: String,
    val criticalNotice: String,
    val targetGroup: String,
    val severity: String = "HIGH", // "CRITICAL", "HIGH", "MODERATE"
    val emergencyNumber: String = "115",
    val keywords: String = "",
    val isPinnedQuickAccess: Boolean = false,
    val lastUpdated: Long = System.currentTimeMillis(),
    val uuid: String = id,
    val syncStatus: String = SyncStatus.SYNCED,
    val operationType: String = SyncOperation.INSERT,
    val lastModified: Long = lastUpdated,
    val serverId: String = "",
    val version: Int = 1,
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "procedure_steps",
    foreignKeys = [
        ForeignKey(
            entity = FirstAidProcedureEntity::class,
            parentColumns = ["id"],
            childColumns = ["procedureId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["procedureId"]),
        Index(value = ["procedureId", "stepOrder"], unique = true)
    ]
)
data class ProcedureStepEntity(
    @PrimaryKey val id: String,
    val procedureId: String,
    val stepOrder: Int,
    val title: String,
    val instruction: String,
    val cautionNote: String = "",
    val isCriticalStep: Boolean = false
)

data class ProcedureWithSteps(
    @Embedded val procedure: FirstAidProcedureEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "procedureId"
    )
    val steps: List<ProcedureStepEntity>
) {
    val orderedSteps: List<ProcedureStepEntity>
        get() = steps.sortedBy { it.stepOrder }
}

data class CategoryWithProceduresAndSteps(
    @Embedded val category: ProcedureCategoryEntity,
    @Relation(
        entity = FirstAidProcedureEntity::class,
        parentColumn = "id",
        entityColumn = "categoryId"
    )
    val procedures: List<ProcedureWithSteps>
)

data class SearchableStepResult(
    @Embedded val step: ProcedureStepEntity,
    val procedureTitle: String,
    val categoryId: String,
    val categoryTitle: String,
    val severity: String,
    val emergencyNumber: String
)

@Entity(
    tableName = "downloaded_files",
    indices = [
        Index(value = ["resourceId"]),
        Index(value = ["checksumSha256"])
    ]
)
data class DownloadedFileEntity(
    @PrimaryKey val fileId: String,
    val resourceId: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val checksumSha256: String,
    val localPath: String,
    val downloadedAt: Long = System.currentTimeMillis(),
    val lastVerifiedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "exam_attempts",
    indices = [
        Index(value = ["examId"]),
        Index(value = ["userNationalCode"]),
        Index(value = ["syncStatus"])
    ]
)
data class ExamAttemptEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val examTitle: String,
    val userNationalCode: String,
    val scorePercentage: Int,
    val correctCount: Int,
    val totalCount: Int,
    val passed: Boolean,
    val answersJson: String = "{}",
    val takenOnPlatform: String = "ANDROID",
    val completedAt: Long = System.currentTimeMillis(),
    val uuid: String = id,
    val syncStatus: String = SyncStatus.PENDING,
    val operationType: String = SyncOperation.INSERT,
    val lastModified: Long = completedAt,
    val serverId: String = "",
    val version: Int = 1,
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "sync_conflicts",
    indices = [
        Index(value = ["status"]),
        Index(value = ["entityType", "entityUuid"])
    ]
)
data class SyncConflictEntity(
    @PrimaryKey val id: String,
    val entityType: String,
    val entityUuid: String,
    val title: String,
    val localPayloadJson: String,
    val serverPayloadJson: String,
    val localUpdatedAt: Long,
    val serverUpdatedAt: Long,
    val resolutionPolicy: String = "MANUAL",
    val status: String = ConflictStatus.OPEN,
    val createdAt: Long = System.currentTimeMillis()
)
