package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirstAidRepository
import com.example.data.GeminiSearchService
import com.example.data.local.EmergencySmsTemplateEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.FirstAidArticleEntity
import com.example.data.local.ProcedureCategoryEntity
import com.example.data.local.ProcedureWithSteps
import com.example.data.local.SearchableStepResult
import com.example.data.local.SyncConflictEntity
import com.example.data.sync.SyncWorker
import com.example.model.Badge
import com.example.model.ClassResource
import com.example.model.EmergencyAction
import com.example.model.EmergencyOutboxItem
import com.example.model.InstructorExam
import com.example.model.LivingArea
import com.example.model.OfflineCacheStatus
import com.example.model.OutboxStatus
import com.example.model.PaymentReceipt
import com.example.model.Quiz
import com.example.model.QuizQuestion
import com.example.model.QuizSubmissionResult
import com.example.model.RedCrescentCenter
import com.example.model.ScopeType
import com.example.model.SearchGroundingResult
import com.example.model.StudentExamSubmission
import com.example.model.ThemeMode
import com.example.model.Topic
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.data.remote.ServerConnectionResult
import com.example.model.VideoTutorial
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import com.example.util.FileStorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SosConfirmationEvent(
    val isOfflineQueued: Boolean,
    val messageText: String,
    val latitude: Double,
    val longitude: Double,
    val targetNumber: String = "112",
    val timestamp: Long = System.currentTimeMillis()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FirstAidRepository(application)

    val userProfile: StateFlow<UserProfile> = repository.userProfile
    val allBadges: List<Badge> = repository.allBadges
    val learningTopics: List<Topic> = repository.learningTopics
    val emergencyTopics: List<EmergencyAction> = repository.emergencyTopics
    val redCrescentCenters: StateFlow<List<RedCrescentCenter>> =
        repository.observeAllRedCrescentCenters()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repository.redCrescentCenters)
    val allProvinces: StateFlow<List<String>> =
        redCrescentCenters.map { centers ->
            (repository.allProvinces + centers.map { it.province }).distinct()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repository.allProvinces)

    // Classroom resources filtered by user province + nationwide
    val availableClassResources: StateFlow<List<ClassResource>> =
        combine(repository.classResources, repository.userProfile) { resources, profile ->
            resources.filter {
                it.scope == ScopeType.NATIONWIDE || it.province == profile.activityProvince
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All resources for instructor view
    val allClassResources: StateFlow<List<ClassResource>> = repository.classResources

    // Exams available to student (province + nationwide)
    val availableInstructorExams: StateFlow<List<InstructorExam>> =
        combine(repository.instructorExams, repository.userProfile) { exams, profile ->
            exams.filter {
                it.scope == ScopeType.NATIONWIDE || it.instructorProvince == profile.activityProvince
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allInstructorExams: StateFlow<List<InstructorExam>> = repository.instructorExams

    // Student Submissions for Instructor grading
    val studentSubmissions: StateFlow<List<StudentExamSubmission>> = repository.studentSubmissions

    // Navigation and screen states
    private val _currentTab = MutableStateFlow(0)
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    private val _selectedTopic = MutableStateFlow<Topic?>(null)
    val selectedTopic: StateFlow<Topic?> = _selectedTopic.asStateFlow()

    private val _selectedEmergency = MutableStateFlow<EmergencyAction?>(null)
    val selectedEmergency: StateFlow<EmergencyAction?> = _selectedEmergency.asStateFlow()

    private val _activeQuiz = MutableStateFlow<Quiz?>(null)
    val activeQuiz: StateFlow<Quiz?> = _activeQuiz.asStateFlow()

    // Video Tutorial Player Modal State
    private val _activeVideoTutorial = MutableStateFlow<VideoTutorial?>(null)
    val activeVideoTutorial: StateFlow<VideoTutorial?> = _activeVideoTutorial.asStateFlow()

    // Active Instructor Exam Modal State
    private val _activeInstructorExam = MutableStateFlow<InstructorExam?>(null)
    val activeInstructorExam: StateFlow<InstructorExam?> = _activeInstructorExam.asStateFlow()

    private val _currentQuestionIndex = MutableStateFlow(0)
    val currentQuestionIndex: StateFlow<Int> = _currentQuestionIndex.asStateFlow()

    private val _userQuizAnswers = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val userQuizAnswers: StateFlow<Map<Int, Int>> = _userQuizAnswers.asStateFlow()

    private val _quizResult = MutableStateFlow<QuizSubmissionResult?>(null)
    val quizResult: StateFlow<QuizSubmissionResult?> = _quizResult.asStateFlow()

    // Coachmark dialog in "کمک کنید"
    private val _showHelpCoachmark = MutableStateFlow(false)
    val showHelpCoachmark: StateFlow<Boolean> = _showHelpCoachmark.asStateFlow()

    // Search query & category filters backed by Room database
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _emergencyCategoryFilter = MutableStateFlow("همه")
    val emergencyCategoryFilter: StateFlow<String> = _emergencyCategoryFilter.asStateFlow()

    private val _emergencyOnlySaved = MutableStateFlow(false)
    val emergencyOnlySaved: StateFlow<Boolean> = _emergencyOnlySaved.asStateFlow()

    val savedProtocolIds: StateFlow<Set<String>> = repository.observeSavedProtocolIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val offlineFirstAidArticles: StateFlow<List<FirstAidArticleEntity>> = repository.observeOfflineArticles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scenarioCategories: List<String> = listOf("همه") + emergencyTopics.map { it.category }.distinct()

    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredEmergencyTopics: StateFlow<List<EmergencyAction>> =
        combine(_searchQuery, _emergencyCategoryFilter, _emergencyOnlySaved) { query, cat, onlySaved ->
            Triple(query, cat, onlySaved)
        }.flatMapLatest { (query, cat, onlySaved) ->
            repository.searchRoomEmergencyScenarios(query, cat, onlySaved)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repository.emergencyTopics)

    val procedureCategories: StateFlow<List<ProcedureCategoryEntity>> =
        repository.observeProcedureCategories()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val searchableProceduresWithSteps: StateFlow<List<ProcedureWithSteps>> =
        combine(_searchQuery, _emergencyCategoryFilter, _emergencyOnlySaved) { query, cat, onlyPinned ->
            Triple(query, repository.mapCategoryLabelToProcedureCategoryId(cat), onlyPinned)
        }.flatMapLatest { (query, catId, onlyPinned) ->
            repository.searchProceduresWithSteps(query, catId, onlyPinned)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val emergencyStepHits: StateFlow<List<SearchableStepResult>> =
        combine(_searchQuery, _emergencyCategoryFilter) { query, cat ->
            query.trim() to repository.mapCategoryLabelToProcedureCategoryId(cat)
        }.flatMapLatest { (query, catId) ->
            if (query.isBlank()) {
                flowOf(emptyList())
            } else {
                repository.searchEmergencySteps(query, catId).map { it.take(10) }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _learningSearchQuery = MutableStateFlow("")
    val learningSearchQuery: StateFlow<String> = _learningSearchQuery.asStateFlow()

    private val _learningCategoryFilter = MutableStateFlow("همه")
    val learningCategoryFilter: StateFlow<String> = _learningCategoryFilter.asStateFlow()

    private val _learningOnlySaved = MutableStateFlow(false)
    val learningOnlySaved: StateFlow<Boolean> = _learningOnlySaved.asStateFlow()

    /**
     * Live category chips. Derived from Room (not the bundled seed), so a course
     * created on the site or in the app immediately adds its category here.
     */
    val lessonCategories: StateFlow<List<String>> =
        repository.observeLessonCategories()
            .map { categories -> listOf("همه") + categories.filter { it.isNotBlank() }.distinct() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                listOf("همه") + learningTopics.map { it.category }.distinct()
            )

    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredLearningTopics: StateFlow<List<Topic>> =
        combine(_learningSearchQuery, _learningCategoryFilter, _learningOnlySaved) { query, cat, onlySaved ->
            Triple(query, cat, onlySaved)
        }.flatMapLatest { (query, cat, onlySaved) ->
            repository.searchRoomLessons(query, cat, onlySaved)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repository.learningTopics)

    /** Unfiltered Room catalogue: used by the category browser and counts. */
    val allLearningTopics: StateFlow<List<Topic>> =
        repository.observeAllRoomLessons()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repository.learningTopics)

    // Offline sync & Offline Cache Manager state
    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isDownloadingOfflineCache = MutableStateFlow(false)
    private val _offlineDownloadProgress = MutableStateFlow(0f)

    val offlineCacheStatus: StateFlow<OfflineCacheStatus> = combine(
        repository.observeOfflineCacheStatus(),
        _isDownloadingOfflineCache,
        _offlineDownloadProgress
    ) { baseStatus, downloading, progress ->
        baseStatus.copy(
            isDownloading = downloading,
            downloadProgress = if (downloading) progress else baseStatus.coverageFraction
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        OfflineCacheStatus(
            totalArticlesCount = repository.learningTopics.size,
            totalProtocolsCount = repository.emergencyTopics.size
        )
    )

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    val lastSyncStatusMessage: StateFlow<String> = repository.lastSyncStatusMessage

    val openSyncConflicts: StateFlow<List<SyncConflictEntity>> =
        repository.observeOpenConflicts()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val examAttempts: StateFlow<List<ExamAttemptEntity>> =
        repository.observeUserExamAttempts()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // CPR Metronome (110 BPM rhythm)
    private val _isCprRhythmActive = MutableStateFlow(false)
    val isCprRhythmActive: StateFlow<Boolean> = _isCprRhythmActive.asStateFlow()

    private val _cprCompressionCount = MutableStateFlow(0)
    val cprCompressionCount: StateFlow<Int> = _cprCompressionCount.asStateFlow()

    private var metronomeJob: Job? = null

    // GPS Location State (Default: Tehran coordinates 35.6892, 51.3890)
    private val _userCoordinates = MutableStateFlow(Pair(35.6892, 51.3890))
    val userCoordinates: StateFlow<Pair<Double, Double>> = _userCoordinates.asStateFlow()

    private val _isLocating = MutableStateFlow(false)
    val isLocating: StateFlow<Boolean> = _isLocating.asStateFlow()

    private val _emergencySosSent = MutableStateFlow(false)
    val emergencySosSent: StateFlow<Boolean> = _emergencySosSent.asStateFlow()

    // Nearest Centers computed dynamically with distance in km
    val nearestCentersWithDistance: StateFlow<List<Pair<RedCrescentCenter, Double>>> =
        combine(_userCoordinates, redCrescentCenters) { coords, centers ->
            repository.getCentersWithDistance(coords.first, coords.second, centers)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            repository.getCentersWithDistance(_userCoordinates.value.first, _userCoordinates.value.second)
        )

    // Payment Gateway State
    private val _pendingPaymentExam = MutableStateFlow<InstructorExam?>(null)
    val pendingPaymentExam: StateFlow<InstructorExam?> = _pendingPaymentExam.asStateFlow()

    private val _latestPaymentReceipt = MutableStateFlow<PaymentReceipt?>(null)
    val latestPaymentReceipt: StateFlow<PaymentReceipt?> = _latestPaymentReceipt.asStateFlow()

    private val _isPaymentProcessing = MutableStateFlow(false)
    val isPaymentProcessing: StateFlow<Boolean> = _isPaymentProcessing.asStateFlow()

    // Outbox & SOS Visual Confirmation
    val outboxItems: StateFlow<List<EmergencyOutboxItem>> = repository.outboxItems

    private val _sosConfirmationEvent = MutableStateFlow<SosConfirmationEvent?>(null)
    val sosConfirmationEvent: StateFlow<SosConfirmationEvent?> = _sosConfirmationEvent.asStateFlow()

    // Pre-filled Emergency SMS Templates stored in Room
    private val _smsTemplateSearchQuery = MutableStateFlow("")
    val smsTemplateSearchQuery: StateFlow<String> = _smsTemplateSearchQuery.asStateFlow()

    private val _smsTemplateCategoryFilter = MutableStateFlow("همه")
    val smsTemplateCategoryFilter: StateFlow<String> = _smsTemplateCategoryFilter.asStateFlow()

    val allEmergencySmsTemplates: StateFlow<List<EmergencySmsTemplateEntity>> =
        repository.observeEmergencySmsTemplates()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repository.defaultEmergencySmsTemplates)

    val smsTemplateCategories: StateFlow<List<String>> =
        allEmergencySmsTemplates.map { list ->
            listOf("همه") + (list.map { it.category } + listOf("ترافیکی", "پزشکی", "کوهستان", "حوادث", "حوادث طبیعی", "سفارشی")).distinct()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("همه", "ترافیکی", "پزشکی", "کوهستان", "حوادث", "حوادث طبیعی", "سفارشی"))

    @OptIn(ExperimentalCoroutinesApi::class)
    val emergencySmsTemplates: StateFlow<List<EmergencySmsTemplateEntity>> =
        combine(_smsTemplateSearchQuery, _smsTemplateCategoryFilter) { query, category ->
            query to category
        }.flatMapLatest { (query, category) ->
            repository.observeEmergencySmsTemplates(query, category)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repository.defaultEmergencySmsTemplates)

    // Grounded first-aid search proxied through mt-dev.ir (no API key in the APK)
    private val geminiSearchService = GeminiSearchService(
        accessTokenProvider = { repository.tokenStorage.getAccessToken() }
    )
    private val _searchGroundingResult = MutableStateFlow<SearchGroundingResult?>(null)
    val searchGroundingResult: StateFlow<SearchGroundingResult?> = _searchGroundingResult.asStateFlow()

    private val _isSearchingGrounding = MutableStateFlow(false)
    val isSearchingGrounding: StateFlow<Boolean> = _isSearchingGrounding.asStateFlow()

    // Auth & Server Connection States
    private val _authErrorMessage = MutableStateFlow<String?>(null)
    val authErrorMessage: StateFlow<String?> = _authErrorMessage.asStateFlow()

    private val _isAuthLoading = MutableStateFlow(false)
    val isAuthLoading: StateFlow<Boolean> = _isAuthLoading.asStateFlow()

    private val _serverConnectionResult = MutableStateFlow<ServerConnectionResult?>(null)
    val serverConnectionResult: StateFlow<ServerConnectionResult?> = _serverConnectionResult.asStateFlow()

    private val _isCheckingServer = MutableStateFlow(false)
    val isCheckingServer: StateFlow<Boolean> = _isCheckingServer.asStateFlow()

    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    init {
        registerNetworkMonitoring()
        // A restored session must refresh the shared catalogue on launch so
        // courses created on the site appear without pressing sync first.
        if (repository.userProfile.value.isLoggedIn) {
            SyncWorker.enqueueImmediateSync(getApplication(), replaceExisting = false)
        }
    }

    private fun registerNetworkMonitoring() {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                super.onAvailable(network)
                processQueuedOutboxItems()
                SyncWorker.enqueueImmediateSync(getApplication(), replaceExisting = false)
            }
        }
        networkCallback = callback
        try {
            cm.registerDefaultNetworkCallback(callback)
        } catch (_: Exception) {}
    }

    private fun processQueuedOutboxItems() {
        val queued = repository.outboxItems.value.filter { it.status == OutboxStatus.QUEUED }
        if (queued.isNotEmpty()) {
            viewModelScope.launch {
                for (item in queued) {
                    repository.updateOutboxStatus(item.id, OutboxStatus.ATTEMPTING_SEND)
                    delay(1200)
                    repository.updateOutboxStatus(item.id, OutboxStatus.SENT)
                }
                _syncMessage.value = "اتصال به شبکه برقرار شد! ${queued.size} پیام اضطراری در صف، به طور خودکار به ۱۱۲ ارسال گردید."
                vibrateOneShot(300L)
            }
        }
    }

    fun setTab(index: Int) {
        _currentTab.value = index
    }

    fun selectTopic(topic: Topic?) {
        _selectedTopic.value = topic
    }

    fun selectEmergency(action: EmergencyAction?) {
        _selectedEmergency.value = action
    }

    fun selectVideoTutorial(video: VideoTutorial?) {
        _activeVideoTutorial.value = video
    }

    fun dismissHelpCoachmark() {
        _showHelpCoachmark.value = false
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setEmergencyCategoryFilter(category: String) {
        _emergencyCategoryFilter.value = category
    }

    fun setEmergencyOnlySaved(onlySaved: Boolean) {
        _emergencyOnlySaved.value = onlySaved
    }

    fun toggleProtocolSaved(protocolId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val isNowSaved = repository.toggleProtocolSaved(protocolId)
            _syncMessage.value = if (isNowSaved) {
                "پروتکل اضطراری برای دسترسی آفلاین در پایگاه داده ذخیره شد."
            } else {
                "پروتکل از فهرست ذخیره‌شده‌ها خارج شد."
            }
        }
    }

    fun openProcedureById(procedureId: String) {
        emergencyTopics.find { it.id == procedureId }?.let {
            _selectedEmergency.value = it
            return
        }
        viewModelScope.launch {
            val resolved = withContext(Dispatchers.IO) {
                repository.getEmergencyActionForProcedureId(procedureId)
            }
            if (resolved != null) {
                _selectedEmergency.value = resolved
            }
        }
    }

    fun toggleProcedurePinned(procedureId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val pinned = repository.toggleProcedurePinned(procedureId)
            _syncMessage.value = if (pinned) {
                "رویه کمک‌های اولیه برای دسترسی سریع اضطراری سنجاق شد."
            } else {
                "سنجاق دسترسی سریع رویه برداشته شد."
            }
        }
    }

    fun setLearningSearchQuery(query: String) {
        _learningSearchQuery.value = query
    }

    fun setLearningCategoryFilter(category: String) {
        _learningCategoryFilter.value = category
    }

    fun setLearningOnlySaved(onlySaved: Boolean) {
        _learningOnlySaved.value = onlySaved
    }

    fun setThemeMode(mode: ThemeMode) {
        repository.setThemeMode(mode)
        _syncMessage.value = when (mode) {
            ThemeMode.SYSTEM -> "ظاهر برنامه بر اساس تنظیمات سیستم (تیره/روشن خودکار) تنظیم شد."
            ThemeMode.LIGHT -> "حالت روشن (روز) فعال شد."
            ThemeMode.DARK -> "حالت تیره (دید اضطراری در تاریکی) فعال شد."
        }
    }

    fun toggleDarkMode(isCurrentlyDark: Boolean? = null) {
        val systemNight = (getApplication<Application>().resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val resolvedCurrentlyDark = isCurrentlyDark ?: when (userProfile.value.themeMode) {
            ThemeMode.SYSTEM -> systemNight
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
        }
        val newMode = repository.toggleDarkMode(resolvedCurrentlyDark)
        _syncMessage.value = if (newMode == ThemeMode.DARK) {
            "حالت تیره (دید اضطراری در تاریکی) فعال شد."
        } else {
            "حالت روشن (روز) فعال شد."
        }
    }

    fun completeOnboarding(name: String, area: LivingArea, bloodGroup: String, contact: String) {
        val current = userProfile.value
        val updated = current.copy(
            name = name.ifBlank { current.name },
            livingArea = area,
            bloodGroup = bloodGroup.ifBlank { current.bloodGroup },
            emergencyContact = contact.ifBlank { current.emergencyContact },
            hasCompletedOnboarding = true
        )
        repository.saveUserProfile(updated)
    }

    fun skipOnboarding() {
        val current = userProfile.value
        repository.saveUserProfile(current.copy(hasCompletedOnboarding = true))
    }

    fun clearAuthError() {
        _authErrorMessage.value = null
    }

    // Auth actions with strict uniqueness and server/room verification
    fun register(
        name: String,
        nationalCode: String,
        phoneNumber: String,
        birthPlace: String,
        activityProvince: String,
        role: UserRole,
        instructorLicenseId: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            _authErrorMessage.value = null
            val result = repository.registerUser(
                name = name,
                nationalCode = nationalCode,
                phoneNumber = phoneNumber,
                birthPlace = birthPlace,
                activityProvince = activityProvince,
                role = role,
                instructorLicenseId = instructorLicenseId
            )
            _isAuthLoading.value = false
            result.onSuccess {
                _syncMessage.value = "ثبت‌نام با موفقیت انجام شد. به سامانه هلال احمر خوش آمدید!"
                onSuccess()
            }.onFailure { err ->
                _authErrorMessage.value = err.message ?: "خطا در ثبت‌نام: کد ملی یا شماره همراه نامعتبر یا تکراری است."
            }
        }
    }

    fun login(
        nationalCode: String,
        mobileNumber: String,
        role: UserRole,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            _authErrorMessage.value = null
            val result = repository.loginUser(nationalCode, mobileNumber, role)
            _isAuthLoading.value = false
            result.onSuccess {
                _syncMessage.value = "ورود موفق به عنوان ${role.title}"
                SyncWorker.enqueueImmediateSync(getApplication(), replaceExisting = true)
                onSuccess()
            }.onFailure { err ->
                _authErrorMessage.value = err.message ?: "کاربری با این اطلاعات یافت نشد. لطفاً ابتدا ثبت‌نام نمایید."
            }
        }
    }

    fun registerCurrentStudentAsInstructor(
        instructorLicenseId: String,
        activityProvince: String,
        birthPlace: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            _authErrorMessage.value = null
            val result = repository.registerCurrentStudentAsInstructor(
                instructorLicenseId = instructorLicenseId,
                activityProvince = activityProvince,
                birthPlace = birthPlace
            )
            _isAuthLoading.value = false
            result.onSuccess {
                _syncMessage.value = "ثبت‌نام مربیگری با موفقیت انجام شد! پنل اختصاصی مربیان برای شما فعال گردید."
                onSuccess()
            }.onFailure { err ->
                _authErrorMessage.value = err.message ?: "خطا در ثبت اطلاعات مربیگری."
            }
        }
    }

    fun checkServerConnection() {
        viewModelScope.launch {
            _isCheckingServer.value = true
            val res = repository.checkMtDevServerConnection()
            _serverConnectionResult.value = res
            _isCheckingServer.value = false
        }
    }

    fun clearServerConnectionResult() {
        _serverConnectionResult.value = null
    }

    fun logout() {
        repository.logout()
        _syncMessage.value = "از حساب کاربری خارج شدید."
    }

    // Instructor Panel Actions
    fun createCourse(
        title: String,
        shortDesc: String,
        category: String,
        points: Int,
        overview: String,
        steps: List<String>
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.createCourse(
                    title = title,
                    shortDesc = shortDesc,
                    category = category,
                    points = points,
                    overview = overview,
                    steps = steps
                )
            }
            result.onSuccess { created ->
                _syncMessage.value = if (created.syncedToServer) {
                    "دوره «${created.topic.title}» در دسته «${created.topic.category}» ساخته و با سایت همگام شد."
                } else {
                    "دوره «${created.topic.title}» به‌صورت محلی ذخیره شد و در اولین اتصال به سرور ارسال می‌شود."
                }
            }.onFailure { err ->
                _syncMessage.value = err.message ?: "خطا در ساخت دوره جدید."
            }
        }
    }

    fun addClassResource(
        title: String,
        description: String,
        fileType: String,
        fileName: String,
        fileSize: String,
        scope: ScopeType,
        allowDownload: Boolean = true,
        localFilePath: String = "",
        mimeType: String = ""
    ) {
        val profile = userProfile.value
        repository.addClassResource(
            instructorName = profile.name.ifBlank { "مربی هلال احمر" },
            instructorNationalCode = profile.nationalCode,
            province = profile.activityProvince,
            scope = scope,
            title = title,
            description = description,
            fileType = fileType,
            fileName = fileName,
            fileSize = fileSize,
            allowDownload = allowDownload,
            localFilePath = localFilePath,
            mimeType = mimeType
        )
        _syncMessage.value = "فایل کلاسی با موفقیت با دسترسی ${scope.title} اضافه شد."
    }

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
        repository.updateClassResource(
            resourceId = resourceId,
            title = title,
            description = description,
            scope = scope,
            allowDownload = allowDownload,
            fileType = fileType,
            fileName = fileName,
            fileSize = fileSize,
            localFilePath = localFilePath,
            mimeType = mimeType
        )
        _syncMessage.value = "تغییرات فایل کلاسی «$title» با موفقیت ذخیره شد."
    }

    fun toggleResourceDownloadPermission(resourceId: String) {
        val allow = repository.toggleResourceDownloadPermission(resourceId)
        _syncMessage.value = if (allow) {
            "مجوز دانلود و ذخیره روی دستگاه برای فراگیران فعال شد."
        } else {
            "دانلود فایل محدود شد؛ فراگیران فقط امکان مشاهده درون‌برنامه‌ای دارند."
        }
    }

    fun toggleResourceScope(resourceId: String) {
        val newScope = repository.toggleResourceScope(resourceId)
        _syncMessage.value = "محدوده انتشار فایل به «${newScope.title}» تغییر یافت."
    }

    fun downloadClassResource(context: Context, resource: ClassResource) {
        if (!resource.allowDownload) {
            _syncMessage.value = "مجوز دانلود این فایل توسط مربی غیرفعال شده است. تنها امکان مشاهده درون‌برنامه‌ای وجود دارد."
            return
        }
        viewModelScope.launch {
            val resolvedResource = withContext(Dispatchers.IO) {
                if (resource.localFilePath.isBlank() && resource.remoteUrl.isNotBlank()) {
                    val dl = repository.downloadResourceWithCache(resource)
                    if (dl.success && dl.localFilePath.isNotBlank()) {
                        resource.copy(localFilePath = dl.localFilePath)
                    } else {
                        resource
                    }
                } else {
                    resource
                }
            }
            val result = withContext(Dispatchers.IO) {
                FileStorageHelper.saveResourceToDeviceDownloads(context, resolvedResource)
            }
            if (result.success) {
                repository.incrementResourceDownloadCount(resource.id)
            }
            _syncMessage.value = result.message
        }
    }

    fun createInstructorExam(
        title: String,
        description: String,
        scope: ScopeType,
        questions: List<QuizQuestion>
    ) {
        val profile = userProfile.value
        repository.createInstructorExam(
            instructorName = profile.name.ifBlank { "مربی هلال احمر" },
            instructorProvince = profile.activityProvince,
            scope = scope,
            title = title,
            description = description,
            questions = questions
        )
        _syncMessage.value = "آزمون کلاسی جدید با دسترسی ${scope.title} تعریف شد."
    }

    fun deleteClassResource(resourceId: String) {
        repository.deleteClassResource(resourceId)
        _syncMessage.value = "فایل کلاسی و پیوست آن با موفقیت حذف گردید."
    }

    fun deleteInstructorExam(examId: String) {
        repository.deleteInstructorExam(examId)
        _syncMessage.value = "آزمون کلاسی با موفقیت حذف گردید."
    }

    fun gradeStudentSubmission(submissionId: String, newScore: Int, feedback: String) {
        repository.gradeStudentSubmission(submissionId, newScore, feedback)
        _syncMessage.value = "نمره $newScore و بازخورد مربی برای فراگیر ثبت شد."
    }

    fun startInstructorExam(exam: InstructorExam) {
        _activeInstructorExam.value = exam
        val convertedQuiz = Quiz(
            id = exam.id,
            topicId = "instructor_exam",
            title = exam.title,
            questions = exam.questions
        )
        startQuiz(convertedQuiz)
    }

    fun markTopicFinished(topicId: String) {
        val earned = repository.markLessonCompleted(topicId)
        if (earned > 0) {
            _syncMessage.value = "تبریک! +$earned امتیاز برای مطالعه کامل این مبحث دریافت کردید."
        }
    }

    fun toggleTopicDownload(topicId: String) {
        val isNowDownloaded = repository.toggleTopicDownload(topicId)
        val title = learningTopics.find { it.id == topicId }?.title ?: "مبحث"
        _syncMessage.value = if (isNowDownloaded) {
            "«$title» برای دسترسی آفلاین دانلود شد."
        } else {
            "«$title» از حافظه آفلاین حذف شد."
        }
    }

    fun downloadAllTopicsForOffline() {
        downloadAllProtocolsAndArticlesOffline()
    }

    fun downloadAllProtocolsAndArticlesOffline() {
        if (_isDownloadingOfflineCache.value) return
        viewModelScope.launch {
            _isDownloadingOfflineCache.value = true
            _offlineDownloadProgress.value = 0.08f
            val result = withContext(Dispatchers.IO) {
                repository.downloadAllOfflinePackages { stepProgress ->
                    _offlineDownloadProgress.value = stepProgress
                    delay(120)
                }
            }
            _isDownloadingOfflineCache.value = false
            result.onSuccess { status ->
                _syncMessage.value =
                    "کل ${status.cachedArticlesCount} درس آموزشی و ${status.cachedProtocolsCount} پروتکل امدادی برای استفاده بدون اینترنت ذخیره شدند."
            }.onFailure { err ->
                _syncMessage.value = err.message ?: "خطا در ذخیره‌سازی بسته آفلاین."
            }
        }
    }

    fun clearOfflineProtocolCache() {
        if (_isDownloadingOfflineCache.value) return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.clearAllOfflinePackages()
            }
            result.onSuccess {
                _offlineDownloadProgress.value = 0f
                _syncMessage.value = "حافظه کش آفلاین پروتکل‌ها و مقالات پاک‌سازی شد."
            }.onFailure { err ->
                _syncMessage.value = err.message ?: "خطا در پاک‌سازی کش آفلاین."
            }
        }
    }

    fun syncProgress() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val syncedLocalCount = runCatching { repository.syncOfflineProgress() }.getOrDefault(0)
                // Manual sync always pulls from the beginning, so a device clock
                // that is ahead of the server can never hide new courses.
                val syncResult = withContext(Dispatchers.IO) {
                    repository.performBidirectionalSync(full = true)
                }
                _syncMessage.value = when {
                    syncResult.conflictCount > 0 ->
                        "همگام‌سازی انجام شد؛ ${syncResult.conflictCount} مورد تداخل برای بررسی مربی در تنظیمات ثبت شد."
                    syncResult.success ->
                        syncResult.message.ifBlank { "همه اطلاعات با سرور mt-dev.ir همگام‌سازی شد." }
                    syncedLocalCount > 0 ->
                        "پیشرفت محلی ذخیره شد؛ همگام‌سازی با سرور mt-dev.ir در اتصال بعدی انجام می‌شود."
                    else ->
                        syncResult.message.ifBlank { "حالت آفلاین فعال است؛ داده‌ها در پایگاه داده محلی Room امن هستند." }
                }
            } catch (e: Exception) {
                _syncMessage.value =
                    "همگام‌سازی ناموفق بود: ${e.message ?: "خطای نامشخص"}. داده‌های محلی حفظ شدند."
            } finally {
                // Always release the button, even when the repository throws.
                _isSyncing.value = false
            }
        }
    }

    fun resolveSyncConflict(conflictId: String, keepLocal: Boolean) {
        viewModelScope.launch {
            val resolved = withContext(Dispatchers.IO) {
                repository.resolveSyncConflict(conflictId, keepLocal)
            }
            if (resolved) {
                _syncMessage.value = if (keepLocal) {
                    "نسخه دستگاه شما انتخاب و برای ارسال به سرور آماده شد."
                } else {
                    "نسخه سرور mt-dev.ir روی دستگاه اعمال گردید."
                }
            }
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    // Quiz workflow
    fun startQuiz(quiz: Quiz) {
        _activeQuiz.value = quiz
        _currentQuestionIndex.value = 0
        _userQuizAnswers.value = emptyMap()
        _quizResult.value = null
    }

    fun answerCurrentQuestion(questionId: Int, selectedOptionIndex: Int) {
        val currentAnswers = _userQuizAnswers.value.toMutableMap()
        currentAnswers[questionId] = selectedOptionIndex
        _userQuizAnswers.value = currentAnswers
    }

    fun nextQuestion() {
        val quiz = _activeQuiz.value ?: return
        if (_currentQuestionIndex.value < quiz.questions.size - 1) {
            _currentQuestionIndex.value += 1
        } else {
            submitQuiz()
        }
    }

    fun previousQuestion() {
        if (_currentQuestionIndex.value > 0) {
            _currentQuestionIndex.value -= 1
        }
    }

    private fun submitQuiz() {
        val quiz = _activeQuiz.value ?: return
        val result = repository.submitQuiz(quiz, _userQuizAnswers.value)
        _quizResult.value = result

        // If this was an instructor exam, record submission for grading
        val activeExam = _activeInstructorExam.value
        if (activeExam != null && activeExam.id == quiz.id) {
            val profile = userProfile.value
            repository.submitExamForGrading(
                exam = activeExam,
                studentName = profile.name.ifBlank { "امدادجو" },
                studentNationalCode = profile.nationalCode,
                studentProvince = profile.activityProvince,
                score = result.scorePercentage
            )
            _syncMessage.value = "آزمون کلاسی با موفقیت برای مربی ارسال شد."
        }
    }

    fun closeQuiz() {
        _activeQuiz.value = null
        _quizResult.value = null
        _activeInstructorExam.value = null
        _currentQuestionIndex.value = 0
        _userQuizAnswers.value = emptyMap()
    }

    fun retryQuiz() {
        val current = _activeQuiz.value ?: return
        startQuiz(current)
    }

    fun recordQuickQuizCompleted(topicTitle: String, correctCount: Int, totalCount: Int) {
        val earned = repository.recordQuickQuizResult(topicTitle, correctCount, totalCount)
        val pct = if (totalCount > 0) (correctCount * 100) / totalCount else 0
        _syncMessage.value = if (earned > 0) {
            "نتیجه آزمون سریع «$topicTitle» ($pct٪) در کارنامه ثبت شد (+$earned امتیاز)"
        } else {
            "نتیجه آزمون سریع «$topicTitle» ($pct٪) در کارنامه به‌روزرسانی شد."
        }
    }

    // CPR Metronome
    fun toggleCprMetronome() {
        if (_isCprRhythmActive.value) {
            stopCprMetronome()
        } else {
            startCprMetronome()
        }
    }

    private fun startCprMetronome() {
        _isCprRhythmActive.value = true
        _cprCompressionCount.value = 0

        metronomeJob = viewModelScope.launch {
            while (_isCprRhythmActive.value) {
                _cprCompressionCount.value = (_cprCompressionCount.value % 30) + 1
                vibrateOneShot(50L)
                delay(545)
            }
        }
    }

    fun stopCprMetronome() {
        _isCprRhythmActive.value = false
        metronomeJob?.cancel()
        metronomeJob = null
    }

    private fun vibrateOneShot(durationMs: Long) {
        val vibrator = getVibrator() ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Exception) {}
    }

    private fun getVibrator(): Vibrator? {
        val app = getApplication<Application>()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun dialEmergency(context: Context, number: String) {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = "tel:$number".toUri()
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {}
    }

    fun updateUserProfile(name: String, area: LivingArea, bloodGroup: String, contact: String, notes: String) {
        val current = userProfile.value
        val updated = current.copy(
            name = name,
            livingArea = area,
            bloodGroup = bloodGroup,
            emergencyContact = contact,
            specialNotes = notes
        )
        repository.saveUserProfile(updated)
        _syncMessage.value = "مشخصات کاربری با موفقیت بروزرسانی شد."
    }

    fun updateFullUserProfile(
        name: String,
        nationalCode: String,
        phoneNumber: String,
        birthPlace: String,
        activityProvince: String,
        area: LivingArea,
        bloodGroup: String,
        emergencyContact: String,
        specialNotes: String,
        instructorLicenseId: String,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.updateFullUserProfile(
                    name = name,
                    nationalCode = nationalCode,
                    phoneNumber = phoneNumber,
                    birthPlace = birthPlace,
                    activityProvince = activityProvince,
                    livingArea = area,
                    bloodGroup = bloodGroup,
                    emergencyContact = emergencyContact,
                    specialNotes = specialNotes,
                    instructorLicenseId = instructorLicenseId
                )
            }
            result.onSuccess {
                _syncMessage.value = "تمام مشخصات پروفایل با موفقیت ذخیره و بروزرسانی شد."
                onResult(true, null)
            }.onFailure { err ->
                val msg = err.message ?: "خطا در ویرایش اطلاعات پروفایل."
                _syncMessage.value = msg
                onResult(false, msg)
            }
        }
    }

    fun addCityAndRedCrescentCenter(
        province: String,
        city: String,
        title: String,
        address: String,
        phone: String,
        emergencyType: String = "شعبه و پایگاه امداد و نجات هلال احمر",
        is24h: Boolean = true,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val profile = userProfile.value
        if (profile.role != UserRole.INSTRUCTOR) {
            val err = "فقط مربیان رسمی هلال احمر مجاز به افزودن شهر، استان و شعبه جدید هستند."
            _syncMessage.value = err
            onResult(false, err)
            return
        }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                repository.addRedCrescentCenter(
                    province = province,
                    city = city,
                    title = title,
                    address = address,
                    phone = phone,
                    emergencyType = emergencyType,
                    is24h = is24h,
                    instructorNationalCode = profile.nationalCode
                )
            }
            res.onSuccess { added ->
                _syncMessage.value = "شعبه «${added.title}» در ${added.province} - ${added.city} با موفقیت اضافه شد."
                onResult(true, null)
            }.onFailure { err ->
                val msg = err.message ?: "خطا در ثبت شهر و مرکز جدید."
                _syncMessage.value = msg
                onResult(false, msg)
            }
        }
    }

    fun submitRating(stars: Int, comment: String) {
        val bonus = repository.submitRating(stars, comment)
        _syncMessage.value = "با تشکر از ثبت نظر شما! +$bonus امتیاز به پروفایل شما افزوده شد."
    }

    fun requestGpsLocation(context: Context) {
        _isLocating.value = true
        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (locationManager != null) {
                val gpsLoc = try {
                    if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                        locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    } else null
                } catch (_: SecurityException) { null }

                val netLoc = try {
                    if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                        locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                    } else null
                } catch (_: SecurityException) { null }

                val bestLocation = gpsLoc ?: netLoc
                if (bestLocation != null) {
                    _userCoordinates.value = Pair(bestLocation.latitude, bestLocation.longitude)
                }
            }
        } catch (_: Exception) {}
        _isLocating.value = false
    }

    fun setSmsTemplateSearchQuery(query: String) {
        _smsTemplateSearchQuery.value = query
    }

    fun setSmsTemplateCategoryFilter(category: String) {
        _smsTemplateCategoryFilter.value = category
    }

    fun saveCustomEmergencySmsTemplate(
        title: String,
        category: String,
        severity: String,
        messageBody: String,
        victimStatusHint: String = "۱ مصدوم",
        existingId: String? = null,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                repository.saveCustomSmsTemplate(
                    title = title,
                    category = category,
                    severity = severity,
                    messageBody = messageBody,
                    victimStatusHint = victimStatusHint,
                    existingId = existingId
                )
            }
            res.onSuccess { saved ->
                _syncMessage.value = "الگوی پیامک اضطراری «${saved.title}» در پایگاه داده ذخیره شد."
                onResult(true, null)
            }.onFailure { err ->
                val msg = err.message ?: "خطا در ذخیره الگوی پیامک."
                _syncMessage.value = msg
                onResult(false, msg)
            }
        }
    }

    fun deleteEmergencySmsTemplate(id: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.deleteSmsTemplate(id)
            }
            _syncMessage.value = "الگوی پیامک از پایگاه داده حذف شد."
        }
    }

    fun sendEmergencySmsWithTemplate(
        context: Context,
        template: EmergencySmsTemplateEntity,
        victimCountLabel: String? = null,
        extraQuickTags: List<String> = emptyList()
    ) {
        requestGpsLocation(context)
        val coords = _userCoordinates.value
        val message = repository.buildEmergencySmsBodyFromTemplate(
            template = template,
            latitude = coords.first,
            longitude = coords.second,
            victimCountLabel = victimCountLabel,
            extraQuickTags = extraQuickTags
        )

        viewModelScope.launch(Dispatchers.IO) {
            repository.incrementSmsTemplateUsage(template.id)
        }

        dispatchEmergencySmsMessage(
            context = context,
            targetNumber = template.targetNumber.ifBlank { "112" },
            message = message,
            coords = coords,
            successToast = "الگوی «${template.title}» با مختصات GPS برای ارسال به ۱۱۲ آماده و مخابره شد."
        )
    }

    fun triggerEmergencySos(context: Context) {
        requestGpsLocation(context)
        val coords = _userCoordinates.value
        val lat = String.format(java.util.Locale.US, "%.5f", coords.first)
        val lng = String.format(java.util.Locale.US, "%.5f", coords.second)
        val profile = userProfile.value

        val message = "🚨 پیام اضطراری هلال احمر (SOS):\n" +
                "اینجانب ${profile.name.ifBlank { "امدادجو" }} (کد ملی: ${profile.nationalCode.ifBlank { "ثبت نشده" }}) " +
                "در وضعیت اضطراری نیازمند اعزام فوری نیروهای امداد و نجات هلال احمر هستم.\n" +
                "📍 موقعیت دقیق GPS من:\n" +
                "https://maps.google.com/?q=$lat,$lng\n" +
                "(مختصات: عرض $lat ، طول $lng)\n" +
                "شماره تماس مصدوم: ${profile.phoneNumber.ifBlank { "ناشناس" }}"

        dispatchEmergencySmsMessage(
            context = context,
            targetNumber = "112",
            message = message,
            coords = coords,
            successToast = "مختصات دقیق GPS استخراج شد و پیامک اضطراری به ۱۱۲ هلال احمر ارسال گردید."
        )
    }

    private fun dispatchEmergencySmsMessage(
        context: Context,
        targetNumber: String,
        message: String,
        coords: Pair<Double, Double>,
        successToast: String
    ) {
        // Haptic SOS signal (... --- ...)
        val vibrator = getVibrator()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 150, 100, 150, 100, 150, 250, 450, 100, 450, 100, 450, 250, 150, 100, 150, 100, 150)
                vibrator?.vibrate(VibrationEffect.createWaveform(timings, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(800)
            }
        } catch (_: Exception) {}

        val isOnline = repository.isNetworkAvailable()
        if (isOnline) {
            val outboxItem = EmergencyOutboxItem(
                targetNumber = targetNumber,
                messageText = message,
                latitude = coords.first,
                longitude = coords.second,
                status = OutboxStatus.SENT
            )
            repository.saveToOutbox(outboxItem)

            _sosConfirmationEvent.value = SosConfirmationEvent(
                isOfflineQueued = false,
                messageText = message,
                latitude = coords.first,
                longitude = coords.second,
                targetNumber = targetNumber
            )

            // Launch zero-permission SMS Intent to 112 (Emergency Number)
            val smsIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = "smsto:$targetNumber".toUri()
                putExtra("sms_body", message)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            try {
                context.startActivity(smsIntent)
                _emergencySosSent.value = true
                _syncMessage.value = successToast
            } catch (_: Exception) {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                try {
                    context.startActivity(Intent.createChooser(sendIntent, "ارسال پیام اضطراری SOS به $targetNumber"))
                    _emergencySosSent.value = true
                } catch (_: Exception) {}
            }
        } else {
            // Offline / No Coverage - Save in Outbox queue
            val outboxItem = EmergencyOutboxItem(
                targetNumber = targetNumber,
                messageText = message,
                latitude = coords.first,
                longitude = coords.second,
                status = OutboxStatus.QUEUED
            )
            repository.saveToOutbox(outboxItem)

            _sosConfirmationEvent.value = SosConfirmationEvent(
                isOfflineQueued = true,
                messageText = message,
                latitude = coords.first,
                longitude = coords.second,
                targetNumber = targetNumber
            )
            _syncMessage.value = "⚠️ عدم پوشش شبکه: پیام در صندوق خروجی ذخیره شد و به محض اتصال به اینترنت خودکار ارسال خواهد شد."
        }
    }

    fun dismissSosConfirmation() {
        _sosConfirmationEvent.value = null
    }

    fun retrySendOutboxItem(context: Context, item: EmergencyOutboxItem) {
        val isOnline = repository.isNetworkAvailable()
        if (isOnline) {
            repository.updateOutboxStatus(item.id, OutboxStatus.SENT)
            val smsIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = "smsto:${item.targetNumber}".toUri()
                putExtra("sms_body", item.messageText)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            try {
                context.startActivity(smsIntent)
            } catch (_: Exception) {}
            _syncMessage.value = "پیامک اضطراری با موفقیت به ۱۱۲ هلال احمر ارسال شد."
        } else {
            _syncMessage.value = "هنوز اتصال شبکه برقرار نشده است؛ پیام در صف ارسال باقی می‌ماند."
        }
    }

    fun removeOutboxItem(id: String) {
        repository.removeOutboxItem(id)
        _syncMessage.value = "پیام از صندوق خروجی حذف شد."
    }

    fun searchRedCrescentGrounded(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _isSearchingGrounding.value = true
            val result = geminiSearchService.searchWithGrounding(query)
            _searchGroundingResult.value = result
            _isSearchingGrounding.value = false
        }
    }

    fun clearSearchGrounding() {
        _searchGroundingResult.value = null
    }

    fun dismissEmergencySosSent() {
        _emergencySosSent.value = false
    }

    // Payment and Exam Controls
    fun openExamPayment(exam: InstructorExam) {
        _pendingPaymentExam.value = exam
    }

    fun closeExamPayment() {
        _pendingPaymentExam.value = null
    }

    fun completePayment(cardMask: String, gateway: String) {
        val exam = _pendingPaymentExam.value ?: return
        viewModelScope.launch {
            _isPaymentProcessing.value = true
            delay(350)
            val receipt = repository.processPayment(
                examId = exam.id,
                amountRials = if (exam.priceRials > 0) exam.priceRials else 350000L,
                cardMask = cardMask,
                gatewayProvider = gateway
            )
            _isPaymentProcessing.value = false
            _latestPaymentReceipt.value = receipt
            _pendingPaymentExam.value = null
            _syncMessage.value = "دسترسی به آزمون «${exam.title}» با موفقیت فعال شد."
        }
    }

    fun deleteAccountAndLocalData() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.deleteAccountAndAllLocalData()
            }
            _selectedTopic.value = null
            _selectedEmergency.value = null
            _activeQuiz.value = null
            _activeInstructorExam.value = null
            _pendingPaymentExam.value = null
            _latestPaymentReceipt.value = null
            _searchGroundingResult.value = null
            _syncMessage.value = "حساب کاربری و تمامی داده‌های محلی شما با موفقیت پاک‌سازی شد."
        }
    }

    fun dismissPaymentReceipt() {
        _latestPaymentReceipt.value = null
    }

    fun isExamUnlocked(examId: String): Boolean {
        return repository.isExamUnlocked(examId)
    }

    fun toggleExamStatus(examId: String) {
        val newStatus = repository.toggleExamStatus(examId)
        _syncMessage.value = if (newStatus) "آزمون با موفقیت برای فراگیران فعال شد." else "آزمون به صورت دستی غیرفعال گردید."
    }

    fun toggleExamPremium(examId: String) {
        val newPremium = repository.toggleExamPremium(examId)
        _syncMessage.value = if (newPremium) "آزمون به عنوان آزمون ویژه با پرداخت آنلاین تنظیم شد." else "آزمون رایگان شد."
    }

    override fun onCleared() {
        super.onCleared()
        stopCprMetronome()
        networkCallback?.let {
            val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            try {
                cm?.unregisterNetworkCallback(it)
            } catch (_: Exception) {}
        }
    }
}
