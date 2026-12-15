package com.example.data.sync

import com.example.data.local.AppDatabase
import com.example.data.local.CachedExamEntity
import com.example.data.local.CachedResourceEntity
import com.example.data.local.ConflictStatus
import com.example.data.local.EmergencyScenarioEntity
import com.example.data.local.EmergencySmsTemplateEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.LessonEntity
import com.example.data.local.ProcedureCategoryEntity
import com.example.data.local.RedCrescentCenterEntity
import com.example.data.local.SecureTokenStorage
import com.example.data.local.SyncConflictEntity
import com.example.data.local.SyncOperation
import com.example.data.local.SyncStatus
import com.example.data.remote.MtDevApiService
import com.example.data.remote.QuizQuestionDto
import com.example.data.remote.SyncChangeItemDto
import com.example.data.remote.SyncConflictItemDto
import com.example.data.remote.SyncPullResponseDto
import com.example.data.remote.SyncPushRequestDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ConflictPolicy {
    SERVER_WINS,
    LOCAL_WINS,
    MANUAL
}

data class SyncRunResult(
    val success: Boolean,
    val pulledCount: Int = 0,
    val pushedCount: Int = 0,
    val conflictCount: Int = 0,
    val serverTimestamp: Long = 0L,
    val message: String = ""
)

/**
 * Bidirectional incremental sync engine bridging Room (offline cache + local write buffer)
 * with the unified mt-dev.ir REST API.
 */
