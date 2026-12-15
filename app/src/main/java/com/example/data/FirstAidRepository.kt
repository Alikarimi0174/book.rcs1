package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import androidx.core.content.edit
import com.example.model.Badge
import com.example.model.ClassResource
import com.example.model.EmergencyAction
import com.example.model.EmergencyOutboxItem
import com.example.model.InstructorExam
import com.example.model.LivingArea
import com.example.model.OfflineCacheStatus
import com.example.model.OutboxStatus
import com.example.model.Quiz
import com.example.model.QuizQuestion
import com.example.model.QuizSubmissionResult
import com.example.model.RedCrescentCenter
import com.example.model.ScopeType
import com.example.model.SearchGroundingResult
import com.example.model.SearchSourceItem
import com.example.model.StudentExamSubmission
import com.example.model.ThemeMode
import com.example.model.Topic
import com.example.model.TopicStep
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.VideoTimestamp
import com.example.model.VideoTutorial
import com.example.data.local.AppDatabase
import com.example.data.local.CachedExamEntity
import com.example.data.local.CachedResourceEntity
import com.example.data.local.CategoryWithProceduresAndSteps
import com.example.data.local.DownloadedFileDao
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.FirstAidArticleEntity
import com.example.data.local.FirstAidProcedureEntity
import com.example.data.local.LessonEntity
import com.example.data.local.EmergencyScenarioEntity
import com.example.data.local.EmergencySmsTemplateEntity
import com.example.data.local.ProcedureCategoryEntity
import com.example.data.local.ProcedureStepEntity
import com.example.data.local.ProcedureWithSteps
import com.example.data.local.RedCrescentCenterEntity
import com.example.data.local.RegisteredUserEntity
import com.example.data.local.SavedEmergencyProtocolEntity
import com.example.data.local.SearchableStepResult
import com.example.data.local.SecureTokenStorage
import com.example.data.local.SyncConflictEntity
import com.example.data.local.SyncOperation
import com.example.data.local.SyncStatus
import com.example.data.remote.MtDevApiClient
import com.example.data.remote.QuizSubmitRequestDto
import com.example.data.remote.TopicDto
import com.example.data.remote.ServerConnectionResult
import com.example.data.remote.UpdateProfileRequestDto
import com.example.data.sync.FileDownloadManager
import com.example.data.sync.ResourceDownloadResult
import com.example.data.sync.SyncEngine
import com.example.data.sync.SyncRunResult
import com.example.data.sync.SyncWorker
import com.example.util.FileStorageHelper
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RegistrationValidationResult(
    val isValid: Boolean,
    val errorMessage: String?
)

data class CourseCreationResult(
    val topic: Topic,
    val syncedToServer: Boolean
)

class FirstAidRepository(private val context: Context) {

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val prefs: SharedPreferences =
        context.getSharedPreferences("first_aid_prefs", Context.MODE_PRIVATE)

    val database = AppDatabase.getInstance(context)
    val lessonDao = database.lessonDao()
    val emergencyDao = database.emergencyScenarioDao()
    val userAccountDao = database.userAccountDao()
    val cachedResourceDao = database.cachedResourceDao()
    val cachedExamDao = database.cachedExamDao()
    val firstAidArticleDao = database.firstAidArticleDao()
    val emergencyProtocolDao = database.emergencyProtocolDao()
    val redCrescentCenterDao = database.redCrescentCenterDao()
    val emergencySmsTemplateDao = database.emergencySmsTemplateDao()
    val firstAidProcedureDao = database.firstAidProcedureDao()
    val downloadedFileDao: DownloadedFileDao = database.downloadedFileDao()
    val examAttemptDao = database.examAttemptDao()
    val syncConflictDao = database.syncConflictDao()
    val tokenStorage = SecureTokenStorage(context)
    val syncEngine by lazy { SyncEngine(database, tokenStorage, MtDevApiClient.apiService) }
    val fileDownloadManager by lazy { FileDownloadManager(context, database, MtDevApiClient.apiService) }

    private val _userProfile = MutableStateFlow(loadUserProfile())
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    private val _outboxItems = MutableStateFlow<List<EmergencyOutboxItem>>(loadOutboxItems())
    val outboxItems: StateFlow<List<EmergencyOutboxItem>> = _outboxItems.asStateFlow()

    private val _lastOfflineCacheTimestamp = MutableStateFlow(prefs.getLong("offline_cache_last_synced", 0L))
    private val _lastSyncStatusMessage = MutableStateFlow(tokenStorage.getLastSyncStatusMessage())
    val lastSyncStatusMessage: StateFlow<String> = _lastSyncStatusMessage.asStateFlow()

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun saveToOutbox(item: EmergencyOutboxItem) {
        val current = _outboxItems.value.toMutableList()
        current.removeAll { it.id == item.id }
        current.add(0, item)
        _outboxItems.value = current
        persistOutboxItems(current)
    }

    fun updateOutboxStatus(id: String, status: OutboxStatus) {
        val current = _outboxItems.value.map {
            if (it.id == id) it.copy(
                status = status,
                retryCount = if (status == OutboxStatus.ATTEMPTING_SEND) it.retryCount + 1 else it.retryCount,
                lastAttemptTimestamp = System.currentTimeMillis()
            ) else it
        }
        _outboxItems.value = current
        persistOutboxItems(current)
    }

    fun removeOutboxItem(id: String) {
        val current = _outboxItems.value.filterNot { it.id == id }
        _outboxItems.value = current
        persistOutboxItems(current)
    }

