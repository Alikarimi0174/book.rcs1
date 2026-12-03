package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.FirstAidRepository
import com.example.data.local.AppDatabase
import com.example.data.local.EmergencySmsTemplateEntity
import com.example.data.local.FirstAidArticleEntity
import com.example.data.local.FirstAidProcedureEntity
import com.example.data.local.ProcedureCategoryEntity
import com.example.data.local.ProcedureStepEntity
import com.example.data.local.RedCrescentCenterEntity
import com.example.data.local.SavedEmergencyProtocolEntity
import com.example.data.local.SearchableStepResult
import com.example.model.LivingArea
import com.example.model.OfflineCacheStatus
import com.example.model.RedCrescentCenter
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.InteractiveQuickQuizSection
import com.example.ui.emergency.EmergencySmsTemplatePickerDialog
import com.example.ui.emergency.GOOGLE_MAPS_PACKAGE
import com.example.ui.emergency.buildGoogleMapsDirectionsWebIntent
import com.example.ui.emergency.buildGoogleMapsNavigationIntent
import com.example.ui.emergency.launchGoogleMapsDirections
import com.example.ui.navigation.AppNavRoutes
import com.example.ui.navigation.MainSectionDestination
import com.example.ui.navigation.isDestinationSelected
import com.example.ui.navigation.navigateToMainSection
import com.example.ui.splash.SplashScreen
import com.example.ui.tabs.FirstAidCategoriesScreen
import com.example.ui.tabs.HelpTab
import com.example.ui.tabs.LearningTab
import com.example.ui.tabs.ProfileTab
import com.example.ui.tabs.SettingsTab
import com.example.ui.tabs.SosTab
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NavigationAndRoomRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var inMemoryDb: AppDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("first_aid_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        inMemoryDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        inMemoryDb.close()
    }

    @Test
    fun `firstAidArticleDao stores searches updates offline status and deletes articles`() = runBlocking {
        val dao = inMemoryDb.firstAidArticleDao()

        val burnArticle = FirstAidArticleEntity(
            id = "art_burns",
            title = "مدیریت سوختگی حرارتی",
            category = "سوختگی",
            summary = "خنک کردن فوری موضع با آب جاری",
            contentBody = "حداقل ۱۰ دقیقه زیر آب خنک نگه دارید و از مالیدن خمیردندان خودداری کنید.",
            keyStepsJson = "[\"خنک کردن\",\"پانسمان استریل\"]",
            keywords = "burns thermal water dressing",
            readingMinutes = 4,
            isOfflineSaved = true
        )
        val fractureArticle = FirstAidArticleEntity(
            id = "art_fracture",
            title = "آتل‌بندی شکستگی اندام",
            category = "تروما",
            summary = "بی‌حرکت‌سازی مفصل بالا و پایین محل آسیب",
            contentBody = "قبل و بعد از بستن آتل، نبض و حس انتهای عضو را بررسی کنید.",
            keyStepsJson = "[\"بی‌حرکتی\",\"بررسی نبض\"]",
            keywords = "fracture splint trauma",
            readingMinutes = 5,
            isOfflineSaved = false
        )

        dao.upsertArticles(listOf(burnArticle, fractureArticle))
        assertEquals(2, dao.getArticleCount())

        // Offline saved filter returns only saved articles
        val offlineOnly = dao.getOfflineSavedArticles().first()
        assertEquals(listOf("art_burns"), offlineOnly.map { it.id })

        // Keyword search across summary/keywords/category works
        val fractureSearch = dao.searchArticles(query = "fracture", category = "همه", onlyOfflineSaved = false).first()
        assertEquals(listOf("art_fracture"), fractureSearch.map { it.id })

        // Mark fracture article as offline saved and re-verify
        dao.updateOfflineSaved("art_fracture", isSaved = true)
        val offlineAfter = dao.searchArticles(query = "fracture", category = "همه", onlyOfflineSaved = true).first()
        assertEquals(1, offlineAfter.size)
        assertTrue(offlineAfter.first().isOfflineSaved)

        // Delete article
        dao.deleteArticleById("art_burns")
        assertNull(dao.getArticleById("art_burns"))
        assertEquals(1, dao.getArticleCount())
    }

    @Test
    fun `emergencyProtocolDao stores searches and toggles saved protocols`() = runBlocking {
        val dao = inMemoryDb.emergencyProtocolDao()

        val cprProtocol = SavedEmergencyProtocolEntity(
            id = "proto_cpr",
            title = "احیای قلبی ریوی بزرگسالان",
            category = "احیای قلبی و تنفسی",
            targetGroup = "بزرگسالان",
            severity = "CRITICAL",
            criticalAction = "شروع فوری ۳۰ ماساژ قلبی با عمق ۵ تا ۶ سانتی‌متر",
            stepsJson = "[\"بررسی پاسخگویی\",\"تماس با ۱۱۵\",\"فشردن قفسه سینه\"]",
            emergencyTip = "ریتم ۱۰۰ تا ۱۲۰ ضربه در دقیقه حفظ شود",
            callNumber = "115",
            isSaved = true
        )
        val chokingProtocol = SavedEmergencyProtocolEntity(
            id = "proto_choking",
            title = "رفع انسداد راه هوایی (هایملیک)",
            category = "انسداد تنفسی",
            targetGroup = "بزرگسالان و کودکان",
            severity = "CRITICAL",
            criticalAction = "۵ ضربه بین کتف و ۵ فشار شکمی",
            stepsJson = "[\"۵ ضربه پشت\",\"۵ فشار شکمی\"]",
            emergencyTip = "برای نوزاد از فشار شکمی استفاده نکنید",
            callNumber = "112",
            isSaved = false
        )

        dao.upsertProtocols(listOf(cprProtocol, chokingProtocol))
        assertEquals(2, dao.getProtocolCount())

        // Only saved protocols returned initially
        assertEquals(listOf("proto_cpr"), dao.getSavedProtocols().first().map { it.id })

        // Toggle choking protocol to saved
        dao.updateSavedStatus("proto_choking", isSaved = true)
        val savedSearch = dao.searchProtocols(query = "هایملیک", category = "همه", onlySaved = true).first()
        assertEquals(listOf("proto_choking"), savedSearch.map { it.id })

        // Toggle back to unsaved and verify delete
        dao.updateSavedStatus("proto_cpr", isSaved = false)
        assertEquals(listOf("proto_choking"), dao.getSavedProtocols().first().map { it.id })
        dao.deleteProtocolById("proto_choking")
        assertEquals(1, dao.getProtocolCount())
    }

    @Test
    fun `repository seeds offline articles and saved protocols and toggles saved filter`() = runBlocking(Dispatchers.IO) {
        val repository = FirstAidRepository(context)
        try {
            delay(150)
            repository.database.clearAllTables()
            repository.seedLocalDatabaseIfEmpty()

            val offlineArticles = repository.observeOfflineArticles().first()
            assertTrue("Seeded offline-ready articles should exist", offlineArticles.isNotEmpty())

            val savedIdsInitial = repository.observeSavedProtocolIds().first()
            assertTrue("Critical protocols should be pre-saved for offline emergency use", savedIdsInitial.isNotEmpty())

            val targetProtocolId = repository.emergencyTopics.first().id
            val wasSaved = savedIdsInitial.contains(targetProtocolId)
            val nowSaved = repository.toggleProtocolSaved(targetProtocolId)
            assertEquals(!wasSaved, nowSaved)

            val savedScenarios = repository.searchRoomEmergencyScenarios(
                query = "",
                category = "همه",
                onlySaved = true
            ).first()
            assertEquals(nowSaved, savedScenarios.any { it.id == targetProtocolId })
        } finally {
            repository.database.clearAllTables()
        }
    }

    @Test
    fun `navHost bottom navigation switches cleanly between Emergency Learning and Contact`() {
        lateinit var navController: NavHostController

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme(darkTheme = false) {
                    navController = rememberNavController()
                    val backStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = backStackEntry?.destination

                    Scaffold(
                        bottomBar = {
                            NavigationBar(modifier = Modifier.testTag("main_bottom_nav")) {
                                MainSectionDestination.entries.forEach { destination ->
                                    val selected = currentDestination.isDestinationSelected(destination.route)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navController.navigateToMainSection(destination.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                                contentDescription = destination.contentDescription
                                            )
                                        },
                                        label = { Text(destination.label) },
                                        modifier = Modifier.testTag(destination.bottomTestTag)
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = AppNavRoutes.EMERGENCY,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            composable(AppNavRoutes.EMERGENCY) {
                                Box(modifier = Modifier.fillMaxSize().testTag("screen_emergency")) {
                                    Text("بخش اورژانس و کمک فوری")
                                }
                            }
                            composable(AppNavRoutes.SOS) {
                                Box(modifier = Modifier.fillMaxSize().testTag("screen_sos")) {
                                    Text("بخش SOS")
                                }
                            }
                            composable(AppNavRoutes.LEARNING) {
                                Box(modifier = Modifier.fillMaxSize().testTag("screen_learning")) {
                                    Text("بخش آموزش کمک‌های اولیه")
                                }
                            }
                            composable(AppNavRoutes.SETTINGS) {
                                Box(modifier = Modifier.fillMaxSize().testTag("screen_settings")) {
                                    Text("بخش تنظیمات")
                                }
                            }
                            composable(AppNavRoutes.PROFILE) {
                                Box(modifier = Modifier.fillMaxSize().testTag("screen_profile")) {
                                    Text("پروفایل")
                                }
                            }
                        }
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(
            listOf(
                MainSectionDestination.EMERGENCY,
                MainSectionDestination.LEARNING,
                MainSectionDestination.SOS,
                MainSectionDestination.SETTINGS,
                MainSectionDestination.PROFILE
            ),
            MainSectionDestination.entries.toList()
        )
        assertEquals(AppNavRoutes.EMERGENCY, navController.currentDestination?.route)
        assertEquals("کمک‌های اولیه", MainSectionDestination.EMERGENCY.label)
        assertEquals("دوره‌های تخصصی", MainSectionDestination.LEARNING.label)
        assertEquals("SOS", MainSectionDestination.SOS.label)
        assertEquals("تنظیمات", MainSectionDestination.SETTINGS.label)
        assertEquals("پروفایل", MainSectionDestination.PROFILE.label)
        composeTestRule.onNodeWithTag("screen_emergency").assertIsDisplayed()

        // Navigate to Specialized Courses (دوره‌های تخصصی)
        composeTestRule.onNodeWithTag(MainSectionDestination.LEARNING.bottomTestTag).performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppNavRoutes.LEARNING, navController.currentDestination?.route)
        composeTestRule.onNodeWithTag("screen_learning").assertIsDisplayed()

        // Navigate to SOS (امداد فوری SOS)
        composeTestRule.onNodeWithTag(MainSectionDestination.SOS.bottomTestTag).performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppNavRoutes.SOS, navController.currentDestination?.route)
        composeTestRule.onNodeWithTag("screen_sos").assertIsDisplayed()

        // Navigate to Settings (تنظیمات)
        composeTestRule.onNodeWithTag(MainSectionDestination.SETTINGS.bottomTestTag).performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppNavRoutes.SETTINGS, navController.currentDestination?.route)
        composeTestRule.onNodeWithTag("screen_settings").assertIsDisplayed()

        // Navigate to Profile (پروفایل)
        composeTestRule.onNodeWithTag(MainSectionDestination.PROFILE.bottomTestTag).performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppNavRoutes.PROFILE, navController.currentDestination?.route)
        composeTestRule.onNodeWithTag("screen_profile").assertIsDisplayed()

        // Navigate back to First Aid (کمک‌های اولیه)
        composeTestRule.onNodeWithTag(MainSectionDestination.EMERGENCY.bottomTestTag).performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppNavRoutes.EMERGENCY, navController.currentDestination?.route)
        composeTestRule.onNodeWithTag("screen_emergency").assertIsDisplayed()
        assertFalse(currentRouteIsLearning(navController))
    }

    @Test
    fun `instructor adds new province city and center persisted in Room and full profile edit updates all fields`() = runBlocking(Dispatchers.IO) {
        val centerDao = inMemoryDb.redCrescentCenterDao()
        centerDao.upsertCenter(
            RedCrescentCenterEntity(
                id = "c_custom_test",
                province = "استان نمونه",
                city = "شهرستان نمونه",
                title = "شعبه نمونه هلال احمر",
                address = "بلوار امام رضا، پلاک ۱۲",
                phone = "021-55551111",
                is24h = true
            )
        )
        assertEquals(1, centerDao.getCenterCount())
        val queried = centerDao.searchCenters("شهرستان نمونه").first()
        assertEquals("استان نمونه", queried.first().province)

        val repository = FirstAidRepository(context)
        try {
            delay(150)
            repository.database.clearAllTables()
            repository.seedLocalDatabaseIfEmpty()

            val addResult = repository.addRedCrescentCenter(
                province = "البرز غربی",
                city = "هشتگرد",
                title = "شعبه هلال احمر هشتگرد",
                address = "میدان امام، بلوار اصلی",
                phone = "026-44221100",
                instructorNationalCode = "0079182348"
            )
            assertTrue(addResult.isSuccess)
            val allCenters = repository.observeAllRedCrescentCenters().first()
            assertTrue(allCenters.any { it.province == "البرز غربی" && it.city == "هشتگرد" })

            val editRes = repository.updateFullUserProfile(
                name = "دکتر سارا کریمی",
                nationalCode = "1234567891",
                phoneNumber = "09123456789",
                birthPlace = "شیراز",
                activityProvince = "فارس",
                livingArea = LivingArea.RURAL,
                bloodGroup = "O-",
                emergencyContact = "09171112233",
                specialNotes = "بدون حساسیت",
                instructorLicenseId = "IRCS-8899"
            )
            assertTrue("Full profile update must succeed: ${editRes.exceptionOrNull()?.message}", editRes.isSuccess)
            val updated = repository.userProfile.value
            assertEquals("دکتر سارا کریمی", updated.name)
            assertEquals("1234567891", updated.nationalCode)
            assertEquals("09123456789", updated.phoneNumber)
            assertEquals("شیراز", updated.birthPlace)
            assertEquals("فارس", updated.activityProvince)
            assertEquals(LivingArea.RURAL, updated.livingArea)
            assertEquals("O-", updated.bloodGroup)
            assertEquals("09171112233", updated.emergencyContact)
            assertEquals("بدون حساسیت", updated.specialNotes)
            assertEquals("IRCS-8899", updated.instructorLicenseId)
        } finally {
            repository.database.clearAllTables()
        }
    }

    @Test
    fun `profileTab shows framed top subtabs removes red crescent merges bases and cities and orders overview and settings`() {
        val sampleCenters = listOf(
            RedCrescentCenter(
                id = "c1",
                province = "تهران",
                city = "تهران",
                title = "مرکز عملیات تهران",
                address = "خیابان قرنی",
                phone = "021-88997000"
            ),
            RedCrescentCenter(
                id = "c_instructor_added",
                province = "البرز",
                city = "کرج",
                title = "پایگاه امدادی شهید فهمیده",
                address = "بلوار چمران",
                phone = "026-32221100"
            )
        )
        val distanceList = listOf(sampleCenters[0] to 2.4, sampleCenters[1] to 14.8)

        var currentRole by mutableStateOf(UserRole.INSTRUCTOR)

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme(darkTheme = false) {
                    ProfileTab(
                        profile = UserProfile(
                            name = "مربی نمونه",
                            role = currentRole,
                            totalPoints = 85,
                            activityProvince = "تهران",
                            isLoggedIn = true,
                            hasCompletedOnboarding = true
                        ),
                        allBadges = emptyList(),
                        onUpdateProfile = { _, _, _, _, _ -> },
                        onSyncClick = {},
                        redCrescentCenters = sampleCenters,
                        nearestCentersWithDistance = distanceList,
                        allProvinces = listOf("تهران", "البرز", "اصفهان")
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        // Continuous outer framed sub-tab + content container & horizontal scroll indicator visible
        composeTestRule.onNodeWithTag("profile_subtab_frame").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_subtab_scrollbar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_subtab_scroll_thumb").assertExists()

        // Red Crescent and Settings sub-tabs are completely removed from ProfileTab
        composeTestRule.onNodeWithTag("profile_subtab_red_crescent").assertDoesNotExist()
        composeTestRule.onNodeWithTag("profile_subtab_settings").assertDoesNotExist()
        composeTestRule.onNodeWithTag("red_crescent_emergency_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("theme_settings_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("offline_cache_manager_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("notification_settings_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("logout_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("quizzes_history_card").assertDoesNotExist()

        // Overview order: Badges -> Level 2 Rescuer + Edit Info -> Identity -> Emergency Health -> Rate App
        composeTestRule.onNodeWithTag("badges_shelf_card").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("profile_header_card"))
        composeTestRule.onNodeWithTag("profile_header_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_btn").assertIsDisplayed()
        composeTestRule.onNodeWithText("امدادگر پایه (سطح ۲)").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("identity_card"))
        composeTestRule.onNodeWithTag("identity_card").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("emergency_health_card"))
        composeTestRule.onNodeWithTag("emergency_health_card").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("rate_app_card"))
        composeTestRule.onNodeWithTag("rate_app_card").assertIsDisplayed()

        // Selecting merged Bases & City Addresses reveals add-base button for instructor, search, and distance list
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("profile_subtab_row"))
        composeTestRule.onNodeWithTag("profile_subtab_row")
            .performScrollToNode(hasTestTag("profile_subtab_bases_cities"))
        composeTestRule.onNodeWithTag("profile_subtab_bases_cities").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("instructor_add_center_btn"))
        composeTestRule.onNodeWithTag("instructor_add_center_btn").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("search_city_input"))
        composeTestRule.onNodeWithTag("search_city_input").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("stations_distance_list_section"))
        composeTestRule.onNodeWithTag("stations_distance_list_section").assertIsDisplayed()
        composeTestRule.onNodeWithText("پایگاه امدادی شهید فهمیده", substring = true).assertExists()

        // Switch role to STUDENT and confirm instructor-added base remains visible to all users
        currentRole = UserRole.STUDENT
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("instructor_add_center_btn").assertDoesNotExist()
        composeTestRule.onNodeWithText("پایگاه امدادی شهید فهمیده", substring = true).assertExists()

        // Selecting Nearest Radar reveals Google Maps & Radar section with both modes
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("profile_subtab_row"))
        composeTestRule.onNodeWithTag("profile_subtab_row")
            .performScrollToNode(hasTestTag("profile_subtab_nearest_radar"))
        composeTestRule.onNodeWithTag("profile_subtab_nearest_radar").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("nearest_stations_radar_section"))
        composeTestRule.onNodeWithTag("nearest_stations_radar_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_map_mode_tab").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("open_google_maps_directions_btn"))
        composeTestRule.onNodeWithTag("google_maps_embed_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_google_maps_directions_btn").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("radar_mode_tab"))
        composeTestRule.onNodeWithTag("radar_mode_tab").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("google_maps_radar_card"))
        composeTestRule.onNodeWithTag("google_maps_radar_card").assertIsDisplayed()

        // Return to Overview & click Edit Info to open full profile edit dialog
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("profile_subtab_row"))
        composeTestRule.onNodeWithTag("profile_subtab_row")
            .performScrollToNode(hasTestTag("profile_subtab_overview"))
        composeTestRule.onNodeWithTag("profile_subtab_overview").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("profile_header_card"))
        composeTestRule.onNodeWithTag("edit_profile_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_profile_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_national_code_input").assertExists()
        composeTestRule.onNodeWithTag("edit_profile_phone_input").assertExists()
        composeTestRule.onNodeWithTag("edit_profile_birthplace_input").assertExists()
        composeTestRule.onNodeWithTag("edit_profile_province_input").assertExists()
    }

    @Test
    fun `helpTab uses کمک‌های اولیه title and removes SOS dispatch and quick dial panels`() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme(darkTheme = false) {
                    HelpTab(
                        emergencyTopics = emptyList(),
                        showCoachmark = false,
                        searchQuery = "",
                        onSearchChange = {},
                        onDismissCoachmark = {},
                        onSelectEmergency = {},
                        onDialEmergency = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("کمک‌های اولیه").assertIsDisplayed()
        composeTestRule.onNodeWithTag("emergency_sos_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("sos_dial_112_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("send_sms_sos_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("emergency_dial_bar").assertDoesNotExist()
        composeTestRule.onNodeWithTag("emergency_search_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("nearest_stations_map_section").assertDoesNotExist()
        composeTestRule.onNodeWithTag("nearest_stations_radar_section").assertDoesNotExist()
    }

    @Test
    fun `sosTab displays emergency SOS dispatch and quick dial bar without پرسش از AI label`() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme(darkTheme = false) {
                    SosTab()
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sos_tab_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("امداد فوری SOS").assertIsDisplayed()
        composeTestRule.onNodeWithTag("emergency_sos_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sos_dial_112_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("send_sms_sos_button").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("open_ai_search_grounding_button"))
        composeTestRule.onNodeWithTag("open_ai_search_grounding_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("پرسش از AI", substring = true).assertDoesNotExist()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("emergency_dial_bar"))
        composeTestRule.onNodeWithTag("emergency_dial_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dial_112_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dial_115_button").assertIsDisplayed()
    }

    @Test
    fun `learningTab displays quiz report card at top of specialized courses`() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme(darkTheme = false) {
                    LearningTab(
                        topics = emptyList(),
                        completedTopicIds = emptySet(),
                        downloadedTopicIds = emptySet(),
                        pendingSyncCount = 0,
                        isSyncing = false,
                        onTopicSelected = {},
                        onDownloadAll = {},
                        onSyncClick = {},
                        onToggleDownload = {},
                        userProfile = UserProfile(
                            name = "امدادگر نمونه",
                            quizScores = mapOf("quiz_cpr" to 90)
                        )
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quizzes_history_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("کارنامه و نمرات آزمون‌ها").assertIsDisplayed()
        composeTestRule.onNodeWithText("آزمون احیای قلبی ریوی").assertIsDisplayed()
    }

    @Test
    fun `splashScreen displays Red Crescent seven principles and mission text and continues`() {
        var finished = false
        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme(darkTheme = false) {
                    SplashScreen(
                        onFinished = { finished = true },
                        autoDismissMillis = 0L
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("splash_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("splash_principles_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("اصول هفت‌گانه و ماموریت جمعیت هلال احمر :").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "انسانیت، بی‌غرضی، بی‌طرفی، استقلال، خدمات داوطلبانه، یگانگی و جهان‌شمولی اصول بنیادین امدادرسانی در بحران‌ها و سوانح"
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("splash_continue_btn").performScrollTo().performClick()
        assertTrue(finished)
    }

    @Test
    fun `settingsTab displays theme offline cache notification and account role cards`() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme(darkTheme = false) {
                    SettingsTab(
                        profile = UserProfile(name = "کاربر تنظیمات", role = UserRole.STUDENT)
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("theme_settings_card").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("offline_cache_manager_card"))
        composeTestRule.onNodeWithTag("offline_cache_manager_card").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("notification_settings_card"))
        composeTestRule.onNodeWithTag("notification_settings_card").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("account_role_settings_card"))
        composeTestRule.onNodeWithTag("account_role_settings_card").assertIsDisplayed()
    }

    @Test
    fun `interactiveQuickQuizSection supports topic switching answer feedback explanation and summary`() {
        var completedTopic: String? = null
        var completedCorrect = -1
        var completedTotal = -1

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme(darkTheme = false) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        InteractiveQuickQuizSection(
                            onQuizCompleted = { topic, correct, total ->
                                completedTopic = topic
                                completedCorrect = correct
                                completedTotal = total
                            }
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quick_quiz_section_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_quiz_topics_row")
            .performScrollToNode(hasTestTag("quick_quiz_topic_choking"))
        composeTestRule.onNodeWithTag("quick_quiz_topic_choking").performClick()
        composeTestRule.waitForIdle()

        // Answer all 3 choking questions (correct answers are index 0, 1, 0)
        composeTestRule.onNodeWithTag("quick_quiz_option_0").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quick_quiz_explanation").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_quiz_next_btn").performScrollTo().performClick()

        composeTestRule.onNodeWithTag("quick_quiz_option_1").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("quick_quiz_next_btn").performScrollTo().performClick()

        composeTestRule.onNodeWithTag("quick_quiz_option_0").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("quick_quiz_next_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quick_quiz_summary").performScrollTo().assertIsDisplayed()
        assertEquals("خفگی (هایملیک)", completedTopic)
        assertEquals(3, completedCorrect)
        assertEquals(3, completedTotal)

        // Advance to next topic (Burns)
        composeTestRule.onNodeWithTag("quick_quiz_next_topic_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quick_quiz_question_text").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `googleMaps routing intents strictly target Google Maps and fall back in-app instead of Google Earth`() {
        val navIntent = buildGoogleMapsNavigationIntent(35.6892, 51.3890)
        assertEquals(GOOGLE_MAPS_PACKAGE, navIntent.`package`)
        assertEquals("google.navigation", navIntent.data?.scheme)

        val webIntent = buildGoogleMapsDirectionsWebIntent(35.7000, 51.4000, 35.6892, 51.3890)
        assertEquals(GOOGLE_MAPS_PACKAGE, webIntent.`package`)
        assertTrue(webIntent.data.toString().startsWith("https://www.google.com/maps/dir/"))

        // In Robolectric where com.google.android.apps.maps is not installed, fallback fires cleanly
        var usedInAppFallback = false
        launchGoogleMapsDirections(
            context = context,
            originLat = 35.7000,
            originLng = 51.4000,
            destLat = 35.6892,
            destLng = 51.3890,
            onFallbackInAppDirections = { usedInAppFallback = true }
        )
        assertTrue(usedInAppFallback)
    }

    @Test
    fun `emergencySmsTemplateDao stores searches increments usage and deletes templates`() = runBlocking {
        val dao = inMemoryDb.emergencySmsTemplateDao()

        val t1 = EmergencySmsTemplateEntity(
            id = "tpl_1",
            title = "تصادف جاده‌ای",
            category = "ترافیکی",
            severity = "CRITICAL",
            messageBody = "مصدوم در خودرو محبوس شده است.",
            usageCount = 1
        )
        val t2 = EmergencySmsTemplateEntity(
            id = "tpl_2",
            title = "مصدومیت کوهستان",
            category = "کوهستان",
            severity = "HIGH",
            messageBody = "نیاز به تیم جستجو و نجات کوهستان.",
            usageCount = 0,
            isCustom = true
        )

        dao.upsertTemplates(listOf(t1, t2))
        assertEquals(2, dao.getTemplateCount())

        // Search by category & query
        val mountainOnly = dao.searchTemplates(query = "", category = "کوهستان").first()
        assertEquals(listOf("tpl_2"), mountainOnly.map { it.id })

        val queryMatch = dao.searchTemplates(query = "محبوس", category = "همه").first()
        assertEquals(listOf("tpl_1"), queryMatch.map { it.id })

        // Increment usage count on t2 twice so it sorts first
        dao.incrementUsageCount("tpl_2")
        dao.incrementUsageCount("tpl_2")
        val sortedAll = dao.getAllTemplates().first()
        assertEquals("tpl_2", sortedAll.first().id)
        assertEquals(2, sortedAll.first().usageCount)

        // Delete custom template
        dao.deleteTemplateById("tpl_2")
        assertNull(dao.getTemplateById("tpl_2"))
        assertEquals(1, dao.getTemplateCount())
    }

    @Test
    fun `repository seeds 112 SMS templates saves custom template and builds full formatted SMS`() = runBlocking(Dispatchers.IO) {
        val repository = FirstAidRepository(context)
        try {
            delay(150)
            repository.database.clearAllTables()
            repository.seedLocalDatabaseIfEmpty()

            val seeded = repository.observeEmergencySmsTemplates().first()
            assertTrue("Default 112 SMS templates must be seeded", seeded.size >= 8)

            val savedResult = repository.saveCustomSmsTemplate(
                title = "حمله آسم شدید",
                category = "سفارشی",
                severity = "CRITICAL",
                messageBody = "بیمار دچار تنگی نفس شدید و نیاز فوری به اکسیژن است.",
                victimStatusHint = "۱ مصدوم"
            )
            assertTrue(savedResult.isSuccess)
            val customTpl = savedResult.getOrThrow()

            val updatedList = repository.observeEmergencySmsTemplates(query = "آسم", category = "سفارشی").first()
            assertEquals(1, updatedList.size)
            assertEquals(customTpl.id, updatedList.first().id)

            val smsText = repository.buildEmergencySmsBodyFromTemplate(
                template = customTpl,
                latitude = 35.6892,
                longitude = 51.3890,
                victimCountLabel = "۲ تا ۳ مصدوم",
                extraQuickTags = listOf("مصدوم بیهوش است", "نیاز فوری به آمبولانس")
            )
            assertTrue(smsText.contains("حمله آسم شدید"))
            assertTrue(smsText.contains("۲ تا ۳ مصدوم"))
            assertTrue(smsText.contains("مصدوم بیهوش است"))
            assertTrue(smsText.contains("https://maps.google.com/?q=35.68920,51.38900"))
        } finally {
            repository.database.clearAllTables()
        }
    }

    @Test
    fun `emergencySmsTemplatePickerDialog selects incident template and modifiers without typing`() {
        val sampleTemplates = listOf(
            EmergencySmsTemplateEntity(
                id = "tpl_road",
                title = "تصادف جاده‌ای و مصدوم محبوس",
                category = "ترافیکی",
                severity = "CRITICAL",
                messageBody = "تصادف شدید و نیاز به تیم رهاسازی",
                victimStatusHint = "۱ تا ۲ مصدوم"
            )
        )
        var sentTemplateId: String? = null
        var sentVictimCount: String? = null
        var sentTags: List<String> = emptyList()

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme(darkTheme = false) {
                    EmergencySmsTemplatePickerDialog(
                        templates = sampleTemplates,
                        categories = listOf("همه", "ترافیکی", "پزشکی"),
                        selectedCategory = "همه",
                        searchQuery = "",
                        userCoordinates = Pair(35.6892, 51.3890),
                        onSearchQueryChange = {},
                        onCategorySelected = {},
                        onSendWithTemplate = { tpl, victimCount, tags ->
                            sentTemplateId = tpl.id
                            sentVictimCount = victimCount
                            sentTags = tags
                        },
                        onSendGeneralSos = {},
                        onSaveCustomTemplate = { _, _, _, _, _, _, _ -> },
                        onDeleteTemplate = {},
                        onDismiss = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sms_template_picker_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sms_quick_modifiers_row")
            .performScrollToNode(hasTestTag("victim_count_chip_۲ تا ۳ مصدوم"))
        composeTestRule.onNodeWithTag("victim_count_chip_۲ تا ۳ مصدوم").performClick()
        composeTestRule.onNodeWithTag("sms_quick_modifiers_row")
            .performScrollToNode(hasTestTag("quick_tag_chip_مصدوم بیهوش است"))
        composeTestRule.onNodeWithTag("quick_tag_chip_مصدوم بیهوش است").performClick()
        composeTestRule.onNodeWithTag("sms_template_list")
            .performScrollToNode(hasTestTag("sms_template_card_tpl_road"))
        composeTestRule.onNodeWithTag("send_template_btn_tpl_road").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals("tpl_road", sentTemplateId)
        assertEquals("۲ تا ۳ مصدوم", sentVictimCount)
        assertEquals(listOf("مصدوم بیهوش است"), sentTags)
    }

    @Test
    fun `offlineCacheManager downloads all educational articles and emergency protocols to Room and clears cache`() = runBlocking(Dispatchers.IO) {
        val repository = FirstAidRepository(context)
        try {
            delay(150)
            repository.database.clearAllTables()

            val downloadResult = repository.downloadAllOfflinePackages()
            assertTrue("Download all offline packages should succeed", downloadResult.isSuccess)
            val downloadedStatus = downloadResult.getOrThrow()

            assertEquals(repository.learningTopics.size, downloadedStatus.cachedArticlesCount)
            assertEquals(repository.emergencyTopics.size, downloadedStatus.cachedProtocolsCount)
            assertTrue(downloadedStatus.isFullyCached)
            assertTrue(downloadedStatus.estimatedSizeKb > 0)
            assertTrue(repository.userProfile.value.downloadedTopicIds.containsAll(repository.learningTopics.map { it.id }))

            val observedAfterDownload = repository.observeOfflineCacheStatus().first()
            assertEquals(repository.learningTopics.size, observedAfterDownload.cachedArticlesCount)
            assertEquals(repository.emergencyTopics.size, observedAfterDownload.cachedProtocolsCount)
            assertTrue(observedAfterDownload.isFullyCached)

            val clearResult = repository.clearAllOfflinePackages()
            assertTrue(clearResult.isSuccess)

            val observedAfterClear = repository.observeOfflineCacheStatus().first()
            assertEquals(0, observedAfterClear.cachedArticlesCount)
            assertEquals(0, observedAfterClear.cachedProtocolsCount)
            assertFalse(observedAfterClear.isFullyCached)
            assertTrue(repository.userProfile.value.downloadedTopicIds.isEmpty())
        } finally {
            repository.database.clearAllTables()
        }
    }

    @Test
    fun `settingsTab displays offline cache manager card and triggers download and clear`() {
        var cacheStatus by mutableStateOf(
            OfflineCacheStatus(
                cachedArticlesCount = 2,
                totalArticlesCount = 8,
                cachedProtocolsCount = 3,
                totalProtocolsCount = 6,
                cachedSmsTemplatesCount = 8,
                cachedCentersCount = 12,
                estimatedSizeKb = 198
            )
        )
        var downloadTriggered = 0
        var clearTriggered = 0

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme(darkTheme = false) {
                    SettingsTab(
                        profile = UserProfile(
                            name = "امدادگر آفلاین",
                            role = UserRole.STUDENT,
                            activityProvince = "تهران",
                            isLoggedIn = true,
                            hasCompletedOnboarding = true
                        ),
                        offlineCacheStatus = cacheStatus,
                        onDownloadAllOfflineCache = {
                            downloadTriggered++
                            cacheStatus = cacheStatus.copy(
                                cachedArticlesCount = 8,
                                cachedProtocolsCount = 6,
                                estimatedSizeKb = 512
                            )
                        },
                        onClearOfflineCache = {
                            clearTriggered++
                            cacheStatus = cacheStatus.copy(
                                cachedArticlesCount = 0,
                                cachedProtocolsCount = 0,
                                estimatedSizeKb = 68
                            )
                        }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("offline_cache_manager_card"))
        composeTestRule.onNodeWithTag("offline_cache_manager_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("offline_cache_articles_count").assertIsDisplayed()
        composeTestRule.onNodeWithTag("offline_cache_protocols_count").assertIsDisplayed()
        composeTestRule.onNodeWithTag("offline_cache_progress_bar").assertIsDisplayed()
        composeTestRule.onNodeWithText("دانلود کل پروتکل‌ها").assertIsDisplayed()

        composeTestRule.onNodeWithTag("offline_download_all_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, downloadTriggered)
        composeTestRule.onNodeWithText("آماده ۱۰۰٪ ✓").assertIsDisplayed()
        composeTestRule.onNodeWithText("بروزرسانی بسته آفلاین").assertIsDisplayed()

        composeTestRule.onNodeWithTag("offline_clear_cache_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, clearTriggered)
        composeTestRule.onNodeWithText("دانلود کل پروتکل‌ها").assertIsDisplayed()
    }

    @Test
    fun `firstAidCategoriesScreen filters topics opens step by step guide and advances through steps`() {
        val repository = FirstAidRepository(context)
        val topics = repository.learningTopics
        val burnsTopic = topics.first { it.id == "burns_topic" }
        var completedTopicIds by mutableStateOf(emptySet<String>())

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme(darkTheme = false) {
                    FirstAidCategoriesScreen(
                        topics = topics,
                        completedTopicIds = completedTopicIds,
                        downloadedTopicIds = emptySet(),
                        onMarkTopicCompleted = { id -> completedTopicIds = completedTopicIds + id },
                        onToggleDownload = {},
                        onStartQuiz = {},
                        onOpenFullTopicDetail = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("first_aid_categories_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("categories_hero_banner").assertIsDisplayed()

        // Filter to Burns category and verify burns card is shown while fracture card is filtered out
        composeTestRule.onNodeWithTag("categories_filter_row")
            .performScrollToNode(hasTestTag("category_chip_burns"))
        composeTestRule.onNodeWithTag("category_chip_burns").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("category_topic_card_burns_topic").assertExists()
        composeTestRule.onNodeWithTag("category_topic_card_fracture_topic").assertDoesNotExist()

        // Click Burns topic card to open step-by-step interactive guide
        composeTestRule.onNodeWithTag("category_topic_card_burns_topic").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("step_by_step_guide_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("active_step_counter").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("گام 1 از ${burnsTopic.steps.size}").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("active_step_title").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("active_step_description").performScrollTo().assertIsDisplayed()

        // Mark step 1 reviewed and advance step by step through final step
        composeTestRule.onNodeWithTag("toggle_step_checked_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("مرور شد ✓").performScrollTo().assertIsDisplayed()

        for (stepIdx in 1 until burnsTopic.steps.size) {
            composeTestRule.onNodeWithTag("step_next_btn").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("گام ${stepIdx + 1} از ${burnsTopic.steps.size}")
                .performScrollTo()
                .assertIsDisplayed()
        }

        // Clicking final action marks topic as completed
        composeTestRule.onNodeWithTag("step_next_btn").performClick()
        composeTestRule.waitForIdle()
        assertTrue(completedTopicIds.contains("burns_topic"))

        // Switch to All-Steps list mode and verify full steps list renders
        composeTestRule.onNodeWithTag("step_mode_all_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("all_steps_list_view").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `learningTab opens first aid categories mode and displays category cards`() {
        val repository = FirstAidRepository(context)
        val allTopics = repository.learningTopics

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme(darkTheme = false) {
                    LearningTab(
                        topics = allTopics,
                        allTopics = allTopics,
                        completedTopicIds = emptySet(),
                        downloadedTopicIds = emptySet(),
                        pendingSyncCount = 0,
                        isSyncing = false,
                        onTopicSelected = {},
                        onDownloadAll = {},
                        onSyncClick = {},
                        onToggleDownload = {},
                        userProfile = UserProfile(name = "کاربر آموزشی")
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("open_first_aid_categories_card"))
        composeTestRule.onNodeWithTag("open_first_aid_categories_card").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("first_aid_categories_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("category_topic_card_burns_topic").assertExists()
        composeTestRule.onNodeWithTag("category_topic_card_fracture_topic").assertExists()
        composeTestRule.onNodeWithTag("category_topic_card_cpr_topic").assertExists()
        composeTestRule.onNodeWithTag("category_topic_card_poisoning_topic").assertExists()
        composeTestRule.onNodeWithTag("category_topic_card_heatstroke_topic").assertExists()
    }

    @Test
    fun `repository records quick quiz score into userProfile quizScores and awards points`() = runBlocking(Dispatchers.IO) {
        val repository = FirstAidRepository(context)
        try {
            delay(150)
            repository.database.clearAllTables()
            val initialPoints = repository.userProfile.value.totalPoints

            val awarded = repository.recordQuickQuizResult(
                topicTitle = "احیای قلبی (CPR)",
                correctCount = 3,
                totalCount = 3
            )
            assertEquals(25, awarded)
            assertEquals(100, repository.userProfile.value.quizScores["quick_cpr"])
            assertEquals(initialPoints + 25, repository.userProfile.value.totalPoints)
            assertTrue(repository.userProfile.value.unlockedBadgeIds.contains("first_quiz"))

            val burnsAwarded = repository.recordQuickQuizResult(
                topicTitle = "سوختگی",
                correctCount = 1,
                totalCount = 3
            )
            assertEquals(10, burnsAwarded)
            assertEquals(33, repository.userProfile.value.quizScores["quick_burns"])
        } finally {
            repository.database.clearAllTables()
        }
    }

    @Test
    fun `firstAidProcedureDao stores categories procedures and steps searches step text and cascades delete`() = runBlocking {
        val dao = inMemoryDb.firstAidProcedureDao()

        val airwayCategory = ProcedureCategoryEntity(
            id = "cat_airway_test",
            title = "انسداد تنفسی",
            description = "باز کردن راه هوایی در شرایط بحرانی",
            iconName = "choking",
            priorityOrder = 1,
            isEmergencyCritical = true
        )
        val bleedingCategory = ProcedureCategoryEntity(
            id = "cat_bleeding_test",
            title = "تروما و خونریزی",
            description = "مهار خونریزی شدید",
            iconName = "bleeding",
            priorityOrder = 2,
            isEmergencyCritical = true
        )

        val chokingProc = FirstAidProcedureEntity(
            id = "proc_choking_test",
            categoryId = "cat_airway_test",
            title = "خفگی بزرگسالان",
            summary = "رفع انسداد جسم خارجی",
            criticalNotice = "در صورت عدم توانایی سرفه فوری اقدام کنید",
            targetGroup = "بزرگسالان",
            severity = "CRITICAL",
            emergencyNumber = "112",
            keywords = "choking airway heimlich",
            isPinnedQuickAccess = true
        )
        val bleedingProc = FirstAidProcedureEntity(
            id = "proc_bleeding_test",
            categoryId = "cat_bleeding_test",
            title = "خونریزی شریانی",
            summary = "پانسمان فشاری و شریان‌بند",
            criticalNotice = "جسم فرورفته را خارج نکنید",
            targetGroup = "همه سنین",
            severity = "HIGH",
            emergencyNumber = "115",
            keywords = "bleeding tourniquet",
            isPinnedQuickAccess = false
        )

        // Insert steps out of order to verify orderedSteps sorting and unique stepOrder
        val steps = listOf(
            ProcedureStepEntity(
                id = "step_choking_2",
                procedureId = "proc_choking_test",
                stepOrder = 2,
                title = "مانور هایملیک",
                instruction = "۵ فشار سریع شکمی بالای ناف و زیر جناغ وارد کنید.",
                cautionNote = "در نوزادان زیر یک سال انجام نشود",
                isCriticalStep = true
            ),
            ProcedureStepEntity(
                id = "step_choking_1",
                procedureId = "proc_choking_test",
                stepOrder = 1,
                title = "۵ ضربه بین کتف",
                instruction = "مصدوم را به جلو خم کرده و با پاشنه دست ضربه بزنید.",
                isCriticalStep = false
            ),
            ProcedureStepEntity(
                id = "step_bleeding_1",
                procedureId = "proc_bleeding_test",
                stepOrder = 1,
                title = "بستن تورنیکه",
                instruction = "تورنیکه را ۵ تا ۷ سانتی‌متر بالاتر از زخم محکم کنید.",
                cautionNote = "ساعت بستن شریان‌بند را ثبت کنید",
                isCriticalStep = true
            )
        )

        dao.replaceProcedureCatalog(
            categories = listOf(bleedingCategory, airwayCategory),
            procedures = listOf(chokingProc, bleedingProc),
            steps = steps
        )

        assertEquals(2, dao.getCategoryCount())
        assertEquals(2, dao.getProcedureCount())
        assertEquals(3, dao.getStepCount())

        // Categories ordered by priorityOrder
        val orderedCats = dao.observeCategoriesWithProcedures().first()
        assertEquals(listOf("cat_airway_test", "cat_bleeding_test"), orderedCats.map { it.category.id })

        // ProcedureWithSteps orders child steps by stepOrder ascending
        val loadedChoking = dao.getProcedureWithStepsById("proc_choking_test")
        assertEquals(listOf(1, 2), loadedChoking?.orderedSteps?.map { it.stepOrder })

        // Search inside child step instruction/cautionNote surfaces parent procedure
        val childStepMatch = dao.searchProceduresWithSteps(query = "شریان‌بند").first()
        assertEquals(listOf("proc_bleeding_test"), childStepMatch.map { it.procedure.id })

        // onlyPinned filter returns only pinned quick-access procedures
        val pinnedOnly = dao.searchProceduresWithSteps(query = "", onlyPinned = true).first()
        assertEquals(listOf("proc_choking_test"), pinnedOnly.map { it.procedure.id })

        // searchEmergencySteps returns joined SearchableStepResult
        val stepHits = dao.searchEmergencySteps(query = "هایملیک", categoryId = "cat_airway_test").first()
        assertEquals(1, stepHits.size)
        assertEquals("خفگی بزرگسالان", stepHits.first().procedureTitle)
        assertEquals("انسداد تنفسی", stepHits.first().categoryTitle)
        assertEquals("112", stepHits.first().emergencyNumber)

        // Foreign key CASCADE delete on category removes child procedures and steps
        dao.deleteCategoryById("cat_airway_test")
        assertEquals(1, dao.getCategoryCount())
        assertEquals(1, dao.getProcedureCount())
        assertEquals(1, dao.getStepCount())
        assertNull(dao.getProcedureWithStepsById("proc_choking_test"))
    }

    @Test
    fun `repository seeds procedure catalog searches emergency steps and toggles pinned status`() = runBlocking(Dispatchers.IO) {
        val repository = FirstAidRepository(context)
        try {
            delay(150)
            repository.database.clearAllTables()
            repository.seedLocalDatabaseIfEmpty()

            val categories = repository.observeProcedureCategories().first()
            assertTrue("Procedure categories should be seeded", categories.size >= 8)

            val stepHits = repository.searchEmergencySteps("تورنیکه").first()
            assertTrue("Step-level search should find tourniquet instructions", stepHits.isNotEmpty())
            val bleedingHit = stepHits.first { it.step.procedureId == "em_severe_bleeding" }
            assertEquals("CRITICAL", bleedingHit.severity)

            val resolvedAction = repository.getEmergencyActionForProcedureId("burns_topic")
            assertTrue("Topic procedure ID should resolve cleanly to EmergencyAction", resolvedAction != null)
            assertTrue(resolvedAction!!.steps.isNotEmpty())

            val wasPinned = repository.searchProceduresWithSteps(
                query = "",
                onlyPinned = true
            ).first().any { it.procedure.id == "em_fracture" }
            val nowPinned = repository.toggleProcedurePinned("em_fracture")
            assertEquals(!wasPinned, nowPinned)
        } finally {
            repository.database.clearAllTables()
        }
    }

    @Test
    fun `helpTab displays matching emergency step hits during search and triggers selection`() {
        var openedProcedureId: String? = null
        val stepHit = SearchableStepResult(
            step = ProcedureStepEntity(
                id = "em_choking_step_3",
                procedureId = "em_choking",
                stepOrder = 3,
                title = "۵ فشار شکمی (مانور هایملیک)",
                instruction = "مشت را بالای ناف و زیر جناغ سینه بگذارید و ۵ بار سریع به داخل و بالا بکشید.",
                cautionNote = "در نوزادان انجام نشود",
                isCriticalStep = true
            ),
            procedureTitle = "خفگی‌ها (انسداد راه هوایی)",
            categoryId = "cat_airway",
            categoryTitle = "انسداد تنفسی",
            severity = "CRITICAL",
            emergencyNumber = "112"
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme(darkTheme = false) {
                    HelpTab(
                        emergencyTopics = emptyList(),
                        showCoachmark = false,
                        searchQuery = "هایملیک",
                        onSearchChange = {},
                        onDismissCoachmark = {},
                        onSelectEmergency = {},
                        onDialEmergency = {},
                        procedureStepHits = listOf(stepHit),
                        onSelectProcedureId = { procId -> openedProcedureId = procId }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("emergency_step_hits_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("emergency_step_hits_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("emergency_step_hit_em_choking_step_3").performClick()
        assertEquals("em_choking", openedProcedureId)
    }

    private fun currentRouteIsLearning(navController: NavHostController): Boolean {
        return navController.currentDestination?.route == AppNavRoutes.LEARNING
    }
}