class SyncEngine(
    private val database: AppDatabase,
    private val tokenStorage: SecureTokenStorage,
    private val apiService: MtDevApiService,
    private val instructorManualConflictEnabled: Boolean = true
) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val pushResponseAdapter = moshi.adapter(com.example.data.remote.SyncPushResponseDto::class.java)

    suspend fun checkServerVersionChanged(): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val resp = apiService.getSyncVersion()
            if (resp.isSuccessful) {
                val remoteVersion = resp.body()?.serverVersion ?: 0L
                remoteVersion > tokenStorage.getLastServerVersion()
            } else {
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun syncNow(full: Boolean = false): SyncRunResult = withContext(Dispatchers.IO) {
        val pushOutcome = pushToServer()
        val pullOutcome = pullFromServer(forceFull = full)

        val combinedSuccess = pushOutcome.success && pullOutcome.success
        val msg = when {
            pushOutcome.conflictCount > 0 ->
                "همگام‌سازی انجام شد؛ ${pushOutcome.conflictCount} مورد تداخل نیازمند بررسی مربی است."
            combinedSuccess ->
                "همگام‌سازی دوطرفه با سرور mt-dev.ir کامل شد (${pushOutcome.pushedCount} ارسال، ${pullOutcome.pulledCount} دریافت)."
            else ->
                pushOutcome.message.ifBlank { pullOutcome.message }.ifBlank { "خطا در ارتباط با سرور همگام‌سازی." }
        }
        tokenStorage.setLastSyncStatusMessage(msg)

        SyncRunResult(
            success = combinedSuccess,
            pulledCount = pullOutcome.pulledCount,
            pushedCount = pushOutcome.pushedCount,
            conflictCount = pushOutcome.conflictCount,
            serverTimestamp = maxOf(pullOutcome.serverTimestamp, pushOutcome.serverTimestamp),
            message = msg
        )
    }

    suspend fun pullFromServer(forceFull: Boolean = false): SyncRunResult = withContext(Dispatchers.IO) {
        return@withContext try {
            // A manual sync must not depend on the device clock: if the phone's
            // clock is ahead of the server, incremental `since` values skip new
            // courses forever. forceFull therefore pulls from the beginning.
            val lastSync = if (forceFull) 0L else tokenStorage.getLastSyncTimestamp()
            val response = apiService.pullSyncChanges(lastSync)
            if (!response.isSuccessful) {
                return@withContext SyncRunResult(
                    success = false,
                    message = "خطای سرور در دریافت تغییرات (${response.code()})"
                )
            }
            val payload = response.body() ?: return@withContext SyncRunResult(success = true, pulledCount = 0)
            val pulledCount = applyPulledPayload(payload)
            if (payload.serverTimestamp > lastSync) {
                tokenStorage.setLastSyncTimestamp(payload.serverTimestamp)
            }
            if (payload.serverVersion > tokenStorage.getLastServerVersion()) {
                tokenStorage.setLastServerVersion(payload.serverVersion)
            }
            SyncRunResult(
                success = true,
                pulledCount = pulledCount,
                serverTimestamp = payload.serverTimestamp,
                message = "دریافت $pulledCount تغییر از سرور"
            )
        } catch (e: Exception) {
            SyncRunResult(
                success = false,
                message = e.message ?: "خطای شبکه هنگام دریافت تغییرات"
            )
        }
    }

    /**
     * Write the public course catalogue (GET /api/courses + /api/categories)
     * into Room. Used as a guaranteed fallback when the authenticated
     * incremental sync is rejected or a token is missing, so newly created
     * courses still reach the app.
     */
    suspend fun applyPublicCatalog(
        courses: List<com.example.data.remote.TopicDto>,
        categories: List<com.example.data.remote.CategoryDto>
    ): Int = withContext(Dispatchers.IO) {
        applyPulledPayload(
            SyncPullResponseDto(
                // 0 keeps the incremental sync cursor untouched: this fallback
                // must never advance lastSync to the device clock.
                serverTimestamp = 0L,
                serverVersion = tokenStorage.getLastServerVersion(),
                categories = categories,
                courses = courses
            )
        )
    }

    private suspend fun applyPulledPayload(payload: SyncPullResponseDto): Int {
        var count = 0
        val lessonDao = database.lessonDao()
        val scenarioDao = database.emergencyScenarioDao()
        val resourceDao = database.cachedResourceDao()
        val examDao = database.cachedExamDao()
        val centerDao = database.redCrescentCenterDao()
        val smsDao = database.emergencySmsTemplateDao()
        val attemptDao = database.examAttemptDao()
        val procedureDao = database.firstAidProcedureDao()

        if (payload.categories.isNotEmpty()) {
            val cats = payload.categories.map { c ->
                ProcedureCategoryEntity(
                    id = c.id,
                    title = c.title,
                    description = c.description,
                    iconName = c.iconName,
                    priorityOrder = c.priorityOrder,
                    isEmergencyCritical = c.isEmergencyCritical,
                    lastUpdated = c.updatedAt,
                    uuid = c.id,
                    syncStatus = SyncStatus.SYNCED,
                    operationType = SyncOperation.UPDATE,
                    lastModified = c.updatedAt,
                    serverId = c.id,
                    version = c.version,
                    isDeleted = c.isDeleted
                )
            }
            procedureDao.upsertCategories(cats)
            count += cats.size
        }

        payload.courses.forEach { course ->
            val local = lessonDao.getLessonById(course.id)
            if (shouldAcceptServerRecord(local?.lastModified, local?.syncStatus, course.updatedAt)) {
                val stepsJson = JSONArray().apply {
                    course.steps.forEachIndexed { idx, stepText ->
                        val separator = stepText.indexOf(": ")
                        val stepTitle = if (separator > 0) stepText.substring(0, separator).trim() else "گام ${idx + 1}"
                        val stepDesc = if (separator > 0) stepText.substring(separator + 2).trim() else stepText
                        put(JSONObject().apply {
                            put("stepNumber", idx + 1)
                            put("title", stepTitle.ifBlank { "گام ${idx + 1}" })
                            put("description", stepDesc)
                            put("caution", "")
                        })
                    }
                }.toString()
                lessonDao.insertLesson(
                    LessonEntity(
                        id = course.id,
                        title = course.title,
                        shortDesc = course.shortDesc,
                        category = course.category,
                        iconName = course.iconName,
                        points = course.points,
                        overview = course.overview,
                        stepsJson = stepsJson,
                        dosJson = JSONArray(course.dos).toString(),
                        dontsJson = JSONArray(course.donts).toString(),
                        emergencyTipsJson = JSONArray(course.emergencyTips).toString(),
                        isDownloaded = local?.isDownloaded ?: false,
                        isCompleted = local?.isCompleted ?: false,
                        lastUpdated = course.updatedAt,
                        uuid = course.uuid,
                        syncStatus = SyncStatus.SYNCED,
                        operationType = if (course.isDeleted) SyncOperation.DELETE else SyncOperation.UPDATE,
                        lastModified = course.updatedAt,
                        serverId = course.id,
                        version = course.version,
                        isDeleted = course.isDeleted
                    )
                )
                count++
            }
        }

        payload.scenarios.forEach { scenario ->
            val local = scenarioDao.getScenarioById(scenario.id)
            if (shouldAcceptServerRecord(local?.lastModified, local?.syncStatus, scenario.updatedAt)) {
                scenarioDao.insertScenarios(
                    listOf(
                        EmergencyScenarioEntity(
                            id = scenario.id,
                            title = scenario.title,
                            subtitle = scenario.subtitle,
                            category = scenario.category,
                            targetGroup = scenario.targetGroup,
                            iconName = scenario.iconName,
                            severity = scenario.severity,
                            priorityAction = scenario.priorityAction,
                            overview = scenario.overview,
                            stepsJson = JSONArray(scenario.steps).toString(),
                            warningNotesJson = JSONArray(scenario.warningNotes).toString(),
                            callNumber = scenario.callNumber,
                            isAvailableOffline = true,
                            lastUpdated = scenario.updatedAt,
                            uuid = scenario.uuid,
                            syncStatus = SyncStatus.SYNCED,
                            operationType = if (scenario.isDeleted) SyncOperation.DELETE else SyncOperation.UPDATE,
                            lastModified = scenario.updatedAt,
                            serverId = scenario.id,
                            version = scenario.version,
                            isDeleted = scenario.isDeleted
                        )
                    )
                )
                count++
            }
        }

        payload.resources.forEach { res ->
            val local = resourceDao.getResourceById(res.id)
            if (shouldAcceptServerRecord(local?.lastModified, local?.syncStatus, res.updatedAt)) {
                resourceDao.upsertResource(
                    CachedResourceEntity(
                        id = res.id,
                        instructorId = res.instructorNationalCode,
                        instructorName = res.instructorName,
                        instructorNationalCode = res.instructorNationalCode,
                        province = res.province,
                        scope = res.scope,
                        title = res.title,
                        description = res.description,
                        fileType = res.fileType,
                        fileName = res.fileName,
                        fileSize = res.fileSize,
                        fileRemoteUrl = res.fileUrl,
                        localFilePath = if (local?.checksumSha256 == res.checksumSha256) local.localFilePath else "",
                        mimeType = res.mimeType,
                        allowDownload = res.allowDownload,
                        downloadCount = res.downloadCount,
                        uploadDate = res.uploadDate,
                        isCachedLocally = local?.checksumSha256 == res.checksumSha256 && local.isCachedLocally,
                        fileId = res.fileId.ifBlank { res.id },
                        checksumSha256 = res.checksumSha256,
                        uuid = res.uuid,
                        syncStatus = SyncStatus.SYNCED,
                        operationType = if (res.isDeleted) SyncOperation.DELETE else SyncOperation.UPDATE,
                        lastModified = res.updatedAt,
                        serverId = res.id,
                        version = res.version,
                        isDeleted = res.isDeleted
                    )
                )
                count++
            }
        }

        payload.quizzes.forEach { quiz ->
            val local = examDao.getExamById(quiz.id)
            if (shouldAcceptServerRecord(local?.lastModified, local?.syncStatus, quiz.updatedAt)) {
                examDao.upsertExam(
                    CachedExamEntity(
                        id = quiz.id,
                        instructorId = quiz.instructorId,
                        instructorName = quiz.instructorName,
                        instructorProvince = quiz.instructorProvince,
                        scope = quiz.scope,
                        title = quiz.title,
                        description = quiz.description,
                        timeLimitMinutes = quiz.timeLimitMinutes,
                        questionsJson = serializeQuizQuestions(quiz.questions),
                        isActive = quiz.isActive,
                        isPremium = quiz.isPremium,
                        priceRials = quiz.priceRials,
                        category = quiz.category,
                        passThreshold = quiz.passThreshold,
                        uuid = quiz.uuid,
                        syncStatus = SyncStatus.SYNCED,
                        operationType = if (quiz.isDeleted) SyncOperation.DELETE else SyncOperation.UPDATE,
                        lastModified = quiz.updatedAt,
                        serverId = quiz.id,
                        version = quiz.version,
                        isDeleted = quiz.isDeleted
                    )
                )
                count++
            }
        }

        payload.centres.forEach { c ->
            val local = centerDao.getCenterById(c.id)
            if (shouldAcceptServerRecord(local?.lastModified, local?.syncStatus, c.updatedAt)) {
                centerDao.upsertCenter(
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
                        addedByInstructorCode = c.addedByInstructorCode,
                        createdAt = c.updatedAt,
                        uuid = c.uuid,
                        syncStatus = SyncStatus.SYNCED,
                        operationType = if (c.isDeleted) SyncOperation.DELETE else SyncOperation.UPDATE,
                        lastModified = c.updatedAt,
                        serverId = c.id,
                        version = c.version,
                        isDeleted = c.isDeleted
                    )
                )
                count++
            }
        }

        payload.smsTemplates.forEach { tpl ->
            val local = smsDao.getTemplateById(tpl.id)
            if (shouldAcceptServerRecord(local?.lastModified, local?.syncStatus, tpl.updatedAt)) {
                smsDao.upsertTemplate(
                    EmergencySmsTemplateEntity(
                        id = tpl.id,
                        title = tpl.title,
                        category = tpl.category,
                        severity = tpl.severity,
                        messageBody = tpl.messageBody,
                        victimStatusHint = tpl.victimStatusHint,
                        targetNumber = tpl.targetNumber,
                        isCustom = tpl.isCustom,
                        usageCount = tpl.usageCount,
                        updatedAt = tpl.updatedAt,
                        uuid = tpl.uuid,
                        syncStatus = SyncStatus.SYNCED,
                        operationType = if (tpl.isDeleted) SyncOperation.DELETE else SyncOperation.UPDATE,
                        lastModified = tpl.updatedAt,
                        serverId = tpl.id,
                        version = tpl.version,
                        isDeleted = tpl.isDeleted
                    )
                )
                count++
            }
        }

        payload.attempts.forEach { attempt ->
            val local = attemptDao.getAttemptById(attempt.id)
            if (local == null || attempt.updatedAt > local.lastModified) {
                attemptDao.upsertAttempt(
                    ExamAttemptEntity(
                        id = attempt.id,
                        examId = attempt.examId,
                        examTitle = attempt.examTitle,
                        userNationalCode = attempt.userNationalCode,
                        scorePercentage = attempt.scorePercentage,
                        correctCount = attempt.correctCount,
                        totalCount = attempt.totalCount,
                        passed = attempt.passed,
                        answersJson = attempt.answersJson,
                        takenOnPlatform = attempt.platform,
                        completedAt = attempt.completedAt,
                        uuid = attempt.id,
                        syncStatus = SyncStatus.SYNCED,
                        operationType = if (attempt.isDeleted) SyncOperation.DELETE else SyncOperation.UPDATE,
                        lastModified = attempt.updatedAt,
                        serverId = attempt.id,
                        version = attempt.version,
                        isDeleted = attempt.isDeleted
                    )
                )
                count++
            }
        }

        return count
    }

    private fun shouldAcceptServerRecord(
        localLastModified: Long?,
        localSyncStatus: String?,
        serverUpdatedAt: Long
    ): Boolean {
        if (localLastModified == null) return true
        val hasLocalPending = localSyncStatus == SyncStatus.PENDING || localSyncStatus == SyncStatus.FAILED
        if (hasLocalPending && localLastModified > serverUpdatedAt) {
            return false
        }
        return serverUpdatedAt > localLastModified || !hasLocalPending
    }

    suspend fun pushToServer(): SyncRunResult = withContext(Dispatchers.IO) {
        val pendingChanges = collectPendingChangesSorted()
        if (pendingChanges.isEmpty()) {
            return@withContext SyncRunResult(success = true, pushedCount = 0, message = "تغییر همگام‌سازی‌نشده‌ای وجود ندارد.")
        }

        return@withContext try {
            val request = SyncPushRequestDto(
                requestId = UUID.randomUUID().toString(),
                clientPlatform = "ANDROID",
                changes = pendingChanges
            )
            val response = apiService.pushSyncChanges(request)
            if (response.code() == 409) {
                val errorJson = response.errorBody()?.string().orEmpty()
                val parsed = runCatching { pushResponseAdapter.fromJson(errorJson) }.getOrNull()
                val conflicts = parsed?.conflicts.orEmpty()
                handlePushConflicts(conflicts, pendingChanges)
                return@withContext SyncRunResult(
                    success = true,
                    conflictCount = conflicts.size,
                    serverTimestamp = parsed?.serverTimestamp ?: System.currentTimeMillis(),
                    message = "تداخل همگام‌سازی تشخیص داده شد."
                )
            }

            if (!response.isSuccessful) {
                markAllFailed(pendingChanges)
                return@withContext SyncRunResult(
                    success = false,
                    message = "خطا در ارسال تغییرات (${response.code()})"
                )
            }

            val body = response.body() ?: return@withContext SyncRunResult(success = true, pushedCount = 0)
            body.applied.forEach { applied ->
                markEntitySynced(applied.entityType, applied.uuid, applied.serverId, applied.newVersion)
            }
            if (body.conflicts.isNotEmpty()) {
                handlePushConflicts(body.conflicts, pendingChanges)
            }
            cleanupPhysicallyDeletedRows()
            if (body.serverVersion > tokenStorage.getLastServerVersion()) {
                tokenStorage.setLastServerVersion(body.serverVersion)
            }

            SyncRunResult(
                success = true,
                pushedCount = body.applied.size,
                conflictCount = body.conflicts.size,
                serverTimestamp = body.serverTimestamp,
                message = "ارسال ${body.applied.size} تغییر به سرور انجام شد."
            )
        } catch (e: Exception) {
            markAllFailed(pendingChanges)
            SyncRunResult(
                success = false,
                message = e.message ?: "خطای شبکه در ارسال تغییرات"
            )
        }
    }

    private suspend fun collectPendingChangesSorted(): List<SyncChangeItemDto> {
        val changes = mutableListOf<SyncChangeItemDto>()

        database.lessonDao().getPendingSyncLessons().forEach { lesson ->
            val steps = runCatching {
                val arr = JSONArray(lesson.stepsJson)
                (0 until arr.length()).map { i ->
                    val obj = arr.optJSONObject(i)
                    if (obj == null) {
                        arr.optString(i)
                    } else {
                        val title = obj.optString("title")
                        val desc = obj.optString("description")
                        if (title.isBlank() || title.startsWith("گام")) desc else "$title: $desc"
                    }
                }
            }.getOrDefault(emptyList())
            val payload = JSONObject().apply {
                put("id", lesson.id)
                put("uuid", lesson.uuid)
                put("title", lesson.title)
                put("shortDesc", lesson.shortDesc)
                put("category", lesson.category)
                put("iconName", lesson.iconName)
                put("points", lesson.points)
                put("overview", lesson.overview)
                put("steps", JSONArray(steps))
                put("dos", safeJsonArray(lesson.dosJson))
                put("donts", safeJsonArray(lesson.dontsJson))
                put("emergencyTips", safeJsonArray(lesson.emergencyTipsJson))
                put("isDeleted", lesson.isDeleted)
            }.toString()
            changes.add(
                SyncChangeItemDto(
                    entityType = ENTITY_COURSE,
                    uuid = lesson.uuid,
                    operationType = lesson.operationType,
                    version = lesson.version,
                    lastModified = lesson.lastModified,
                    payloadJson = payload
                )
            )
        }

        database.cachedResourceDao().getPendingSyncResources().forEach { res ->
            val payload = JSONObject().apply {
                put("id", res.id)
                put("instructorId", res.instructorId)
                put("instructorName", res.instructorName)
                put("instructorNationalCode", res.instructorNationalCode)
                put("province", res.province)
                put("scope", res.scope)
                put("title", res.title)
                put("description", res.description)
                put("fileType", res.fileType)
                put("fileName", res.fileName)
                put("fileSize", res.fileSize)
                put("fileUrl", res.fileRemoteUrl)
                put("mimeType", res.mimeType)
                put("allowDownload", res.allowDownload)
                put("checksumSha256", res.checksumSha256)
                put("uploadDate", res.uploadDate)
                put("isDeleted", res.isDeleted)
            }.toString()
            changes.add(
                SyncChangeItemDto(
                    entityType = ENTITY_RESOURCE,
                    uuid = res.uuid,
                    operationType = res.operationType,
                    version = res.version,
                    lastModified = res.lastModified,
                    payloadJson = payload
                )
            )
        }

        database.cachedExamDao().getPendingSyncExams().forEach { exam ->
            val payload = JSONObject().apply {
                put("id", exam.id)
                put("instructorId", exam.instructorId)
                put("instructorName", exam.instructorName)
                put("instructorProvince", exam.instructorProvince)
                put("scope", exam.scope)
                put("title", exam.title)
                put("description", exam.description)
                put("category", exam.category)
                put("timeLimitMinutes", exam.timeLimitMinutes)
                put("passThreshold", exam.passThreshold)
                put("questionsJson", exam.questionsJson)
                put("isActive", exam.isActive)
                put("isPremium", exam.isPremium)
                put("priceRials", exam.priceRials)
                put("isDeleted", exam.isDeleted)
            }.toString()
            changes.add(
                SyncChangeItemDto(
                    entityType = ENTITY_QUIZ,
                    uuid = exam.uuid,
                    operationType = exam.operationType,
                    version = exam.version,
                    lastModified = exam.lastModified,
                    payloadJson = payload
                )
            )
        }

        database.redCrescentCenterDao().getPendingSyncCenters().forEach { center ->
            val payload = JSONObject().apply {
                put("id", center.id)
                put("province", center.province)
                put("city", center.city)
                put("title", center.title)
                put("address", center.address)
                put("phone", center.phone)
                put("is24h", center.is24h)
                put("latitude", center.latitude)
                put("longitude", center.longitude)
                put("emergencyType", center.emergencyType)
                put("addedByInstructorCode", center.addedByInstructorCode)
                put("isDeleted", center.isDeleted)
            }.toString()
            changes.add(
                SyncChangeItemDto(
                    entityType = ENTITY_CENTRE,
                    uuid = center.uuid,
                    operationType = center.operationType,
                    version = center.version,
                    lastModified = center.lastModified,
                    payloadJson = payload
                )
            )
        }

        database.emergencySmsTemplateDao().getPendingSyncTemplates().forEach { tpl ->
            val payload = JSONObject().apply {
                put("id", tpl.id)
                put("title", tpl.title)
                put("category", tpl.category)
                put("severity", tpl.severity)
                put("messageBody", tpl.messageBody)
                put("victimStatusHint", tpl.victimStatusHint)
                put("targetNumber", tpl.targetNumber)
                put("isCustom", tpl.isCustom)
                put("usageCount", tpl.usageCount)
                put("isDeleted", tpl.isDeleted)
            }.toString()
            changes.add(
                SyncChangeItemDto(
                    entityType = ENTITY_SMS_TEMPLATE,
                    uuid = tpl.uuid,
                    operationType = tpl.operationType,
                    version = tpl.version,
                    lastModified = tpl.lastModified,
                    payloadJson = payload
                )
            )
        }

        database.examAttemptDao().getPendingSyncAttempts().forEach { attempt ->
            val payload = JSONObject().apply {
                put("id", attempt.id)
                put("examId", attempt.examId)
                put("examTitle", attempt.examTitle)
                put("userNationalCode", attempt.userNationalCode)
                put("scorePercentage", attempt.scorePercentage)
                put("correctCount", attempt.correctCount)
                put("totalCount", attempt.totalCount)
                put("passed", attempt.passed)
                put("answersJson", attempt.answersJson)
                put("platform", attempt.takenOnPlatform)
                put("completedAt", attempt.completedAt)
                put("isDeleted", attempt.isDeleted)
            }.toString()
            changes.add(
                SyncChangeItemDto(
                    entityType = ENTITY_ATTEMPT,
                    uuid = attempt.uuid,
                    operationType = attempt.operationType,
                    version = attempt.version,
                    lastModified = attempt.lastModified,
                    payloadJson = payload
                )
            )
        }

        return changes.sortedBy { it.lastModified }
    }

    fun resolvePolicyForEntity(entityType: String): ConflictPolicy {
        return when (entityType) {
            ENTITY_COURSE, ENTITY_SCENARIO, ENTITY_ATTEMPT -> ConflictPolicy.SERVER_WINS
            ENTITY_SMS_TEMPLATE, ENTITY_USER_PROFILE -> ConflictPolicy.LOCAL_WINS
            ENTITY_RESOURCE, ENTITY_QUIZ, ENTITY_CENTRE ->
                if (instructorManualConflictEnabled) ConflictPolicy.MANUAL else ConflictPolicy.SERVER_WINS
            else -> ConflictPolicy.SERVER_WINS
        }
    }

    private suspend fun handlePushConflicts(
        conflicts: List<SyncConflictItemDto>,
        sentChanges: List<SyncChangeItemDto>
    ) {
        val sentByKey = sentChanges.associateBy { "${it.entityType}:${it.uuid}" }
        val conflictDao = database.syncConflictDao()

        conflicts.forEach { conflict ->
            val localChange = sentByKey["${conflict.entityType}:${conflict.uuid}"]
            val policy = resolvePolicyForEntity(conflict.entityType)
            when (policy) {
                ConflictPolicy.SERVER_WINS -> {
                    applyServerConflictPayload(conflict.entityType, conflict.uuid, conflict.serverPayloadJson, conflict.serverVersion, conflict.serverUpdatedAt)
                }
                ConflictPolicy.LOCAL_WINS -> {
                    // Bump local version above serverVersion so next push succeeds cleanly
                    bumpLocalVersionForRetry(conflict.entityType, conflict.uuid, conflict.serverVersion + 1)
                }
                ConflictPolicy.MANUAL -> {
                    conflictDao.upsertConflict(
                        SyncConflictEntity(
                            id = "conf_${conflict.entityType}_${conflict.uuid}",
                            entityType = conflict.entityType,
                            entityUuid = conflict.uuid,
                            title = conflict.title.ifBlank { conflict.uuid },
                            localPayloadJson = localChange?.payloadJson ?: "{}",
                            serverPayloadJson = conflict.serverPayloadJson,
                            localUpdatedAt = localChange?.lastModified ?: System.currentTimeMillis(),
                            serverUpdatedAt = conflict.serverUpdatedAt,
                            resolutionPolicy = ConflictPolicy.MANUAL.name,
                            status = ConflictStatus.OPEN
                        )
                    )
                }
            }
        }
    }

    suspend fun resolveConflict(conflictId: String, keepLocal: Boolean): Boolean = withContext(Dispatchers.IO) {
        val conflictDao = database.syncConflictDao()
        val conflict = conflictDao.getConflictById(conflictId) ?: return@withContext false
        if (keepLocal) {
            val serverVer = runCatching {
                JSONObject(conflict.serverPayloadJson).optInt("version", 1)
            }.getOrDefault(1)
            bumpLocalVersionForRetry(conflict.entityType, conflict.entityUuid, serverVer + 1)
            conflictDao.updateConflictStatus(conflictId, ConflictStatus.RESOLVED_LOCAL)
        } else {
            val serverVer = runCatching {
                JSONObject(conflict.serverPayloadJson).optInt("version", 1)
            }.getOrDefault(1)
            applyServerConflictPayload(
                conflict.entityType,
                conflict.entityUuid,
                conflict.serverPayloadJson,
                serverVer,
                conflict.serverUpdatedAt
            )
            conflictDao.updateConflictStatus(conflictId, ConflictStatus.RESOLVED_SERVER)
        }
        true
    }

    private suspend fun bumpLocalVersionForRetry(entityType: String, uuid: String, nextVersion: Int) {
        val now = System.currentTimeMillis()
        when (entityType) {
            ENTITY_RESOURCE -> {
                val item = database.cachedResourceDao().getResourceById(uuid) ?: return
                database.cachedResourceDao().upsertResource(
                    item.copy(version = nextVersion, syncStatus = SyncStatus.PENDING, lastModified = now)
                )
            }
            ENTITY_QUIZ -> {
                val item = database.cachedExamDao().getExamById(uuid) ?: return
                database.cachedExamDao().upsertExam(
                    item.copy(version = nextVersion, syncStatus = SyncStatus.PENDING, lastModified = now)
                )
            }
            ENTITY_CENTRE -> {
                val item = database.redCrescentCenterDao().getCenterById(uuid) ?: return
                database.redCrescentCenterDao().upsertCenter(
                    item.copy(version = nextVersion, syncStatus = SyncStatus.PENDING, lastModified = now)
                )
            }
            ENTITY_SMS_TEMPLATE -> {
                val item = database.emergencySmsTemplateDao().getTemplateById(uuid) ?: return
                database.emergencySmsTemplateDao().upsertTemplate(
                    item.copy(version = nextVersion, syncStatus = SyncStatus.PENDING, lastModified = now)
                )
            }
        }
    }

    private suspend fun applyServerConflictPayload(
        entityType: String,
        uuid: String,
        serverJson: String,
        serverVersion: Int,
        serverUpdatedAt: Long
    ) {
        val obj = runCatching { JSONObject(serverJson) }.getOrNull() ?: return
        when (entityType) {
            ENTITY_RESOURCE -> {
                database.cachedResourceDao().upsertResource(
                    CachedResourceEntity(
                        id = obj.optString("id", uuid),
                        instructorId = obj.optString("instructorId"),
                        instructorName = obj.optString("instructorName"),
                        instructorNationalCode = obj.optString("instructorNationalCode"),
                        province = obj.optString("province"),
                        scope = obj.optString("scope", "PROVINCIAL"),
                        title = obj.optString("title"),
                        description = obj.optString("description"),
                        fileType = obj.optString("fileType", "PDF"),
                        fileName = obj.optString("fileName"),
                        fileSize = obj.optString("fileSize"),
                        fileRemoteUrl = obj.optString("fileUrl"),
                        allowDownload = obj.optBoolean("allowDownload", true),
                        checksumSha256 = obj.optString("checksumSha256"),
                        uploadDate = obj.optString("uploadDate"),
                        uuid = uuid,
                        syncStatus = SyncStatus.SYNCED,
                        operationType = SyncOperation.UPDATE,
                        lastModified = serverUpdatedAt,
                        serverId = obj.optString("id", uuid),
                        version = serverVersion,
                        isDeleted = obj.optBoolean("isDeleted", false)
                    )
                )
            }
            ENTITY_QUIZ -> {
                database.cachedExamDao().upsertExam(
                    CachedExamEntity(
                        id = obj.optString("id", uuid),
                        instructorId = obj.optString("instructorId"),
                        instructorName = obj.optString("instructorName"),
                        instructorProvince = obj.optString("instructorProvince"),
                        scope = obj.optString("scope", "PROVINCIAL"),
                        title = obj.optString("title"),
                        description = obj.optString("description"),
                        timeLimitMinutes = obj.optInt("timeLimitMinutes", 15),
                        questionsJson = obj.optString("questionsJson", "[]"),
                        isActive = obj.optBoolean("isActive", true),
                        isPremium = obj.optBoolean("isPremium", false),
                        priceRials = obj.optLong("priceRials", 0L),
                        category = obj.optString("category", "تخصصی"),
                        passThreshold = obj.optInt("passThreshold", 70),
                        uuid = uuid,
                        syncStatus = SyncStatus.SYNCED,
                        operationType = SyncOperation.UPDATE,
                        lastModified = serverUpdatedAt,
                        serverId = obj.optString("id", uuid),
                        version = serverVersion,
                        isDeleted = obj.optBoolean("isDeleted", false)
                    )
                )
            }
            ENTITY_CENTRE -> {
                database.redCrescentCenterDao().upsertCenter(
                    RedCrescentCenterEntity(
                        id = obj.optString("id", uuid),
                        province = obj.optString("province"),
                        city = obj.optString("city"),
                        title = obj.optString("title"),
                        address = obj.optString("address"),
                        phone = obj.optString("phone"),
                        is24h = obj.optBoolean("is24h", true),
                        latitude = obj.optDouble("latitude", 35.6892),
                        longitude = obj.optDouble("longitude", 51.3890),
                        emergencyType = obj.optString("emergencyType"),
                        addedByInstructorCode = obj.optString("addedByInstructorCode"),
                        uuid = uuid,
                        syncStatus = SyncStatus.SYNCED,
                        operationType = SyncOperation.UPDATE,
                        lastModified = serverUpdatedAt,
                        serverId = obj.optString("id", uuid),
                        version = serverVersion,
                        isDeleted = obj.optBoolean("isDeleted", false)
                    )
                )
            }
            ENTITY_ATTEMPT -> {
                database.examAttemptDao().upsertAttempt(
                    ExamAttemptEntity(
                        id = obj.optString("id", uuid),
                        examId = obj.optString("examId"),
                        examTitle = obj.optString("examTitle"),
                        userNationalCode = obj.optString("userNationalCode"),
                        scorePercentage = obj.optInt("scorePercentage"),
                        correctCount = obj.optInt("correctCount"),
                        totalCount = obj.optInt("totalCount"),
                        passed = obj.optBoolean("passed"),
                        answersJson = obj.optString("answersJson", "{}"),
                        takenOnPlatform = obj.optString("platform", "WEB"),
                        completedAt = obj.optLong("completedAt", serverUpdatedAt),
                        uuid = uuid,
                        syncStatus = SyncStatus.SYNCED,
                        operationType = SyncOperation.UPDATE,
                        lastModified = serverUpdatedAt,
                        serverId = obj.optString("id", uuid),
                        version = serverVersion,
                        isDeleted = obj.optBoolean("isDeleted", false)
                    )
                )
            }
        }
    }

    private suspend fun markEntitySynced(entityType: String, uuid: String, serverId: String, newVersion: Int) {
        when (entityType) {
            ENTITY_RESOURCE -> database.cachedResourceDao().markSynced(uuid, serverId, newVersion)
            ENTITY_QUIZ -> database.cachedExamDao().markSynced(uuid, serverId, newVersion)
            ENTITY_CENTRE -> database.redCrescentCenterDao().markSynced(uuid, serverId, newVersion)
            ENTITY_SMS_TEMPLATE -> database.emergencySmsTemplateDao().markSynced(uuid, serverId, newVersion)
            ENTITY_ATTEMPT -> database.examAttemptDao().markSynced(uuid, serverId, newVersion)
            ENTITY_COURSE -> database.lessonDao().markSynced(uuid, serverId, newVersion)
            ENTITY_SCENARIO -> database.emergencyScenarioDao().markSynced(uuid, serverId, newVersion)
        }
    }

    private suspend fun markAllFailed(changes: List<SyncChangeItemDto>) {
        changes.forEach { ch ->
            when (ch.entityType) {
                ENTITY_RESOURCE -> database.cachedResourceDao().markSyncFailed(ch.uuid)
                ENTITY_QUIZ -> database.cachedExamDao().markSyncFailed(ch.uuid)
                ENTITY_CENTRE -> database.redCrescentCenterDao().markSyncFailed(ch.uuid)
                ENTITY_ATTEMPT -> database.examAttemptDao().markSyncFailed(ch.uuid)
            }
        }
    }

    private suspend fun cleanupPhysicallyDeletedRows() {
        database.cachedResourceDao().physicallyDeleteSyncedDeleted()
        database.cachedExamDao().physicallyDeleteSyncedDeleted()
        database.redCrescentCenterDao().physicallyDeleteSyncedDeleted()
        database.emergencySmsTemplateDao().physicallyDeleteSyncedDeleted()
        database.examAttemptDao().physicallyDeleteSyncedDeleted()
        database.lessonDao().physicallyDeleteSyncedDeleted()
        database.emergencyScenarioDao().physicallyDeleteSyncedDeleted()
    }

    private fun safeJsonArray(json: String?): JSONArray =
        runCatching { JSONArray(json ?: "[]") }.getOrDefault(JSONArray())

    private fun serializeQuizQuestions(questions: List<QuizQuestionDto>): String {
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

    companion object {
        const val ENTITY_COURSE = "COURSE"
        const val ENTITY_SCENARIO = "SCENARIO"
        const val ENTITY_RESOURCE = "RESOURCE"
        const val ENTITY_QUIZ = "QUIZ"
        const val ENTITY_CENTRE = "CENTRE"
        const val ENTITY_SMS_TEMPLATE = "SMS_TEMPLATE"
        const val ENTITY_ATTEMPT = "ATTEMPT"
        const val ENTITY_USER_PROFILE = "USER_PROFILE"
    }
}
