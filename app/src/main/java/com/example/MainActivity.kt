package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.UserRole
import com.example.ui.auth.AuthScreen
import com.example.ui.components.AboutAppDialog
import com.example.ui.components.LocationRationaleDialog
import com.example.ui.components.MedicalDisclaimerDialog
import com.example.ui.components.PaymentGatewayDialog
import com.example.ui.components.PaymentReceiptDialog
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.components.RegisterAsInstructorDialog
import com.example.ui.components.ServerConnectionGuideDialog
import com.example.ui.components.VideoTutorialDialog
import com.example.ui.emergency.AiSearchGroundingDialog
import com.example.ui.emergency.EmergencySmsTemplatePickerDialog
import com.example.ui.emergency.SosConfirmationDialog
import com.example.ui.navigation.AppNavRoutes
import com.example.ui.navigation.MainSectionDestination
import com.example.ui.navigation.isDestinationSelected
import com.example.ui.navigation.navigateToMainSection
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.quiz.QuizScreen
import com.example.ui.splash.SplashScreen
import com.example.ui.tabs.EmergencyDetailScreen
import com.example.ui.tabs.FirstAidCategoriesScreen
import com.example.ui.tabs.HelpTab
import com.example.ui.tabs.LearningTab
import com.example.ui.tabs.ProfileTab
import com.example.ui.tabs.SettingsTab
import com.example.ui.tabs.SosTab
import com.example.ui.tabs.TopicDetailScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors
import com.example.ui.theme.isDarkTheme
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()

            MyApplicationTheme(themeMode = userProfile.themeMode) {
                val isDarkTheme = MaterialTheme.isDarkTheme

                DisposableEffect(isDarkTheme) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.auto(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT
                        ) { isDarkTheme },
                        navigationBarStyle = SystemBarStyle.auto(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT
                        ) { isDarkTheme }
                    )
                    window.setBackgroundDrawable(
                        (if (isDarkTheme) 0xFF0B1220.toInt() else 0xFFF8FAFC.toInt()).toDrawable()
                    )
                    onDispose {}
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    var showSplash by rememberSaveable { mutableStateOf(true) }
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        if (showSplash) {
                            SplashScreen(onFinished = { showSplash = false })
                        } else {
                            MainApp(viewModel = viewModel, isDarkTheme = isDarkTheme)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MainApp(
    viewModel: MainViewModel,
    isDarkTheme: Boolean = MaterialTheme.isDarkTheme,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val availableClassResources by viewModel.availableClassResources.collectAsStateWithLifecycle()
    val allClassResources by viewModel.allClassResources.collectAsStateWithLifecycle()
    val availableInstructorExams by viewModel.availableInstructorExams.collectAsStateWithLifecycle()
    val allInstructorExams by viewModel.allInstructorExams.collectAsStateWithLifecycle()
    val studentSubmissions by viewModel.studentSubmissions.collectAsStateWithLifecycle()
    val activeVideoTutorial by viewModel.activeVideoTutorial.collectAsStateWithLifecycle()
    val selectedTopic by viewModel.selectedTopic.collectAsStateWithLifecycle()
    val selectedEmergency by viewModel.selectedEmergency.collectAsStateWithLifecycle()
    val activeQuiz by viewModel.activeQuiz.collectAsStateWithLifecycle()
    val currentQuestionIndex by viewModel.currentQuestionIndex.collectAsStateWithLifecycle()
    val userQuizAnswers by viewModel.userQuizAnswers.collectAsStateWithLifecycle()
    val quizResult by viewModel.quizResult.collectAsStateWithLifecycle()
    val showHelpCoachmark by viewModel.showHelpCoachmark.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val emergencyCategoryFilter by viewModel.emergencyCategoryFilter.collectAsStateWithLifecycle()
    val emergencyOnlySaved by viewModel.emergencyOnlySaved.collectAsStateWithLifecycle()
    val savedProtocolIds by viewModel.savedProtocolIds.collectAsStateWithLifecycle()
    val filteredEmergencyTopics by viewModel.filteredEmergencyTopics.collectAsStateWithLifecycle()
    val emergencyStepHits by viewModel.emergencyStepHits.collectAsStateWithLifecycle()
    val learningSearchQuery by viewModel.learningSearchQuery.collectAsStateWithLifecycle()
    val learningCategoryFilter by viewModel.learningCategoryFilter.collectAsStateWithLifecycle()
    val learningOnlySaved by viewModel.learningOnlySaved.collectAsStateWithLifecycle()
    val filteredLearningTopics by viewModel.filteredLearningTopics.collectAsStateWithLifecycle()
    val allLearningTopics by viewModel.allLearningTopics.collectAsStateWithLifecycle()
    val lessonCategories by viewModel.lessonCategories.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val lastSyncStatusMessage by viewModel.lastSyncStatusMessage.collectAsStateWithLifecycle()
    val openSyncConflicts by viewModel.openSyncConflicts.collectAsStateWithLifecycle()
    val offlineCacheStatus by viewModel.offlineCacheStatus.collectAsStateWithLifecycle()
    val syncMessage by viewModel.syncMessage.collectAsStateWithLifecycle()
    val isCprActive by viewModel.isCprRhythmActive.collectAsStateWithLifecycle()
    val cprCount by viewModel.cprCompressionCount.collectAsStateWithLifecycle()

    // GPS Location, Emergency SOS & Nearest Centers State
    val userCoordinates by viewModel.userCoordinates.collectAsStateWithLifecycle()
    val isLocating by viewModel.isLocating.collectAsStateWithLifecycle()
    val redCrescentCenters by viewModel.redCrescentCenters.collectAsStateWithLifecycle()
    val allProvinces by viewModel.allProvinces.collectAsStateWithLifecycle()
    val nearestCentersWithDistance by viewModel.nearestCentersWithDistance.collectAsStateWithLifecycle()

    // Payment Gateway & Unlocking State
    val pendingPaymentExam by viewModel.pendingPaymentExam.collectAsStateWithLifecycle()
    val latestPaymentReceipt by viewModel.latestPaymentReceipt.collectAsStateWithLifecycle()
    val isPaymentProcessing by viewModel.isPaymentProcessing.collectAsStateWithLifecycle()

    // Outbox & Emergency SOS Confirmation State
    val outboxItems by viewModel.outboxItems.collectAsStateWithLifecycle()
    val sosConfirmationEvent by viewModel.sosConfirmationEvent.collectAsStateWithLifecycle()

    // Auth & Server Connection state
    val authErrorMessage by viewModel.authErrorMessage.collectAsStateWithLifecycle()
    val isAuthLoading by viewModel.isAuthLoading.collectAsStateWithLifecycle()
    val serverConnectionResult by viewModel.serverConnectionResult.collectAsStateWithLifecycle()
    val isCheckingServer by viewModel.isCheckingServer.collectAsStateWithLifecycle()
    var showServerGuideDialog by remember { mutableStateOf(false) }
    var showInstructorRegDialog by remember { mutableStateOf(false) }

    // Google Search Grounding with Gemini 2.5 Flash
    val searchGroundingResult by viewModel.searchGroundingResult.collectAsStateWithLifecycle()
    val isSearchingGrounding by viewModel.isSearchingGrounding.collectAsStateWithLifecycle()
    var showAiSearchDialog by remember { mutableStateOf(false) }

    // Pre-filled Emergency SMS Templates stored in Room
    val allEmergencySmsTemplates by viewModel.allEmergencySmsTemplates.collectAsStateWithLifecycle()
    val filteredEmergencySmsTemplates by viewModel.emergencySmsTemplates.collectAsStateWithLifecycle()
    val smsTemplateCategories by viewModel.smsTemplateCategories.collectAsStateWithLifecycle()
    val smsTemplateSearchQuery by viewModel.smsTemplateSearchQuery.collectAsStateWithLifecycle()
    val smsTemplateCategoryFilter by viewModel.smsTemplateCategoryFilter.collectAsStateWithLifecycle()
    var showSmsTemplatesDialog by remember { mutableStateOf(false) }

    // Cafe Bazaar compliance dialogs (on-demand GPS disclosure, privacy, disclaimer, about)
    var showLocationRationaleDialog by remember { mutableStateOf(false) }
    var pendingLocationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showMedicalDisclaimerDialog by remember { mutableStateOf(false) }
    var showAboutAppDialog by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        if (fineGranted || coarseGranted) {
            viewModel.requestGpsLocation(context)
        }
        pendingLocationAction?.invoke()
        pendingLocationAction = null
    }

    fun requestLocationThenRun(action: () -> Unit) {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            action()
        } else {
            pendingLocationAction = action
            showLocationRationaleDialog = true
        }
    }

    // Show sync message toast
    LaunchedEffect(syncMessage) {
        syncMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSyncMessage()
        }
    }

    if (showLocationRationaleDialog) {
        LocationRationaleDialog(
            onConfirmPermission = {
                showLocationRationaleDialog = false
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            },
            onContinueWithoutGps = {
                showLocationRationaleDialog = false
                pendingLocationAction?.invoke()
                pendingLocationAction = null
            },
            onDismiss = {
                showLocationRationaleDialog = false
                pendingLocationAction = null
            }
        )
    }

    if (showPrivacyPolicyDialog) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyPolicyDialog = false })
    }

    if (showMedicalDisclaimerDialog) {
        MedicalDisclaimerDialog(onDismiss = { showMedicalDisclaimerDialog = false })
    }

    if (showAboutAppDialog) {
        AboutAppDialog(onDismiss = { showAboutAppDialog = false })
    }

    // Server Connection Guide Dialog (accessible from AuthScreen and Settings)
    if (showServerGuideDialog) {
        ServerConnectionGuideDialog(
            connectionResult = serverConnectionResult,
            isChecking = isCheckingServer,
            onCheckConnection = { viewModel.checkServerConnection() },
            onDismiss = {
                showServerGuideDialog = false
                viewModel.clearServerConnectionResult()
            }
        )
    }

    // 1. Mandatory Registration & Login (User cannot skip or enter without account)
    if (!userProfile.isLoggedIn) {
        AuthScreen(
            allProvinces = allProvinces,
            externalErrorMessage = authErrorMessage,
            isLoading = isAuthLoading,
            isDarkMode = isDarkTheme,
            themeMode = userProfile.themeMode,
            onToggleTheme = { viewModel.toggleDarkMode(isDarkTheme) },
            onSelectThemeMode = { mode -> viewModel.setThemeMode(mode) },
            onRegister = { name, nationalCode, mobile, birthPlace, province, role, licenseId ->
                viewModel.register(name, nationalCode, mobile, birthPlace, province, role, licenseId)
            },
            onLogin = { nationalCode, mobile, role ->
                viewModel.login(nationalCode, mobile, role)
            },
            onClearError = { viewModel.clearAuthError() },
            onOpenServerGuide = { showServerGuideDialog = true }
        )
        return
    }

    // 2. If User hasn't finished onboarding, show onboarding
    if (!userProfile.hasCompletedOnboarding) {
        OnboardingScreen(
            isDarkMode = isDarkTheme,
            onToggleTheme = { viewModel.toggleDarkMode(isDarkTheme) },
            onContinue = { name, area, blood, contact ->
                viewModel.completeOnboarding(name, area, blood, contact)
            },
            onSkip = {
                viewModel.skipOnboarding()
            }
        )
        return
    }

    // Instructor Registration Dialog triggered from Student Profile or Classroom Panel
    if (showInstructorRegDialog) {
        RegisterAsInstructorDialog(
            currentProfile = userProfile,
            allProvinces = allProvinces,
            externalErrorMessage = authErrorMessage,
            isLoading = isAuthLoading,
            onUpgradeCurrentToInstructor = { licenseId, province, birthPlace ->
                viewModel.registerCurrentStudentAsInstructor(
                    instructorLicenseId = licenseId,
                    activityProvince = province,
                    birthPlace = birthPlace,
                    onSuccess = { showInstructorRegDialog = false }
                )
            },
            onRegisterNewInstructor = { name, natCode, mobile, birthPlace, province, licenseId ->
                viewModel.register(
                    name = name,
                    nationalCode = natCode,
                    phoneNumber = mobile,
                    birthPlace = birthPlace,
                    activityProvince = province,
                    role = UserRole.INSTRUCTOR,
                    instructorLicenseId = licenseId,
                    onSuccess = { showInstructorRegDialog = false }
                )
            },
            onClearError = { viewModel.clearAuthError() },
            onDismiss = {
                viewModel.clearAuthError()
                showInstructorRegDialog = false
            }
        )
    }

    // 3. Interactive Video Tutorial Dialog Modal
    if (activeVideoTutorial != null) {
        VideoTutorialDialog(
            video = activeVideoTutorial!!,
            onDismiss = { viewModel.selectVideoTutorial(null) }
        )
    }

    // 4. Class Exam Access Unlock Dialog
    if (pendingPaymentExam != null) {
        PaymentGatewayDialog(
            exam = pendingPaymentExam!!,
            isProcessing = isPaymentProcessing,
            onConfirmPayment = { cardMask, gateway ->
                viewModel.completePayment(cardMask, gateway)
            },
            onDismiss = { viewModel.closeExamPayment() }
        )
    }

    // 5. Digital Payment Receipt Modal
    if (latestPaymentReceipt != null) {
        PaymentReceiptDialog(
            receipt = latestPaymentReceipt!!,
            onContinueToExam = {
                val receipt = latestPaymentReceipt!!
                viewModel.dismissPaymentReceipt()
                val targetExam = viewModel.allInstructorExams.value.find { it.title == receipt.title }
                    ?: viewModel.availableInstructorExams.value.firstOrNull()
                if (targetExam != null) {
                    viewModel.startInstructorExam(targetExam)
                }
            },
            onDismiss = { viewModel.dismissPaymentReceipt() }
        )
    }

    // 6. SOS Emergency Visual Confirmation Dialog (Haptic & Animated Confirmation)
    if (sosConfirmationEvent != null) {
        SosConfirmationDialog(
            event = sosConfirmationEvent!!,
            onDial112 = { viewModel.dialEmergency(context, "112") },
            onDismiss = { viewModel.dismissSosConfirmation() }
        )
    }

    // 7. AI Search Grounding Dialog (Gemini 2.5 Flash with Google Search)
    if (showAiSearchDialog) {
        AiSearchGroundingDialog(
            searchResult = searchGroundingResult,
            isSearching = isSearchingGrounding,
            onSearch = { query -> viewModel.searchRedCrescentGrounded(query) },
            onDismiss = {
                showAiSearchDialog = false
                viewModel.clearSearchGrounding()
            }
        )
    }

    // 8. Pre-filled 112 Emergency SMS Templates Dialog (Room-backed)
    if (showSmsTemplatesDialog) {
        EmergencySmsTemplatePickerDialog(
            templates = filteredEmergencySmsTemplates,
            categories = smsTemplateCategories,
            selectedCategory = smsTemplateCategoryFilter,
            searchQuery = smsTemplateSearchQuery,
            userCoordinates = userCoordinates,
            onSearchQueryChange = { viewModel.setSmsTemplateSearchQuery(it) },
            onCategorySelected = { viewModel.setSmsTemplateCategoryFilter(it) },
            onSendWithTemplate = { template, victimCount, quickTags ->
                requestLocationThenRun {
                    viewModel.sendEmergencySmsWithTemplate(
                        context = context,
                        template = template,
                        victimCountLabel = victimCount,
                        extraQuickTags = quickTags
                    )
                }
            },
            onSendGeneralSos = {
                requestLocationThenRun {
                    viewModel.triggerEmergencySos(context)
                }
            },
            onSaveCustomTemplate = { title, category, severity, body, hint, existingId, onResult ->
                viewModel.saveCustomEmergencySmsTemplate(
                    title = title,
                    category = category,
                    severity = severity,
                    messageBody = body,
                    victimStatusHint = hint,
                    existingId = existingId,
                    onResult = onResult
                )
            },
            onDeleteTemplate = { id -> viewModel.deleteEmergencySmsTemplate(id) },
            onDismiss = { showSmsTemplatesDialog = false }
        )
    }

    // Active Quiz Modal / Screen
    if (activeQuiz != null) {
        BackHandler {
            viewModel.closeQuiz()
        }
        QuizScreen(
            quiz = activeQuiz!!,
            currentQuestionIndex = currentQuestionIndex,
            userAnswers = userQuizAnswers,
            result = quizResult,
            onAnswerSelected = { qId, optIndex ->
                viewModel.answerCurrentQuestion(qId, optIndex)
            },
            onNextQuestion = { viewModel.nextQuestion() },
            onPrevQuestion = { viewModel.previousQuestion() },
            onRetry = { viewModel.retryQuiz() },
            onClose = { viewModel.closeQuiz() }
        )
        return
    }

    // Active Topic Detail Screen
    if (selectedTopic != null) {
        BackHandler {
            viewModel.selectTopic(null)
        }
        val isCompleted = userProfile.completedLessonIds.contains(selectedTopic!!.id)
        val isDownloaded = userProfile.downloadedTopicIds.contains(selectedTopic!!.id)

        TopicDetailScreen(
            topic = selectedTopic!!,
            isCompleted = isCompleted,
            isDownloaded = isDownloaded,
            onBack = { viewModel.selectTopic(null) },
            onStartQuiz = { quiz -> viewModel.startQuiz(quiz) },
            onMarkCompleted = { topicId -> viewModel.markTopicFinished(topicId) },
            onToggleDownload = { topicId -> viewModel.toggleTopicDownload(topicId) },
            onWatchVideo = { tutorial -> viewModel.selectVideoTutorial(tutorial) }
        )
        return
    }

    // Active Emergency Detail Screen
    if (selectedEmergency != null) {
        BackHandler {
            viewModel.stopCprMetronome()
            viewModel.selectEmergency(null)
        }
        EmergencyDetailScreen(
            action = selectedEmergency!!,
            isCprActive = isCprActive,
            cprCount = cprCount,
            onToggleCpr = { viewModel.toggleCprMetronome() },
            onBack = {
                viewModel.stopCprMetronome()
                viewModel.selectEmergency(null)
            },
            onDialEmergency = { num -> viewModel.dialEmergency(context, num) }
        )
        return
    }

    // Main Navigation Graph using NavHost + Bottom Navigation Bar ('Emergency', 'Learning', 'Contact')
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val navColors = MaterialTheme.appColors

    val navGraphContent: @Composable (Modifier) -> Unit = { contentModifier ->
        NavHost(
            navController = navController,
            startDestination = AppNavRoutes.EMERGENCY,
            modifier = contentModifier.fillMaxSize()
        ) {
            composable(AppNavRoutes.EMERGENCY) {
                HelpTab(
                    emergencyTopics = filteredEmergencyTopics,
                    showCoachmark = showHelpCoachmark,
                    searchQuery = searchQuery,
                    onSearchChange = { viewModel.setSearchQuery(it) },
                    selectedCategory = emergencyCategoryFilter,
                    categories = viewModel.scenarioCategories,
                    onCategorySelected = { viewModel.setEmergencyCategoryFilter(it) },
                    onDismissCoachmark = { viewModel.dismissHelpCoachmark() },
                    onSelectEmergency = { action -> viewModel.selectEmergency(action) },
                    onDialEmergency = { num -> viewModel.dialEmergency(context, num) },
                    isDarkMode = isDarkTheme,
                    onToggleTheme = { viewModel.toggleDarkMode(isDarkTheme) },
                    userCoordinates = userCoordinates,
                    isLocating = isLocating,
                    onTriggerSos = {
                        requestLocationThenRun {
                            viewModel.triggerEmergencySos(context)
                        }
                    },
                    onRefreshGps = {
                        requestLocationThenRun {
                            viewModel.requestGpsLocation(context)
                        }
                    },
                    nearestCentersWithDistance = nearestCentersWithDistance,
                    outboxItems = outboxItems,
                    onRetrySendOutboxItem = { item -> viewModel.retrySendOutboxItem(context, item) },
                    onRemoveOutboxItem = { id -> viewModel.removeOutboxItem(id) },
                    onOpenAiSearch = { showAiSearchDialog = true },
                    savedProtocolIds = savedProtocolIds,
                    onlySavedProtocols = emergencyOnlySaved,
                    onToggleOnlySavedProtocols = { viewModel.setEmergencyOnlySaved(it) },
                    onToggleSaveProtocol = { protocolId -> viewModel.toggleProtocolSaved(protocolId) },
                    onOpenProfile = { navController.navigateToMainSection(AppNavRoutes.PROFILE) },
                    smsTemplates = allEmergencySmsTemplates,
                    onOpenSmsTemplates = { showSmsTemplatesDialog = true },
                    onQuickSendSmsTemplate = { template ->
                        requestLocationThenRun {
                            viewModel.sendEmergencySmsWithTemplate(context, template)
                        }
                    },
                    onOpenCategories = {
                        navController.navigate(AppNavRoutes.FIRST_AID_CATEGORIES) {
                            launchSingleTop = true
                        }
                    },
                    procedureStepHits = emergencyStepHits,
                    onSelectProcedureId = { procedureId -> viewModel.openProcedureById(procedureId) }
                )
            }

            composable(AppNavRoutes.SOS) {
                SosTab(
                    userCoordinates = userCoordinates,
                    isLocating = isLocating,
                    onTriggerSos = {
                        requestLocationThenRun {
                            viewModel.triggerEmergencySos(context)
                        }
                    },
                    onRefreshGps = {
                        requestLocationThenRun {
                            viewModel.requestGpsLocation(context)
                        }
                    },
                    onDialEmergency = { num -> viewModel.dialEmergency(context, num) },
                    outboxItems = outboxItems,
                    onRetrySendOutboxItem = { item -> viewModel.retrySendOutboxItem(context, item) },
                    onRemoveOutboxItem = { id -> viewModel.removeOutboxItem(id) },
                    onOpenAiSearch = { showAiSearchDialog = true },
                    smsTemplates = allEmergencySmsTemplates,
                    onOpenSmsTemplates = { showSmsTemplatesDialog = true },
                    onQuickSendSmsTemplate = { template ->
                        requestLocationThenRun {
                            viewModel.sendEmergencySmsWithTemplate(context, template)
                        }
                    },
                    isDarkMode = isDarkTheme,
                    onToggleTheme = { viewModel.toggleDarkMode(isDarkTheme) },
                    onOpenProfile = { navController.navigateToMainSection(AppNavRoutes.PROFILE) }
                )
            }

            composable(AppNavRoutes.LEARNING) {
                LearningTab(
                    topics = filteredLearningTopics,
                    completedTopicIds = userProfile.completedLessonIds,
                    downloadedTopicIds = userProfile.downloadedTopicIds,
                    pendingSyncCount = userProfile.pendingSyncActionsCount,
                    isSyncing = isSyncing,
                    onTopicSelected = { topic -> viewModel.selectTopic(topic) },
                    onDownloadAll = { viewModel.downloadAllTopicsForOffline() },
                    onSyncClick = { viewModel.syncProgress() },
                    onToggleDownload = { topicId -> viewModel.toggleTopicDownload(topicId) },
                    searchQuery = learningSearchQuery,
                    onSearchQueryChange = { viewModel.setLearningSearchQuery(it) },
                    selectedCategory = learningCategoryFilter,
                    categories = lessonCategories,
                    onCategorySelected = { viewModel.setLearningCategoryFilter(it) },
                    onlySavedOffline = learningOnlySaved,
                    onToggleOnlySaved = { viewModel.setLearningOnlySaved(it) },
                    isDarkMode = isDarkTheme,
                    onToggleTheme = { viewModel.toggleDarkMode(isDarkTheme) },
                    userProfile = userProfile,
                    classResources = if (userProfile.role == UserRole.INSTRUCTOR) allClassResources else availableClassResources,
                    instructorExams = if (userProfile.role == UserRole.INSTRUCTOR) allInstructorExams else availableInstructorExams,
                    studentSubmissions = studentSubmissions,
                    onAddResource = { title, desc, fileType, fileName, fileSize, scope, allowDownload, localFilePath, mimeType ->
                        viewModel.addClassResource(title, desc, fileType, fileName, fileSize, scope, allowDownload, localFilePath, mimeType)
                    },
                    onUpdateResource = { resourceId, title, desc, scope, allowDownload, fileType, fileName, fileSize, localFilePath, mimeType ->
                        viewModel.updateClassResource(resourceId, title, desc, scope, allowDownload, fileType, fileName, fileSize, localFilePath, mimeType)
                    },
                    onToggleResourceDownloadPermission = { id -> viewModel.toggleResourceDownloadPermission(id) },
                    onToggleResourceScope = { id -> viewModel.toggleResourceScope(id) },
                    onDownloadResource = { resource -> viewModel.downloadClassResource(context, resource) },
                    onCreateExam = { title, desc, scope, questions ->
                        viewModel.createInstructorExam(title, desc, scope, questions)
                    },
                    onCreateCourse = { title, shortDesc, category, points, overview, steps ->
                        viewModel.createCourse(title, shortDesc, category, points, overview, steps)
                    },
                    onGradeSubmission = { id, score, fb ->
                        viewModel.gradeStudentSubmission(id, score, fb)
                    },
                    onStartExam = { exam ->
                        viewModel.startInstructorExam(exam)
                    },
                    onOpenPayment = { exam -> viewModel.openExamPayment(exam) },
                    isExamUnlocked = { id -> viewModel.isExamUnlocked(id) },
                    onToggleExamStatus = { id -> viewModel.toggleExamStatus(id) },
                    onToggleExamPremium = { id -> viewModel.toggleExamPremium(id) },
                    allProvinces = allProvinces,
                    onOpenInstructorRegistration = {
                        viewModel.clearAuthError()
                        showInstructorRegDialog = true
                    },
                    onOpenProfile = { navController.navigateToMainSection(AppNavRoutes.PROFILE) },
                    onDeleteResource = { id -> viewModel.deleteClassResource(id) },
                    onDeleteExam = { id -> viewModel.deleteInstructorExam(id) },
                    onWatchVideo = { tutorial ->
                        viewModel.selectVideoTutorial(tutorial)
                    },
                    onQuickQuizCompleted = { topicTitle, correctCount, totalCount ->
                        viewModel.recordQuickQuizCompleted(topicTitle, correctCount, totalCount)
                    },
                    allTopics = allLearningTopics,
                    onMarkTopicCompleted = { topicId ->
                        viewModel.markTopicFinished(topicId)
                    },
                    onStartQuiz = { quiz ->
                        viewModel.startQuiz(quiz)
                    }
                )
            }

            composable(AppNavRoutes.FIRST_AID_CATEGORIES) {
                FirstAidCategoriesScreen(
                    topics = allLearningTopics,
                    completedTopicIds = userProfile.completedLessonIds,
                    downloadedTopicIds = userProfile.downloadedTopicIds,
                    onMarkTopicCompleted = { topicId -> viewModel.markTopicFinished(topicId) },
                    onToggleDownload = { topicId -> viewModel.toggleTopicDownload(topicId) },
                    onStartQuiz = { quiz -> viewModel.startQuiz(quiz) },
                    onOpenFullTopicDetail = { topic -> viewModel.selectTopic(topic) },
                    onWatchVideo = { tutorial -> viewModel.selectVideoTutorial(tutorial) },
                    onBack = { navController.popBackStack() },
                    modifier = Modifier.fillMaxSize()
                )
            }

            composable(AppNavRoutes.SETTINGS) {
                SettingsTab(
                    profile = userProfile,
                    isDarkMode = isDarkTheme,
                    onSelectThemeMode = { mode -> viewModel.setThemeMode(mode) },
                    onToggleTheme = { viewModel.toggleDarkMode(isDarkTheme) },
                    offlineCacheStatus = offlineCacheStatus,
                    onDownloadAllOfflineCache = { viewModel.downloadAllProtocolsAndArticlesOffline() },
                    onClearOfflineCache = { viewModel.clearOfflineProtocolCache() },
                    onOpenInstructorRegistration = {
                        viewModel.clearAuthError()
                        showInstructorRegDialog = true
                    },
                    onOpenServerGuide = { showServerGuideDialog = true },
                    onOpenPrivacyPolicy = { showPrivacyPolicyDialog = true },
                    onOpenMedicalDisclaimer = { showMedicalDisclaimerDialog = true },
                    onOpenAboutApp = { showAboutAppDialog = true },
                    onDeleteAccountData = { viewModel.deleteAccountAndLocalData() },
                    onLogout = { viewModel.logout() },
                    syncStatusMessage = lastSyncStatusMessage,
                    isSyncing = isSyncing,
                    openSyncConflicts = openSyncConflicts,
                    onTriggerBidirectionalSync = { viewModel.syncProgress() },
                    onResolveSyncConflict = { id, keepLocal -> viewModel.resolveSyncConflict(id, keepLocal) },
                    modifier = Modifier.fillMaxSize()
                )
            }

            composable(AppNavRoutes.PROFILE) {
                ProfileTab(
                    profile = userProfile,
                    allBadges = viewModel.allBadges,
                    onUpdateProfile = { name, area, blood, contact, notes ->
                        viewModel.updateUserProfile(name, area, blood, contact, notes)
                    },
                    onSyncClick = { viewModel.syncProgress() },
                    redCrescentCenters = redCrescentCenters,
                    nearestCentersWithDistance = nearestCentersWithDistance,
                    userCoordinates = userCoordinates,
                    isLocating = isLocating,
                    allProvinces = allProvinces,
                    onRefreshGps = {
                        requestLocationThenRun {
                            viewModel.requestGpsLocation(context)
                        }
                    },
                    onDialNumber = { num -> viewModel.dialEmergency(context, num) },
                    onSubmitRating = { stars, comment -> viewModel.submitRating(stars, comment) },
                    onUpdateFullProfile = { name, natCode, phone, birthPlace, province, area, blood, contact, notes, licenseId, cb ->
                        viewModel.updateFullUserProfile(
                            name = name,
                            nationalCode = natCode,
                            phoneNumber = phone,
                            birthPlace = birthPlace,
                            activityProvince = province,
                            area = area,
                            bloodGroup = blood,
                            emergencyContact = contact,
                            specialNotes = notes,
                            instructorLicenseId = licenseId,
                            onResult = cb
                        )
                    },
                    onAddRedCrescentCenter = { province, city, title, address, phone, emergencyType, is24h, cb ->
                        viewModel.addCityAndRedCrescentCenter(
                            province = province,
                            city = city,
                            title = title,
                            address = address,
                            phone = phone,
                            emergencyType = emergencyType,
                            is24h = is24h,
                            onResult = cb
                        )
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        if (useNavigationRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    windowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
                    header = {
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(RedPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalHospital,
                                contentDescription = "جمعیت هلال احمر",
                                tint = WhitePure,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxHeight()
                        .testTag("main_navigation_rail")
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    MainSectionDestination.entries.forEach { destination ->
                        val isSelected = currentDestination.isDestinationSelected(destination.route)
                        NavigationRailItem(
                            selected = isSelected,
                            onClick = { navController.navigateToMainSection(destination.route) },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                                    contentDescription = destination.contentDescription,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = destination.label,
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                    maxLines = 2,
                                    softWrap = true,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = navColors.redText,
                                selectedTextColor = navColors.redText,
                                indicatorColor = navColors.redSoftContainer,
                                unselectedIconColor = navColors.textMuted,
                                unselectedTextColor = navColors.textMuted
                            ),
                            modifier = Modifier.testTag(destination.railTestTag)
                        )
                    }
                }

                VerticalDivider(thickness = 1.dp, color = navColors.borderSubtle)

                Scaffold(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Vertical + WindowInsetsSides.End),
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    navGraphContent(Modifier.padding(innerPadding))
                }
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    Column {
                        HorizontalDivider(thickness = 1.dp, color = navColors.borderSubtle)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 8.dp,
                            modifier = Modifier.testTag("main_bottom_nav")
                        ) {
                            MainSectionDestination.entries.forEach { destination ->
                                val isSelected = currentDestination.isDestinationSelected(destination.route)
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { navController.navigateToMainSection(destination.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                                            contentDescription = destination.contentDescription,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = destination.label,
                                            fontSize = 9.sp,
                                            lineHeight = 11.sp,
                                            maxLines = 2,
                                            softWrap = true,
                                            textAlign = TextAlign.Center,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = navColors.redText,
                                        selectedTextColor = navColors.redText,
                                        indicatorColor = navColors.redSoftContainer,
                                        unselectedIconColor = navColors.textMuted,
                                        unselectedTextColor = navColors.textMuted
                                    ),
                                    modifier = Modifier.testTag(destination.bottomTestTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                navGraphContent(Modifier.padding(innerPadding))
            }
        }
    }
}

