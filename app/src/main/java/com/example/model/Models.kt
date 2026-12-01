package com.example.model

enum class LivingArea(val title: String, val description: String) {
    URBAN(
        title = "شهری",
        description = "دسترسی فوری به اورژانس، دسترسی لازم به اطرافیان که می‌توانند کمک کنند."
    ),
    RURAL(
        title = "روستایی",
        description = "دسترسی به اورژانس، ورود اورژانس و دسترسی به اطرافیان که می‌توانند کمک کنند با تأخیر مواجه می‌شود."
    )
}

enum class UserRole(val title: String, val badgeTitle: String) {
    STUDENT("فراگیر / کاربر عادی", "امدادجو"),
    INSTRUCTOR("مربی رسمی هلال احمر", "مربی ارشد")
}

enum class ScopeType(val title: String, val badgeText: String) {
    PROVINCIAL("مخصوص استان محل فعالیت", "استانی"),
    NATIONWIDE("انتشار سراسری (کل کشور)", "سراسری")
}

enum class ThemeMode(val title: String, val shortTitle: String) {
    SYSTEM("پیروی از سیستم", "سیستم"),
    LIGHT("حالت روشن (روز)", "روشن"),
    DARK("حالت تیره (شب / اضطراری)", "تیره")
}

data class UserProfile(
    val name: String = "",
    val nationalCode: String = "",
    val phoneNumber: String = "",
    val birthPlace: String = "تهران",
    val activityProvince: String = "تهران",
    val role: UserRole = UserRole.STUDENT,
    val instructorLicenseId: String = "",
    val isLoggedIn: Boolean = false,
    val livingArea: LivingArea = LivingArea.URBAN,
    val bloodGroup: String = "نامشخص",
    val emergencyContact: String = "",
    val specialNotes: String = "",
    val hasCompletedOnboarding: Boolean = false,
    val totalPoints: Int = 0,
    val unlockedBadgeIds: Set<String> = emptySet(),
    val completedLessonIds: Set<String> = emptySet(),
    val downloadedTopicIds: Set<String> = emptySet(),
    val pendingSyncActionsCount: Int = 0,
    val isLastSyncSuccessful: Boolean = true,
    val isDarkMode: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val quizScores: Map<String, Int> = emptyMap(), // QuizId -> score percentage
    val hasPaidSubscription: Boolean = false,
    val unlockedExamIds: Set<String> = emptySet(),
    val paymentReceipts: List<PaymentReceipt> = emptyList()
)

data class PaymentReceipt(
    val transactionId: String,
    val trackingCode: String,
    val amountRials: Long,
    val title: String,
    val date: String,
    val status: String = "فعال‌سازی موفق",
    val cardNumberMasked: String = "فعال‌سازی آموزشی بدون دریافت کارت",
    val gatewayProvider: String = "فعال‌سازی درون‌برنامه‌ای کافه‌بازار"
)

data class Badge(
    val id: String,
    val title: String,
    val description: String,
    val iconEmoji: String,
    val pointsAwarded: Int,
    val requirementDescription: String
)

data class TopicStep(
    val stepNumber: Int,
    val title: String,
    val description: String,
    val caution: String? = null
)

data class VideoTimestamp(
    val second: Int,
    val formattedTime: String,
    val stepTitle: String,
    val instruction: String
)

data class VideoTutorial(
    val id: String,
    val topicId: String,
    val title: String,
    val durationText: String,
    val totalSeconds: Int,
    val description: String,
    val keyCheckpoints: List<VideoTimestamp>
)

data class Topic(
    val id: String,
    val title: String,
    val shortDesc: String,
    val category: String,
    val iconName: String,
    val points: Int = 50,
    val overview: String,
    val items: List<String> = emptyList(),
    val steps: List<TopicStep> = emptyList(),
    val dos: List<String> = emptyList(),
    val donts: List<String> = emptyList(),
    val emergencyTips: List<String> = emptyList(),
    val videoTutorial: VideoTutorial? = null,
    val quiz: Quiz
)

data class EmergencyAction(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetGroup: String,
    val priority: Int,
    val criticalNotice: String,
    val steps: List<String>,
    val hasCprMetronome: Boolean = false,
    val redCrescentTip: String,
    val videoTutorial: VideoTutorial? = null,
    val category: String = "فوریت حیاتی"
)

