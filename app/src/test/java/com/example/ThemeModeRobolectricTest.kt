package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.FirstAidRepository
import com.example.model.LivingArea
import com.example.model.Quiz
import com.example.model.QuizQuestion
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.ui.auth.AuthScreen
import com.example.ui.emergency.AiSearchGroundingDialog
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.quiz.QuizScreen
import com.example.ui.tabs.HelpTab
import com.example.ui.tabs.LearningTab
import com.example.ui.tabs.RedCrescentTab
import com.example.ui.tabs.SettingsTab
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.appColors
import com.example.ui.theme.isDarkTheme
import com.example.ui.theme.themeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemeModeRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("first_aid_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun `fresh repository defaults to SYSTEM theme and migrates legacy dark flag`() {
        val freshRepo = FirstAidRepository(context)
        assertEquals(ThemeMode.SYSTEM, freshRepo.userProfile.value.themeMode)

        // Simulate legacy app installation where only boolean is_dark_mode=true was saved
        context.getSharedPreferences("first_aid_prefs", Context.MODE_PRIVATE).edit()
            .clear()
            .putBoolean("is_dark_mode", true)
            .commit()

        val migratedRepo = FirstAidRepository(context)
        val migratedProfile = migratedRepo.userProfile.value
        assertEquals(ThemeMode.DARK, migratedProfile.themeMode)
        assertTrue(migratedProfile.isDarkMode)
    }

    @Test
    fun `setThemeMode and toggleDarkMode persist across repository instances`() {
        val repo = FirstAidRepository(context)

        repo.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, repo.userProfile.value.themeMode)
        assertTrue(repo.userProfile.value.isDarkMode)

        // Reload in fresh repository instance to confirm SharedPreferences persistence
        val reloadedDark = FirstAidRepository(context).userProfile.value
        assertEquals(ThemeMode.DARK, reloadedDark.themeMode)
        assertTrue(reloadedDark.isDarkMode)

        // Toggle off dark mode -> switches to explicit LIGHT mode
        val nextMode = repo.toggleDarkMode(isCurrentlyDark = true)
        assertEquals(ThemeMode.LIGHT, nextMode)
        assertEquals(ThemeMode.LIGHT, FirstAidRepository(context).userProfile.value.themeMode)
        assertFalse(FirstAidRepository(context).userProfile.value.isDarkMode)

        // Switch back to SYSTEM follow mode
        repo.setThemeMode(ThemeMode.SYSTEM)
        assertEquals(ThemeMode.SYSTEM, FirstAidRepository(context).userProfile.value.themeMode)
    }

    @Test
    fun `material3 colorScheme and appColors adapt distinctly between light and dark themes`() {
        var lightBg: Color? = null
        var darkBg: Color? = null
        var lightCard: Color? = null
        var darkCard: Color? = null
        var lightFlag: Boolean? = null
        var darkFlag: Boolean? = null

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                lightFlag = MaterialTheme.appColors.isDark
                lightBg = MaterialTheme.colorScheme.background
                lightCard = MaterialTheme.appColors.cardSurface
            }
            MyApplicationTheme(darkTheme = true) {
                darkFlag = MaterialTheme.appColors.isDark
                darkBg = MaterialTheme.colorScheme.background
                darkCard = MaterialTheme.appColors.cardSurface
            }
        }

        composeTestRule.waitForIdle()
        assertFalse(lightFlag ?: true)
        assertTrue(darkFlag ?: false)
        assertNotEquals(lightBg, darkBg)
        assertNotEquals(lightCard, darkCard)
    }

    @Test
    fun `settings tab theme mode selector and switch trigger dark light and system callbacks`() {
        var selectedMode by mutableStateOf(ThemeMode.SYSTEM)
        var toggleCount = 0

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme(darkTheme = selectedMode == ThemeMode.DARK) {
                    SettingsTab(
                        profile = UserProfile(
                            name = "امدادگر نمونه",
                            livingArea = LivingArea.URBAN,
                            themeMode = selectedMode,
                            isDarkMode = selectedMode == ThemeMode.DARK
                        ),
                        isDarkMode = selectedMode == ThemeMode.DARK,
                        onSelectThemeMode = { selectedMode = it },
                        onToggleTheme = {
                            toggleCount++
                            selectedMode = if (selectedMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                        }
                    )
                }
            }
        }

        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("theme_settings_card"))
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("theme_mode_dark").assertIsDisplayed().performClick()
        assertEquals(ThemeMode.DARK, selectedMode)

        composeTestRule.onNodeWithTag("theme_mode_light").assertIsDisplayed().performClick()
        assertEquals(ThemeMode.LIGHT, selectedMode)

        composeTestRule.onNodeWithTag("theme_mode_system").assertIsDisplayed().performClick()
        assertEquals(ThemeMode.SYSTEM, selectedMode)

        composeTestRule.onNodeWithTag("profile_dark_mode_switch").performClick()
        assertEquals(1, toggleCount)
        assertEquals(ThemeMode.DARK, selectedMode)
    }

    @Test
    fun `auth screen exposes global theme toggle button`() {
        var toggled = false

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme(darkTheme = true) {
                    AuthScreen(
                        allProvinces = listOf("تهران", "فارس"),
                        isDarkMode = true,
                        themeMode = ThemeMode.DARK,
                        onToggleTheme = { toggled = true },
                        onRegister = { _, _, _, _, _, _, _ -> },
                        onLogin = { _, _, _ -> }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("auth_theme_toggle_btn").assertIsDisplayed().performClick()
        assertTrue(toggled)
    }

    @Test
    fun `theme mode system consumes isSystemInDarkTheme while light and dark override it`() {
        var systemDayResolved: Boolean? = null
        var systemNightResolved: Boolean? = null
        var lightOverrideInNight: Boolean? = null
        var darkOverrideInDay: Boolean? = null
        var darkBgInSystemNight: Color? = null
        var lightBgInSystemDay: Color? = null

        composeTestRule.setContent {
            val baseConfig = LocalConfiguration.current
            val dayConfig = Configuration(baseConfig).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_NO
            }
            val nightConfig = Configuration(baseConfig).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
            }

            CompositionLocalProvider(LocalConfiguration provides dayConfig) {
                MyApplicationTheme(themeMode = ThemeMode.SYSTEM) {
                    systemDayResolved = MaterialTheme.isDarkTheme
                    lightBgInSystemDay = MaterialTheme.colorScheme.background
                }
                MyApplicationTheme(themeMode = ThemeMode.DARK) {
                    darkOverrideInDay = MaterialTheme.isDarkTheme
                }
            }

            CompositionLocalProvider(LocalConfiguration provides nightConfig) {
                MyApplicationTheme(themeMode = ThemeMode.SYSTEM) {
                    systemNightResolved = MaterialTheme.isDarkTheme
                    darkBgInSystemNight = MaterialTheme.colorScheme.background
                }
                MyApplicationTheme(themeMode = ThemeMode.LIGHT) {
                    lightOverrideInNight = MaterialTheme.isDarkTheme
                }
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(false, systemDayResolved)
        assertEquals(true, systemNightResolved)
        assertEquals(false, lightOverrideInNight)
        assertEquals(true, darkOverrideInDay)
        assertNotEquals(lightBgInSystemDay, darkBgInSystemNight)
    }

    @Test
    fun `core screens and dialogs render cleanly and update theme colors when toggled`() {
        var currentMode by mutableStateOf(ThemeMode.LIGHT)
        var capturedDarkFlag: Boolean? = null
        var capturedBg: Color? = null

        val sampleQuiz = Quiz(
            id = "q_theme_test",
            title = "آزمون آزمایشی",
            topicId = "t1",
            questions = listOf(
                QuizQuestion(
                    id = 1,
                    questionText = "اولین اقدام در صحنه حادثه چیست؟",
                    options = listOf("بررسی ایمنی صحنه", "حرکت دادن مصدوم", "نادیده گرفتن خطر", "ترک محل"),
                    correctOptionIndex = 0,
                    explanation = "همیشه ابتدا ایمنی صحنه را بررسی کنید."
                )
            )
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme(themeMode = currentMode) {
                    capturedDarkFlag = MaterialTheme.isDarkTheme
                    capturedBg = MaterialTheme.colorScheme.background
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
                        onToggleTheme = {
                            currentMode = if (currentMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                        },
                        userProfile = UserProfile(name = "کاربر تست", themeMode = currentMode)
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(false, capturedDarkFlag)
        val lightBg = capturedBg

        composeTestRule.onNodeWithTag("theme_toggle_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals(ThemeMode.DARK, currentMode)
        assertEquals(true, capturedDarkFlag)
        assertNotEquals(lightBg, capturedBg)
    }

    @Test
    fun `help red crescent onboarding quiz and ai dialog compose cleanly in system night mode`() {
        val sampleQuiz = Quiz(
            id = "q_theme_test",
            title = "آزمون آزمایشی",
            topicId = "t1",
            questions = listOf(
                QuizQuestion(
                    id = 1,
                    questionText = "اولین اقدام در صحنه حادثه چیست؟",
                    options = listOf("بررسی ایمنی صحنه", "حرکت دادن مصدوم", "نادیده گرفتن خطر", "ترک محل"),
                    correctOptionIndex = 0,
                    explanation = "همیشه ابتدا ایمنی صحنه را بررسی کنید."
                )
            )
        )

        composeTestRule.setContent {
            val nightConfig = Configuration(LocalConfiguration.current).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
            }
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalConfiguration provides nightConfig
            ) {
                MyApplicationTheme(themeMode = ThemeMode.SYSTEM) {
                    assertTrue(MaterialTheme.isDarkTheme)
                    assertEquals(ThemeMode.SYSTEM, MaterialTheme.themeMode)
                    HelpTab(
                        emergencyTopics = emptyList(),
                        showCoachmark = false,
                        searchQuery = "",
                        onSearchChange = {},
                        onDismissCoachmark = {},
                        onSelectEmergency = {},
                        onDialEmergency = {}
                    )
                    RedCrescentTab(
                        centers = emptyList(),
                        onDialNumber = {},
                        onSubmitRating = { _, _ -> }
                    )
                    OnboardingScreen(
                        onContinue = { _, _, _, _ -> },
                        onSkip = {}
                    )
                    QuizScreen(
                        quiz = sampleQuiz,
                        currentQuestionIndex = 0,
                        userAnswers = emptyMap(),
                        result = null,
                        onAnswerSelected = { _, _ -> },
                        onNextQuestion = {},
                        onPrevQuestion = {},
                        onRetry = {},
                        onClose = {}
                    )
                    AiSearchGroundingDialog(
                        searchResult = null,
                        isSearching = false,
                        onSearch = {},
                        onDismiss = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ai_search_grounding_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_search_submit_button").assertIsDisplayed()
    }
}
