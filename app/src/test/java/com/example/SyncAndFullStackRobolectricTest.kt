package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.CachedExamEntity
import com.example.data.local.CachedResourceEntity
import com.example.data.local.ConflictStatus
import com.example.data.local.EmergencySmsTemplateEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.SecureTokenStorage
import com.example.data.local.SyncOperation
import com.example.data.local.SyncStatus
import com.example.data.remote.MtDevApiClient
import com.example.data.sync.ConflictPolicy
import com.example.data.sync.FileDownloadManager
import com.example.data.sync.SyncEngine
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SyncAndFullStackRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var tokenStorage: SecureTokenStorage
    private var server: HttpServer? = null

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        tokenStorage = SecureTokenStorage(context)
        tokenStorage.clearAll()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        server?.stop(0)
        db.close()
        tokenStorage.clearAll()
    }

    @Test
    fun `secureTokenStorage persists tokens server version and sync status then clears cleanly`() {
        tokenStorage.saveTokens(
            accessToken = "jwt.access.sample",
            refreshToken = "refresh.sample.token",
            userUuid = "usr-123"
        )
        tokenStorage.setLastSyncTimestamp(1_700_000_000_000L)
        tokenStorage.setLastServerVersion(42L)
        tokenStorage.setLastSyncStatusMessage("همگام‌شده با سرور")

        assertEquals("jwt.access.sample", tokenStorage.getAccessToken())
        assertEquals("refresh.sample.token", tokenStorage.getRefreshToken())
        assertEquals("usr-123", tokenStorage.getUserUuid())
        assertEquals(1_700_000_000_000L, tokenStorage.getLastSyncTimestamp())
        assertEquals(42L, tokenStorage.getLastServerVersion())
        assertEquals("همگام‌شده با سرور", tokenStorage.getLastSyncStatusMessage())

        tokenStorage.clearAll()
        assertEquals("", tokenStorage.getAccessToken())
        assertEquals("", tokenStorage.getRefreshToken())
        assertEquals(0L, tokenStorage.getLastSyncTimestamp())
    }

    @Test
    fun `room v8 soft deletes exclude deleted rows and examAttemptDao tracks cross platform attempts`() = runBlocking {
        val resourceDao = db.cachedResourceDao()
        val activeRes = CachedResourceEntity(
            id = "res_active",
            instructorId = "0079182348",
            instructorName = "مربی نمونه",
            instructorNationalCode = "0079182348",
            province = "تهران",
            scope = "NATIONWIDE",
            title = "جزوه احیا",
            description = "راهنمای کامل",
            fileType = "PDF",
            fileName = "cpr.pdf",
            fileSize = "120 KB",
            uploadDate = "1403/08/10",
            syncStatus = SyncStatus.SYNCED,
            isDeleted = false
        )
        val deletedRes = activeRes.copy(
            id = "res_deleted",
            uuid = "res_deleted",
            title = "جزوه حذف‌شده",
            syncStatus = SyncStatus.PENDING,
            operationType = SyncOperation.DELETE,
            isDeleted = true
        )
        resourceDao.upsertResource(activeRes)
        resourceDao.upsertResource(deletedRes)

        val visibleResources = resourceDao.getAllResources().first()
        assertEquals(listOf("res_active"), visibleResources.map { it.id })

        val pendingSync = resourceDao.getPendingSyncResources()
        assertEquals(listOf("res_deleted"), pendingSync.map { it.id })

        val attemptDao = db.examAttemptDao()
        attemptDao.upsertAttempt(
            ExamAttemptEntity(
                id = "att_web_1",
                examId = "quiz_1",
                examTitle = "آزمون جامع",
                userNationalCode = "0079182348",
                scorePercentage = 92,
                correctCount = 9,
                totalCount = 10,
                passed = true,
                takenOnPlatform = "WEB",
                completedAt = 2_000L,
                syncStatus = SyncStatus.SYNCED
            )
        )
        attemptDao.upsertAttempt(
            ExamAttemptEntity(
                id = "att_android_1",
                examId = "quiz_2",
                examTitle = "آزمون تروما",
                userNationalCode = "0079182348",
                scorePercentage = 80,
                correctCount = 4,
                totalCount = 5,
                passed = true,
                takenOnPlatform = "ANDROID",
                completedAt = 3_000L,
                syncStatus = SyncStatus.PENDING
            )
        )
        val attempts = attemptDao.observeUserAttempts("0079182348").first()
        assertEquals(listOf("att_android_1", "att_web_1"), attempts.map { it.id })
        assertEquals(listOf("att_android_1"), attemptDao.getPendingSyncAttempts().map { it.id })
    }

    @Test
    fun `syncEngine performs incremental pull and idempotent push and handles 409 manual conflict resolution`() = runBlocking {
        var lastPushRequestId = ""
        val pushCallCount = AtomicInteger(0)

        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/api/sync/push") { exchange ->
                val rawBody = exchange.requestBody.readBytes().toString(StandardCharsets.UTF_8)
                val reqJson = JSONObject(rawBody)
                lastPushRequestId = reqJson.optString("requestId")
                val callNum = pushCallCount.incrementAndGet()

                val changes = reqJson.getJSONArray("changes")
                val applied = JSONArray()
                val conflicts = JSONArray()

                for (i in 0 until changes.length()) {
                    val item = changes.getJSONObject(i)
                    val entityType = item.getString("entityType")
                    val uuid = item.getString("uuid")
                    val ver = item.getInt("version")
                    if (entityType == "RESOURCE" && ver == 1 && callNum == 1) {
                        conflicts.put(
                            JSONObject().apply {
                                put("entityType", "RESOURCE")
                                put("uuid", uuid)
                                put("title", "جزوه تداخلی")
                                put("serverVersion", 3)
                                put("serverUpdatedAt", 5_000L)
                                put(
                                    "serverPayloadJson",
                                    JSONObject().apply {
                                        put("id", uuid)
                                        put("title", "نسخه سرور جزوه")
                                        put("description", "تغییر یافته در وب")
                                        put("province", "تهران")
                                        put("scope", "NATIONWIDE")
                                        put("fileType", "PDF")
                                        put("fileName", "server.pdf")
                                        put("fileSize", "200 KB")
                                        put("version", 3)
                                    }.toString()
                                )
                                put("reason", "VERSION_CONFLICT")
                            }
                        )
                    } else {
                        applied.put(
                            JSONObject().apply {
                                put("entityType", entityType)
                                put("uuid", uuid)
                                put("serverId", uuid)
                                put("newVersion", ver + 1)
                            }
                        )
                    }
                }

                val statusCode = if (conflicts.length() > 0) 409 else 200
                val respBytes = JSONObject().apply {
                    put("success", conflicts.length() == 0)
                    put("serverTimestamp", 6_000L)
                    put("serverVersion", 12L)
                    put("applied", applied)
                    put("conflicts", conflicts)
                }.toString().toByteArray(StandardCharsets.UTF_8)

                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(statusCode, respBytes.size.toLong())
                exchange.responseBody.use { it.write(respBytes) }
            }

            createContext("/api/sync/pull") { exchange ->
                val respBytes = JSONObject().apply {
                    put("serverTimestamp", 7_500L)
                    put("serverVersion", 12L)
                    put("categories", JSONArray())
                    put(
                        "courses",
                        JSONArray().put(
                            JSONObject().apply {
                                put("id", "course_web_1")
                                put("uuid", "course_web_1")
                                put("title", "دوره همگام وب")
                                put("shortDesc", "ایجاد شده در app.mt-dev.ir")
                                put("category", "سوختگی")
                                put("iconName", "burn")
                                put("points", 75)
                                put("overview", "آموزش سوختگی")
                                put("steps", JSONArray(listOf("خنک کردن با آب")))
                                put("dos", JSONArray(listOf("شستشو با آب خنک")))
                                put("donts", JSONArray(listOf("خمیردندان نمالید")))
                                put("emergencyTips", JSONArray(listOf("تماس ۱۱۵")))
                                put("version", 2)
                                put("updatedAt", 7_000L)
                                put("isDeleted", false)
                            }
                        )
                    )
                    put("scenarios", JSONArray())
                    put("resources", JSONArray())
                    put("quizzes", JSONArray())
                    put("centres", JSONArray())
                    put("smsTemplates", JSONArray())
                    put("attempts", JSONArray())
                }.toString().toByteArray(StandardCharsets.UTF_8)

                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, respBytes.size.toLong())
                exchange.responseBody.use { it.write(respBytes) }
            }
            start()
        }

        val port = server!!.address.port
        val apiService = MtDevApiClient.createApiService("http://127.0.0.1:$port/api/") { "test-jwt" }
        val syncEngine = SyncEngine(db, tokenStorage, apiService, instructorManualConflictEnabled = true)

        assertEquals(ConflictPolicy.SERVER_WINS, syncEngine.resolvePolicyForEntity(SyncEngine.ENTITY_COURSE))
        assertEquals(ConflictPolicy.LOCAL_WINS, syncEngine.resolvePolicyForEntity(SyncEngine.ENTITY_SMS_TEMPLATE))
        assertEquals(ConflictPolicy.MANUAL, syncEngine.resolvePolicyForEntity(SyncEngine.ENTITY_RESOURCE))

        // Insert a pending SMS template (should push cleanly on second run) and a pending RESOURCE (version 1 triggers 409 conflict on push 1)
        db.emergencySmsTemplateDao().upsertTemplate(
            EmergencySmsTemplateEntity(
                id = "sms_pending_1",
                title = "الگوی آفلاین",
                category = "سفارشی",
                severity = "HIGH",
                messageBody = "پیامک فوری",
                isCustom = true,
                uuid = "sms_pending_1",
                syncStatus = SyncStatus.PENDING,
                operationType = SyncOperation.INSERT,
                lastModified = 1_000L,
                version = 1
            )
        )
        db.cachedResourceDao().upsertResource(
            CachedResourceEntity(
                id = "res_conflict_1",
                instructorId = "0079182348",
                instructorName = "مربی تست",
                instructorNationalCode = "0079182348",
                province = "تهران",
                scope = "NATIONWIDE",
                title = "نسخه محلی جزوه",
                description = "ویرایش آفلاین",
                fileType = "PDF",
                fileName = "local.pdf",
                fileSize = "100 KB",
                uploadDate = "1403/08/10",
                uuid = "res_conflict_1",
                syncStatus = SyncStatus.PENDING,
                operationType = SyncOperation.UPDATE,
                lastModified = 2_000L,
                version = 1
            )
        )

        val firstRun = syncEngine.syncNow()
        assertTrue(firstRun.success)
        assertTrue(lastPushRequestId.isNotBlank())
        assertEquals(1, firstRun.conflictCount)
        assertEquals(1, firstRun.pulledCount)
        assertEquals(7_500L, tokenStorage.getLastSyncTimestamp())

        // Pulled web course must exist in Room
        val pulledCourse = db.lessonDao().getLessonById("course_web_1")
        assertNotNull(pulledCourse)
        assertEquals("دوره همگام وب", pulledCourse?.title)
        assertEquals(SyncStatus.SYNCED, pulledCourse?.syncStatus)

        // Conflict entity must be OPEN in sync_conflicts
        val openConflicts = db.syncConflictDao().observeOpenConflicts().first()
        assertEquals(1, openConflicts.size)
        val conflict = openConflicts.first()
        assertEquals(ConflictStatus.OPEN, conflict.status)

        // Resolve conflict keeping local -> bumps version to 4 (serverVersion + 1) & sets status RESOLVED_LOCAL
        val resolved = syncEngine.resolveConflict(conflict.id, keepLocal = true)
        assertTrue(resolved)
        assertTrue(db.syncConflictDao().observeOpenConflicts().first().isEmpty())

        val bumpedResource = db.cachedResourceDao().getResourceById("res_conflict_1")
        assertEquals(4, bumpedResource?.version)
        assertEquals(SyncStatus.PENDING, bumpedResource?.syncStatus)

        // Second sync pushes cleanly without conflict!
        val secondRun = syncEngine.syncNow()
        assertTrue(secondRun.success)
        assertEquals(0, secondRun.conflictCount)
        assertEquals(2, secondRun.pushedCount)
        assertEquals(SyncStatus.SYNCED, db.cachedResourceDao().getResourceById("res_conflict_1")?.syncStatus)
        assertEquals(SyncStatus.SYNCED, db.emergencySmsTemplateDao().getTemplateById("sms_pending_1")?.syncStatus)
    }

    @Test
    fun `fileDownloadManager verifies sha256 uses local cache and invalidates stale checksum`() = runBlocking {
        var currentContent = "Hilal Ahmar PDF Payload v1".toByteArray(StandardCharsets.UTF_8)
        fun sha256(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

        val downloadHits = AtomicInteger(0)

        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/api/files/f_cpr/metadata") { exchange ->
                val checksum = sha256(currentContent)
                val json = JSONObject().apply {
                    put("fileId", "f_cpr")
                    put("fileName", "cpr_guide.pdf")
                    put("mimeType", "application/pdf")
                    put("sizeBytes", currentContent.size)
                    put("checksumSha256", checksum)
                    put("downloadUrl", "/api/files/f_cpr/download")
                    put("updatedAt", 10_000L)
                }.toString().toByteArray(StandardCharsets.UTF_8)
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, json.size.toLong())
                exchange.responseBody.use { it.write(json) }
            }
            createContext("/api/files/f_cpr/download") { exchange ->
                downloadHits.incrementAndGet()
                exchange.responseHeaders.add("Content-Type", "application/pdf")
                exchange.sendResponseHeaders(200, currentContent.size.toLong())
                exchange.responseBody.use { it.write(currentContent) }
            }
            start()
        }

        val port = server!!.address.port
        val apiService = MtDevApiClient.createApiService("http://127.0.0.1:$port/api/") { "test-jwt" }
        val manager = FileDownloadManager(context, db, apiService)

        // 1. Fresh download
        val firstDl = manager.downloadOrGetCached("f_cpr", "res_cpr", "cpr_guide.pdf")
        assertTrue(firstDl.success)
        assertFalse(firstDl.fromCache)
        assertTrue(File(firstDl.localFilePath).exists())
        assertEquals(sha256(currentContent), firstDl.checksumSha256)
        assertEquals(1, downloadHits.get())

        // 2. Second request with unchanged checksum serves from cache without hitting /download
        val secondDl = manager.downloadOrGetCached("f_cpr", "res_cpr", "cpr_guide.pdf")
        assertTrue(secondDl.success)
        assertTrue(secondDl.fromCache)
        assertEquals(1, downloadHits.get())

        // 3. Server updates file content -> checksum changes -> cache invalidated & re-downloaded
        currentContent = "Hilal Ahmar PDF Payload v2 Updated".toByteArray(StandardCharsets.UTF_8)
        val thirdDl = manager.downloadOrGetCached("f_cpr", "res_cpr", "cpr_guide.pdf")
        assertTrue(thirdDl.success)
        assertFalse(thirdDl.fromCache)
        assertEquals(sha256(currentContent), thirdDl.checksumSha256)
        assertEquals(2, downloadHits.get())
    }
}