data class QuizQuestion(
    val id: Int,
    val questionText: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val explanation: String
)

data class Quiz(
    val id: String,
    val topicId: String,
    val title: String,
    val questions: List<QuizQuestion>
)

data class QuizSubmissionResult(
    val quizId: String,
    val totalQuestions: Int,
    val correctAnswers: Int,
    val wrongAnswers: Int,
    val scorePercentage: Int,
    val pointsEarned: Int,
    val isPassed: Boolean,
    val newBadges: List<Badge>,
    val userSelectedAnswers: Map<Int, Int>
)

data class RedCrescentCenter(
    val id: String,
    val province: String,
    val city: String,
    val title: String,
    val address: String,
    val phone: String,
    val is24h: Boolean = true,
    val latitude: Double = 35.6892,
    val longitude: Double = 51.3890,
    val emergencyType: String = "پایگاه امداد و نجات جاده‌ای و شهری"
)

// Class resource uploaded by instructors (PDF, PowerPoint, Image, Video, Document)
data class ClassResource(
    val id: String,
    val instructorId: String,
    val instructorName: String,
    val instructorNationalCode: String,
    val province: String,
    val scope: ScopeType,
    val title: String,
    val description: String,
    val fileType: String, // "PDF", "PPT", "PPTX", "IMAGE", "VIDEO", "DOCUMENT"
    val fileName: String,
    val fileSize: String,
    val uploadDate: String,
    val downloadCount: Int = 0,
    val allowDownload: Boolean = true,
    val localFilePath: String = "",
    val mimeType: String = "",
    val remoteUrl: String = ""
)

// Custom exam created by instructors for grading their students
data class InstructorExam(
    val id: String,
    val instructorId: String,
    val instructorName: String,
    val instructorProvince: String,
    val scope: ScopeType,
    val title: String,
    val description: String,
    val timeLimitMinutes: Int = 15,
    val questions: List<QuizQuestion>,
    val isActive: Boolean = true, // Instructor can manually toggle/enable/disable
    val isPremium: Boolean = false, // Online payment required to unlock exam & question bank
    val priceRials: Long = 450000L,
    val sampleQuestionsCount: Int = 30
)

data class StudentExamSubmission(
    val id: String,
    val examId: String,
    val examTitle: String,
    val studentName: String,
    val studentNationalCode: String,
    val studentProvince: String,
    val scorePercentage: Int,
    val isGraded: Boolean,
    val instructorFeedback: String,
    val submissionDate: String
)

enum class OutboxStatus {
    QUEUED,           // در صف انتظار اتصال به شبکه
    ATTEMPTING_SEND,  // در حال تلاش برای ارسال خودکار
    SENT,             // ارسال موفقیت‌آمیز
    FAILED            // ناموفق
}

data class EmergencyOutboxItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val targetNumber: String = "112",
    val messageText: String,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val status: OutboxStatus = OutboxStatus.QUEUED,
    val retryCount: Int = 0,
    val lastAttemptTimestamp: Long = 0L
)

data class SearchGroundingResult(
    val query: String,
    val answer: String,
    val searchSources: List<SearchSourceItem> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
)

data class SearchSourceItem(
    val title: String,
    val uri: String
)

data class OfflineCacheStatus(
    val cachedArticlesCount: Int = 0,
    val totalArticlesCount: Int = 0,
    val cachedProtocolsCount: Int = 0,
    val totalProtocolsCount: Int = 0,
    val cachedSmsTemplatesCount: Int = 0,
    val cachedCentersCount: Int = 0,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val lastSyncedTimestamp: Long = 0L,
    val estimatedSizeKb: Int = 0
) {
    val totalCachedCount: Int get() = cachedArticlesCount + cachedProtocolsCount
    val totalAvailableCount: Int get() = totalArticlesCount + totalProtocolsCount
    val isFullyCached: Boolean
        get() = totalAvailableCount > 0 &&
            cachedArticlesCount >= totalArticlesCount &&
            cachedProtocolsCount >= totalProtocolsCount
    val coverageFraction: Float
        get() = if (totalAvailableCount <= 0) 0f else (totalCachedCount.toFloat() / totalAvailableCount).coerceIn(0f, 1f)
}