    private fun loadOutboxItems(): List<EmergencyOutboxItem> {
        val raw = prefs.getString("emergency_outbox_json", null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val list = mutableListOf<EmergencyOutboxItem>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    EmergencyOutboxItem(
                        id = obj.getString("id"),
                        targetNumber = obj.optString("targetNumber", "112"),
                        messageText = obj.getString("messageText"),
                        latitude = obj.getDouble("latitude"),
                        longitude = obj.getDouble("longitude"),
                        timestamp = obj.getLong("timestamp"),
                        status = try {
                            OutboxStatus.valueOf(obj.optString("status", OutboxStatus.QUEUED.name))
                        } catch (e: Exception) {
                            OutboxStatus.QUEUED
                        },
                        retryCount = obj.optInt("retryCount", 0),
                        lastAttemptTimestamp = obj.optLong("lastAttemptTimestamp", 0L)
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun persistOutboxItems(items: List<EmergencyOutboxItem>) {
        try {
            val array = JSONArray()
            for (item in items) {
                val obj = JSONObject().apply {
                    put("id", item.id)
                    put("targetNumber", item.targetNumber)
                    put("messageText", item.messageText)
                    put("latitude", item.latitude)
                    put("longitude", item.longitude)
                    put("timestamp", item.timestamp)
                    put("status", item.status.name)
                    put("retryCount", item.retryCount)
                    put("lastAttemptTimestamp", item.lastAttemptTimestamp)
                }
                array.put(obj)
            }
            prefs.edit { putString("emergency_outbox_json", array.toString()) }
        } catch (e: Exception) {
            Log.w("FirstAidRepository", "Failed to persist emergency outbox items", e)
        }
    }

    private fun currentFormattedDate(): String =
        SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date())

    private fun currentFormattedTimestamp(): String =
        SimpleDateFormat("yyyy/MM/dd - HH:mm", Locale.US).format(Date())

    val allProvinces = listOf(
        "تهران", "اصفهان", "خراسان رضوی", "فارس", "آذربایجان شرقی", "خوزستان",
        "گیلان", "مازندران", "البرز", "کرمان", "آذربایجان غربی", "اردبیل",
        "ایلام", "بوشهر", "چهارمحال و بختیاری", "خراسان جنوبی", "خراسان شمالی",
        "زنجان", "سمنان", "سیستان و بلوچستان", "قزوین", "قم", "کردستان",
        "کرمانشاه", "کهگیلویه و بویراحمد", "گلستان", "لرستان", "مرکزی",
        "هرمزگان", "همدان", "یزد"
    )

    // Preloaded Video Tutorials for Complex Procedures
    val cprVideoTutorial = VideoTutorial(
        id = "vid_cpr",
        topicId = "cpr_topic",
        title = "آموزش ویدیویی عملیات احیای قلبی ریوی (CPR) بزرگسالان",
        durationText = "۰۳:۴۵",
        totalSeconds = 225,
        description = "ویدیو آموزشی گام‌به‌گام ماساژ قلبی با عمق ۵ سانتی‌متر، ریتم ۱۱۰ ضربه در دقیقه و نحوه تنفس نجات‌بخش و دستگاه شوک AED.",
        keyCheckpoints = listOf(
            VideoTimestamp(0, "۰۰:۰۰", "بررسی ایمنی صحنه و هوشیاری", "اطمینان از عدم خطر سقوط یا برق‌گرفتگی، تکان دادن آرام شانه و صدا زدن مصدوم"),
            VideoTimestamp(30, "۰۰:۳۰", "تماس با ۱۱۵ یا ۱۱۲", "درخواست کمک از اطرافیان و فعال‌سازی اسپیکر موبایل"),
            VideoTimestamp(60, "۰۱:۰۰", "ماساژ قلبی با ریتم ۱۱۰", "قرار دادن پاشنه دست در مرکز جناغ سینه، قفل کردن انگشتان و فشار عمودی"),
            VideoTimestamp(130, "۰۲:۱۰", "تنفس نجات‌بخش (۳۰ به ۲)", "عقب بردن آرام سر، گرفتن پره‌های بینی و دادن ۲ تنفس ۱ ثانیه‌ای"),
            VideoTimestamp(185, "۰۳:۰۵", "استفاده از دفیبریلاتور AED", "اتصال پدها به سینه برهنه و پیروی از دستور صوتی شوک دستگاه")
        )
    )

    val chokingVideoTutorial = VideoTutorial(
        id = "vid_choking",
        topicId = "choking_topic",
        title = "آموزش ویدیویی مانور هایملیک و رفع خفگی",
        durationText = "۰۲:۳۰",
        totalSeconds = 150,
        description = "راهنمای تصویری اجرای ۵ ضربه بین دو کتف و ۵ فشار شکمی هایملیک در بزرگسالان و نوزادان.",
        keyCheckpoints = listOf(
            VideoTimestamp(0, "۰۰:۰۰", "تشخیص خفگی کامل", "عدم توانایی صحبت، سرفه یا تنفس و گرفتن گلو با دو دست"),
            VideoTimestamp(25, "۰۰:۲۵", "۵ ضربه محکم بین کتف‌ها", "ایستادن پشت مصدوم، خم کردن بالاتنه به جلو و ضربه با پاشنه دست"),
            VideoTimestamp(65, "۰۱:۰۵", "مانور هایملیک (فشار به داخل و بالا)", "مشت کردن دست بالای ناف و زیر جناغ سینه و کشیدن سریع به داخل و بالا"),
            VideoTimestamp(110, "۰۱:۵۰", "تکنیک خفگی نوزادان", "خواباندن نوزاد روی ساعد رو به پایین و ۵ ضربه آرام به پشت")
        )
    )

    val bleedingVideoTutorial = VideoTutorial(
        id = "vid_bleeding",
        topicId = "bleeding_topic",
        title = "آموزش ویدیویی مهار خونریزی شدید و بستن تورنیکه",
        durationText = "۰۳:۱۰",
        totalSeconds = 190,
        description = "ویدیو آموزشی کنترل خونریزی‌های سرخرگی جهنده با پانسمان فشاری و نحوه استاندارد بستن شریان‌بند (تورنیکه).",
        keyCheckpoints = listOf(
            VideoTimestamp(0, "۰۰:۰۰", "ایمنی و دستکش لاتکس", "محافظت فردی در برابر انتقال بیماری‌های خونی"),
            VideoTimestamp(30, "۰۰:۳۰", "فشار مستقیم با گاز استریل", "اعمال فشار پیوسته و یکنواخت با دو دست بر روی موضع زخم"),
            VideoTimestamp(75, "۰۱:۱۵", "پانسمان فشاری و باندپیچی", "بستن باند کشی محکم بدون قطع کامل نبض دوردست"),
            VideoTimestamp(130, "۰۲:۱۰", "بستن اصولی تورنیکه (شریان‌بند)", "قرار دادن ۵ سانتی‌متر بالاتر از زخم، چرخاندن میله تا قطع خونریزی و ثبت ساعت")
        )
    )

    val burnsVideoTutorial = VideoTutorial(
        id = "vid_burns",
        topicId = "burns_topic",
        title = "آموزش تصویری مراقبت‌های اورژانسی سوختگی‌ها",
        durationText = "۰۲:۱۵",
        totalSeconds = 135,
        description = "نحوه شستشوی استاندارد با آب جاری ملایم و ممنوعیت‌های حیاتی در سوختگی.",
        keyCheckpoints = listOf(
            VideoTimestamp(0, "۰۰:۰۰", "خنک کردن با آب جاری", "۱۰ الی ۲۰ دقیقه زیر آب خنک شیر (هرگز از یخ استفاده نکنید)"),
            VideoTimestamp(45, "۰۰:۴۵", "خارج کردن اشیای تنگ", "درآوردن فوری ساعت، انگشتر و کمربند قبل از تورم بافت"),
            VideoTimestamp(90, "۰۱:۳۰", "پوشش استریل و محافظت", "قراردادن گاز استریل یا سلفون تمیز آشپزخانه بدون فشار")
        )
    )

    val allBadges = listOf(
        Badge(
            id = "first_step",
            title = "شروع مسیر",
            description = "ثبت‌نام رسمی و ورود به سامانه آموزش امداد و نجات",
            iconEmoji = "🌱",
            pointsAwarded = 30,
            requirementDescription = "تکمیل ثبت‌نام با کد ملی و شماره موبایل"
        ),
        Badge(
            id = "first_lesson",
            title = "دانش‌آموخته امداد",
            description = "مطالعه و اتمام اولین ماژول آموزشی",
            iconEmoji = "📘",
            pointsAwarded = 50,
            requirementDescription = "پایان مطالعه ۱ درس"
        ),
        Badge(
            id = "first_quiz",
            title = "سنجش مهارت",
            description = "شرکت در اولین آزمون با موفقیت",
            iconEmoji = "🎯",
            pointsAwarded = 50,
            requirementDescription = "پاسخ به سوالات یک آزمون"
        ),
        Badge(
            id = "perfect_score",
            title = "نمره درخشان ۱۰۰٪",
            description = "کسب نمره کامل ۱۰۰٪ در آزمون بدون هیچ پاسخ غلط",
            iconEmoji = "🌟",
            pointsAwarded = 100,
            requirementDescription = "پاسخ صحیح به تمام سوالات یک آزمون"
        ),
        Badge(
            id = "cpr_master",
            title = "متخصص احیا (CPR)",
            description = "تسلط بر عملیات احیای قلبی ریوی و ماساژ قلبی",
            iconEmoji = "❤️",
            pointsAwarded = 80,
            requirementDescription = "قبولی در آزمون احیای قلبی ریوی"
        ),
        Badge(
            id = "choking_hero",
            title = "ناجی تنفس",
            description = "مهارت در نجات مصدوم از خفگی و مانور هایملیک",
            iconEmoji = "🫁",
            pointsAwarded = 80,
            requirementDescription = "قبولی در آزمون خفگی و رفع انسداد"
        ),
        Badge(
            id = "emergency_prepared",
            title = "آماده‌باش کامل",
            description = "مطالعه تمام ۴ سناریوی حیاتی در بخش کمک کنید",
            iconEmoji = "🛡️",
            pointsAwarded = 100,
            requirementDescription = "مرور مباحث خفگی، عدم پاسخگویی، تنفس غیرطبیعی و خونریزی"
        ),
        Badge(
            id = "grand_master",
            title = "امدادگر برتر هلال احمر",
            description = "کسب حداقل ۴۰۰ امتیاز در سامانه آموزش",
            iconEmoji = "🏆",
            pointsAwarded = 200,
            requirementDescription = "کسب مجموع امتیاز ۴۰۰ به بالا"
        )
    )

    val emergencyTopics = listOf(
        EmergencyAction(
            id = "em_choking",
            title = "خفگی‌ها (انسداد راه هوایی)",
            subtitle = "اقدامات فوری در انسداد راه تنفس در بزرگسالان و نوزادان (choking)",
            targetGroup = "بزرگسالان، کودکان، نوزادان",
            priority = 1,
            criticalNotice = "اگر فرد نمی‌تواند صحبت کند، نفس بکشد یا سرفه مؤثر کند، سریعاً دست به کار شوید و با ۱۱۵ یا ۱۱۲ تماس بگیرید.",
            steps = listOf(
                "علائم را ارزیابی کنید: از فرد بپرسید «آیا در حال خفه شدن هستید؟». اگر توان صحبت ندارد، دست‌هایش را روی گلویش گذاشته و دچار خفگی کامل است.",
                "۵ ضربه بین دو کتف: پشت مصدوم بایستید، یک دست را روی سینه او قرار داده و مصدوم را کمی به جلو خم کنید. با پاشنه دست دیگر ۵ ضربه محکم بین دو کتف وارد کنید.",
                "۵ فشار شکمی (مانور هایملیک): پشت مصدوم بایستید. یک دست را مشت کرده بالای ناف و زیر جناغ سینه بگذارید. دست دیگر را روی آن قرار داده و ۵ بار سریع به سمت داخل و بالا بکشید.",
                "چرخه را تکرار کنید: ضربات بین کتف و فشارهای شکمی را تا خروج جسم خارجی ادامه دهید.",
                "در صورت بیهوش شدن مصدوم: مصدوم را آرام روی زمین بخوابانید، با ۱۱۵ یا ۱۱۲ تماس بگیرید و بلافاصله احیای قلبی ریوی (CPR) را آغاز کنید."
            ),
            redCrescentTip = "برای نوزادان زیر یک سال، به جای هایملیک، نوزاد را روی ساعد رو به پایین نگه داشته و ۵ ضربه بین کتف، سپس برگردانده و ۵ فشار سینه وارد کنید.",
            videoTutorial = chokingVideoTutorial,
            category = "انسداد تنفسی"
        ),
        EmergencyAction(
            id = "em_unresponsive_breathing",
            title = "عدم پاسخگویی با تنفس طبیعی",
            subtitle = "قرار دادن مصدوم در وضعیت بهبودی و ریکاوری (Recovery Position)",
            targetGroup = "تمام سنین غیر پاسخگو با تنفس سالم",
            priority = 2,
            criticalNotice = "مصدوم بیهوش است اما قفسه سینه او به طور منظم بالا و پایین می‌رود. باید راه هوایی باز بماند تا زبان یا استفراغ باعث خفگی نشود.",
            steps = listOf(
                "پاسخگویی را بررسی کنید: به آرامی شانه‌های مصدوم را تکان داده و با صدای بلند بگویید: «حالتان خوب است؟»",
                "تنفس را ۱۰ ثانیه بررسی کنید: سر را به عقب خم کرده و چانه را بالا بکشید. نگاه کنید، گوش دهید و جریان هوا را روی گونه خود احساس کنید.",
                "اگر تنفس دارد، وضعیت ریکاوری دهید: دست نزدیک به خودتان را با زاویه ۹۰ درجه قرار دهید.",
                "دست دورتر را روی سینه آورده و پشت دست را زیر گونه مصدوم بگذارید.",
                "زانوی دورتر را خم کرده و مصدوم را به آرامی به سمت خود بچرخانید تا به پهلو قرار گیرد.",
                "سر را کمی به عقب خم کنید تا راه هوایی باز بماند و دهان رو به پایین باشد تا مایعات تخلیه شود.",
                "با ۱۱۵ یا ۱۱۲ تماس بگیرید و تا رسیدن امدادگران هر دقیقه تنفس را مجدداً چک کنید."
            ),
            redCrescentTip = "هرگز مصدومی را که مشکوک به آسیب ستون فقرات یا گردن است بدون مهارت تکان ندهید مگر آنکه تنفس او به خطر افتاده باشد.",
            category = "بیهوشی و ریکاوری"
        ),
        EmergencyAction(
            id = "em_unresponsive_abnormal_breathing",
            title = "تنفس غیر طبیعی یا قطع تنفس (CPR)",
            subtitle = "عملیات احیای قلبی ریوی و فشردن قفسه سینه با ریتم ۱۰۰ تا ۱۲۰",
            targetGroup = "ایست قلبی ناگهانی - شرایط بحرانی",
            priority = 1,
            criticalNotice = "خس‌خس کردن یا تنفس منقطع (Gasping) تنفس طبیعی نیست! فوراً احیای قلبی ریوی را آغاز کنید. هر ثانیه برای بقای مغز حیاتی است.",
            steps = listOf(
                "ایمنی صحنه را چک کنید و بلافاصله با ۱۱۵ (اورژانس) یا ۱۱۲ (هلال احمر) تماس بگیرید و تلفن را روی بلندگو قرار دهید.",
                "مصدوم را روی سطحی صاف و محکم به پشت بخوابانید.",
                "پاشنه یک دست را در مرکز قفسه سینه (روی نیمه پایینی جناغ) قرار دهید. دست دیگر را روی آن گذاشته و انگشتان را قفل کنید.",
                "با بازوهای کاملاً صاف و عمود بر بدن، قفسه سینه را با سرعت ۱۰۰ الی ۱۲۰ بار در دقیقه و عمق ۵ تا ۶ سانتی‌متر فشار دهید.",
                "اجازه دهید قفسه سینه پس از هر فشار کاملاً بالا بیاید.",
                "۳۰ بار ماساژ قلبی انجام دهید، سپس سر را به عقب برده و ۲ تنفس مصنوعی آرام بدهید (در صورت عدم تمایل به تنفس مصنوعی، ماساژ مداوم را ادامه دهید).",
                "اگر دستگاه دفیبریلاتور خودکار (AED) در دسترس است فوراً پدها را بچسبانید و از دستورات صوتی آن پیروی کنید."
            ),
            hasCprMetronome = true,
            redCrescentTip = "برای حفظ ریتم استاندارد، می‌توانید مترونوم تعبیه شده در این بخش را فعال کنید (۱۱۰ ضربه در دقیقه).",
            videoTutorial = cprVideoTutorial,
            category = "احیای قلبی و تنفسی"
        ),
        EmergencyAction(
            id = "em_severe_bleeding",
            title = "خونریزی شدید و جهنده",
            subtitle = "مهار سریع خونریزی با فشار مستقیم، پانسمان فشاری و تورنیکه",
            targetGroup = "تروما، تصادفات و بریدگی‌های عمیق",
            priority = 1,
            criticalNotice = "خونریزی شریانی و جهنده می‌تواند ظرف چند دقیقه جان مصدوم را بگیرد. کنترل فوری خونریزی اولویت اول است.",
            steps = listOf(
                "فشار مستقیم فوری: با استفاده از یک پارچه یا گاز استریل تمیز، با دو دست محکم روی محل زخم فشار بیاورید.",
                "پانسمان فشاری: با باندکشی یا پارچه، پانسمان را محکم دور زخم بپیچید تا فشار پایدار بماند.",
                "اگر خون از پانسمان اول بیرون زد: پانسمان اول را هرگز برندارید؛ گاز و بانداژ دوم را روی همان قبلی ببندید.",
                "بالا نگه داشتن عضو: در صورتی که شکستگی وجود ندارد، عضو در حال خونریزی را بالاتر از سطح قلب نگه دارید.",
                "استفاده از تورنیکه (شریان‌بند): در صورت خونریزی مرگبار اندام‌ها (دست یا پا) که با فشار بند نمی‌آید، تورنیکه را ۵ تا ۷ سانتی‌متر بالاتر از زخم ببندید و تا قطع خونریزی محکم کنید. زمان بستن را یادداشت کنید.",
                "جلوگیری از شوک: مصدوم را گرم نگه دارید، پاهایش را کمی بالاتر بگذارید و سریعاً با ۱۱۵ یا ۱۱۲ تماس بگیرید."
            ),
            redCrescentTip = "هرگز جسم فرورفته در بدن را خارج نکنید! اطراف جسم را با پانسمان ثابت کنید تا مانع جابجایی آن شود.",
            videoTutorial = bleedingVideoTutorial,
            category = "تروما و خونریزی"
        ),
        EmergencyAction(
            id = "em_fracture",
            title = "شکستگی‌ها و آتل‌بندی (Fracture)",
            subtitle = "بی‌حرکت‌سازی عضو آسیب‌دیده، جلوگیری از آسیب عروقی و آتل‌بندی ایمن (fracture)",
            targetGroup = "تروما، سقوط، تصادفات و آسیب‌های ورزشی",
            priority = 2,
            criticalNotice = "در شکستگی‌های باز (خروج استخوان از پوست) یا مشکوک به آسیب ستون فقرات، هرگز عضو را جا نیندازید و مصدوم را بی‌حرکت نگه دارید. (fracture / splint)",
            steps = listOf(
                "بی‌حرکت نگه داشتن محل آسیب: از مصدوم بخواهید عضو آسیب‌دیده را تکان ندهد و با دست از بالا و پایین مفصل حمایت کنید.",
                "کنترل خونریزی بدون فشار روی استخوان بیرون‌زده: در شکستگی باز، اطراف زخم را با گاز استریل بپوشانید.",
                "آتل‌بندی اصولی (Splinting): یک تخته یا جسم محکم را طوری ببندید که یک مفصل بالاتر و یک مفصل پایین‌تر از محل شکستگی را ثابت کند.",
                "بررسی گردش خون انتهایی: رنگ، دما و نبض انگشتان را بعد از بستن باند آتل کنترل کنید تا بیش از حد سفت نباشد.",
                "استفاده از کیسه یخ غیرمستقیم (پیچیده در پارچه) جهت کاهش تورم و درد تا رسیدن اورژانس ۱۱۵."
            ),
            redCrescentTip = "هرگز برای جا انداختن استخوان شکسته تلاش نکنید؛ این کار می‌تواند به رگ‌ها و اعصاب اطراف آسیب جبران‌ناپذیر بزند.",
            category = "تروما و شکستگی"
        ),
        EmergencyAction(
            id = "em_burns",
            title = "سوختگی‌های حرارتی و شیمیایی (Burns)",
            subtitle = "خنک‌سازی فوری با آب روان ملایم و پانسمان استریل بدون چسبندگی (burns)",
            targetGroup = "سوختگی پوستی، آب جوش، آتش‌سوزی و مواد شیمیایی",
            priority = 2,
            criticalNotice = "سوختگی وسیع، سوختگی صورت/راه هوایی و برق‌گرفتگی نیازمند تماس فوری با ۱۱۵ است. هرگز از یخ یا خمیردندان استفاده نکنید. (burns)",
            steps = listOf(
                "دور کردن مصدوم از منبع حرارت یا قطع جریان برق با رعایت کامل ایمنی.",
                "خنک کردن فوری موضع زیر آب روان خنک و ملایم به مدت ۱۰ تا ۲۰ دقیقه.",
                "خارج کردن آرام ساعت، انگشتر و لباس‌های غیرچسبیده پیش از شروع تورم.",
                "پوشاندن محل با گاز استریل نچسب یا سلفون تمیز بدون ترکاندن تاول‌ها."
            ),
            redCrescentTip = "از ریختن روغن، کره، آرد یا خمیردندان روی سوختگی به شدت پرهیز کنید زیرا گرما را حبس کرده و خطر عفونت را بالا می‌برد.",
            videoTutorial = burnsVideoTutorial,
            category = "سوختگی و حوادث"
        )
    )

    val learningTopics = listOf(
        Topic(
            id = "home_kit",
            title = "کیت خانگی",
            shortDesc = "اقلام کیت های اولیه و آمادگی اضطراری که باید در یک کیت خانگی باشد.",
            category = "تجهیزات و آمادگی",
            iconName = "kit",
            points = 50,
            overview = "یک جعبه کمک‌های اولیه خانگی آماده می‌تواند در دقایق نخست بروز حادثه تفاوت بین مرگ و زندگی را رقم بزند. همه اعضای خانواده باید محل قرارگیری کیت را بدانند.",
            items = listOf(
                "گاز استریل و پد زخم در اندازه‌های مختلف",
                "باند کشی و چسب زخم ضدآب",
                "دستکش یکبار مصرف لاتکس یا نیتریل (حداقل ۴ جفت)",
                "محلول ضدعفونی‌کننده (پوویدون آیودین یا سرم شستشو)",
                "قیچی امداد با نوک گرد و پنس",
                "دماسنج پزشکی دیجیتال",
                "پتوی نجات حرارتی آلومینیومی",
                "ماسک محافظ احیای قلبی (Pocket Mask)",
                "چراغ قوه با باتری اضافی",
                "دفترچه راهنمای کمک‌های اولیه و لیست شماره‌های اضطراری"
            ),
            steps = listOf(
                TopicStep(
                    stepNumber = 1,
                    title = "انتخاب محل مناسب",
                    description = "کیت را در مکانی خشک، خنک و دور از تابش مستقیم آفتاب قرار دهید. کیت نباید در حمام قرار گیرد زیرا رطوبت داروها را فاسد می‌کند.",
                    caution = "کیت را دور از دسترس کودکان خردسال اما در دسترس سریع بزرگسالان بگذارید."
                ),
                TopicStep(
                    stepNumber = 2,
                    title = "بازبینی دوره‌ای ۶ ماهه",
                    description = "هر شش ماه یک‌بار تاریخ انقضای چسب‌ها، پمادها و داروها را بررسی کرده و اقلام مصرف شده را فوراً جایگزین نمایید."
                ),
                TopicStep(
                    stepNumber = 3,
                    title = "آموزش به اعضای خانواده",
                    description = "کاربرد هر یک از ابزارهای داخل کیت (مانند طرز استفاده از باند کشی یا پنس) را به سایر افراد خانه آموزش دهید."
                )
            ),
            dos = listOf(
                "کیت را در بسته‌ای ضدآب و با رنگ مشخص (قرمز یا با علامت هلال احمر) نگهداری کنید.",
                "شماره تماس پزشک خانواده و ۱۱۲ هلال احمر را درون درب کیت بچسبانید.",
                "داروهای خاص بیماری اعضای خانواده (مانند اسپری آسم یا انسولین) را در بخش مجزا اضافه کنید."
            ),
            donts = listOf(
                "از مصرف داروهای تاریخ‌گذشته داخل کیت خودداری کنید.",
                "کیت را در صندوق قفل‌شده نگذارید تا در شرایط اضطراری بلافاصله قابل استفاده باشد.",
                "از قرار دادن اشیای سنگین یا تیز بدون روکش در کنار وسایل استریل بپرهیزید."
            ),
            emergencyTips = listOf(
                "در سفرهای جاده‌ای حتماً یک کیت سفری جمع‌وجور در خودرو داشته باشید.",
                "برای مناطق زلزله‌خیز، یک کوله نجات خانگی ۷۲ ساعته تهیه نمایید."
            ),
            videoTutorial = null,
            quiz = Quiz(
                id = "quiz_home_kit",
                topicId = "home_kit",
                title = "آزمون کیت خانگی و تجهیزات",
                questions = listOf(
                    QuizQuestion(
                        id = 1,
                        questionText = "بهترین مکان برای نگهداری جعبه کمک‌های اولیه خانگی کدام است؟",
                        options = listOf(
                            "داخل حمام به خاطر تمیزی محیط",
                            "مکانی خشک و خنک، دور از دسترس اطفال و در دسترس سریع بزرگسالان",
                            "صندوق عقب خودرو در تمام فصول سال",
                            "کمد قفل شده در زیرزمین"
                        ),
                        correctOptionIndex = 1,
                        explanation = "محیط‌های مرطوب مانند حمام باعث فاسد شدن داروها و استریل نبودن پانسمان‌ها می‌شود."
                    ),
                    QuizQuestion(
                        id = 2,
                        questionText = "هر چند وقت یک‌بار باید تاریخ انقضای اقلام کیت کمک‌های اولیه بررسی شود؟",
                        options = listOf(
                            "هر ۵ سال یک بار",
                            "نیازی به بررسی ندارد",
                            "هر ۶ ماه یک‌بار",
                            "فقط بعد از وقوع حادثه"
                        ),
                        correctOptionIndex = 2,
                        explanation = "بررسی شش‌ماهه اطمینان می‌دهد که داروها و پانسمان‌ها همیشه سالم و قابل استفاده هستند."
                    ),
                    QuizQuestion(
                        id = 3,
                        questionText = "کدام وسیله برای محافظت امدادگر در حین تنفس مصنوعی در کیت خانگی ضروری است؟",
                        options = listOf(
                            "ماسک محافظ احیا (Pocket Mask / Barrier Device)",
                            "دستمال کاغذی معمولی",
                            "باند کشی",
                            "پنس فلزی"
                        ),
                        correctOptionIndex = 0,
                        explanation = "ماسک جیبی احیا مانع از انتقال بیماری‌ها میان امدادگر و مصدوم در حین تنفس دهان به دهان می‌شود."
                    )
                )
            )
        ),
        Topic(
            id = "cpr_topic",
            title = "احیای قلبی ریوی (CPR)",
            shortDesc = "مراحل پایه حفظ حیات در صورت ایست قلبی و تنفسی.",
            category = "احیای قلبی و تنفسی",
            iconName = "cpr",
            points = 60,
            overview = "ایست قلبی وضعیتی است که در آن قلب به طور ناگهانی متوقف شده و خون به مغز نمی‌رسد. شروع سریع ماساژ قلبی شانس زنده ماندن را بیش از دو برابر افزایش می‌دهد. (cpr / cardiac arrest)",
            steps = listOf(
                TopicStep(
                    stepNumber = 1,
                    title = "بررسی ایمنی صحنه و هوشیاری",
                    description = "اطمینان یابید صحنه برای شما امن است. شانه‌های فرد را با ملایمت تکان داده و صدا بزنید."
                ),
                TopicStep(
                    stepNumber = 2,
                    title = "تماس فوری با ۱۱۵ یا ۱۱۲",
                    description = "از فردی مشخص بخواهید با اورژانس تماس بگیرد یا خودتان تلفن را روی اسپیکر بگذارید."
                ),
                TopicStep(
                    stepNumber = 3,
                    title = "شروع ماساژ قلبی (فشار قفسه سینه)",
                    description = "۳۰ فشار قوی و سریع با عمق ۵ الی ۶ سانتی‌متر و ریتم ۱۰۰ تا ۱۲۰ بار در دقیقه در مرکز سینه وارد کنید."
                ),
                TopicStep(
                    stepNumber = 4,
                    title = "دادن ۲ تنفس نجات‌بخش",
                    description = "سر را به عقب برده، بینی را بگیرید و ۲ بار تنفس آرام به مدت ۱ ثانیه بدهید تا بالا آمدن سینه را ببینید."
                )
            ),
            dos = listOf(
                "دست‌ها را در مرکز سینه بگذارید و از وزن بالاتنه برای فشار استفاده کنید.",
                "اجازه دهید قفسه سینه بعد از هر فشار به طور کامل برگردد.",
                "در صورت خستگی، هر ۲ دقیقه جای خود را با امدادگر دیگری عوض کنید."
            ),
            donts = listOf(
                "بیش از ۱۰ ثانیه ماساژ قلبی را برای بررسی تنفس یا نبض متوقف نکنید.",
                "بر روی دنده‌ها یا انتهای جناغ سینه فشار وارد نکنید."
            ),
            emergencyTips = listOf(
                "اگر مایل به دادن تنفس مصنوعی نیستید، فقط ماساژ قلبی پیوسته (Hands-only CPR) را تا رسیدن اورژانس ادامه دهید."
            ),
            videoTutorial = cprVideoTutorial,
            quiz = Quiz(
                id = "quiz_cpr",
                topicId = "cpr_topic",
                title = "آزمون تخصصی احیای قلبی ریوی",
                questions = listOf(
                    QuizQuestion(
                        id = 1,
                        questionText = "نسبت فشردن قفسه سینه به تنفس مصنوعی در بزرگسالان چقدر است؟",
                        options = listOf(
                            "۱۵ فشار و ۲ تنفس",
                            "۳۰ فشار و ۲ تنفس",
                            "۵ فشار و ۱ تنفس",
                            "۵۰ فشار بدون تنفس"
                        ),
                        correctOptionIndex = 1,
                        explanation = "استاندارد بین‌المللی احیا برای بزرگسالان، ۳۰ بار ماساژ و ۲ بار تنفس است."
                    ),
                    QuizQuestion(
                        id = 2,
                        questionText = "سرعت استاندارد فشردن قفسه سینه در دقیقه چند بار است؟",
                        options = listOf(
                            "۶۰ تا ۷۰ بار",
                            "۱۰۰ تا ۱۲۰ بار در دقیقه",
                            "۱۵۰ تا ۱۸۰ بار",
                            "۸۰ بار در دقیقه"
                        ),
                        correctOptionIndex = 1,
                        explanation = "ریتم ۱۰۰ الی ۱۲۰ بار در دقیقه بهترین خونرسانی به مغز و قلب را تضمین می‌کند."
                    ),
                    QuizQuestion(
                        id = 3,
                        questionText = "عمق مناسب فشار قفسه سینه در بزرگسالان چقدر است؟",
                        options = listOf(
                            "۱ تا ۲ سانتی‌متر",
                            "۵ الی ۶ سانتی‌متر",
                            "۱۰ تا ۱۲ سانتی‌متر",
                            "تا جایی که دنده‌ها بشکند"
                        ),
                        correctOptionIndex = 1,
                        explanation = "عمق ۵ تا ۶ سانتی‌متر (حدود ۲ اینچ) برای تخلیه بطن‌ها و بازگشت خون ضروری است."
                    )
                )
            )
        ),
        Topic(
            id = "choking_topic",
            title = "خفگی و انسداد راه هوایی",
            shortDesc = "نحوه انجام مانور هایملیک در بزرگسالان و نوزادان.",
            category = "انسداد راه هوایی و خفگی",
            iconName = "choking",
            points = 50,
            overview = "خفگی زمانی رخ می‌دهد که لقمه غذا یا جسم خارجی راه نای را مسدود کند. علامت جهانی خفگی قرار دادن دو دست دور گردن است. (choking / heimlich)",
            steps = listOf(
                TopicStep(
                    stepNumber = 1,
                    title = "تشخیص انسداد خفیف از شدید",
                    description = "اگر مصدوم می‌تواند سرفه کند، او را تشویق به سرفه کنید و هیچ ضربه‌ای وارد نکنید."
                ),
                TopicStep(
                    stepNumber = 2,
                    title = "۵ ضربه به پشت",
                    description = "پشت او بایستید، یک دست روی سینه بگذارید و با پاشنه دست دیگر ۵ بار محکم بین دو کتف بزنید."
                ),
                TopicStep(
                    stepNumber = 3,
                    title = "۵ فشار شکمی (هایملیک)",
                    description = "دست مشت شده را بالای ناف گذاشته و سریع به سمت داخل و بالا بکشید."
                )
            ),
            dos = listOf(
                "در زنان باردار یا افراد بسیار چاق، فشار را روی جناغ سینه (مشابه CPR) وارد کنید نه روی شکم.",
                "در کودکان بالای ۱ سال نیروی فشار را متناسب با جثه کودک کاهش دهید."
            ),
            donts = listOf(
                "هرگز انگشت خود را کورکورانه در دهان مصدوم نچرخانید زیرا ممکن است جسم را بیشتر به داخل هل دهید."
            ),
            emergencyTips = listOf(
                "اگر تنها بودید و دچار خفگی شدید، لبه یک صندلی محکم را زیر جناغ و بالای ناف خود قرار داده و به سرعت به پایین فشار دهید."
            ),
            videoTutorial = chokingVideoTutorial,
            quiz = Quiz(
                id = "quiz_choking",
                topicId = "choking_topic",
                title = "آزمون مدیریت خفگی و هایملیک",
                questions = listOf(
                    QuizQuestion(
                        id = 1,
                        questionText = "اگر مصدوم بتواند با صدای بلند سرفه کند، بهترین اقدام چیست؟",
                        options = listOf(
                            "فورا به پشت او بکوبید",
                            "او را تشویق به سرفه کردن ادامه دهید و مداخله فیزیکی نکنید",
                            "به او یک لیوان آب بدهید",
                            "مانور هایملیک را آغاز کنید"
                        ),
                        correctOptionIndex = 1,
                        explanation = "سرفه مؤثرترین و قوی‌ترین مکانیزم طبیعی بدن برای خروج جسم خارجی از راه تنفس است."
                    ),
                    QuizQuestion(
                        id = 2,
                        questionText = "محل قرار دادن دست برای مانور هایملیک در بزرگسالان کجاست؟",
                        options = listOf(
                            "پایین شکم نزدیک مثانه",
                            "درست بالای ناف و زیر استخوان جناغ سینه",
                            "روی گردن",
                            "روی دنده‌های سمت چپ"
                        ),
                        correctOptionIndex = 1,
                        explanation = "فشار در بالای ناف پرده دیافراگم را به بالا رانده و هوای باقیمانده در ریه را مثل تلمبه تخلیه می‌کند."
                    )
                )
            )
        ),
        Topic(
            id = "bleeding_topic",
            title = "خونریزی و زخم‌ها",
            shortDesc = "مهار انواع خونریزی‌های سرخرگی، سیاهرگی و شوک ناشی از آن.",
            category = "کنترل خونریزی و شوک",
            iconName = "bleeding",
            points = 50,
            overview = "از دست دادن بیش از ۲۰ درصد حجم خون می‌تواند منجر به شوک کشنده شود. مهار سریع خونریزی با پانسمان فشاری اولویت امدادی است. (bleeding / hemorrhage)",
            steps = listOf(
                TopicStep(
                    stepNumber = 1,
                    title = "فشار مستقیم بر زخم",
                    description = "یک گاز استریل روی زخم گذاشته و با پاشنه دست فشار یکنواخت وارد کنید."
                ),
                TopicStep(
                    stepNumber = 2,
                    title = "پانسمان فشاری محکم",
                    description = "با باند کشی پانسمان را دور اندام ببندید به گونه‌ای که نبض انتهایی قطع نشود اما خونریزی متوقف گردد."
                ),
                TopicStep(
                    stepNumber = 3,
                    title = "مدیریت شوک خونریزی",
                    description = "مصدوم را بخوابانید، پاهایش را ۲۰ تا ۳۰ سانتی‌متر بالا ببرید و او را با پتو گرم نگه دارید."
                )
            ),
            dos = listOf(
                "برای محافظت از خود همیشه از دستکش لاتکس استفاده کنید.",
                "در صورت خونریزی شدید بلافاصله با ۱۱۵ یا ۱۱۲ تماس بگیرید."
            ),
            donts = listOf(
                "پانسمان خونی شده را هرگز جدا نکنید؛ گاز جدید را روی قبلی بگذارید.",
                "روی زخم‌ها آرد، پودر یا مواد سنتی نریزید."
            ),
            emergencyTips = listOf(
                "در قطع عضو، عضو بریده شده را درون کیسه پلاستیکی خشک گذاشته و کیسه را درون ظرف یخ و آب قرار دهید."
            ),
            videoTutorial = bleedingVideoTutorial,
            quiz = Quiz(
                id = "quiz_bleeding",
                topicId = "bleeding_topic",
                title = "آزمون مهار خونریزی و شوک",
                questions = listOf(
                    QuizQuestion(
                        id = 1,
                        questionText = "اگر خون از اولین گاز استریل گذاشته شده نشت کند، چه باید کرد؟",
                        options = listOf(
                            "پانسمان اول را برداشته و پانسمان جدید بگذارید",
                            "پانسمان اول را نگه داشته و پد دوم را روی آن قرار دهید و محکم فشار دهید",
                            "زخم را با آب داغ بشویید",
                            "فشار را رها کنید"
                        ),
                        correctOptionIndex = 1,
                        explanation = "برداشتن پانسمان اول لخته‌های تشکیل شده اولیه را پاره کرده و شدت خونریزی را تشدید می‌کند."
                    ),
                    QuizQuestion(
                        id = 2,
                        questionText = "در فردی که دچار شوک ناشی از خونریزی شده، پاهای او را چقدر بالا می‌بریم؟",
                        options = listOf(
                            "بالا بردن پا ممنوع است",
                            "حدود ۲۰ الی ۳۰ سانتی‌متر (در صورت عدم شکستگی ستون فقرات یا پا)",
                            "کاملاً عمودی به دیوار تکیه دهید",
                            "باید سر را آویزان کرد"
                        ),
                        correctOptionIndex = 1,
                        explanation = "بالا بردن مختصر پاها به بازگشت خون وریدی به سمت اندام‌های حیاتی مثل مغز و قلب کمک می‌کند."
                    )
                )
            )
        ),
        Topic(
            id = "burns_topic",
            title = "سوختگی‌ها و تاول‌ها",
            shortDesc = "مراقبت‌های اورژانسی در سوختگی‌های حرارتی، شیمیایی و الکتریکی.",
            category = "سوختگی‌ها",
            iconName = "burns",
            points = 50,
            overview = "اقدام اولیه در سوختگی خنک کردن فوری با آب خنک روان است تا عمق آسیب بافتی کاهش یابد. (burns / scald)",
            steps = listOf(
                TopicStep(
                    stepNumber = 1,
                    title = "خنک کردن با آب روان",
                    description = "محل سوختگی را فوراً به مدت ۱۰ الی ۲۰ دقیقه زیر آب خنک شیر (نه آب یخ) بگیرید."
                ),
                TopicStep(
                    stepNumber = 2,
                    title = "خارج کردن زیورآلات و لباس‌های شل",
                    description = "انگشتر، ساعت و کمربند را قبل از متورم شدن خارج کنید."
                ),
                TopicStep(
                    stepNumber = 3,
                    title = "پوشاندن با پوشش استریل یا نایلون تمیز",
                    description = "یک گاز استریل یا سلفون تمیز آشپزخانه را بدون فشار روی محل بگذارید."
                )
            ),
            dos = listOf(
                "از آب با دمای ملایم (۱۵ تا ۲۵ درجه) استفاده کنید.",
                "در سوختگی‌های درجه ۲ و ۳ وسیع بلافاصله با ۱۱۵ تماس بگیرید."
            ),
            donts = listOf(
                "هرگز روی سوختگی خمیر دندان، سیب‌زمینی، کره یا روغن نمالید.",
                "تاول‌ها را هرگز نترکانید زیرا سد دفاعی پوست در برابر عفونت هستند.",
                "از قرار دادن مستقیم تکه‌های یخ روی بافت سوخته به شدت پرهیز کنید."
            ),
            emergencyTips = listOf(
                "در سوختگی شیمیایی، پودر خشک را ابتدا برس بکشید و سپس حداقل ۲۰ دقیقه شستشوی مداوم انجام دهید."
            ),
            videoTutorial = burnsVideoTutorial,
            quiz = Quiz(
                id = "quiz_burns",
                topicId = "burns_topic",
                title = "آزمون مدیریت سوختگی‌ها",
                questions = listOf(
                    QuizQuestion(
                        id = 1,
                        questionText = "اولین و بهترین اقدام در مواجهه با سوختگی حرارتی چیست؟",
                        options = listOf(
                            "مالیدن خمیر دندان روی زخم",
                            "گذاشتن تکه‌های یخ روی پوست",
                            "خنک کردن محل با آب روان ولرم به مدت ۱۰ تا ۲۰ دقیقه",
                            "ترکاندن تاول‌ها"
                        ),
                        correctOptionIndex = 2,
                        explanation = "آب روان ملایم گرمای انباشته شده در بافت‌ها را دفع کرده و درد را کاهش می‌دهد."
                    ),
                    QuizQuestion(
                        id = 2,
                        questionText = "چرا گذاشتن مستقیم یخ روی سوختگی خطرناک است؟",
                        options = listOf(
                            "چون یخ آب می‌شود و لباس کثیف می‌شود",
                            "چون سرمازدگی بافتی و تنگی عروق ایجاد کرده و تخریب بافت را تشدید می‌کند",
                            "هیچ خطری ندارد و کار درستی است",
                            "چون باعث تب در مصدوم می‌شود"
                        ),
                        correctOptionIndex = 1,
                        explanation = "یخ به بافت پوستی آسیب دیده صدمه مضاعف زده و جریان خون مویرگی را مسدود می‌سازد."
                    )
                )
            )
        ),
        Topic(
            id = "fracture_topic",
            title = "شکستگی‌ها و آتل‌بندی",
            shortDesc = "اصول بی‌حرکت‌سازی، آتل‌بندی و مراقبت از شکستگی‌های باز و بسته.",
            category = "شکستگی و تروما",
            iconName = "fracture",
            points = 55,
            overview = "شکستگی به معنی گسست در تداوم استخوان است. آتل‌بندی صحیح از آسیب به رگ‌ها و اعصاب جلوگیری می‌کند. (fracture / splint)",
            items = listOf(
                "آتل استاندارد یا چوب صاف با پوشش نرم",
                "باند مثلثی و باند کشی جهت تثبیت",
                "پد گاز استریل برای شکستگی‌های باز",
                "کیسه یخ با محافظ پارچه‌ای"
            ),
            steps = listOf(
                TopicStep(
                    stepNumber = 1,
                    title = "ارزیابی و بی‌حرکت‌سازی",
                    description = "اندام آسیب‌دیده را بدون وارد کردن فشار در همان وضعیتی که پیدا شده ثابت نگه دارید.",
                    caution = "در صورت شک به آسیب گردن یا ستون فقرات، مصدوم را جابه‌جا نکنید."
                ),
                TopicStep(
                    stepNumber = 2,
                    title = "بستن آتل بالای دو مفصل",
                    description = "آتل را به گونه‌ای ببندید که مفصل بالا و مفصل پایین استخوان شکسته را کاملاً بی‌حرکت کند."
                ),
                TopicStep(
                    stepNumber = 3,
                    title = "بررسی نبض و رنگ انگشتان",
                    description = "پس از آتل‌بندی، گرمی، رنگ و نبض انتهای عضو را چک کنید تا جریان خون مسدود نشده باشد."
                )
            ),
            dos = listOf(
                "بین آتل و پوست از پنبه یا پارچه نرم به عنوان بالشتک استفاده کنید.",
                "در شکستگی ساعد یا بازو، پس از آتل‌بندی دست را با باند مثلثی از گردن بیاویزید."
            ),
            donts = listOf(
                "هرگز سعی در جا انداختن استخوان شکسته یا صاف کردن زاویه عضو نکنید.",
                "گره باند آتل را مستقیماً روی محل شکستگی نبندید."
            ),
            emergencyTips = listOf(
                "اگر اندام زیر محل شکستگی سرد، کبود یا بی‌حس شد، فورا بانداژ را کمی شل کرده و با ۱۱۵ تماس بگیرید."
            ),
            videoTutorial = null,
            quiz = Quiz(
                id = "quiz_fracture",
                topicId = "fracture_topic",
                title = "آزمون شکستگی و آتل‌بندی",
                questions = listOf(
                    QuizQuestion(
                        id = 1,
                        questionText = "قانون طلایی آتل‌بندی شکستگی استخوان‌های بلند چیست؟",
                        options = listOf(
                            "فقط روی محل درد بسته شود",
                            "یک مفصل بالاتر و یک مفصل پایین‌تر از محل شکستگی بی‌حرکت شود",
                            "ابتدا استخوان را با فشار جا بیندازید",
                            "باند را با حداکثر سفتی گره بزنید"
                        ),
                        correctOptionIndex = 1,
                        explanation = "تثبیت مفاصل بالا و پایین مانع از حرکت قطعات استخوان شکسته و بریدن بافت‌های داخلی می‌شود."
                    ),
                    QuizQuestion(
                        id = 2,
                        questionText = "در شکستگی باز (بیرون زدن استخوان از پوست) کدام کار ممنوع است؟",
                        options = listOf(
                            "پوشاندن اطراف زخم با گاز استریل تمیز",
                            "تماس فوری با اورژانس ۱۱۵",
                            "هل دادن استخوان به داخل پوست",
                            "بی‌حرکت نگه داشتن اندام"
                        ),
                        correctOptionIndex = 2,
                        explanation = "برگرداندن استخوان به داخل بافت باعث انتقال آلودگی سطحی و عفونت شدید استخوانی می‌شود."
                    )
                )
            )
        ),
        Topic(
            id = "poisoning_topic",
            title = "مسمومیت‌ها و گزش حشرات",
            shortDesc = "اقدامات فوری در مسمومیت خوراکی، استنشاقی و نیش حشرات و مارگزیدگی.",
            category = "مسمومیت‌ها و گزش",
            iconName = "poisoning",
            points = 55,
            overview = "در مسمومیت‌های خوراکی یا استنشاقی، سرعت تماس با اورژانس ۱۱۵ و پیشگیری از القای استفراغ غیراصولی حیاتی است.",
            items = listOf(
                "کارت تماس اورژانس ۱۱۵ و مرکز اطلاع‌رسانی سموم (۱۹۰)",
                "دستکش محافظ یکبار مصرف",
                "پک سرد یا کمپرس خنک برای محل نیش",
                "صابون ملایم و آب تمیز جهت شستشو"
            ),
            steps = listOf(
                TopicStep(
                    stepNumber = 1,
                    title = "ایمن‌سازی محیط و دور کردن سم",
                    description = "در مسمومیت گازی (منوکسید کربن)، بلافاصله پنجره‌ها را باز کرده و مصدوم را به هوای آزاد منتقل کنید. ظرف یا بسته‌بندی ماده مشکوک را نگه دارید."
                ),
                TopicStep(
                    stepNumber = 2,
                    title = "تماس فوری با اورژانس ۱۱۵",
                    description = "نوع ماده خورده‌شده، سن، وزن تقریبی و زمان مصرف را به اپراتور اورژانس اعلام کنید.",
                    caution = "در بلع مواد شوینده اسیدی یا قلیایی (وایتکس، جرم‌گیر) هرگز مصدوم را وادار به استفراغ نکنید."
                ),
                TopicStep(
                    stepNumber = 3,
                    title = "مراقبت از گزش و واکنش حساسیتی",
                    description = "در گزش زنبور، نیش را با لبه کارت پلاستیکی بتراشید (با موچین فشار ندهید) و محل را بشویید و کمپرس سرد بگذارید."
                ),
                TopicStep(
                    stepNumber = 4,
                    title = "پایش تنفس و علائم آنافیلاکسی",
                    description = "در صورت تنگی نفس، تورم لب و زبان یا بیهوشی، مصدوم را در وضعیت ایمن ریکاوری قرار داده و تا رسیدن امداد تنفس را پایش کنید."
                )
            ),
            dos = listOf(
                "نمونه بسته‌بندی ماده سمی یا داروی مصرفی را برای پزشکان اورژانس نگه دارید.",
                "در مارگزیدگی عضو را بی‌حرکت و هم‌سطح قلب نگه دارید."
            ),
            donts = listOf(
                "هرگز به فرد مسموم بدون دستور پزشک شیر یا مایعات فراوان ندهید.",
                "روی محل مارگزیدگی برش نزنید و سعی نکنید سم را با دهان بمکید."
            ),
            emergencyTips = listOf(
                "در مسمومیت پوستی با سموم شیمیایی، لباس‌های آلوده را درآورده و پوست را حداقل ۱۵ دقیقه با آب فراوان بشویید."
            ),
            videoTutorial = null,
            quiz = Quiz(
                id = "quiz_poisoning",
                topicId = "poisoning_topic",
                title = "آزمون فوریت‌های مسمومیت و گزش",
                questions = listOf(
                    QuizQuestion(
                        id = 1,
                        questionText = "در صورتی که فردی سهواً ماده شوینده قلیایی یا اسیدی (مانند جرم‌گیر) نوشیده باشد، کدام اقدام صحیح است؟",
                        options = listOf(
                            "فوراً او را وادار به استفراغ کنید",
                            "هرگز او را وادار به استفراغ نکنید و سریع با ۱۱۵ تماس بگیرید",
                            "به او نوشابه گازدار بدهید",
                            "یک ساعت صبر کنید"
                        ),
                        correctOptionIndex = 1,
                        explanation = "استفراغ مجدد مواد خورنده باعث سوختگی دوباره مری و حنجره می‌شود."
                    ),
                    QuizQuestion(
                        id = 2,
                        questionText = "در مواجهه با مارگزیدگی کدام اقدام کمک اولیه صحیح است؟",
                        options = listOf(
                            "مکیدن سم با دهان و تیغ زدن محل",
                            "آرام نگه داشتن مصدوم، بی‌حرکت کردن عضو و انتقال سریع به مرکز درمانی",
                            "دویدن مصدوم برای دفع سم",
                            "بستن بسیار سفت تورنیکه روی ریشه عضو"
                        ),
                        correctOptionIndex = 1,
                        explanation = "تحرک بالا ضربان قلب و سرعت پخش سم را افزایش می‌دهد؛ عضو باید بی‌حرکت و ثابت بماند."
                    )
                )
            )
        ),
        Topic(
            id = "heatstroke_topic",
            title = "گرمازدگی و سرمازدگی",
            shortDesc = "کنترل شوک حرارتی، گرمازدگی شدید و هیپوترمی در طبیعت و بحران‌ها.",
            category = "گرما و سرما",
            iconName = "burns",
            points = 50,
            overview = "تغییرات شدید دمای مرکزی بدن (بالای ۴۰ درجه در گرمازدگی یا زیر ۳۵ درجه در سرمازدگی) می‌تواند به سرعت ارگان‌های حیاتی را تهدید کند.",
            items = listOf(
                "پتوی نجات حرارتی آلومینیومی",
                "حوله یا پارچه مرطوب و خنک",
                "محلول الکترولیت یا آب خنک (برای مصدوم هوشیار)",
                "دماسنج دیجیتال"
            ),
            steps = listOf(
                TopicStep(
                    stepNumber = 1,
                    title = "انتقال به محیط امن و تعدیل دما",
                    description = "مصدوم گرمازده را به سایه یا محیط خنک و مصدوم سرمازده را به فضای گرم و خشک منتقل کنید."
                ),
                TopicStep(
                    stepNumber = 2,
                    title = "خنک‌سازی تدریجی یا گرم‌کردن ایمن",
                    description = "در گرمازدگی، لباس‌های اضافی را شل کرده و با پارچه مرطوب و باد زدن (یا کیسه یخ پیچیده در پارچه زیر بغل و کشاله ران) دما را پایین بیاورید.",
                    caution = "در سرمازدگی شدید هرگز عضو یخ‌زده را ماساژ ندهید یا مستقیماً نزدیک آتش نگیرید."
                ),
                TopicStep(
                    stepNumber = 3,
                    title = "مایعات در صورت هوشیاری کامل",
                    description = "اگر مصدوم کاملاً هوشیار است و تهوع ندارد، جرعه‌های کوچک آب خنک یا محلول ORS (در گرمازدگی) و نوشیدنی گرم بدون کافئین (در سرمازدگی) بدهید."
                )
            ),
            dos = listOf(
                "در گرمازدگی با تغییر سطح هوشیاری یا تشنج بلافاصله با ۱۱۵ تماس بگیرید.",
                "لباس‌های خیس مصدوم سرمازده را تعویض و از پتوی حرارتی استفاده کنید."
            ),
            donts = listOf(
                "به مصدوم نیمه‌هوشیار یا بی‌هوش هرگز مایعات نخورانید.",
                "عضو دچار یخ‌زدگی را با برف یا دست نمالید."
            ),
            emergencyTips = listOf(
                "در عملیات کوهستان، عایق‌بندی زیر بدن مصدوم سرمازده از زمین یخ‌زده به اندازه پوشاندن روی او اهمیت دارد."
            ),
            videoTutorial = null,
            quiz = Quiz(
                id = "quiz_heatstroke",
                topicId = "heatstroke_topic",
                title = "آزمون گرمازدگی و سرمازدگی",
                questions = listOf(
                    QuizQuestion(
                        id = 1,
                        questionText = "بهترین نقاط بدن برای قرار دادن کمپرس سرد غیرمستقیم در گرمازدگی شدید کدام‌اند؟",
                        options = listOf(
                            "فقط کف پاها",
                            "گردن، زیر بغل و کشاله ران (محل عبور عروق بزرگ)",
                            "روی چشم‌ها",
                            "فقط کف دست‌ها"
                        ),
                        correctOptionIndex = 1,
                        explanation = "عروق اصلی نزدیک سطح پوست در گردن، زیر بغل و کشاله ران بیشترین سرعت خنک‌سازی خون مرکزی را دارند."
                    ),
                    QuizQuestion(
                        id = 2,
                        questionText = "در مواجهه با انگشتان دچار سرمازدگی شدید کدام کار ممنوع است؟",
                        options = listOf(
                            "درآوردن دستکش خیس",
                            "ماساژ دادن شدید یا قرار دادن مستقیم روی شعله آتش",
                            "پوشاندن با پانسمان خشک و تمیز",
                            "انتقال به محیط گرم"
                        ),
                        correctOptionIndex = 1,
                        explanation = "ماساژ دادن بافت یخ‌زده بلورهای یخ درون سلولی را حرکت داده و آسیب بافتی را تشدید می‌کند."
                    )
                )
            )
        )
    )

    // Class Resources (Populated exclusively from Room & Instructor uploads - no dummy preview entries)
    private val _classResources = MutableStateFlow<List<ClassResource>>(emptyList())
    val classResources: StateFlow<List<ClassResource>> = _classResources.asStateFlow()

    // Instructor Custom Exams (Populated exclusively from Room & Instructor creation - no dummy preview entries)
    private val _instructorExams = MutableStateFlow<List<InstructorExam>>(emptyList())
    val instructorExams: StateFlow<List<InstructorExam>> = _instructorExams.asStateFlow()

    // Student Exam Submissions (Populated from actual student submissions)
    private val _studentSubmissions = MutableStateFlow<List<StudentExamSubmission>>(emptyList())
    val studentSubmissions: StateFlow<List<StudentExamSubmission>> = _studentSubmissions.asStateFlow()

    init {
        MtDevApiClient.initTokenStorage(tokenStorage)
        SyncWorker.schedulePeriodicSync(context)
        repoScope.launch {
            seedLocalDatabaseIfEmpty()
            loadPersistedInstructorContent()
        }
    }

    val redCrescentCenters = listOf(
        RedCrescentCenter(
            id = "c_tehran",
            province = "تهران",
            city = "تهران",
            title = "مرکز کنترل و هماهنگی عملیات (EOC) استان تهران",
            address = "تهران، خیابان سپهبد قرنی، بالاتر از طالقانی، نبش کوچه سوسن",
            phone = "021-88997000",
            is24h = true,
            latitude = 35.7055,
            longitude = 51.4166,
            emergencyType = "ستاد مرکزی فرماندهی و هماهنگی عملیات امداد"
        ),
        RedCrescentCenter(
            id = "c_isfahan",
            province = "اصفهان",
            city = "اصفهان",
            title = "جمعیت هلال احمر استان اصفهان - ستاد عملیات نجات",
            address = "اصفهان، خیابان میرداماد، جنب بیمارستان شریعتی",
            phone = "031-36688888",
            is24h = true,
            latitude = 32.6546,
            longitude = 51.6680,
            emergencyType = "پایگاه امداد و نجات کوهستان و شهری"
        ),
        RedCrescentCenter(
            id = "c_khorasan",
            province = "خراسان رضوی",
            city = "مشهد",
            title = "پایگاه امداد و نجات مرکزی هلال احمر مشهد",
            address = "مشهد، بلوار سجاد، چهارراه بزرگمهر، نبش یاسمن",
            phone = "051-37654000",
            is24h = true,
            latitude = 36.2972,
            longitude = 59.6067,
            emergencyType = "مرکز واکنش سریع امدادی زائرین"
        ),
        RedCrescentCenter(
            id = "c_fars",
            province = "فارس",
            city = "شیراز",
            title = "مرکز عملیات اضطراری هلال احمر شیراز",
            address = "شیراز، بلوار سیبویه، جنب آرامگاه شاهداعی‌الله",
            phone = "071-37380000",
            is24h = true,
            latitude = 29.5918,
            longitude = 52.5837,
            emergencyType = "پایگاه نجات جاده‌ای و هوایی جنوب"
        ),
        RedCrescentCenter(
            id = "c_azarbaijan",
            province = "آذربایجان شرقی",
            city = "تبریز",
            title = "ستاد امداد و نجات هلال احمر آذربایجان شرقی",
            address = "تبریز، خیابان آزادی، بالاتر از چهارراه لاله",
            phone = "041-34440000",
            is24h = true,
            latitude = 38.0800,
            longitude = 46.2919,
            emergencyType = "ستاد واکنش سریع شمال غرب کشور"
        ),
        RedCrescentCenter(
            id = "c_khuzestan",
            province = "خوزستان",
            city = "اهواز",
            title = "مرکز کنترل و هدایت عملیات هلال احمر خوزستان",
            address = "اهواز، کیانپارس، خیابان پهلوان شرقی",
            phone = "061-33334000",
            is24h = true,
            latitude = 31.3183,
            longitude = 48.6706,
            emergencyType = "مرکز نجات در سیلاب و فوریت‌های خوزستان"
        ),
        RedCrescentCenter(
            id = "c_gilan",
            province = "گیلان",
            city = "رشت",
            title = "ستاد واکنش سریع هلال احمر گیلان",
            address = "رشت، میدان انتظام (میدان گاز)، بلوار شیون فومنی",
            phone = "013-33420000",
            is24h = true,
            latitude = 37.2809,
            longitude = 49.5924,
            emergencyType = "پایگاه نجات ساحلی و دریایی دریای خزر"
        ),
        RedCrescentCenter(
            id = "c_alborz",
            province = "البرز",
            city = "کرج",
            title = "پایگاه فرماندهی امداد و نجات استان البرز",
            address = "کرج، رجایی‌شهر، خیابان مطهری، بعد از پل روحانی",
            phone = "026-34450000",
            is24h = true,
            latitude = 35.8327,
            longitude = 50.9915,
            emergencyType = "پایگاه نجات کوهستان البرز و محور چالوس"
        )
    )

    private fun loadUserProfile(): UserProfile {
        val name = prefs.getString("user_name", "") ?: ""
        val nationalCode = prefs.getString("national_code", "") ?: ""
        val phoneNumber = prefs.getString("phone_number", "") ?: ""
        val birthPlace = prefs.getString("birth_place", "تهران") ?: "تهران"
        val activityProvince = prefs.getString("activity_province", "تهران") ?: "تهران"
        val roleStr = prefs.getString("user_role", UserRole.STUDENT.name) ?: UserRole.STUDENT.name
        val role = try { UserRole.valueOf(roleStr) } catch (_: Exception) { UserRole.STUDENT }
        val licenseId = prefs.getString("instructor_license_id", "") ?: ""
        val isLoggedIn = prefs.getBoolean("is_logged_in", false)

        val areaStr = prefs.getString("living_area", LivingArea.URBAN.name) ?: LivingArea.URBAN.name
        val livingArea = try { LivingArea.valueOf(areaStr) } catch (_: Exception) { LivingArea.URBAN }
        val bloodGroup = prefs.getString("blood_group", "نامشخص") ?: "نامشخص"
        val emergencyContact = prefs.getString("emergency_contact", "") ?: ""
        val notes = prefs.getString("special_notes", "") ?: ""
        val hasCompleted = prefs.getBoolean("has_completed_onboarding", false)
        val points = prefs.getInt("total_points", 0)
        val badges = prefs.getStringSet("unlocked_badges", emptySet()) ?: emptySet()
        val lessons = prefs.getStringSet("completed_lessons", emptySet()) ?: emptySet()
        val downloaded = prefs.getStringSet("downloaded_topics", setOf("home_kit", "cpr_topic")) ?: emptySet()
        val pendingSync = prefs.getInt("pending_sync_actions", 0)
        val isDarkMode = prefs.getBoolean("is_dark_mode", false)
        val themeMode = if (prefs.contains("theme_mode")) {
            val rawMode = prefs.getString("theme_mode", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
            try { ThemeMode.valueOf(rawMode) } catch (_: Exception) { ThemeMode.SYSTEM }
        } else if (isDarkMode) {
            ThemeMode.DARK
        } else {
            ThemeMode.SYSTEM
        }
        val hasPaid = prefs.getBoolean("has_paid_subscription", false)
        val unlockedExams = prefs.getStringSet("unlocked_exam_ids", emptySet()) ?: emptySet()

        return UserProfile(
            name = name,
            nationalCode = nationalCode,
            phoneNumber = phoneNumber,
            birthPlace = birthPlace,
            activityProvince = activityProvince,
            role = role,
            instructorLicenseId = licenseId,
            isLoggedIn = isLoggedIn,
            livingArea = livingArea,
            bloodGroup = bloodGroup,
            emergencyContact = emergencyContact,
            specialNotes = notes,
            hasCompletedOnboarding = hasCompleted,
            totalPoints = points,
            unlockedBadgeIds = badges,
            completedLessonIds = lessons,
            downloadedTopicIds = downloaded,
            pendingSyncActionsCount = pendingSync,
            isLastSyncSuccessful = true,
            isDarkMode = themeMode == ThemeMode.DARK,
            themeMode = themeMode,
            hasPaidSubscription = hasPaid,
            unlockedExamIds = unlockedExams
        )
    }

    fun saveUserProfile(profile: UserProfile) {
        val normalizedProfile = profile.copy(
            isDarkMode = profile.themeMode == ThemeMode.DARK
        )
        prefs.edit {
            putString("user_name", normalizedProfile.name)
            putString("national_code", normalizedProfile.nationalCode)
            putString("phone_number", normalizedProfile.phoneNumber)
            putString("birth_place", normalizedProfile.birthPlace)
            putString("activity_province", normalizedProfile.activityProvince)
            putString("user_role", normalizedProfile.role.name)
            putString("instructor_license_id", normalizedProfile.instructorLicenseId)
            putBoolean("is_logged_in", normalizedProfile.isLoggedIn)
            putString("living_area", normalizedProfile.livingArea.name)
            putString("blood_group", normalizedProfile.bloodGroup)
            putString("emergency_contact", normalizedProfile.emergencyContact)
            putString("special_notes", normalizedProfile.specialNotes)
            putBoolean("has_completed_onboarding", normalizedProfile.hasCompletedOnboarding)
            putInt("total_points", normalizedProfile.totalPoints)
            putStringSet("unlocked_badges", normalizedProfile.unlockedBadgeIds)
            putStringSet("completed_lessons", normalizedProfile.completedLessonIds)
            putStringSet("downloaded_topics", normalizedProfile.downloadedTopicIds)
            putInt("pending_sync_actions", normalizedProfile.pendingSyncActionsCount)
            putBoolean("is_dark_mode", normalizedProfile.themeMode == ThemeMode.DARK)
            putString("theme_mode", normalizedProfile.themeMode.name)
            putBoolean("has_paid_subscription", normalizedProfile.hasPaidSubscription)
            putStringSet("unlocked_exam_ids", normalizedProfile.unlockedExamIds)
        }
        _userProfile.value = normalizedProfile
    }

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                in '0'..'9' -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun isValidIranianNationalCode(code: String): Boolean {
        val clean = normalizeDigits(code)
        if (clean.length != 10) return false
        if (clean.all { it == clean[0] }) return false
        val checkDigit = clean[9].digitToInt()
        val sum = (0 until 9).sumOf { i -> clean[i].digitToInt() * (10 - i) }
        val rem = sum % 11
        return if (rem < 2) checkDigit == rem else checkDigit == 11 - rem
    }

    fun isValidIranianMobile(mobile: String): Boolean {
        val clean = normalizeDigits(mobile)
        return clean.matches(Regex("^09[0-9]{9}$"))
    }

    suspend fun checkRegistrationDuplicates(nationalCode: String, mobileNumber: String): RegistrationValidationResult {
        val cleanNational = normalizeDigits(nationalCode)
        val cleanMobile = normalizeDigits(mobileNumber)

        if (!isValidIranianNationalCode(cleanNational)) {
            return RegistrationValidationResult(
                isValid = false,
                errorMessage = "کد ملی ۱۰ رقمی وارد شده نامعتبر است (کنترل رقم پایانی صحیح نیست)."
            )
        }

        if (!isValidIranianMobile(cleanMobile)) {
            return RegistrationValidationResult(
                isValid = false,
                errorMessage = "شماره موبایل نامعتبر است. شماره باید ۱۱ رقمی و با ۰۹ آغاز شود."
            )
        }

        val nationalExists = userAccountDao.isNationalCodeRegistered(cleanNational)
        if (nationalExists) {
            return RegistrationValidationResult(
                isValid = false,
                errorMessage = "این کد ملی ($cleanNational) قبلاً ثبت شده است. هر کاربر و مربی تنها با یک کد ملی مجاز به ثبت‌نام است."
            )
        }

        val mobileExists = userAccountDao.isMobileRegistered(cleanMobile)
        if (mobileExists) {
            return RegistrationValidationResult(
                isValid = false,
                errorMessage = "این شماره تماس ($cleanMobile) قبلاً ثبت شده است. هر کاربر و مربی تنها با یک شماره تماس مجاز به ثبت‌نام است."
            )
        }

        return RegistrationValidationResult(isValid = true, errorMessage = null)
    }

    // Register User with Mandatory Unique Phone & National Code (One account per nationalCode & mobileNumber)
    suspend fun registerUser(
        name: String,
        nationalCode: String,
        phoneNumber: String,
        birthPlace: String,
        activityProvince: String,
        role: UserRole,
        instructorLicenseId: String
    ): Result<UserProfile> {
        val validation = checkRegistrationDuplicates(nationalCode, phoneNumber)
        if (!validation.isValid) {
            return Result.failure(IllegalArgumentException(validation.errorMessage ?: "اطلاعات ثبت‌نام نامعتبر است."))
        }

        val cleanNational = normalizeDigits(nationalCode)
        val cleanMobile = normalizeDigits(phoneNumber)

        // Store into Room Database to enforce strict uniqueness and offline authentication
        try {
            userAccountDao.insertUser(
                RegisteredUserEntity(
                    nationalCode = cleanNational,
                    mobileNumber = cleanMobile,
                    fullName = name.trim(),
                    birthPlace = birthPlace.trim(),
                    activityProvince = activityProvince,
                    role = role.name,
                    licenseId = instructorLicenseId.trim()
                )
            )
        } catch (e: Exception) {
            return Result.failure(IllegalArgumentException("کد ملی یا شماره تماس تکراری است. هر کاربر و مربی تنها با یک کد ملی و شماره تماس امکان ثبت‌نام دارد."))
        }

        // Online sync with mt-dev.ir if network is available
        if (isNetworkAvailable()) {
            try {
                val resp = MtDevApiClient.apiService.registerUser(
                    com.example.data.remote.RegisterRequestDto(
                        nationalCode = cleanNational,
                        mobileNumber = cleanMobile,
                        fullName = name.trim(),
                        birthPlace = birthPlace.trim(),
                        activityProvince = activityProvince,
                        role = role.name,
                        licenseId = instructorLicenseId.trim()
                    )
                )
                val body = resp.body()
                if (resp.isSuccessful && body?.success == true) {
                    val access = body.token.orEmpty()
                    val refresh = body.refreshToken.orEmpty()
                    if (access.isNotBlank()) {
                        tokenStorage.saveTokens(access, refresh, body.user?.id ?: cleanNational)
                    }
                    SyncWorker.enqueueImmediateSync(context)
                }
            } catch (_: Exception) {}
        }

        val current = _userProfile.value
        val badges = current.unlockedBadgeIds.toMutableSet()
        badges.add("first_step")

        val updated = current.copy(
            name = name.trim(),
            nationalCode = cleanNational,
            phoneNumber = cleanMobile,
            birthPlace = birthPlace.trim(),
            activityProvince = activityProvince,
            role = role,
            instructorLicenseId = instructorLicenseId.trim(),
            isLoggedIn = true,
            hasCompletedOnboarding = true,
            totalPoints = current.totalPoints + 30,
            unlockedBadgeIds = badges
        )
        saveUserProfile(updated)
        return Result.success(updated)
    }

    suspend fun loginUser(nationalCode: String, mobileNumber: String, role: UserRole): Result<UserProfile> {
        val cleanNational = normalizeDigits(nationalCode)
        val cleanMobile = normalizeDigits(mobileNumber)

        if (cleanNational.isBlank() || cleanMobile.isBlank()) {
            return Result.failure(IllegalArgumentException("لطفاً کد ملی و شماره موبایل را وارد نمایید."))
        }

        // 1. Authenticate against Room database
        val registered = userAccountDao.authenticate(cleanNational, cleanMobile, role.name)
        if (registered == null) {
            // 2. Check if user exists on mt-dev.ir server
            if (isNetworkAvailable()) {
                try {
                    val resp = MtDevApiClient.apiService.loginUser(
                        com.example.data.remote.LoginRequestDto(cleanNational, cleanMobile, role.name)
                    )
                    val body = resp.body()
                    if (resp.isSuccessful && body?.success == true) {
                        val access = body.token.orEmpty()
                        val refresh = body.refreshToken.orEmpty()
                        if (access.isNotBlank()) {
                            tokenStorage.saveTokens(access, refresh, body.user?.id ?: cleanNational)
                        }
                        val serverUser = body.user
                        if (serverUser != null) {
                            userAccountDao.insertUser(
                                RegisteredUserEntity(
                                    nationalCode = normalizeDigits(serverUser.nationalCode),
                                    mobileNumber = normalizeDigits(serverUser.mobileNumber),
                                    fullName = serverUser.fullName,
                                    birthPlace = serverUser.birthPlace,
                                    activityProvince = serverUser.activityProvince,
                                    role = serverUser.role,
                                    licenseId = serverUser.licenseId ?: "",
                                    syncStatus = SyncStatus.SYNCED,
                                    version = serverUser.version
                                )
                            )
                            val current = _userProfile.value
                            val updated = current.copy(
                                name = serverUser.fullName,
                                nationalCode = normalizeDigits(serverUser.nationalCode),
                                phoneNumber = normalizeDigits(serverUser.mobileNumber),
                                birthPlace = serverUser.birthPlace,
                                activityProvince = serverUser.activityProvince,
                                role = role,
                                instructorLicenseId = serverUser.licenseId ?: "",
                                bloodGroup = serverUser.bloodGroup.ifBlank { current.bloodGroup },
                                emergencyContact = serverUser.emergencyContact.ifBlank { current.emergencyContact },
                                specialNotes = serverUser.specialNotes.ifBlank { current.specialNotes },
                                totalPoints = maxOf(current.totalPoints, serverUser.totalPoints),
                                isLoggedIn = true,
                                hasCompletedOnboarding = true
                            )
                            saveUserProfile(updated)
                            SyncWorker.enqueueImmediateSync(context)
                            return Result.success(updated)
                        }
                    }
                } catch (_: Exception) {}
            }

            return Result.failure(
                IllegalArgumentException("کاربری با این کدملی و شماره همراه در سامانه ثبت‌نام نشده است. لطفاً ابتدا از منوی ثبت‌نام، حساب کاربری ایجاد فرمایید.")
            )
        }

        // Refresh remote session token seamlessly if online
        if (isNetworkAvailable() && !tokenStorage.hasSession()) {
            try {
                val resp = MtDevApiClient.apiService.loginUser(
                    com.example.data.remote.LoginRequestDto(cleanNational, cleanMobile, role.name)
                )
                val body = resp.body()
                if (resp.isSuccessful && body?.success == true && !body.token.isNullOrBlank()) {
                    tokenStorage.saveTokens(body.token, body.refreshToken.orEmpty(), body.user?.id ?: cleanNational)
                }
            } catch (_: Exception) {}
        }

        val current = _userProfile.value
        val updated = current.copy(
            name = registered.fullName,
            nationalCode = registered.nationalCode,
            phoneNumber = registered.mobileNumber,
            birthPlace = registered.birthPlace,
            activityProvince = registered.activityProvince,
            role = role,
            instructorLicenseId = registered.licenseId,
            isLoggedIn = true,
            hasCompletedOnboarding = true
        )
        saveUserProfile(updated)
        SyncWorker.enqueueImmediateSync(context, replaceExisting = false)
        return Result.success(updated)
    }

    /**
     * Upgrade the currently logged-in student's single unique identity to Instructor
     */
    suspend fun registerCurrentStudentAsInstructor(
        instructorLicenseId: String,
        activityProvince: String,
        birthPlace: String
    ): Result<UserProfile> {
        val cleanLicense = instructorLicenseId.trim()
        if (cleanLicense.length < 4) {
            return Result.failure(
                IllegalArgumentException("لطفاً شناسه یا کد مدرسی معتبر هلال احمر (حداقل ۴ کاراکتر) را وارد نمایید.")
            )
        }
        if (activityProvince.isBlank()) {
            return Result.failure(
                IllegalArgumentException("لطفاً استان محل فعالیت مربیگری را انتخاب نمایید.")
            )
        }

        val current = _userProfile.value
        val cleanNational = normalizeDigits(current.nationalCode)
        val cleanMobile = normalizeDigits(current.phoneNumber)
        val resolvedBirthPlace = birthPlace.trim().ifBlank { current.birthPlace }

        if (!isValidIranianNationalCode(cleanNational) || !isValidIranianMobile(cleanMobile)) {
            return Result.failure(
                IllegalArgumentException("اطلاعات کد ملی یا شماره تماس حساب فعلی معتبر نیست.")
            )
        }

        // Verify strict 1-to-1 uniqueness of nationalCode and mobileNumber before updating role
        val existingByMobile = userAccountDao.findByMobile(cleanMobile)
        if (existingByMobile != null && existingByMobile.nationalCode != cleanNational) {
            return Result.failure(
                IllegalArgumentException("این شماره تماس متعلق به کد ملی دیگری است و امکان ثبت مجدد وجود ندارد.")
            )
        }

        val existing = userAccountDao.findByNationalCode(cleanNational)
        if (existing != null && existing.mobileNumber != cleanMobile) {
            return Result.failure(
                IllegalArgumentException("این کد ملی با شماره تماس دیگری در سامانه ثبت شده است.")
            )
        }

        try {
            if (existing != null) {
                userAccountDao.updateRoleAndLicense(
                    nationalCode = cleanNational,
                    role = UserRole.INSTRUCTOR.name,
                    licenseId = cleanLicense,
                    activityProvince = activityProvince,
                    birthPlace = resolvedBirthPlace
                )
            } else {
                userAccountDao.insertUser(
                    RegisteredUserEntity(
                        nationalCode = cleanNational,
                        mobileNumber = cleanMobile,
                        fullName = current.name.ifBlank { "مربی هلال احمر" },
                        birthPlace = resolvedBirthPlace,
                        activityProvince = activityProvince,
                        role = UserRole.INSTRUCTOR.name,
                        licenseId = cleanLicense
                    )
                )
            }
        } catch (e: Exception) {
            return Result.failure(
                IllegalArgumentException("خطا در ثبت یکتا: کد ملی یا شماره تماس قبلاً استفاده شده است.")
            )
        }

        // Sync upgrade with www.mt-dev.ir server if online
        if (isNetworkAvailable()) {
            try {
                MtDevApiClient.apiService.registerUser(
                    com.example.data.remote.RegisterRequestDto(
                        nationalCode = cleanNational,
                        mobileNumber = cleanMobile,
                        fullName = current.name.ifBlank { "مربی هلال احمر" },
                        birthPlace = resolvedBirthPlace,
                        activityProvince = activityProvince,
                        role = UserRole.INSTRUCTOR.name,
                        licenseId = cleanLicense
                    )
                )
            } catch (_: Exception) {}
        }

        val badges = current.unlockedBadgeIds.toMutableSet()
        badges.add("first_step")
        val bonusPoints = if (current.role != UserRole.INSTRUCTOR) 50 else 0

        val updated = current.copy(
            role = UserRole.INSTRUCTOR,
            instructorLicenseId = cleanLicense,
            activityProvince = activityProvince,
            birthPlace = resolvedBirthPlace,
            totalPoints = current.totalPoints + bonusPoints,
            unlockedBadgeIds = badges
        )
        saveUserProfile(updated)
        return Result.success(updated)
    }

    suspend fun seedLocalDatabaseIfEmpty() {
        try {
            val downloadedIds = _userProfile.value.downloadedTopicIds
            val completedIds = _userProfile.value.completedLessonIds
            if (lessonDao.getLessonCount() < learningTopics.size) {
                val entities = learningTopics.map { topic ->
                    val existing = lessonDao.getLessonById(topic.id)
                    LessonEntity(
                        id = topic.id,
                        title = topic.title,
                        shortDesc = topic.shortDesc,
                        category = topic.category,
                        iconName = topic.iconName,
                        points = topic.points,
                        overview = topic.overview,
                        stepsJson = serializeTopicSteps(topic.steps),
                        dosJson = JSONArray(topic.dos).toString(),
                        dontsJson = JSONArray(topic.donts).toString(),
                        emergencyTipsJson = JSONArray(topic.emergencyTips).toString(),
                        isDownloaded = existing?.isDownloaded ?: downloadedIds.contains(topic.id),
                        isCompleted = existing?.isCompleted ?: completedIds.contains(topic.id)
                    )
                }
                lessonDao.insertLessons(entities)
            }

            if (emergencyDao.getScenarioCount() < emergencyTopics.size) {
                val entities = emergencyTopics.map { em ->
                    EmergencyScenarioEntity(
                        id = em.id,
                        title = em.title,
                        subtitle = em.subtitle,
                        category = em.category,
                        targetGroup = em.targetGroup,
                        iconName = em.id,
                        severity = if (em.priority == 1) "CRITICAL" else "HIGH",
                        priorityAction = em.criticalNotice,
                        overview = "${em.subtitle} | ${em.criticalNotice}",
                        stepsJson = JSONArray(em.steps).toString(),
                        warningNotesJson = JSONArray(listOf(em.redCrescentTip)).toString(),
                        callNumber = "112",
                        isAvailableOffline = true
                    )
                }
                emergencyDao.insertScenarios(entities)
            }

            if (firstAidArticleDao.getArticleCount() < learningTopics.size) {
                val articleEntities = learningTopics.map { topic ->
                    val existing = firstAidArticleDao.getArticleById(topic.id)
                    val fullBody = buildString {
                        appendLine(topic.overview)
                        topic.steps.forEach { step ->
                            appendLine("${step.stepNumber}. ${step.title}: ${step.description}")
                        }
                    }.trim()
                    FirstAidArticleEntity(
                        id = topic.id,
                        title = topic.title,
                        category = topic.category,
                        summary = topic.shortDesc,
                        contentBody = fullBody,
                        keyStepsJson = serializeTopicSteps(topic.steps),
                        keywords = "${topic.title}, ${topic.category}, ${topic.shortDesc}",
                        readingMinutes = (topic.steps.size + 1).coerceAtLeast(2),
                        isOfflineSaved = existing?.isOfflineSaved ?: downloadedIds.contains(topic.id)
                    )
                }
                firstAidArticleDao.upsertArticles(articleEntities)
            }

            if (emergencyProtocolDao.getProtocolCount() < emergencyTopics.size) {
                val protocolEntities = emergencyTopics.map { em ->
                    val existing = emergencyProtocolDao.getProtocolById(em.id)
                    SavedEmergencyProtocolEntity(
                        id = em.id,
                        title = em.title,
                        category = em.category,
                        targetGroup = em.targetGroup,
                        severity = if (em.priority == 1) "CRITICAL" else "HIGH",
                        criticalAction = em.criticalNotice,
                        stepsJson = JSONArray(em.steps).toString(),
                        emergencyTip = em.redCrescentTip,
                        callNumber = "112",
                        isSaved = existing?.isSaved ?: (em.priority == 1)
                    )
                }
                emergencyProtocolDao.upsertProtocols(protocolEntities)
            }

            if (redCrescentCenterDao.getCenterCount() < redCrescentCenters.size) {
                val centerEntities = redCrescentCenters.mapIndexed { idx, c ->
                    RedCrescentCenterEntity(
                        id = c.id,
                        province = c.province,
                        city = c.city,
                        title = c.title,
                        address = c.address,
                        phone = c.phone,
                        is24h = c.is24h,
                        latitude = c.latitude,
                        longitude = c.longitude,
                        emergencyType = c.emergencyType,
                        createdAt = System.currentTimeMillis() - (idx * 1000L)
                    )
                }
                redCrescentCenterDao.upsertCenters(centerEntities)
            }

            if (emergencySmsTemplateDao.getTemplateCount() == 0) {
                emergencySmsTemplateDao.upsertTemplates(defaultEmergencySmsTemplates)
            } else {
                defaultEmergencySmsTemplates.forEach { template ->
                    if (emergencySmsTemplateDao.getTemplateById(template.id) == null) {
                        emergencySmsTemplateDao.upsertTemplate(template)
                    }
                }
            }

            if (firstAidProcedureDao.getProcedureCount() < emergencyTopics.size + learningTopics.size) {
                val now = System.currentTimeMillis()
                val categories = defaultProcedureCategories(now)
                val procedures = mutableListOf<FirstAidProcedureEntity>()
                val steps = mutableListOf<ProcedureStepEntity>()

                emergencyTopics.forEach { em ->
                    val existing = firstAidProcedureDao.getProcedureWithStepsById(em.id)?.procedure
                    val catId = mapCategoryLabelToProcedureCategoryId(em.category)
                    procedures.add(
                        FirstAidProcedureEntity(
                            id = em.id,
                            categoryId = catId,
                            title = em.title,
                            summary = em.subtitle,
                            criticalNotice = em.criticalNotice,
                            targetGroup = em.targetGroup,
                            severity = if (em.priority == 1) "CRITICAL" else "HIGH",
                            emergencyNumber = if (em.id == "em_unresponsive_abnormal_breathing" || em.id == "em_fracture") "115" else "112",
                            keywords = "${em.title}, ${em.subtitle}, ${em.category}, ${em.targetGroup}",
                            isPinnedQuickAccess = existing?.isPinnedQuickAccess ?: (em.priority == 1),
                            lastUpdated = now
                        )
                    )
                    em.steps.forEachIndexed { idx, rawStep ->
                        val colonIndex = rawStep.indexOf(':')
                        val stepTitle = if (colonIndex in 1..48) {
                            rawStep.substring(0, colonIndex).trim()
                        } else {
                            "گام ${idx + 1}"
                        }
                        val stepInstruction = if (colonIndex in 1..48) {
                            rawStep.substring(colonIndex + 1).trim().ifBlank { rawStep }
                        } else {
                            rawStep
                        }
                        val caution = when (idx) {
                            0 -> em.criticalNotice
                            em.steps.lastIndex -> em.redCrescentTip
                            else -> ""
                        }
                        val isCritical = (em.priority == 1 && idx == 0) ||
                            rawStep.contains("فوری") ||
                            rawStep.contains("۱۱۵") ||
                            rawStep.contains("۱۱۲") ||
                            rawStep.contains("تورنیکه") ||
                            rawStep.contains("هایملیک")
                        steps.add(
                            ProcedureStepEntity(
                                id = "${em.id}_step_${idx + 1}",
                                procedureId = em.id,
                                stepOrder = idx + 1,
                                title = stepTitle,
                                instruction = stepInstruction,
                                cautionNote = caution,
                                isCriticalStep = isCritical
                            )
                        )
                    }
                }

                learningTopics.forEach { topic ->
                    val existing = firstAidProcedureDao.getProcedureWithStepsById(topic.id)?.procedure
                    val catId = mapTopicIdToProcedureCategoryId(topic.id)
                    val isCriticalTopic = topic.id in setOf("cpr_topic", "choking_topic", "bleeding_topic")
                    procedures.add(
                        FirstAidProcedureEntity(
                            id = topic.id,
                            categoryId = catId,
                            title = topic.title,
                            summary = topic.shortDesc,
                            criticalNotice = topic.emergencyTips.firstOrNull() ?: topic.donts.firstOrNull() ?: topic.overview,
                            targetGroup = "فراگیران و عموم",
                            severity = if (isCriticalTopic) "CRITICAL" else "HIGH",
                            emergencyNumber = if (topic.id == "cpr_topic" || topic.id == "poisoning_topic") "115" else "112",
                            keywords = "${topic.title}, ${topic.category}, ${topic.shortDesc}",
                            isPinnedQuickAccess = existing?.isPinnedQuickAccess ?: isCriticalTopic,
                            lastUpdated = now
                        )
                    )
                    topic.steps.forEach { step ->
                        steps.add(
                            ProcedureStepEntity(
                                id = "${topic.id}_step_${step.stepNumber}",
                                procedureId = topic.id,
                                stepOrder = step.stepNumber,
                                title = step.title,
                                instruction = step.description,
                                cautionNote = step.caution.orEmpty(),
                                isCriticalStep = !step.caution.isNullOrBlank() || (isCriticalTopic && step.stepNumber == 1)
                            )
                        )
                    }
                }

                firstAidProcedureDao.replaceProcedureCatalog(
                    categories = categories,
                    procedures = procedures,
                    steps = steps
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun defaultProcedureCategories(now: Long = System.currentTimeMillis()): List<ProcedureCategoryEntity> = listOf(
        ProcedureCategoryEntity(
            id = "cat_cpr",
            title = "احیای قلبی و تنفسی",
            description = "توقف تنفس، ایست قلبی و عملیات احیای پایه (CPR)",
            iconName = "cpr",
            priorityOrder = 1,
            isEmergencyCritical = true,
            lastUpdated = now
        ),
        ProcedureCategoryEntity(
            id = "cat_airway",
            title = "انسداد تنفسی",
            description = "خفگی بزرگسالان و نوزادان، مانور هایملیک و باز کردن راه هوایی",
            iconName = "choking",
            priorityOrder = 2,
            isEmergencyCritical = true,
            lastUpdated = now
        ),
        ProcedureCategoryEntity(
            id = "cat_bleeding",
            title = "تروما و خونریزی",
            description = "مهار خونریزی شدید، پانسمان فشاری و بستن تورنیکه",
            iconName = "bleeding",
            priorityOrder = 3,
            isEmergencyCritical = true,
            lastUpdated = now
        ),
        ProcedureCategoryEntity(
            id = "cat_unconscious",
            title = "بیهوشی و ریکاوری",
            description = "بررسی هوشیاری، وضعیت بهبودی و پایش تنفس",
            iconName = "unconscious",
            priorityOrder = 4,
            isEmergencyCritical = true,
            lastUpdated = now
        ),
        ProcedureCategoryEntity(
            id = "cat_burns",
            title = "سوختگی و حوادث حرارتی",
            description = "سوختگی حرارتی و شیمیایی، گرمازدگی و سرمازدگی",
            iconName = "burns",
            priorityOrder = 5,
            isEmergencyCritical = false,
            lastUpdated = now
        ),
        ProcedureCategoryEntity(
            id = "cat_fracture",
            title = "تروما و شکستگی",
            description = "بی‌حرکت‌سازی مفصل، آتل‌بندی ایمن و آسیب‌های اسکلتی",
            iconName = "fracture",
            priorityOrder = 6,
            isEmergencyCritical = false,
            lastUpdated = now
        ),
        ProcedureCategoryEntity(
            id = "cat_poisoning",
            title = "فوریت‌های مسمومیت",
            description = "مسمومیت خوراکی، گاز مونوکسید کربن و گزش‌ها",
            iconName = "poisoning",
            priorityOrder = 7,
            isEmergencyCritical = false,
            lastUpdated = now
        ),
        ProcedureCategoryEntity(
            id = "cat_preparedness",
            title = "تجهیزات و آمادگی",
            description = "اقلام کیت کمک‌های اولیه و آمادگی خانوادگی",
            iconName = "kit",
            priorityOrder = 8,
            isEmergencyCritical = false,
            lastUpdated = now
        )
    )

    fun mapCategoryLabelToProcedureCategoryId(categoryLabel: String): String {
        return when (categoryLabel.trim()) {
            "همه", "", "ALL" -> "ALL"
            "احیای قلبی و تنفسی", "اقدامات حیات‌بخش" -> "cat_cpr"
            "انسداد تنفسی" -> "cat_airway"
            "تروما و خونریزی", "تروما و جراحات" -> "cat_bleeding"
            "بیهوشی و ریکاوری" -> "cat_unconscious"
            "سوختگی و حوادث", "حوادث محیطی" -> "cat_burns"
            "تروما و شکستگی" -> "cat_fracture"
            "فوریت‌های مسمومیت" -> "cat_poisoning"
            "تجهیزات و آمادگی" -> "cat_preparedness"
            else -> "ALL"
        }
    }

    private fun mapTopicIdToProcedureCategoryId(topicId: String): String {
        return when (topicId) {
            "cpr_topic" -> "cat_cpr"
            "choking_topic" -> "cat_airway"
            "bleeding_topic" -> "cat_bleeding"
            "burns_topic", "heatstroke_topic" -> "cat_burns"
            "fracture_topic" -> "cat_fracture"
            "poisoning_topic" -> "cat_poisoning"
            else -> "cat_preparedness"
        }
    }

    private suspend fun loadPersistedInstructorContent() {
        try {
            val storedResources = cachedResourceDao.getAllResourcesOnce().map { entity ->
                ClassResource(
                    id = entity.id,
                    instructorId = entity.instructorId.ifBlank { entity.instructorNationalCode },
                    instructorName = entity.instructorName.ifBlank { "مربی هلال احمر" },
                    instructorNationalCode = entity.instructorNationalCode,
                    province = entity.province,
                    scope = try { ScopeType.valueOf(entity.scope) } catch (_: Exception) { ScopeType.PROVINCIAL },
                    title = entity.title,
                    description = entity.description,
                    fileType = entity.fileType,
                    fileName = entity.fileName,
                    fileSize = entity.fileSize,
                    uploadDate = entity.uploadDate,
                    downloadCount = entity.downloadCount,
                    allowDownload = entity.allowDownload,
                    localFilePath = entity.localFilePath,
                    mimeType = entity.mimeType,
                    remoteUrl = entity.fileRemoteUrl
                )
            }
            _classResources.value = storedResources

            val storedExams = cachedExamDao.getAllExamsOnce().map { entity ->
                InstructorExam(
                    id = entity.id,
                    instructorId = entity.instructorId,
                    instructorName = entity.instructorName,
                    instructorProvince = entity.instructorProvince,
                    scope = try { ScopeType.valueOf(entity.scope) } catch (_: Exception) { ScopeType.PROVINCIAL },
                    title = entity.title,
                    description = entity.description,
                    timeLimitMinutes = entity.timeLimitMinutes,
                    questions = deserializeQuestions(entity.questionsJson),
                    isActive = entity.isActive,
                    isPremium = entity.isPremium,
                    priceRials = entity.priceRials
                )
            }
            _instructorExams.value = storedExams
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun parseTopicSteps(json: String): List<TopicStep> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { index ->
                val obj = arr.optJSONObject(index) ?: return@mapNotNull null
                TopicStep(
                    stepNumber = obj.optInt("stepNumber", index + 1),
                    title = obj.optString("title").ifBlank { "گام ${index + 1}" },
                    description = obj.optString("description"),
                    caution = obj.optString("caution").ifBlank { null }
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Build the UI model from the synced Room row so the app shows exactly the
     * same course text as the website. The bundled seed is only a fallback for
     * fields the API does not carry (equipment list, video, offline quiz).
     */
    private fun lessonEntityToTopic(entity: LessonEntity, fallback: Topic?): Topic {
        val parsedSteps = parseTopicSteps(entity.stepsJson)
        return Topic(
            id = entity.id,
            title = entity.title.ifBlank { fallback?.title ?: entity.id },
            shortDesc = entity.shortDesc.ifBlank { fallback?.shortDesc ?: "" },
            category = entity.category.ifBlank { fallback?.category ?: "همه" },
            iconName = entity.iconName.ifBlank { fallback?.iconName ?: "med" },
            points = entity.points,
            overview = entity.overview.ifBlank { fallback?.overview ?: "" },
            items = fallback?.items ?: emptyList(),
            steps = parsedSteps.ifEmpty { fallback?.steps ?: emptyList() },
            dos = parseStringList(entity.dosJson).ifEmpty { fallback?.dos ?: emptyList() },
            donts = parseStringList(entity.dontsJson).ifEmpty { fallback?.donts ?: emptyList() },
            emergencyTips = parseStringList(entity.emergencyTipsJson).ifEmpty { fallback?.emergencyTips ?: emptyList() },
            videoTutorial = fallback?.videoTutorial,
            quiz = fallback?.quiz ?: Quiz(
                id = "quiz_${entity.id}",
                topicId = entity.id,
                title = "آزمون ${entity.title}",
                questions = emptyList()
            )
        )
    }

    /** Categories currently present in Room, so newly synced courses add a chip. */
    fun observeLessonCategories(): Flow<List<String>> = lessonDao.observeLessonCategories()

    /** Every course in Room, including ones created on the site or in the app. */
    fun observeAllRoomLessons(): Flow<List<Topic>> =
        lessonDao.getAllLessons().map { entities ->
            entities.map { entity -> lessonEntityToTopic(entity, learningTopics.find { it.id == entity.id }) }
        }

    // Room-backed search Flows filtering saved first-aid lessons & emergency scenarios by title or category
    fun searchRoomLessons(query: String, category: String, onlySaved: Boolean = false): Flow<List<Topic>> {
        return lessonDao.searchLessons(query.trim(), category, onlySaved).map { entities ->
            entities.map { entity -> lessonEntityToTopic(entity, learningTopics.find { it.id == entity.id }) }
        }
    }

    fun searchRoomEmergencyScenarios(
        query: String,
        category: String = "همه",
        onlySaved: Boolean = false
    ): Flow<List<EmergencyAction>> {
        if (onlySaved) {
            return emergencyProtocolDao.searchProtocols(query.trim(), category, onlySaved = true).map { entities ->
                entities.mapNotNull { entity ->
                    val seed = emergencyTopics.find { it.id == entity.id }
                    if (seed != null) {
                        seed
                    } else {
                        val steps = parseStringList(entity.stepsJson)
                        if (steps.isEmpty()) return@mapNotNull null
                        EmergencyAction(
                            id = entity.id,
                            title = entity.title,
                            subtitle = entity.criticalAction,
                            targetGroup = entity.targetGroup,
                            priority = if (entity.severity == "CRITICAL") 1 else 2,
                            criticalNotice = entity.criticalAction,
                            steps = steps,
                            hasCprMetronome = entity.id == "em_unresponsive_abnormal_breathing",
                            redCrescentTip = entity.emergencyTip,
                            category = entity.category
                        )
                    }
                }
            }
        }
        return emergencyDao.searchScenarios(query.trim(), category, onlyOffline = true).map { entities ->
            entities.mapNotNull { entity ->
                val seed = emergencyTopics.find { it.id == entity.id }
                if (seed != null) {
                    seed
                } else {
                    val steps = parseStringList(entity.stepsJson)
                    if (steps.isEmpty()) return@mapNotNull null
                    EmergencyAction(
                        id = entity.id,
                        title = entity.title,
                        subtitle = entity.subtitle,
                        targetGroup = entity.targetGroup,
                        priority = if (entity.severity == "CRITICAL") 1 else 2,
                        criticalNotice = entity.priorityAction,
                        steps = steps,
                        hasCprMetronome = entity.id == "em_unresponsive_abnormal_breathing",
                        redCrescentTip = parseStringList(entity.warningNotesJson).firstOrNull().orEmpty(),
                        category = entity.category
                    )
                }
            }
        }
    }

    fun observeOfflineArticles(): Flow<List<FirstAidArticleEntity>> =
        firstAidArticleDao.getOfflineSavedArticles()

    fun searchOfflineArticles(
        query: String,
        category: String = "همه",
        onlyOfflineSaved: Boolean = false
    ): Flow<List<FirstAidArticleEntity>> =
        firstAidArticleDao.searchArticles(query.trim(), category, onlyOfflineSaved)

    fun observeSavedProtocolIds(): Flow<Set<String>> =
        emergencyProtocolDao.getSavedProtocols().map { protocols ->
            protocols.map { it.id }.toSet()
        }

    fun observeProcedureCategories(): Flow<List<ProcedureCategoryEntity>> =
        firstAidProcedureDao.observeAllCategories()

    fun observeCategoriesWithProcedures(): Flow<List<CategoryWithProceduresAndSteps>> =
        firstAidProcedureDao.observeCategoriesWithProcedures()

    fun searchProceduresWithSteps(
        query: String,
        categoryId: String = "ALL",
        onlyPinned: Boolean = false
    ): Flow<List<ProcedureWithSteps>> =
        firstAidProcedureDao.searchProceduresWithSteps(query.trim(), categoryId, onlyPinned)

    fun searchEmergencySteps(
        query: String,
        categoryId: String = "ALL"
    ): Flow<List<SearchableStepResult>> =
        firstAidProcedureDao.searchEmergencySteps(query.trim(), categoryId)

    suspend fun toggleProcedurePinned(procedureId: String): Boolean {
        val existing = firstAidProcedureDao.getProcedureWithStepsById(procedureId)?.procedure ?: return false
        val nextPinned = !existing.isPinnedQuickAccess
        firstAidProcedureDao.updatePinnedQuickAccess(procedureId, nextPinned)
        return nextPinned
    }

    suspend fun getEmergencyActionForProcedureId(procedureId: String): EmergencyAction? {
        emergencyTopics.find { it.id == procedureId }?.let { return it }
        val topicMatch = learningTopics.find { it.id == procedureId }
        if (topicMatch != null) {
            return EmergencyAction(
                id = topicMatch.id,
                title = topicMatch.title,
                subtitle = topicMatch.shortDesc,
                targetGroup = "فراگیران و عموم",
                priority = if (topicMatch.id in setOf("cpr_topic", "choking_topic", "bleeding_topic")) 1 else 2,
                criticalNotice = topicMatch.emergencyTips.firstOrNull() ?: topicMatch.donts.firstOrNull() ?: topicMatch.overview,
                steps = topicMatch.steps.map { "${it.title}: ${it.description}" },
                hasCprMetronome = topicMatch.id == "cpr_topic",
                redCrescentTip = topicMatch.emergencyTips.firstOrNull() ?: topicMatch.overview,
                videoTutorial = topicMatch.videoTutorial,
                category = topicMatch.category
            )
        }
        val procWithSteps = firstAidProcedureDao.getProcedureWithStepsById(procedureId) ?: return null
        val proc = procWithSteps.procedure
        return EmergencyAction(
            id = proc.id,
            title = proc.title,
            subtitle = proc.summary,
            targetGroup = proc.targetGroup,
            priority = if (proc.severity == "CRITICAL") 1 else 2,
            criticalNotice = proc.criticalNotice,
            steps = procWithSteps.orderedSteps.map { step ->
                if (step.title.isNotBlank() && !step.title.startsWith("گام ")) {
                    "${step.title}: ${step.instruction}"
                } else {
                    step.instruction
                }
            },
            hasCprMetronome = proc.id.contains("cpr") || proc.id == "em_unresponsive_abnormal_breathing",
            redCrescentTip = procWithSteps.orderedSteps.lastOrNull { it.cautionNote.isNotBlank() }?.cautionNote
                ?: proc.criticalNotice,
            category = proc.categoryId
        )
    }

    suspend fun saveOfflineArticle(article: FirstAidArticleEntity) {
        firstAidArticleDao.upsertArticle(article)
    }

    suspend fun saveEmergencyProtocol(protocol: SavedEmergencyProtocolEntity) {
        emergencyProtocolDao.upsertProtocol(protocol)
    }

    suspend fun toggleProtocolSaved(protocolId: String): Boolean {
        val existing = emergencyProtocolDao.getProtocolById(protocolId)
        return if (existing != null) {
            val nextSaved = !existing.isSaved
            emergencyProtocolDao.updateSavedStatus(protocolId, nextSaved)
            nextSaved
        } else {
            val em = emergencyTopics.find { it.id == protocolId } ?: return false
            emergencyProtocolDao.upsertProtocol(
                SavedEmergencyProtocolEntity(
                    id = em.id,
                    title = em.title,
                    category = em.category,
                    targetGroup = em.targetGroup,
                    severity = if (em.priority == 1) "CRITICAL" else "HIGH",
                    criticalAction = em.criticalNotice,
                    stepsJson = JSONArray(em.steps).toString(),
                    emergencyTip = em.redCrescentTip,
                    callNumber = "112",
                    isSaved = true
                )
            )
            true
        }
    }

    fun observeOfflineCacheStatus(): Flow<OfflineCacheStatus> {
        val countsFlow = combine(
            firstAidArticleDao.observeOfflineSavedCount(),
            firstAidArticleDao.observeTotalArticleCount(),
            emergencyProtocolDao.observeSavedProtocolCount(),
            emergencyProtocolDao.observeTotalProtocolCount()
        ) { cachedArticles, totalArticles, cachedProtocols, totalProtocols ->
            intArrayOf(cachedArticles, totalArticles, cachedProtocols, totalProtocols)
        }
        return combine(
            countsFlow,
            emergencySmsTemplateDao.observeTemplateCount(),
            redCrescentCenterDao.observeCenterCount(),
            _lastOfflineCacheTimestamp
        ) { counts, smsCount, centersCount, lastSynced ->
            val cachedArticles = counts[0]
            val totalArticles = counts[1].coerceAtLeast(learningTopics.size)
            val cachedProtocols = counts[2]
            val totalProtocols = counts[3].coerceAtLeast(emergencyTopics.size)
            val estimatedKb = (cachedArticles * 42) + (cachedProtocols * 18) + (smsCount * 4) + (centersCount * 3)
            OfflineCacheStatus(
                cachedArticlesCount = cachedArticles,
                totalArticlesCount = totalArticles,
                cachedProtocolsCount = cachedProtocols,
                totalProtocolsCount = totalProtocols,
                cachedSmsTemplatesCount = smsCount,
                cachedCentersCount = centersCount,
                lastSyncedTimestamp = lastSynced,
                estimatedSizeKb = estimatedKb
            )
        }
    }

    suspend fun downloadAllOfflinePackages(onProgress: suspend (Float) -> Unit = {}): Result<OfflineCacheStatus> {
        return try {
            onProgress(0.15f)
            seedLocalDatabaseIfEmpty()

            onProgress(0.40f)
            val now = System.currentTimeMillis()
            val lessonEntities = learningTopics.map { topic ->
                val existing = lessonDao.getLessonById(topic.id)
                LessonEntity(
                    id = topic.id,
                    title = topic.title,
                    shortDesc = topic.shortDesc,
                    category = topic.category,
                    iconName = topic.iconName,
                    points = topic.points,
                    overview = topic.overview,
                    stepsJson = serializeTopicSteps(topic.steps),
                    dosJson = JSONArray(topic.dos).toString(),
                    dontsJson = JSONArray(topic.donts).toString(),
                    emergencyTipsJson = JSONArray(topic.emergencyTips).toString(),
                    isDownloaded = true,
                    isCompleted = existing?.isCompleted ?: _userProfile.value.completedLessonIds.contains(topic.id),
                    lastUpdated = now
                )
            }
            lessonDao.insertLessons(lessonEntities)
            lessonDao.updateAllDownloadStatus(true)

            val articleEntities = learningTopics.map { topic ->
                val fullBody = buildString {
                    appendLine(topic.overview)
                    topic.steps.forEach { step ->
                        appendLine("${step.stepNumber}. ${step.title}: ${step.description}")
                    }
                }.trim()
                FirstAidArticleEntity(
                    id = topic.id,
                    title = topic.title,
                    category = topic.category,
                    summary = topic.shortDesc,
                    contentBody = fullBody,
                    keyStepsJson = serializeTopicSteps(topic.steps),
                    keywords = "${topic.title}, ${topic.category}, ${topic.shortDesc}",
                    readingMinutes = (topic.steps.size + 1).coerceAtLeast(2),
                    isOfflineSaved = true,
                    updatedAt = now
                )
            }
            firstAidArticleDao.upsertArticles(articleEntities)
            firstAidArticleDao.updateAllOfflineSaved(true, now)

            onProgress(0.75f)
            val scenarioEntities = emergencyTopics.map { em ->
                EmergencyScenarioEntity(
                    id = em.id,
                    title = em.title,
                    subtitle = em.subtitle,
                    category = em.category,
                    targetGroup = em.targetGroup,
                    iconName = em.id,
                    severity = if (em.priority == 1) "CRITICAL" else "HIGH",
                    priorityAction = em.criticalNotice,
                    overview = "${em.subtitle} | ${em.criticalNotice}",
                    stepsJson = JSONArray(em.steps).toString(),
                    warningNotesJson = JSONArray(listOf(em.redCrescentTip)).toString(),
                    callNumber = "112",
                    isAvailableOffline = true,
                    lastUpdated = now
                )
            }
            emergencyDao.insertScenarios(scenarioEntities)
            emergencyDao.updateAllOfflineAvailability(true)

            val protocolEntities = emergencyTopics.map { em ->
                SavedEmergencyProtocolEntity(
                    id = em.id,
                    title = em.title,
                    category = em.category,
                    targetGroup = em.targetGroup,
                    severity = if (em.priority == 1) "CRITICAL" else "HIGH",
                    criticalAction = em.criticalNotice,
                    stepsJson = JSONArray(em.steps).toString(),
                    emergencyTip = em.redCrescentTip,
                    callNumber = "112",
                    isSaved = true,
                    savedAt = now
                )
            }
            emergencyProtocolDao.upsertProtocols(protocolEntities)
            emergencyProtocolDao.updateAllSavedStatus(true, now)

            onProgress(0.95f)
            val allTopicIds = learningTopics.map { it.id }.toSet()
            saveUserProfile(
                _userProfile.value.copy(
                    downloadedTopicIds = allTopicIds,
                    isLastSyncSuccessful = true
                )
            )
            prefs.edit { putLong("offline_cache_last_synced", now) }
            _lastOfflineCacheTimestamp.value = now

            val cachedArticles = firstAidArticleDao.getArticleCount()
            val cachedProtocols = emergencyProtocolDao.getProtocolCount()
            val smsCount = emergencySmsTemplateDao.getTemplateCount()
            val centersCount = redCrescentCenterDao.getCenterCount()
            onProgress(1.0f)

            Result.success(
                OfflineCacheStatus(
                    cachedArticlesCount = cachedArticles,
                    totalArticlesCount = cachedArticles,
                    cachedProtocolsCount = cachedProtocols,
                    totalProtocolsCount = cachedProtocols,
                    cachedSmsTemplatesCount = smsCount,
                    cachedCentersCount = centersCount,
                    isDownloading = false,
                    downloadProgress = 1.0f,
                    lastSyncedTimestamp = now,
                    estimatedSizeKb = (cachedArticles * 42) + (cachedProtocols * 18) + (smsCount * 4) + (centersCount * 3)
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearAllOfflinePackages(): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            lessonDao.updateAllDownloadStatus(false)
            firstAidArticleDao.updateAllOfflineSaved(false, now)
            emergencyProtocolDao.updateAllSavedStatus(false, now)
            saveUserProfile(_userProfile.value.copy(downloadedTopicIds = emptySet()))
            prefs.edit { remove("offline_cache_last_synced") }
            _lastOfflineCacheTimestamp.value = 0L
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAccountAndAllLocalData() {
        val now = System.currentTimeMillis()
        try {
            userAccountDao.deleteAllUsers()
            lessonDao.updateAllDownloadStatus(false)
            firstAidArticleDao.updateAllOfflineSaved(false, now)
            emergencyProtocolDao.updateAllSavedStatus(false, now)
            syncConflictDao.clearResolvedConflicts()
        } catch (e: Exception) {
            Log.w("FirstAidRepository", "Error clearing Room tables during account deletion", e)
        }
        tokenStorage.clearTokens()
        prefs.edit { clear() }
        _lastOfflineCacheTimestamp.value = 0L
        _lastSyncStatusMessage.value = "آماده همگام‌سازی"
        _outboxItems.value = emptyList()
        _studentSubmissions.value = emptyList()
        _userProfile.value = UserProfile()
    }

    fun observeAllRedCrescentCenters(): Flow<List<RedCrescentCenter>> =
        redCrescentCenterDao.getAllCenters().map { entities ->
            if (entities.isEmpty()) {
                redCrescentCenters
            } else {
                entities.map { entity ->
                    RedCrescentCenter(
                        id = entity.id,
                        province = entity.province,
                        city = entity.city,
                        title = entity.title,
                        address = entity.address,
                        phone = entity.phone,
                        is24h = entity.is24h,
                        latitude = entity.latitude,
                        longitude = entity.longitude,
                        emergencyType = entity.emergencyType
                    )
                }
            }
        }

    suspend fun addRedCrescentCenter(
        province: String,
        city: String,
        title: String,
        address: String,
        phone: String,
        emergencyType: String = "شعبه و پایگاه امداد و نجات هلال احمر",
        is24h: Boolean = true,
        latitude: Double? = null,
        longitude: Double? = null,
        instructorNationalCode: String = ""
    ): Result<RedCrescentCenter> {
        val cleanProvince = province.trim()
        val cleanCity = city.trim()
        val cleanTitle = title.trim()
        val cleanAddress = address.trim()
        val cleanPhone = phone.trim()

        if (cleanProvince.isBlank() || cleanCity.isBlank() || cleanTitle.isBlank() || cleanAddress.isBlank() || cleanPhone.isBlank()) {
            return Result.failure(IllegalArgumentException("تمامی فیلدهای استان، شهر، نام شعبه، آدرس و تلفن الزامی هستند."))
        }

        // Derive fallback coordinates from matching province base if coordinates were not supplied
        val baseCoord = redCrescentCenters.find { it.province == cleanProvince }
        val lat = latitude ?: (baseCoord?.latitude ?: 35.6892)
        val lon = longitude ?: (baseCoord?.longitude ?: 51.3890)
        val centerId = "c_custom_${System.currentTimeMillis()}"

        val now = System.currentTimeMillis()
        val entity = RedCrescentCenterEntity(
            id = centerId,
            province = cleanProvince,
            city = cleanCity,
            title = cleanTitle,
            address = cleanAddress,
            phone = cleanPhone,
            is24h = is24h,
            latitude = lat,
            longitude = lon,
            emergencyType = emergencyType.ifBlank { "شعبه و پایگاه امداد و نجات هلال احمر" },
            addedByInstructorCode = instructorNationalCode,
            createdAt = now,
            uuid = centerId,
            syncStatus = SyncStatus.PENDING,
            operationType = SyncOperation.INSERT,
            lastModified = now,
            version = 1
        )
        redCrescentCenterDao.upsertCenter(entity)
        SyncWorker.enqueueImmediateSync(context)

        return Result.success(
            RedCrescentCenter(
                id = entity.id,
                province = entity.province,
                city = entity.city,
                title = entity.title,
                address = entity.address,
                phone = entity.phone,
                is24h = entity.is24h,
                latitude = entity.latitude,
                longitude = entity.longitude,
                emergencyType = entity.emergencyType
            )
        )
    }

    val defaultEmergencySmsTemplates: List<EmergencySmsTemplateEntity> = listOf(
        EmergencySmsTemplateEntity(
            id = "tpl_road_accident",
            title = "تصادف جاده‌ای و مصدوم محبوس",
            category = "ترافیکی",
            severity = "CRITICAL",
            messageBody = "تصادف شدید خودرو رخ داده و مصدوم در خودرو محبوس یا دچار آسیب جدی شده است. نیاز فوری به تیم نجات جاده‌ای و رهاسازی داریم.",
            victimStatusHint = "۱ تا ۲ مصدوم",
            targetNumber = "112",
            isCustom = false,
            usageCount = 5
        ),
        EmergencySmsTemplateEntity(
            id = "tpl_cardiac_unconscious",
            title = "بیهوشی و ایست قلبی تنفسی",
            category = "پزشکی",
            severity = "CRITICAL",
            messageBody = "فرد دچار کاهش هوشیاری ناگهانی و تنفس غیرطبیعی یا ایست قلبی شده است. در حال انجام احیای قلبی (CPR) و نیازمند اعزام فوری تیم امداد و AED هستیم.",
            victimStatusHint = "۱ مصدوم بدحال",
            targetNumber = "112",
            isCustom = false,
            usageCount = 4
        ),
        EmergencySmsTemplateEntity(
            id = "tpl_severe_bleeding",
            title = "خونریزی شدید و تروما",
            category = "پزشکی",
            severity = "CRITICAL",
            messageBody = "مصدوم دچار خونریزی شدید یا شکستگی باز ناشی از حادثه شده است. پانسمان فشاری اولیه انجام شده و نیاز فوری به انتقال پزشکی دارد.",
            victimStatusHint = "۱ مصدوم",
            targetNumber = "112",
            isCustom = false,
            usageCount = 3
        ),
        EmergencySmsTemplateEntity(
            id = "tpl_mountain_lost",
            title = "گم‌شدن یا مصدومیت در کوهستان",
            category = "کوهستان",
            severity = "CRITICAL",
            messageBody = "در مسیر کوهستانی دچار حادثه/مصدومیت یا گم‌شدگی شده‌ایم و امکان حرکت ایمن وجود ندارد. درخواست اعزام تیم جستجو و نجات کوهستان هلال احمر.",
            victimStatusHint = "نیاز به تیم کوهستان",
            targetNumber = "112",
            isCustom = false,
            usageCount = 2
        ),
        EmergencySmsTemplateEntity(
            id = "tpl_fire_burn",
            title = "آتش‌سوزی و سوختگی شدید",
            category = "حوادث",
            severity = "CRITICAL",
            messageBody = "حادثه آتش‌سوزی یا سوختگی شدید رخ داده و احتمال مصدومیت تنفسی یا سوختگی گسترده وجود دارد. نیازمند اعزام فوری امدادگران هستیم.",
            victimStatusHint = "اورژانسی",
            targetNumber = "112",
            isCustom = false,
            usageCount = 1
        ),
        EmergencySmsTemplateEntity(
            id = "tpl_earthquake_collapse",
            title = "ریزش آوار / زلزله",
            category = "حوادث طبیعی",
            severity = "CRITICAL",
            messageBody = "بر اثر زلزله یا ریزش آوار، افراد در محل گرفتار شده‌اند. نیاز فوری به تیم آواربرداری، جستجو و نجات و تجهیزات امدادی است.",
            victimStatusHint = "چند مصدوم احتمالی",
            targetNumber = "112",
            isCustom = false,
            usageCount = 1
        ),
        EmergencySmsTemplateEntity(
            id = "tpl_flood_drowning",
            title = "سیلاب یا حادثه غرق‌شدگی",
            category = "حوادث طبیعی",
            severity = "HIGH",
            messageBody = "در منطقه دچار گرفتارشدن در سیلاب یا حادثه غرق‌شدگی شده‌ایم. نیازمند اعزام فوری تیم نجات سیلاب هلال احمر.",
            victimStatusHint = "نیاز به تیم نجات",
            targetNumber = "112",
            isCustom = false,
            usageCount = 0
        ),
        EmergencySmsTemplateEntity(
            id = "tpl_poisoning_choking",
            title = "خفگی یا مسمومیت حاد (گاز CO)",
            category = "پزشکی",
            severity = "HIGH",
            messageBody = "مصدوم دچار خفگی یا مسمومیت شدید (احتمالاً گازگرفتگی یا مسمومیت حاد) شده و نیازمند اکسیژن‌تراپی و انتقال فوری است.",
            victimStatusHint = "۱ مصدوم",
            targetNumber = "112",
            isCustom = false,
            usageCount = 0
        )
    )

    fun observeEmergencySmsTemplates(
        query: String = "",
        category: String = "همه"
    ): Flow<List<EmergencySmsTemplateEntity>> =
        emergencySmsTemplateDao.searchTemplates(query.trim(), category)

    suspend fun saveCustomSmsTemplate(
        title: String,
        category: String,
        severity: String,
        messageBody: String,
        victimStatusHint: String = "۱ مصدوم",
        existingId: String? = null
    ): Result<EmergencySmsTemplateEntity> {
        val cleanTitle = title.trim()
        val cleanCategory = category.trim().ifBlank { "سفارشی" }
        val cleanBody = messageBody.trim()
        val cleanHint = victimStatusHint.trim().ifBlank { "۱ مصدوم" }

        if (cleanTitle.isBlank() || cleanBody.isBlank()) {
            return Result.failure(IllegalArgumentException("عنوان و متن پیامک الگو نمی‌تواند خالی باشد."))
        }

        val existing = existingId?.let { emergencySmsTemplateDao.getTemplateById(it) }
        val now = System.currentTimeMillis()
        val id = existing?.id ?: "tpl_custom_$now"
        val entity = EmergencySmsTemplateEntity(
            id = id,
            title = cleanTitle,
            category = cleanCategory,
            severity = if (severity == "HIGH") "HIGH" else "CRITICAL",
            messageBody = cleanBody,
            victimStatusHint = cleanHint,
            targetNumber = existing?.targetNumber ?: "112",
            isCustom = existing?.isCustom ?: true,
            usageCount = existing?.usageCount ?: 0,
            updatedAt = now,
            uuid = existing?.uuid ?: id,
            syncStatus = SyncStatus.PENDING,
            operationType = if (existing == null) SyncOperation.INSERT else SyncOperation.UPDATE,
            lastModified = now,
            serverId = existing?.serverId.orEmpty(),
            version = (existing?.version ?: 0) + 1
        )
        emergencySmsTemplateDao.upsertTemplate(entity)
        SyncWorker.enqueueImmediateSync(context)
        return Result.success(entity)
    }

    suspend fun deleteSmsTemplate(id: String) {
        emergencySmsTemplateDao.softDeleteTemplateById(id)
        SyncWorker.enqueueImmediateSync(context)
    }

    suspend fun incrementSmsTemplateUsage(id: String) {
        emergencySmsTemplateDao.incrementUsageCount(id)
    }

    fun buildEmergencySmsBodyFromTemplate(
        template: EmergencySmsTemplateEntity,
        latitude: Double,
        longitude: Double,
        victimCountLabel: String? = null,
        extraQuickTags: List<String> = emptyList()
    ): String {
        val lat = String.format(java.util.Locale.US, "%.5f", latitude)
        val lng = String.format(java.util.Locale.US, "%.5f", longitude)
        val profile = _userProfile.value

        return buildString {
            appendLine("🚨 گزارش فوری حادثه به ۱۱۲ هلال احمر")
            appendLine("نوع حادثه: ${template.title} (${template.category})")
            appendLine("شرح وضعیت: ${template.messageBody}")
            val statusPart = victimCountLabel?.takeIf { it.isNotBlank() } ?: template.victimStatusHint
            if (statusPart.isNotBlank()) {
                appendLine("وضعیت/تعداد مصدوم: $statusPart")
            }
            if (extraQuickTags.isNotEmpty()) {
                appendLine("نکات تکمیلی: ${extraQuickTags.joinToString("، ")}")
            }
            appendLine("📍 موقعیت GPS: https://maps.google.com/?q=$lat,$lng")
            appendLine("(مختصات: عرض $lat ، طول $lng)")
            append("گزارش‌دهنده: ${profile.name.ifBlank { "امدادجو" }}")
            if (profile.nationalCode.isNotBlank()) {
                append(" | کدملی: ${profile.nationalCode}")
            }
            if (profile.phoneNumber.isNotBlank()) {
                append(" | تماس: ${profile.phoneNumber}")
            }
            if (profile.bloodGroup.isNotBlank() && profile.bloodGroup != "نامشخص") {
                append(" | گروه خونی: ${profile.bloodGroup}")
            }
        }.trim()
    }

    suspend fun updateFullUserProfile(
        name: String,
        nationalCode: String,
        phoneNumber: String,
        birthPlace: String,
        activityProvince: String,
        livingArea: LivingArea,
        bloodGroup: String,
        emergencyContact: String,
        specialNotes: String,
        instructorLicenseId: String
    ): Result<UserProfile> {
        val current = _userProfile.value
        val cleanName = name.trim()
        val cleanNational = if (nationalCode.isBlank()) "" else normalizeDigits(nationalCode)
        val cleanMobile = if (phoneNumber.isBlank()) "" else normalizeDigits(phoneNumber)
        val cleanBirth = birthPlace.trim().ifBlank { current.birthPlace }
        val cleanProvince = activityProvince.trim().ifBlank { current.activityProvince }
        val cleanLicense = instructorLicenseId.trim()

        if (cleanNational.isNotBlank() && !isValidIranianNationalCode(cleanNational)) {
            return Result.failure(IllegalArgumentException("کد ملی وارد شده معتبر نیست (باید ۱۰ رقم معتبر باشد)."))
        }
        if (cleanMobile.isNotBlank() && !isValidIranianMobile(cleanMobile)) {
            return Result.failure(IllegalArgumentException("شماره همراه باید ۱۱ رقم و با ۰۹ شروع شود."))
        }

        if (cleanNational.isNotBlank() && cleanMobile.isNotBlank()) {
            val existingByNational = userAccountDao.findByNationalCode(cleanNational)
            if (existingByNational != null && cleanNational != current.nationalCode) {
                return Result.failure(IllegalArgumentException("این کد ملی قبلاً توسط کاربر دیگری ثبت شده است."))
            }
            val existingByMobile = userAccountDao.findByMobile(cleanMobile)
            if (existingByMobile != null && existingByMobile.nationalCode != current.nationalCode && existingByMobile.nationalCode != cleanNational) {
                return Result.failure(IllegalArgumentException("این شماره همراه قبلاً توسط کاربر دیگری ثبت شده است."))
            }
            val now = System.currentTimeMillis()
            try {
                userAccountDao.upsertUser(
                    RegisteredUserEntity(
                        nationalCode = cleanNational,
                        mobileNumber = cleanMobile,
                        fullName = cleanName.ifBlank { current.name },
                        birthPlace = cleanBirth,
                        activityProvince = cleanProvince,
                        role = current.role.name,
                        licenseId = cleanLicense,
                        syncStatus = SyncStatus.PENDING,
                        operationType = SyncOperation.UPDATE,
                        lastModified = now
                    )
                )
            } catch (_: Exception) {}

            if (isNetworkAvailable() && tokenStorage.hasSession()) {
                try {
                    MtDevApiClient.apiService.updateProfile(
                        UpdateProfileRequestDto(
                            fullName = cleanName.ifBlank { current.name },
                            birthPlace = cleanBirth,
                            activityProvince = cleanProvince,
                            bloodGroup = bloodGroup.ifBlank { "نامشخص" },
                            emergencyContact = emergencyContact.trim(),
                            specialNotes = specialNotes.trim(),
                            licenseId = cleanLicense.ifBlank { null },
                            updatedAt = now
                        )
                    )
                } catch (_: Exception) {}
            }
        }

        val updated = current.copy(
            name = cleanName.ifBlank { current.name },
            nationalCode = cleanNational,
            phoneNumber = cleanMobile,
            birthPlace = cleanBirth,
            activityProvince = cleanProvince,
            livingArea = livingArea,
            bloodGroup = bloodGroup.ifBlank { "نامشخص" },
            emergencyContact = emergencyContact.trim(),
            specialNotes = specialNotes.trim(),
            instructorLicenseId = cleanLicense
        )
        saveUserProfile(updated)
        return Result.success(updated)
    }

    private fun serializeTopicSteps(steps: List<TopicStep>): String {
        val arr = JSONArray()
        steps.forEach { step ->
            arr.put(JSONObject().apply {
                put("stepNumber", step.stepNumber)
                put("title", step.title)
                put("description", step.description)
                put("caution", step.caution ?: "")
            })
        }
        return arr.toString()
    }

    private fun parseStringList(json: String): List<String> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { arr.optString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeQuestions(questions: List<QuizQuestion>): String {
        val arr = JSONArray()
        questions.forEach { q ->
            arr.put(JSONObject().apply {
                put("id", q.id)
                put("questionText", q.questionText)
                put("options", JSONArray(q.options))
                put("correctOptionIndex", q.correctOptionIndex)
                put("explanation", q.explanation)
            })
        }
        return arr.toString()
    }

    private fun deserializeQuestions(json: String): List<QuizQuestion> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                val optsArr = obj.optJSONArray("options") ?: JSONArray()
                val opts = (0 until optsArr.length()).map { optsArr.optString(it) }
                QuizQuestion(
                    id = obj.optInt("id", idx + 1),
                    questionText = obj.optString("questionText"),
                    options = opts,
                    correctOptionIndex = obj.optInt("correctOptionIndex", 0),
                    explanation = obj.optString("explanation")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun checkMtDevServerConnection(): ServerConnectionResult {
        return MtDevApiClient.pingServer()
    }

    fun logout() {
        tokenStorage.clearTokens()
        val current = _userProfile.value
        saveUserProfile(current.copy(isLoggedIn = false))
    }

    // Filtered Class Resources: Users see their own province + nationwide materials
    fun getAvailableClassResources(userProvince: String): List<ClassResource> {
        return _classResources.value.filter {
            it.scope == ScopeType.NATIONWIDE || it.province == userProvince
        }
    }

    // Instructor adds new class material (PDF, PowerPoint, Image, Video, Document) with download permission
    fun addClassResource(
        instructorName: String,
        instructorNationalCode: String,
        province: String,
        scope: ScopeType,
        title: String,
        description: String,
        fileType: String,
        fileName: String,
        fileSize: String,
        allowDownload: Boolean = true,
        localFilePath: String = "",
        mimeType: String = ""
    ): ClassResource {
        val newResource = ClassResource(
            id = "res_${System.currentTimeMillis()}",
            instructorId = instructorNationalCode,
            instructorName = instructorName,
            instructorNationalCode = instructorNationalCode,
            province = province,
            scope = scope,
            title = title,
            description = description,
            fileType = fileType,
            fileName = fileName,
            fileSize = fileSize,
            uploadDate = currentFormattedDate(),
            downloadCount = 0,
            allowDownload = allowDownload,
            localFilePath = localFilePath,
            mimeType = mimeType
        )
        _classResources.value = listOf(newResource) + _classResources.value
        repoScope.launch {
            persistResourceToRoom(newResource)
        }
        return newResource
    }

    // Instructor edits an existing class material completely
    fun updateClassResource(
        resourceId: String,
        title: String,
        description: String,
        scope: ScopeType,
        allowDownload: Boolean,
        fileType: String? = null,
        fileName: String? = null,
        fileSize: String? = null,
        localFilePath: String? = null,
        mimeType: String? = null
    ) {
        var updatedItem: ClassResource? = null
        _classResources.value = _classResources.value.map { existing ->
            if (existing.id == resourceId) {
                val replacingFile = !localFilePath.isNullOrBlank() && localFilePath != existing.localFilePath
                if (replacingFile) {
                    FileStorageHelper.deleteInternalFile(existing.localFilePath)
                }
                val modified = existing.copy(
                    title = title,
                    description = description,
                    scope = scope,
                    allowDownload = allowDownload,
                    fileType = fileType ?: existing.fileType,
                    fileName = fileName ?: existing.fileName,
                    fileSize = fileSize ?: existing.fileSize,
                    localFilePath = if (!localFilePath.isNullOrBlank()) localFilePath else existing.localFilePath,
                    mimeType = mimeType ?: existing.mimeType
                )
                updatedItem = modified
                modified
            } else existing
        }
        updatedItem?.let { res ->
            repoScope.launch {
                persistResourceToRoom(res)
            }
        }
    }

    fun toggleResourceDownloadPermission(resourceId: String): Boolean {
        var newAllow = true
        _classResources.value = _classResources.value.map { res ->
            if (res.id == resourceId) {
                newAllow = !res.allowDownload
                res.copy(allowDownload = newAllow)
            } else res
        }
        repoScope.launch {
            cachedResourceDao.updateDownloadPermission(resourceId, newAllow)
        }
        return newAllow
    }

    fun toggleResourceScope(resourceId: String): ScopeType {
        var newScope = ScopeType.PROVINCIAL
        var updatedItem: ClassResource? = null
        _classResources.value = _classResources.value.map { res ->
            if (res.id == resourceId) {
                newScope = if (res.scope == ScopeType.PROVINCIAL) ScopeType.NATIONWIDE else ScopeType.PROVINCIAL
                val updated = res.copy(scope = newScope)
                updatedItem = updated
                updated
            } else res
        }
        updatedItem?.let { res ->
            repoScope.launch {
                persistResourceToRoom(res)
            }
        }
        return newScope
    }

    fun incrementResourceDownloadCount(resourceId: String) {
        _classResources.value = _classResources.value.map { res ->
            if (res.id == resourceId) res.copy(downloadCount = res.downloadCount + 1) else res
        }
        repoScope.launch {
            cachedResourceDao.incrementDownloadCount(resourceId)
        }
    }

    private suspend fun persistResourceToRoom(resource: ClassResource) {
        val existing = cachedResourceDao.getResourceById(resource.id)
        val now = System.currentTimeMillis()
        cachedResourceDao.upsertResource(
            CachedResourceEntity(
                id = resource.id,
                instructorId = resource.instructorId,
                instructorName = resource.instructorName,
                instructorNationalCode = resource.instructorNationalCode,
                province = resource.province,
                scope = resource.scope.name,
                title = resource.title,
                description = resource.description,
                fileType = resource.fileType,
                fileName = resource.fileName,
                fileSize = resource.fileSize,
                fileRemoteUrl = resource.remoteUrl,
                localFilePath = resource.localFilePath,
                mimeType = resource.mimeType,
                allowDownload = resource.allowDownload,
                downloadCount = resource.downloadCount,
                uploadDate = resource.uploadDate,
                isCachedLocally = resource.localFilePath.isNotBlank(),
                fileId = existing?.fileId?.ifBlank { resource.id } ?: resource.id,
                checksumSha256 = existing?.checksumSha256.orEmpty(),
                uuid = existing?.uuid ?: resource.id,
                syncStatus = SyncStatus.PENDING,
                operationType = if (existing == null) SyncOperation.INSERT else SyncOperation.UPDATE,
                lastModified = now,
                serverId = existing?.serverId.orEmpty(),
                version = (existing?.version ?: 0) + 1,
                isDeleted = false
            )
        )
        if (isNetworkAvailable() && tokenStorage.hasSession() && resource.localFilePath.isNotBlank()) {
            val file = File(resource.localFilePath)
            if (file.exists() && file.length() > 0L) {
                try {
                    val metaJson = JSONObject().apply {
                        put("id", resource.id)
                        put("title", resource.title)
                        put("description", resource.description)
                        put("province", resource.province)
                        put("scope", resource.scope.name)
                        put("fileType", resource.fileType)
                        put("fileName", resource.fileName)
                        put("fileSize", resource.fileSize)
                        put("allowDownload", resource.allowDownload)
                    }.toString()
                    val metaBody = metaJson.toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())
                    val mediaType = (resource.mimeType.ifBlank { "application/octet-stream" }).toMediaTypeOrNull()
                    val part = MultipartBody.Part.createFormData("file", resource.fileName, file.asRequestBody(mediaType))
                    val uploadResp = MtDevApiClient.apiService.uploadResource(metaBody, part)
                    if (uploadResp.isSuccessful && uploadResp.body() != null) {
                        val dto = uploadResp.body()!!
                        cachedResourceDao.getResourceById(resource.id)?.let { saved ->
                            cachedResourceDao.upsertResource(
                                saved.copy(
                                    fileRemoteUrl = dto.fileUrl,
                                    fileId = dto.fileId,
                                    checksumSha256 = dto.checksumSha256,
                                    syncStatus = SyncStatus.SYNCED,
                                    serverId = dto.id,
                                    version = dto.version
                                )
                            )
                        }
                    }
                } catch (_: Exception) {}
            }
        }
        SyncWorker.enqueueImmediateSync(context)
    }

    // Filtered Instructor Exams: Students take exams for their province or nationwide
    fun getAvailableInstructorExams(userProvince: String): List<InstructorExam> {
        return _instructorExams.value.filter {
            it.scope == ScopeType.NATIONWIDE || it.instructorProvince == userProvince
        }
    }

    // Instructor creates new Exam
    fun createInstructorExam(
        instructorName: String,
        instructorProvince: String,
        scope: ScopeType,
        title: String,
        description: String,
        questions: List<QuizQuestion>
    ): InstructorExam {
        val newExam = InstructorExam(
            id = "exam_${System.currentTimeMillis()}",
            instructorId = _userProfile.value.nationalCode,
            instructorName = instructorName,
            instructorProvince = instructorProvince,
            scope = scope,
            title = title,
            description = description,
            questions = questions
        )
        _instructorExams.value = listOf(newExam) + _instructorExams.value
        repoScope.launch {
            persistExamToRoom(newExam)
        }
        return newExam
    }

    private suspend fun persistExamToRoom(exam: InstructorExam) {
        val existing = cachedExamDao.getExamById(exam.id)
        val now = System.currentTimeMillis()
        cachedExamDao.upsertExam(
            CachedExamEntity(
                id = exam.id,
                instructorId = exam.instructorId,
                instructorName = exam.instructorName,
                instructorProvince = exam.instructorProvince,
                scope = exam.scope.name,
                title = exam.title,
                description = exam.description,
                timeLimitMinutes = exam.timeLimitMinutes,
                questionsJson = serializeQuestions(exam.questions),
                isActive = exam.isActive,
                isPremium = exam.isPremium,
                priceRials = exam.priceRials,
                uuid = existing?.uuid ?: exam.id,
                syncStatus = SyncStatus.PENDING,
                operationType = if (existing == null) SyncOperation.INSERT else SyncOperation.UPDATE,
                lastModified = now,
                serverId = existing?.serverId.orEmpty(),
                version = (existing?.version ?: 0) + 1,
                isDeleted = false
            )
        )
        SyncWorker.enqueueImmediateSync(context)
    }

    fun deleteClassResource(resourceId: String) {
        val target = _classResources.value.find { it.id == resourceId }
        target?.let { FileStorageHelper.deleteInternalFile(it.localFilePath) }
        _classResources.value = _classResources.value.filter { it.id != resourceId }
        repoScope.launch {
            cachedResourceDao.softDeleteResource(resourceId)
            SyncWorker.enqueueImmediateSync(context)
        }
    }

    fun deleteInstructorExam(examId: String) {
        _instructorExams.value = _instructorExams.value.filter { it.id != examId }
        repoScope.launch {
            cachedExamDao.softDeleteExam(examId)
            SyncWorker.enqueueImmediateSync(context)
        }
    }

    // Instructor can manually toggle/enable/disable exam for students
    fun toggleExamStatus(examId: String): Boolean {
        var newStatus = true
        _instructorExams.value = _instructorExams.value.map { exam ->
            if (exam.id == examId) {
                newStatus = !exam.isActive
                exam.copy(isActive = newStatus)
            } else exam
        }
        repoScope.launch {
            cachedExamDao.updateExamStatus(examId, newStatus)
        }
        return newStatus
    }

    // Instructor can set exam as premium (requiring educational access code / scholarship unlock)
    fun toggleExamPremium(examId: String): Boolean {
        var newPremium = false
        _instructorExams.value = _instructorExams.value.map { exam ->
            if (exam.id == examId) {
                newPremium = !exam.isPremium
                exam.copy(isPremium = newPremium)
            } else exam
        }
        repoScope.launch {
            cachedExamDao.updateExamPremium(examId, newPremium)
        }
        return newPremium
    }

    // Check if user has unlocked the exam (free or unlocked)
    fun isExamUnlocked(examId: String): Boolean {
        val profile = _userProfile.value
        val exam = _instructorExams.value.find { it.id == examId } ?: return true
        if (!exam.isPremium) return true
        return profile.hasPaidSubscription || profile.unlockedExamIds.contains(examId)
    }

    // Unlock educational exam without in-app bank card collection (Cafe Bazaar compliant)
    fun processPayment(
        examId: String,
        amountRials: Long,
        cardMask: String = "فعال‌سازی آموزشی بدون دریافت کارت",
        gatewayProvider: String = "فعال‌سازی درون‌برنامه‌ای کافه‌بازار"
    ): com.example.model.PaymentReceipt {
        val current = _userProfile.value
        val trackingCode = "ACT-${(100000..999999).random()}"
        val transactionId = "ACT-${System.currentTimeMillis()}"
        val exam = _instructorExams.value.find { it.id == examId }
        val title = exam?.title ?: "آزمون ویژه و بانک نمونه سوالات کمک‌های اولیه"

        val receipt = com.example.model.PaymentReceipt(
            transactionId = transactionId,
            trackingCode = trackingCode,
            amountRials = amountRials,
            title = title,
            date = currentFormattedTimestamp(),
            status = "فعال‌سازی موفق",
            cardNumberMasked = cardMask,
            gatewayProvider = gatewayProvider
        )

        val updatedUnlocked = current.unlockedExamIds + examId
        val updatedReceipts = listOf(receipt) + current.paymentReceipts

        saveUserProfile(
            current.copy(
                hasPaidSubscription = true,
                unlockedExamIds = updatedUnlocked,
                paymentReceipts = updatedReceipts,
                totalPoints = current.totalPoints + 100
            )
        )
        return receipt
    }

    // Distance calculation using Haversine formula (km)
    fun calculateDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0 // Radius of earth in km
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        return r * c
    }

    fun getCentersWithDistance(
        userLat: Double,
        userLon: Double,
        centers: List<RedCrescentCenter> = redCrescentCenters
    ): List<Pair<RedCrescentCenter, Double>> {
        return centers.map { center ->
            val dist = calculateDistanceKm(userLat, userLon, center.latitude, center.longitude)
            center to dist
        }.sortedBy { it.second }
    }

    // Instructor grades student exam
    fun gradeStudentSubmission(submissionId: String, newScore: Int, feedback: String) {
        _studentSubmissions.value = _studentSubmissions.value.map { sub ->
            if (sub.id == submissionId) {
                sub.copy(
                    scorePercentage = newScore,
                    instructorFeedback = feedback,
                    isGraded = true
                )
            } else sub
        }
    }

    // Student submits exam
    fun submitExamForGrading(exam: InstructorExam, studentName: String, studentNationalCode: String, studentProvince: String, score: Int) {
        val submission = StudentExamSubmission(
            id = "sub_${System.currentTimeMillis()}",
            examId = exam.id,
            examTitle = exam.title,
            studentName = studentName,
            studentNationalCode = studentNationalCode,
            studentProvince = studentProvince,
            scorePercentage = score,
            isGraded = false,
            instructorFeedback = "در انتظار بررسی و ثبت نمره مربی",
            submissionDate = currentFormattedDate()
        )
        _studentSubmissions.value = listOf(submission) + _studentSubmissions.value
    }

    fun setThemeMode(mode: ThemeMode): ThemeMode {
        val current = _userProfile.value
        saveUserProfile(current.copy(themeMode = mode, isDarkMode = mode == ThemeMode.DARK))
        return mode
    }

    fun toggleDarkMode(isCurrentlyDark: Boolean = _userProfile.value.themeMode == ThemeMode.DARK): ThemeMode {
        val targetMode = if (isCurrentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        return setThemeMode(targetMode)
    }

    fun toggleTopicDownload(topicId: String): Boolean {
        val current = _userProfile.value
        val downloaded = current.downloadedTopicIds.toMutableSet()
        val isNowDownloaded = if (downloaded.contains(topicId)) {
            downloaded.remove(topicId)
            false
        } else {
            downloaded.add(topicId)
            true
        }
        saveUserProfile(current.copy(downloadedTopicIds = downloaded))
        repoScope.launch {
            lessonDao.updateDownloadStatus(topicId, isNowDownloaded)
            firstAidArticleDao.updateOfflineSaved(topicId, isNowDownloaded)
        }
        return isNowDownloaded
    }

    fun downloadAllTopics() {
        val current = _userProfile.value
        val allIds = learningTopics.map { it.id }.toSet()
        saveUserProfile(current.copy(downloadedTopicIds = allIds))
        repoScope.launch {
            allIds.forEach { id ->
                lessonDao.updateDownloadStatus(id, true)
                firstAidArticleDao.updateOfflineSaved(id, true)
            }
        }
    }

    fun syncOfflineProgress(): Int {
        val current = _userProfile.value
        val syncedCount = current.pendingSyncActionsCount
        saveUserProfile(
            current.copy(
                pendingSyncActionsCount = 0,
                isLastSyncSuccessful = true
            )
        )
        return syncedCount
    }

    suspend fun performBidirectionalSync(full: Boolean = false): SyncRunResult {
        var result = syncEngine.syncNow(full = full)

        // The authenticated incremental sync can be rejected (expired token,
        // 401) while the public catalogue is still readable. Never leave the
        // app without newly created courses: fall back to GET /api/courses.
        if (!result.success) {
            val fallback = refreshPublicCatalog()
            if (fallback.isSuccess) {
                val count = fallback.getOrDefault(0)
                result = result.copy(
                    success = true,
                    pulledCount = result.pulledCount + count,
                    message = "دوره‌ها و دسته‌بندی‌ها از سرور mt-dev.ir دریافت شد (حالت عمومی)."
                )
            }
        }

        loadPersistedInstructorContent()
        _lastSyncStatusMessage.value = result.message.ifBlank { tokenStorage.getLastSyncStatusMessage() }
        val current = _userProfile.value
        val openConflictsCount = syncConflictDao.getOpenConflictsOnce().size
        saveUserProfile(
            current.copy(
                pendingSyncActionsCount = openConflictsCount,
                isLastSyncSuccessful = result.success
            )
        )
        return result
    }

    /**
     * Download the public course catalogue and write it into Room. This path
     * needs no Bearer token, so it also works for a guest or an expired login.
     */
    suspend fun refreshPublicCatalog(): Result<Int> {
        return try {
            val coursesResponse = MtDevApiClient.publicApiService.getCourses()
            if (!coursesResponse.isSuccessful) {
                return Result.failure(
                    IllegalStateException("دریافت دوره‌ها از سرور ناموفق بود (${coursesResponse.code()}).")
                )
            }
            val categoriesResponse = MtDevApiClient.publicApiService.getCategories()
            val courses = coursesResponse.body().orEmpty()
            val categories = if (categoriesResponse.isSuccessful) {
                categoriesResponse.body().orEmpty()
            } else {
                emptyList()
            }
            val applied = syncEngine.applyPublicCatalog(courses, categories)
            Result.success(applied)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Create a course from the app. The course is posted to the same shared
     * `courses` table the website reads, then written to Room so the author
     * sees it immediately. If the server is unreachable it is stored locally
     * as PENDING and pushed on the next successful sync.
     */
    suspend fun createCourse(
        title: String,
        shortDesc: String,
        category: String,
        points: Int,
        overview: String,
        steps: List<String>,
        dos: List<String> = emptyList(),
        donts: List<String> = emptyList(),
        emergencyTips: List<String> = emptyList()
    ): Result<CourseCreationResult> {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) {
            return Result.failure(IllegalArgumentException("عنوان دوره الزامی است."))
        }
        val cleanCategory = category.trim().ifBlank { "دوره‌های عمومی کمک‌های اولیه" }
        val cleanSteps = steps.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanSteps.isEmpty()) {
            return Result.failure(IllegalArgumentException("حداقل یک گام آموزشی وارد کنید."))
        }

        val id = "crs_" + UUID.randomUUID().toString().replace("-", "").take(10)
        val now = System.currentTimeMillis()
        val dto = TopicDto(
            id = id,
            title = cleanTitle,
            shortDesc = shortDesc.trim(),
            category = cleanCategory,
            iconName = "med",
            points = points.coerceAtLeast(0),
            overview = overview.trim(),
            steps = cleanSteps,
            dos = dos.filter { it.isNotBlank() },
            donts = donts.filter { it.isNotBlank() },
            emergencyTips = emergencyTips.filter { it.isNotBlank() },
            uuid = id,
            version = 1,
            updatedAt = now
        )

        val remote = runCatching { MtDevApiClient.apiService.createCourse(dto) }.getOrNull()
        val synced = remote?.isSuccessful == true
        val effective = if (synced) remote?.body() ?: dto else dto

        val stepsJson = JSONArray().apply {
            effective.steps.forEachIndexed { idx, text ->
                put(
                    JSONObject().apply {
                        put("stepNumber", idx + 1)
                        put("title", "گام ${idx + 1}")
                        put("description", text)
                        put("caution", "")
                    }
                )
            }
        }.toString()

        val entity = LessonEntity(
            id = effective.id,
            title = effective.title,
            shortDesc = effective.shortDesc,
            category = effective.category,
            iconName = effective.iconName,
            points = effective.points,
            overview = effective.overview,
            stepsJson = stepsJson,
            dosJson = JSONArray(effective.dos).toString(),
            dontsJson = JSONArray(effective.donts).toString(),
            emergencyTipsJson = JSONArray(effective.emergencyTips).toString(),
            isDownloaded = false,
            isCompleted = false,
            lastUpdated = effective.updatedAt.takeIf { it > 0 } ?: now,
            uuid = effective.uuid,
            syncStatus = if (synced) SyncStatus.SYNCED else SyncStatus.PENDING,
            operationType = SyncOperation.INSERT,
            lastModified = now,
            serverId = if (synced) effective.id else "",
            version = effective.version.takeIf { it > 0 } ?: 1,
            isDeleted = false
        )
        lessonDao.insertLesson(entity)

        return Result.success(
            CourseCreationResult(
                topic = lessonEntityToTopic(entity, null),
                syncedToServer = synced
            )
        )
    }

    fun observeOpenConflicts(): Flow<List<SyncConflictEntity>> = syncConflictDao.observeOpenConflicts()

    fun observeUserExamAttempts(): Flow<List<ExamAttemptEntity>> {
        val code = _userProfile.value.nationalCode
        return if (code.isNotBlank()) {
            examAttemptDao.observeUserAttempts(code)
        } else {
            examAttemptDao.observeAllAttempts()
        }
    }

    suspend fun resolveSyncConflict(conflictId: String, keepLocal: Boolean): Boolean {
        val resolved = syncEngine.resolveConflict(conflictId, keepLocal)
        if (resolved) {
            loadPersistedInstructorContent()
            SyncWorker.enqueueImmediateSync(context)
        }
        return resolved
    }

    suspend fun downloadResourceWithCache(resource: ClassResource): ResourceDownloadResult {
        val entity = cachedResourceDao.getResourceById(resource.id)
        val fileId = entity?.fileId?.ifBlank { resource.id } ?: resource.id
        return fileDownloadManager.downloadOrGetCached(
            fileId = fileId,
            resourceId = resource.id,
            fallbackFileName = resource.fileName.ifBlank { "${resource.title}.pdf" }
        )
    }

    fun completeOnboarding(name: String, livingArea: LivingArea, bloodGroup: String, contact: String) {
        val current = _userProfile.value
        val updatedBadges = current.unlockedBadgeIds.toMutableSet()
        var addedPoints = 0

        if (!updatedBadges.contains("first_step")) {
            updatedBadges.add("first_step")
            addedPoints += 30
        }

        val updated = current.copy(
            name = name,
            livingArea = livingArea,
            bloodGroup = bloodGroup.ifBlank { "نامشخص" },
            emergencyContact = contact,
            hasCompletedOnboarding = true,
            totalPoints = current.totalPoints + addedPoints,
            unlockedBadgeIds = updatedBadges
        )
        saveUserProfile(updated)
    }

    fun skipOnboarding() {
        val current = _userProfile.value
        saveUserProfile(current.copy(hasCompletedOnboarding = true))
    }

    fun markLessonCompleted(topicId: String): Int {
        val current = _userProfile.value
        if (current.completedLessonIds.contains(topicId)) {
            return 0
        }

        val topic = learningTopics.find { it.id == topicId }
        val points = topic?.points ?: 50
        val updatedLessons = current.completedLessonIds + topicId
        val updatedBadges = current.unlockedBadgeIds.toMutableSet()

        if (!updatedBadges.contains("first_lesson")) {
            updatedBadges.add("first_lesson")
        }

        if (updatedLessons.size >= learningTopics.size) {
            updatedBadges.add("emergency_prepared")
        }

        var totalPts = current.totalPoints + points
        if (totalPts >= 400 && !updatedBadges.contains("grand_master")) {
            updatedBadges.add("grand_master")
            totalPts += 200
        }

        val updatedProfile = current.copy(
            totalPoints = totalPts,
            completedLessonIds = updatedLessons,
            unlockedBadgeIds = updatedBadges
        )
        saveUserProfile(updatedProfile)
        repoScope.launch {
            lessonDao.updateCompletionStatus(topicId, true)
        }
        return points
    }

    fun submitQuiz(quiz: Quiz, userAnswers: Map<Int, Int>): QuizSubmissionResult {
        var correctCount = 0
        quiz.questions.forEach { q ->
            if (userAnswers[q.id] == q.correctOptionIndex) {
                correctCount++
            }
        }

        val total = quiz.questions.size
        val scorePercent = if (total > 0) (correctCount * 100) / total else 0
        val isPassed = scorePercent >= 60

        val current = _userProfile.value
        val newlyEarnedBadges = mutableListOf<Badge>()
        val updatedBadges = current.unlockedBadgeIds.toMutableSet()
        var pointsToAdd = 0

        if (isPassed) {
            pointsToAdd += 50
        }

        if (!updatedBadges.contains("first_quiz")) {
            updatedBadges.add("first_quiz")
            allBadges.find { it.id == "first_quiz" }?.let { newlyEarnedBadges.add(it) }
            pointsToAdd += 50
        }

        if (scorePercent == 100 && !updatedBadges.contains("perfect_score")) {
            updatedBadges.add("perfect_score")
            allBadges.find { it.id == "perfect_score" }?.let { newlyEarnedBadges.add(it) }
            pointsToAdd += 100
        }

        if (quiz.topicId == "cpr_topic" && isPassed && !updatedBadges.contains("cpr_master")) {
            updatedBadges.add("cpr_master")
            allBadges.find { it.id == "cpr_master" }?.let { newlyEarnedBadges.add(it) }
            pointsToAdd += 80
        }

        if (quiz.topicId == "choking_topic" && isPassed && !updatedBadges.contains("choking_hero")) {
            updatedBadges.add("choking_hero")
            allBadges.find { it.id == "choking_hero" }?.let { newlyEarnedBadges.add(it) }
            pointsToAdd += 80
        }

        var newTotalPoints = current.totalPoints + pointsToAdd
        if (newTotalPoints >= 400 && !updatedBadges.contains("grand_master")) {
            updatedBadges.add("grand_master")
            allBadges.find { it.id == "grand_master" }?.let { newlyEarnedBadges.add(it) }
            newTotalPoints += 200
        }

        val updatedScores = current.quizScores.toMutableMap()
        val previousScore = updatedScores[quiz.id] ?: 0
        if (scorePercent > previousScore) {
            updatedScores[quiz.id] = scorePercent
        }

        saveUserProfile(
            current.copy(
                totalPoints = newTotalPoints,
                unlockedBadgeIds = updatedBadges,
                quizScores = updatedScores
            )
        )

        val attemptUuid = "att_${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        val answersJsonObj = JSONObject().apply {
            userAnswers.forEach { (k, v) -> put(k.toString(), v) }
        }.toString()
        repoScope.launch {
            examAttemptDao.upsertAttempt(
                ExamAttemptEntity(
                    id = attemptUuid,
                    examId = quiz.id,
                    examTitle = quiz.title,
                    userNationalCode = current.nationalCode,
                    scorePercentage = scorePercent,
                    correctCount = correctCount,
                    totalCount = total,
                    passed = isPassed,
                    answersJson = answersJsonObj,
                    takenOnPlatform = "ANDROID",
                    completedAt = now,
                    uuid = attemptUuid,
                    syncStatus = SyncStatus.PENDING,
                    operationType = SyncOperation.INSERT,
                    lastModified = now
                )
            )
            if (isNetworkAvailable() && tokenStorage.hasSession()) {
                try {
                    val strAnswers = userAnswers.mapKeys { it.key.toString() }
                    val resp = MtDevApiClient.apiService.submitQuizAttempt(
                        quiz.id,
                        QuizSubmitRequestDto(
                            attemptUuid = attemptUuid,
                            answers = strAnswers,
                            platform = "ANDROID",
                            completedAt = now
                        )
                    )
                    if (resp.isSuccessful && resp.body() != null) {
                        examAttemptDao.markSynced(attemptUuid, resp.body()!!.id, resp.body()!!.version)
                    }
                } catch (_: Exception) {}
            }
            SyncWorker.enqueueImmediateSync(context)
        }

        return QuizSubmissionResult(
            quizId = quiz.id,
            totalQuestions = total,
            correctAnswers = correctCount,
            wrongAnswers = total - correctCount,
            scorePercentage = scorePercent,
            pointsEarned = pointsToAdd,
            isPassed = isPassed,
            newBadges = newlyEarnedBadges,
            userSelectedAnswers = userAnswers
        )
    }

    fun recordQuickQuizResult(topicTitle: String, correctCount: Int, totalCount: Int): Int {
        val current = _userProfile.value
        val scorePercent = if (totalCount > 0) (correctCount * 100) / totalCount else 0
        val quizKey = when {
            topicTitle.contains("احیا") -> "quick_cpr"
            topicTitle.contains("خفگی") -> "quick_choking"
            topicTitle.contains("سوختگی") -> "quick_burns"
            topicTitle.contains("خونریزی") -> "quick_bleeding"
            else -> "quick_${topicTitle.hashCode()}"
        }

        val updatedScores = current.quizScores.toMutableMap()
        val previousScore = updatedScores[quizKey] ?: -1
        if (scorePercent >= previousScore) {
            updatedScores[quizKey] = scorePercent
        }

        val earnedPoints = when {
            previousScore < 60 && scorePercent >= 60 -> 25
            previousScore < 0 -> 10
            else -> 0
        }

        val updatedBadges = current.unlockedBadgeIds.toMutableSet()
        if (!updatedBadges.contains("first_quiz")) {
            updatedBadges.add("first_quiz")
        }

        saveUserProfile(
            current.copy(
                totalPoints = current.totalPoints + earnedPoints,
                unlockedBadgeIds = updatedBadges,
                quizScores = updatedScores
            )
        )

        val attemptUuid = "att_quick_${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        repoScope.launch {
            examAttemptDao.upsertAttempt(
                ExamAttemptEntity(
                    id = attemptUuid,
                    examId = quizKey,
                    examTitle = topicTitle,
                    userNationalCode = current.nationalCode,
                    scorePercentage = scorePercent,
                    correctCount = correctCount,
                    totalCount = totalCount,
                    passed = scorePercent >= 60,
                    answersJson = "{}",
                    takenOnPlatform = "ANDROID",
                    completedAt = now,
                    uuid = attemptUuid,
                    syncStatus = SyncStatus.PENDING,
                    operationType = SyncOperation.INSERT,
                    lastModified = now
                )
            )
            SyncWorker.enqueueImmediateSync(context)
        }
        return earnedPoints
    }

    fun submitRating(stars: Int, comment: String): Int {
        val current = _userProfile.value
        val bonus = 25
        saveUserProfile(current.copy(totalPoints = current.totalPoints + bonus))
        return bonus
    }
}
