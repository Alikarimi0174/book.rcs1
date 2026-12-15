package com.example

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.FirstAidRepository
import com.example.data.local.AppDatabase
import com.example.data.local.RegisteredUserEntity
import com.example.model.InstructorExam
import com.example.model.OfflineCacheStatus
import com.example.model.ScopeType
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.AboutAppDialog
import com.example.ui.components.MedicalDisclaimerDialog
import com.example.ui.components.PaymentGatewayDialog
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.components.buildDocumentTtsSections
import com.example.ui.components.buildEmergencyTtsSections
import com.example.ui.components.buildTopicTtsSections
import com.example.ui.components.calculateReadingProgress
import com.example.ui.components.parsePptxSlides
import com.example.ui.tabs.SettingsTab
import com.example.ui.theme.MyApplicationTheme
import com.example.util.FileStorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppFeaturesRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var repository: FirstAidRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("first_aid_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        repository = FirstAidRepository(context)
        runBlocking(Dispatchers.IO) {
            delay(150)
            repository.database.clearAllTables()
            repository.seedLocalDatabaseIfEmpty()
        }
    }

    @After
    fun tearDown() {
        runBlocking(Dispatchers.IO) {
            repository.database.clearAllTables()
        }
    }

    @Test
    fun `repository initializes with zero sample or dummy resources and exams`() {
        assertTrue("Dummy class resources must be empty", repository.classResources.value.isEmpty())
        assertTrue("Dummy instructor exams must be empty", repository.instructorExams.value.isEmpty())
        assertTrue("Dummy student submissions must be empty", repository.studentSubmissions.value.isEmpty())
    }

    @Test
    fun `room database search filters scenarios by title and category`() = runBlocking(Dispatchers.IO) {
        // Filter by category
        val traumaScenarios = repository.searchRoomEmergencyScenarios(
            query = "",
            category = "تروما و خونریزی"
        ).first()
        assertTrue(traumaScenarios.isNotEmpty())
        assertTrue(traumaScenarios.all { it.category == "تروما و خونریزی" })

        // Filter by title substring (CPR / قلب)
        val cprResults = repository.searchRoomEmergencyScenarios(
            query = "تنفس",
            category = "همه"
        ).first()
        assertTrue(cprResults.any { it.title.contains("تنفس") })

        // Combined category + query mismatch yields empty
        val mismatch = repository.searchRoomEmergencyScenarios(
            query = "آنافیلاکسی",
            category = "احیای قلبی و تنفسی"
        ).first()
        assertTrue(mismatch.isEmpty())
    }

    @Test
    fun `room database search filters lessons by query category and saved-only flag`() = runBlocking(Dispatchers.IO) {
        // Default offline-ready topics ('home_kit', 'cpr_topic') are seeded as downloaded
        val savedBefore = repository.searchRoomLessons(
            query = "",
            category = "همه",
            onlySaved = true
        ).first()
        assertEquals(setOf("home_kit", "cpr_topic"), savedBefore.map { it.id }.toSet())

        // Mark an additional lesson downloaded via Room DAO
        val newTopicId = repository.learningTopics.first { it.id !in setOf("home_kit", "cpr_topic") }.id
        repository.lessonDao.updateDownloadStatus(newTopicId, true)

        val savedAfter = repository.searchRoomLessons(
            query = "",
            category = "همه",
            onlySaved = true
        ).first()
        assertEquals(savedBefore.size + 1, savedAfter.size)
        assertTrue(savedAfter.any { it.id == newTopicId })

        // Filter lessons by category
        val airwayLessons = repository.searchRoomLessons(
            query = "",
            category = "انسداد راه هوایی و خفگی",
            onlySaved = false
        ).first()
        assertTrue(airwayLessons.isNotEmpty())
        assertTrue(airwayLessons.all { it.category == "انسداد راه هوایی و خفگی" })

        // English & Persian keyword search across Room lessons and scenarios ('burns', 'fracture', 'choking')
        assertTrue(repository.searchRoomLessons(query = "burns", category = "همه", onlySaved = false).first().isNotEmpty())
        assertTrue(repository.searchRoomLessons(query = "FRACTURE", category = "همه", onlySaved = false).first().isNotEmpty())
        assertTrue(repository.searchRoomLessons(query = "choking", category = "همه", onlySaved = false).first().isNotEmpty())

        assertTrue(repository.searchRoomEmergencyScenarios(query = "burns", category = "همه").first().isNotEmpty())
        assertTrue(repository.searchRoomEmergencyScenarios(query = "fracture", category = "همه").first().isNotEmpty())
        assertTrue(repository.searchRoomEmergencyScenarios(query = "choking", category = "همه").first().isNotEmpty())
        assertTrue(repository.searchRoomEmergencyScenarios(query = "شکستگی", category = "همه").first().isNotEmpty())
        assertTrue(repository.searchRoomEmergencyScenarios(query = "سوختگی", category = "همه").first().isNotEmpty())
    }

    @Test
    fun `instructor resource full lifecycle add edit permission toggle scope and delete`() = runBlocking(Dispatchers.IO) {
        val tempFile = File(context.filesDir, "sample_guide.pdf").apply {
            writeText("%PDF-1.4 sample content")
        }

        val created = repository.addClassResource(
            instructorName = "دکتر سارا کریمی",
            instructorNationalCode = "1234567891",
            province = "تهران",
            scope = ScopeType.PROVINCIAL,
            title = "جزوه پانسمان استاندارد",
            description = "آموزش گام به گام پانسمان و بانداژ",
            fileType = "PDF",
            fileName = "sample_guide.pdf",
            fileSize = "12 KB",
            allowDownload = true,
            localFilePath = tempFile.absolutePath,
            mimeType = "application/pdf"
        )

        delay(150) // Allow IO Room upsert
        assertEquals(1, repository.classResources.value.size)
        assertTrue(repository.classResources.value.first().allowDownload)

        // Update resource completely (disable download & switch to NATIONWIDE)
        repository.updateClassResource(
            resourceId = created.id,
            title = "جزوه جامع پانسمان ویرایش دوم",
            description = "نسخه کامل برای کل کشور",
            scope = ScopeType.NATIONWIDE,
            allowDownload = false
        )
        delay(150)

        val edited = repository.classResources.value.first()
        assertEquals("جزوه جامع پانسمان ویرایش دوم", edited.title)
        assertEquals(ScopeType.NATIONWIDE, edited.scope)
        assertFalse(edited.allowDownload)

        // Toggle download permission back to allowed
        val permAfterToggle = repository.toggleResourceDownloadPermission(created.id)
        assertTrue(permAfterToggle)
        assertTrue(repository.classResources.value.first().allowDownload)

        // Toggle scope back to PROVINCIAL
        val newScope = repository.toggleResourceScope(created.id)
        assertEquals(ScopeType.PROVINCIAL, newScope)

        // Delete resource removes from memory, Room, and deletes internal file
        repository.deleteClassResource(created.id)
        delay(150)
        assertTrue(repository.classResources.value.isEmpty())
        assertTrue(repository.cachedResourceDao.getAllResourcesOnce().isEmpty())
        assertFalse(tempFile.exists())
    }

    @Test
    fun `device download obeys instructor allowDownload permission`() {
        val internalFile = File(context.filesDir, "trauma_deck.pptx").apply {
            writeText("dummy pptx payload")
        }

        val blockedResource = repository.addClassResource(
            instructorName = "مربی الف",
            instructorNationalCode = "0013520849",
            province = "اصفهان",
            scope = ScopeType.PROVINCIAL,
            title = "اسلاید محرمانه",
            description = "فقط مشاهده درون‌برنامه‌ای",
            fileType = "PPTX",
            fileName = "trauma_deck.pptx",
            fileSize = "2 KB",
            allowDownload = false,
            localFilePath = internalFile.absolutePath,
            mimeType = "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        )

        val blockedResult = FileStorageHelper.saveResourceToDeviceDownloads(context, blockedResource)
        assertFalse("Saving must be blocked when allowDownload is false", blockedResult.success)

        repository.toggleResourceDownloadPermission(blockedResource.id)
        val allowedResource = repository.classResources.value.first { it.id == blockedResource.id }
        val allowedResult = FileStorageHelper.saveResourceToDeviceDownloads(context, allowedResource)
        assertTrue("Saving must succeed when allowDownload is true: ${allowedResult.message}", allowedResult.success)
    }

    @Test
    fun `in-app pptx parser extracts slide text without external app`() {
        val pptxFile = File(context.cacheDir, "first_aid_slides.pptx")
        ZipOutputStream(FileOutputStream(pptxFile)).use { zos ->
            zos.putNextEntry(ZipEntry("ppt/slides/slide1.xml"))
            val slideXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <p:sld xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"
                       xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">
                  <p:cSld>
                    <p:spTree>
                      <p:sp>
                        <p:txBody>
                          <a:p><a:r><a:t>احیای قلبی ریوی استاندارد</a:t></a:r></a:p>
                          <a:p><a:r><a:t>نسبت ۳۰ ماساژ به ۲ تنفس</a:t></a:r></a:p>
                        </p:txBody>
                      </p:sp>
                    </p:spTree>
                  </p:cSld>
                </p:sld>
            """.trimIndent()
            zos.write(slideXml.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        val slides = parsePptxSlides(pptxFile)
        assertEquals(1, slides.size)
        assertEquals("احیای قلبی ریوی استاندارد", slides.first().title)
        assertTrue(slides.first().bodyLines.contains("نسبت ۳۰ ماساژ به ۲ تنفس"))
    }

    @Test
    fun `strict single registration per national code and mobile number including persian digits`() = runBlocking(Dispatchers.IO) {
        // 1. Register first student using Persian digits
        val firstResult = repository.registerUser(
            name = "مریم محمدی",
            nationalCode = "۱۲۳۴۵۶۷۸۹۱",
            phoneNumber = "۰۹۱۲۳۴۵۶۷۸۹",
            birthPlace = "تهران",
            activityProvince = "تهران",
            role = UserRole.STUDENT,
            instructorLicenseId = ""
        )
        assertTrue("First unique user must register successfully", firstResult.isSuccess)

        // 2. Duplicate national code with a DIFFERENT mobile number must be rejected (both as student & instructor)
        val dupNationalAsInstructor = repository.registerUser(
            name = "شخص دوم",
            nationalCode = "1234567891",
            phoneNumber = "09120001111",
            birthPlace = "شیراز",
            activityProvince = "فارس",
            role = UserRole.INSTRUCTOR,
            instructorLicenseId = "IRCS-9911"
        )
        assertTrue("Duplicate national code must be rejected", dupNationalAsInstructor.isFailure)

        // 3. Different national code with DUPLICATE mobile number must be rejected
        val dupMobile = repository.registerUser(
            name = "شخص سوم",
            nationalCode = "0013520849",
            phoneNumber = "09123456789",
            birthPlace = "تبریز",
            activityProvince = "آذربایجان شرقی",
            role = UserRole.INSTRUCTOR,
            instructorLicenseId = "IRCS-9922"
        )
        assertTrue("Duplicate phone number must be rejected", dupMobile.isFailure)

        // 4. Completely unique instructor national code + unique mobile must succeed
        val validInstructor = repository.registerUser(
            name = "دکتر رضا حسینی",
            nationalCode = "0079182348",
            phoneNumber = "09198887766",
            birthPlace = "اصفهان",
            activityProvince = "اصفهان",
            role = UserRole.INSTRUCTOR,
            instructorLicenseId = "IRCS-5544"
        )
        assertTrue("Unique instructor must register successfully", validInstructor.isSuccess)
        assertEquals(UserRole.INSTRUCTOR, validInstructor.getOrNull()?.role)

        // 5. Verify Room database unique index on mobileNumber enforces constraint even at DAO level
        val inMemoryDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = inMemoryDb.userAccountDao()
            dao.insertUser(
                RegisteredUserEntity(
                    nationalCode = "0081234562",
                    mobileNumber = "09351112233",
                    fullName = "کاربر الف",
                    birthPlace = "رشت",
                    activityProvince = "گیلان",
                    role = UserRole.STUDENT.name,
                    licenseId = ""
                )
            )
            var constraintThrown = false
            try {
                dao.insertUser(
                    RegisteredUserEntity(
                        nationalCode = "0079182348",
                        mobileNumber = "09351112233",
                        fullName = "کاربر ب",
                        birthPlace = "رشت",
                        activityProvince = "گیلان",
                        role = UserRole.INSTRUCTOR.name,
                        licenseId = "IRCS-1111"
                    )
                )
            } catch (_: SQLiteConstraintException) {
                constraintThrown = true
            }
            assertTrue("SQLite unique index on mobileNumber must reject duplicates", constraintThrown)
        } finally {
            inMemoryDb.close()
        }
    }

    @Test
    fun `upgrading current student to instructor preserves unique national code and phone`() = runBlocking(Dispatchers.IO) {
        val reg = repository.registerUser(
            name = "احمد علوی",
            nationalCode = "0081234562",
            phoneNumber = "09127776655",
            birthPlace = "مشهد",
            activityProvince = "خراسان رضوی",
            role = UserRole.STUDENT,
            instructorLicenseId = ""
        )
        assertTrue(reg.isSuccess)

        val upgrade = repository.registerCurrentStudentAsInstructor(
            instructorLicenseId = "IRCS-7788",
            activityProvince = "خراسان رضوی",
            birthPlace = "مشهد"
        )
        assertTrue("Upgrading own unique account must succeed", upgrade.isSuccess)
        assertEquals(UserRole.INSTRUCTOR, upgrade.getOrNull()?.role)
        val dbUser = repository.userAccountDao.findByNationalCode("0081234562")
        assertNotNull(dbUser)
        assertEquals(UserRole.INSTRUCTOR.name, dbUser?.role)
        assertEquals("IRCS-7788", dbUser?.licenseId)
    }

    @Test
    fun `reading progress calculation and hands-free tts sections work for articles and emergencies`() {
        // Unmeasured or non-scrollable content returns 0f
        assertEquals(0f, calculateReadingProgress(0, Int.MAX_VALUE), 0.001f)
        assertEquals(0f, calculateReadingProgress(0, 0), 0.001f)

        // Normal scroll positions compute accurate ratio in [0f, 1f]
        assertEquals(0.5f, calculateReadingProgress(500, 1000), 0.001f)
        assertEquals(1.0f, calculateReadingProgress(1000, 1000), 0.001f)
        assertEquals(1.0f, calculateReadingProgress(1200, 1000), 0.001f)

        // TTS sections built for Topic include intro, steps, dos, donts, items
        val topic = repository.learningTopics.first()
        val topicSections = buildTopicTtsSections(topic)
        assertTrue(topicSections.size >= topic.steps.size + 1)
        assertTrue(topicSections.all { it.spokenText.isNotBlank() && it.label.isNotBlank() })

        // TTS sections built for EmergencyAction include critical notice and every emergency step
        val emergency = repository.emergencyTopics.first()
        val emergencySections = buildEmergencyTtsSections(emergency)
        assertTrue(emergencySections.size >= emergency.steps.size + 1)
        assertTrue(emergencySections.first().spokenText.contains(emergency.title))

        // Long text document chunks split cleanly for sequential TTS
        val longBody = (1..12).joinToString("\n") { "بند آموزشی شماره $it برای کمک‌های اولیه در شرایط اضطراری هلال احمر." }
        val docSections = buildDocumentTtsSections("جزوه تست", longBody)
        assertTrue(docSections.size >= 2)
    }

    @Test
    fun `theme mode defaults to system persists across instances toggles and migrates legacy prefs`() {
        // 1. Default mode on clean SharedPreferences must be SYSTEM
        assertEquals(ThemeMode.SYSTEM, repository.userProfile.value.themeMode)
        assertFalse(repository.userProfile.value.isDarkMode)

        // 2. Setting DARK persists across a new repository instance
        repository.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, repository.userProfile.value.themeMode)
        assertTrue(repository.userProfile.value.isDarkMode)
        val reloadedDark = FirstAidRepository(context)
        assertEquals(ThemeMode.DARK, reloadedDark.userProfile.value.themeMode)
        assertTrue(reloadedDark.userProfile.value.isDarkMode)

        // 3. Setting LIGHT persists across a new repository instance
        reloadedDark.setThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, reloadedDark.userProfile.value.themeMode)
        assertFalse(reloadedDark.userProfile.value.isDarkMode)
        val reloadedLight = FirstAidRepository(context)
        assertEquals(ThemeMode.LIGHT, reloadedLight.userProfile.value.themeMode)
        assertFalse(reloadedLight.userProfile.value.isDarkMode)

        // 4. Setting SYSTEM persists across a new repository instance
        reloadedLight.setThemeMode(ThemeMode.SYSTEM)
        assertEquals(ThemeMode.SYSTEM, reloadedLight.userProfile.value.themeMode)
        val reloadedSystem = FirstAidRepository(context)
        assertEquals(ThemeMode.SYSTEM, reloadedSystem.userProfile.value.themeMode)

        // 5. toggleDarkMode transitions cleanly between LIGHT and DARK and persists
        val toDark = reloadedSystem.toggleDarkMode(isCurrentlyDark = false)
        assertEquals(ThemeMode.DARK, toDark)
        assertEquals(ThemeMode.DARK, FirstAidRepository(context).userProfile.value.themeMode)

        val toLight = reloadedSystem.toggleDarkMode(isCurrentlyDark = true)
        assertEquals(ThemeMode.LIGHT, toLight)
        assertEquals(ThemeMode.LIGHT, FirstAidRepository(context).userProfile.value.themeMode)

        // 6. Legacy migration: is_dark_mode = true without theme_mode -> DARK
        val prefs = context.getSharedPreferences("first_aid_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().putBoolean("is_dark_mode", true).commit()
        val migratedDark = FirstAidRepository(context)
        assertEquals(ThemeMode.DARK, migratedDark.userProfile.value.themeMode)
        assertTrue(migratedDark.userProfile.value.isDarkMode)

        // 7. Legacy migration: is_dark_mode = false without theme_mode -> SYSTEM
        prefs.edit().clear().putBoolean("is_dark_mode", false).commit()
        val migratedSystem = FirstAidRepository(context)
        assertEquals(ThemeMode.SYSTEM, migratedSystem.userProfile.value.themeMode)
        assertFalse(migratedSystem.userProfile.value.isDarkMode)
    }

    @Test
    fun `deleteAccountAndAllLocalData clears user records prefs and resets session`() = runBlocking(Dispatchers.IO) {
        val regResult = repository.registerUser(
            name = "مریم محمدی",
            nationalCode = "0081234562",
            phoneNumber = "09123334455",
            birthPlace = "شیراز",
            activityProvince = "فارس",
            role = UserRole.STUDENT,
            instructorLicenseId = ""
        )
        assertTrue(regResult.isSuccess)
        assertTrue(repository.userProfile.value.isLoggedIn)
        assertNotNull(repository.userAccountDao.findByNationalCode("0081234562"))

        repository.deleteAccountAndAllLocalData()

        assertFalse(repository.userProfile.value.isLoggedIn)
        assertEquals("", repository.userProfile.value.name)
        assertNull(repository.userAccountDao.findByNationalCode("0081234562"))
        val prefs = context.getSharedPreferences("first_aid_prefs", Context.MODE_PRIVATE)
        assertFalse(prefs.getBoolean("is_logged_in", false))
    }

    @Test
    fun `settingsTab displays legal card and opens privacy disclaimer about and delete dialogs`() {
        var showPrivacy by mutableStateOf(false)
        var showDisclaimer by mutableStateOf(false)
        var showAbout by mutableStateOf(false)
        var deletedCalled by mutableStateOf(false)

        composeRule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.LIGHT) {
                SettingsTab(
                    profile = UserProfile(
                        name = "سارا کریمی",
                        role = UserRole.STUDENT,
                        isLoggedIn = true
                    ),
                    offlineCacheStatus = OfflineCacheStatus(),
                    onOpenPrivacyPolicy = { showPrivacy = true },
                    onOpenMedicalDisclaimer = { showDisclaimer = true },
                    onOpenAboutApp = { showAbout = true },
                    onDeleteAccountData = { deletedCalled = true }
                )
                if (showPrivacy) PrivacyPolicyDialog(onDismiss = { showPrivacy = false })
                if (showDisclaimer) MedicalDisclaimerDialog(onDismiss = { showDisclaimer = false })
                if (showAbout) AboutAppDialog(onDismiss = { showAbout = false })
            }
        }

        composeRule.onNodeWithTag("settings_tab_screen")
            .performScrollToNode(hasTestTag("legal_and_privacy_card"))
        composeRule.onNodeWithTag("legal_and_privacy_card").assertIsDisplayed()

        composeRule.onNodeWithTag("settings_privacy_policy_btn").performClick()
        composeRule.onNodeWithTag("privacy_policy_dialog").assertIsDisplayed()
        showPrivacy = false

        composeRule.onNodeWithTag("settings_medical_disclaimer_btn").performClick()
        composeRule.onNodeWithTag("medical_disclaimer_dialog").assertIsDisplayed()
        showDisclaimer = false

        composeRule.onNodeWithTag("settings_about_app_btn").performClick()
        composeRule.onNodeWithTag("about_app_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("about_creator_info_card").performScrollTo().assertIsDisplayed()
        composeRule.onNode(
            hasText("علی اکبر کریمی") and hasAnyAncestor(hasTestTag("about_creator_info_card"))
        ).assertIsDisplayed()
        composeRule.onNode(
            hasText("alikarimi0174@gmail.com") and hasAnyAncestor(hasTestTag("about_creator_info_card"))
        ).assertIsDisplayed()
        composeRule.onNode(
            hasText("09016348994") and hasAnyAncestor(hasTestTag("about_creator_info_card"))
        ).assertIsDisplayed()
        showAbout = false

        composeRule.onNodeWithTag("settings_tab_screen")
            .performScrollToNode(hasTestTag("account_role_settings_card"))
        composeRule.onNodeWithTag("settings_delete_account_btn")
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithTag("delete_account_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_delete_account_btn").performClick()
        assertTrue(deletedCalled)
    }

    @Test
    fun `paymentGatewayDialog provides educational unlock without bank card or shaparak inputs`() {
        var submittedLabel: String? = null
        var submittedMode: String? = null

        composeRule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.LIGHT) {
                PaymentGatewayDialog(
                    exam = InstructorExam(
                        id = "exam_1",
                        instructorId = "inst_1",
                        instructorName = "مربی نمونه",
                        instructorProvince = "تهران",
                        scope = ScopeType.PROVINCIAL,
                        title = "آزمون کمک‌های اولیه",
                        description = "تست",
                        questions = emptyList(),
                        isActive = true,
                        isPremium = true
                    ),
                    isProcessing = false,
                    onConfirmPayment = { mask, gateway ->
                        submittedLabel = mask
                        submittedMode = gateway
                    },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("payment_card_input").assertDoesNotExist()
        composeRule.onNodeWithTag("payment_cvv2_input").assertDoesNotExist()
        composeRule.onNodeWithText("درگاه پرداخت اینترنتی شاپرک").assertDoesNotExist()
        composeRule.onNodeWithTag("submit_payment_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        assertEquals("بورسیه آموزشی فراگیر", submittedLabel)
        assertEquals("فعال‌سازی رایگان آموزشی (بورسیه فراگیر)", submittedMode)
    }
}
