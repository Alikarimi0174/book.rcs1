package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LessonDao {
    @Query("SELECT * FROM lessons WHERE isDeleted = 0 ORDER BY lastUpdated DESC")
    fun getAllLessons(): Flow<List<LessonEntity>>

    @Query(
        """
        SELECT * FROM lessons
        WHERE isDeleted = 0
        AND (:category = 'همه' OR category = :category)
        AND (:onlySaved = 0 OR isDownloaded = 1)
        AND (
            :query = '' OR
            title LIKE '%' || :query || '%' OR
            category LIKE '%' || :query || '%' OR
            shortDesc LIKE '%' || :query || '%' OR
            overview LIKE '%' || :query || '%'
        )
        ORDER BY lastUpdated DESC
        """
    )
    fun searchLessons(query: String, category: String, onlySaved: Boolean = false): Flow<List<LessonEntity>>

    @Query("SELECT DISTINCT category FROM lessons WHERE isDeleted = 0 AND category != '' ORDER BY category ASC")
    fun observeLessonCategories(): Flow<List<String>>

    @Query("SELECT * FROM lessons WHERE id = :id LIMIT 1")
    suspend fun getLessonById(id: String): LessonEntity?

    @Query("SELECT * FROM lessons WHERE isDeleted = 0 AND isDownloaded = 1")
    fun getDownloadedLessons(): Flow<List<LessonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(lessons: List<LessonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLesson(lesson: LessonEntity)

    @Query("UPDATE lessons SET isDownloaded = :isDownloaded WHERE id = :id")
    suspend fun updateDownloadStatus(id: String, isDownloaded: Boolean)

    @Query("UPDATE lessons SET isDownloaded = :isDownloaded")
    suspend fun updateAllDownloadStatus(isDownloaded: Boolean)

    @Query("UPDATE lessons SET isCompleted = :isCompleted, syncStatus = 'PENDING', operationType = 'UPDATE', lastModified = :now WHERE id = :id")
    suspend fun updateCompletionStatus(id: String, isCompleted: Boolean, now: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM lessons WHERE isDeleted = 0")
    suspend fun getLessonCount(): Int

    @Query("SELECT COUNT(*) FROM lessons WHERE isDeleted = 0 AND isDownloaded = 1")
    fun observeDownloadedCount(): Flow<Int>

    @Query("SELECT * FROM lessons WHERE syncStatus IN ('PENDING', 'FAILED') ORDER BY lastModified ASC")
    suspend fun getPendingSyncLessons(): List<LessonEntity>

    @Query("UPDATE lessons SET syncStatus = 'SYNCED', serverId = :serverId, version = :version WHERE id = :id")
    suspend fun markSynced(id: String, serverId: String, version: Int)

    @Query("UPDATE lessons SET syncStatus = 'FAILED' WHERE id = :id")
    suspend fun markSyncFailed(id: String)

    @Query("DELETE FROM lessons WHERE isDeleted = 1 AND syncStatus = 'SYNCED'")
    suspend fun physicallyDeleteSyncedDeleted()
}

@Dao
interface EmergencyScenarioDao {
    @Query("SELECT * FROM emergency_scenarios WHERE isDeleted = 0")
    fun getAllScenarios(): Flow<List<EmergencyScenarioEntity>>

    @Query(
        """
        SELECT * FROM emergency_scenarios
        WHERE isDeleted = 0
        AND (:category = 'همه' OR category = :category)
        AND (:onlyOffline = 0 OR isAvailableOffline = 1)
        AND (
            :query = '' OR
            title LIKE '%' || :query || '%' OR
            category LIKE '%' || :query || '%' OR
            subtitle LIKE '%' || :query || '%' OR
            targetGroup LIKE '%' || :query || '%' OR
            overview LIKE '%' || :query || '%' OR
            priorityAction LIKE '%' || :query || '%'
        )
        ORDER BY lastUpdated DESC
        """
    )
    fun searchScenarios(query: String, category: String = "همه", onlyOffline: Boolean = true): Flow<List<EmergencyScenarioEntity>>

    @Query("SELECT * FROM emergency_scenarios WHERE id = :id LIMIT 1")
    suspend fun getScenarioById(id: String): EmergencyScenarioEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScenarios(scenarios: List<EmergencyScenarioEntity>)

    @Query("UPDATE emergency_scenarios SET isAvailableOffline = :isAvailable")
    suspend fun updateAllOfflineAvailability(isAvailable: Boolean)

    @Query("SELECT COUNT(*) FROM emergency_scenarios WHERE isDeleted = 0")
    suspend fun getScenarioCount(): Int

    @Query("SELECT * FROM emergency_scenarios WHERE syncStatus IN ('PENDING', 'FAILED') ORDER BY lastModified ASC")
    suspend fun getPendingSyncScenarios(): List<EmergencyScenarioEntity>

    @Query("UPDATE emergency_scenarios SET syncStatus = 'SYNCED', serverId = :serverId, version = :version WHERE id = :id")
    suspend fun markSynced(id: String, serverId: String, version: Int)

    @Query("DELETE FROM emergency_scenarios WHERE isDeleted = 1 AND syncStatus = 'SYNCED'")
    suspend fun physicallyDeleteSyncedDeleted()
}

@Dao
interface UserAccountDao {
    @Query("SELECT * FROM registered_users WHERE isDeleted = 0 AND nationalCode = :nationalCode LIMIT 1")
    suspend fun findByNationalCode(nationalCode: String): RegisteredUserEntity?

    @Query("SELECT * FROM registered_users WHERE isDeleted = 0 AND mobileNumber = :mobileNumber LIMIT 1")
    suspend fun findByMobile(mobileNumber: String): RegisteredUserEntity?

    @Query("SELECT * FROM registered_users WHERE isDeleted = 0 AND nationalCode = :nationalCode AND mobileNumber = :mobileNumber AND role = :role LIMIT 1")
    suspend fun authenticate(nationalCode: String, mobileNumber: String, role: String): RegisteredUserEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM registered_users WHERE isDeleted = 0 AND nationalCode = :nationalCode)")
    suspend fun isNationalCodeRegistered(nationalCode: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM registered_users WHERE isDeleted = 0 AND mobileNumber = :mobileNumber)")
    suspend fun isMobileRegistered(mobileNumber: String): Boolean

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: RegisteredUserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: RegisteredUserEntity)

    @Query("UPDATE registered_users SET role = :role, licenseId = :licenseId, activityProvince = :activityProvince, birthPlace = :birthPlace, syncStatus = 'PENDING', operationType = 'UPDATE', lastModified = :now WHERE nationalCode = :nationalCode")
    suspend fun updateRoleAndLicense(
        nationalCode: String,
        role: String,
        licenseId: String,
        activityProvince: String,
        birthPlace: String,
        now: Long = System.currentTimeMillis()
    )

    @Query("SELECT * FROM registered_users WHERE isDeleted = 0")
    fun getAllRegisteredUsers(): Flow<List<RegisteredUserEntity>>

    @Query("DELETE FROM registered_users")
    suspend fun deleteAllUsers()

    @Query("SELECT * FROM registered_users WHERE syncStatus IN ('PENDING', 'FAILED') ORDER BY lastModified ASC")
    suspend fun getPendingSyncUsers(): List<RegisteredUserEntity>

    @Query("UPDATE registered_users SET syncStatus = 'SYNCED', serverId = :serverId, version = :version WHERE nationalCode = :nationalCode")
    suspend fun markSynced(nationalCode: String, serverId: String, version: Int)
}

@Dao
interface CachedResourceDao {
    @Query("SELECT * FROM cached_resources WHERE isDeleted = 0 ORDER BY lastModified DESC")
    fun getAllResources(): Flow<List<CachedResourceEntity>>

    @Query("SELECT * FROM cached_resources WHERE isDeleted = 0 ORDER BY lastModified DESC")
    suspend fun getAllResourcesOnce(): List<CachedResourceEntity>

    @Query("SELECT * FROM cached_resources WHERE id = :id LIMIT 1")
    suspend fun getResourceById(id: String): CachedResourceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResources(resources: List<CachedResourceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResource(resource: CachedResourceEntity)

    @Update
    suspend fun updateResource(resource: CachedResourceEntity)

    @Query("UPDATE cached_resources SET allowDownload = :allowDownload, syncStatus = 'PENDING', operationType = 'UPDATE', lastModified = :now WHERE id = :id")
    suspend fun updateDownloadPermission(id: String, allowDownload: Boolean, now: Long = System.currentTimeMillis())

    @Query("UPDATE cached_resources SET downloadCount = downloadCount + 1 WHERE id = :id")
    suspend fun incrementDownloadCount(id: String)

    @Query("UPDATE cached_resources SET isDeleted = 1, syncStatus = 'PENDING', operationType = 'DELETE', lastModified = :now WHERE id = :id")
    suspend fun softDeleteResource(id: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM cached_resources WHERE id = :id")
    suspend fun deleteResource(id: String)

    @Query("SELECT * FROM cached_resources WHERE syncStatus IN ('PENDING', 'FAILED') ORDER BY lastModified ASC")
    suspend fun getPendingSyncResources(): List<CachedResourceEntity>

    @Query("UPDATE cached_resources SET syncStatus = 'SYNCED', serverId = :serverId, version = :version WHERE id = :id")
    suspend fun markSynced(id: String, serverId: String, version: Int)

    @Query("UPDATE cached_resources SET syncStatus = 'FAILED' WHERE id = :id")
    suspend fun markSyncFailed(id: String)

    @Query("DELETE FROM cached_resources WHERE isDeleted = 1 AND syncStatus = 'SYNCED'")
    suspend fun physicallyDeleteSyncedDeleted()
}

@Dao
interface CachedExamDao {
    @Query("SELECT * FROM cached_exams WHERE isDeleted = 0 ORDER BY lastModified DESC")
    fun getAllExams(): Flow<List<CachedExamEntity>>

    @Query("SELECT * FROM cached_exams WHERE isDeleted = 0 ORDER BY lastModified DESC")
    suspend fun getAllExamsOnce(): List<CachedExamEntity>

    @Query("SELECT * FROM cached_exams WHERE id = :id LIMIT 1")
    suspend fun getExamById(id: String): CachedExamEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExams(exams: List<CachedExamEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExam(exam: CachedExamEntity)

    @Query("UPDATE cached_exams SET isActive = :isActive, syncStatus = 'PENDING', operationType = 'UPDATE', lastModified = :now WHERE id = :id")
    suspend fun updateExamStatus(id: String, isActive: Boolean, now: Long = System.currentTimeMillis())

    @Query("UPDATE cached_exams SET isPremium = :isPremium, syncStatus = 'PENDING', operationType = 'UPDATE', lastModified = :now WHERE id = :id")
    suspend fun updateExamPremium(id: String, isPremium: Boolean, now: Long = System.currentTimeMillis())

    @Query("UPDATE cached_exams SET isDeleted = 1, syncStatus = 'PENDING', operationType = 'DELETE', lastModified = :now WHERE id = :id")
    suspend fun softDeleteExam(id: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM cached_exams WHERE id = :id")
    suspend fun deleteExam(id: String)

    @Query("SELECT * FROM cached_exams WHERE syncStatus IN ('PENDING', 'FAILED') ORDER BY lastModified ASC")
    suspend fun getPendingSyncExams(): List<CachedExamEntity>

    @Query("UPDATE cached_exams SET syncStatus = 'SYNCED', serverId = :serverId, version = :version WHERE id = :id")
    suspend fun markSynced(id: String, serverId: String, version: Int)

    @Query("UPDATE cached_exams SET syncStatus = 'FAILED' WHERE id = :id")
    suspend fun markSyncFailed(id: String)

    @Query("DELETE FROM cached_exams WHERE isDeleted = 1 AND syncStatus = 'SYNCED'")
    suspend fun physicallyDeleteSyncedDeleted()
}

@Dao
interface FirstAidArticleDao {
    @Query("SELECT * FROM first_aid_articles WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    fun getAllArticles(): Flow<List<FirstAidArticleEntity>>

    @Query("SELECT * FROM first_aid_articles WHERE isDeleted = 0 AND isOfflineSaved = 1 ORDER BY updatedAt DESC")
    fun getOfflineSavedArticles(): Flow<List<FirstAidArticleEntity>>

    @Query(
        """
        SELECT * FROM first_aid_articles
        WHERE isDeleted = 0
        AND (:category = 'همه' OR category = :category)
        AND (:onlyOfflineSaved = 0 OR isOfflineSaved = 1)
        AND (
            :query = '' OR
            title LIKE '%' || :query || '%' OR
            category LIKE '%' || :query || '%' OR
            summary LIKE '%' || :query || '%' OR
            contentBody LIKE '%' || :query || '%' OR
            keywords LIKE '%' || :query || '%'
        )
        ORDER BY updatedAt DESC
        """
    )
    fun searchArticles(
        query: String,
        category: String = "همه",
        onlyOfflineSaved: Boolean = false
    ): Flow<List<FirstAidArticleEntity>>

    @Query("SELECT * FROM first_aid_articles WHERE id = :id LIMIT 1")
    suspend fun getArticleById(id: String): FirstAidArticleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArticle(article: FirstAidArticleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArticles(articles: List<FirstAidArticleEntity>)

    @Query("UPDATE first_aid_articles SET isOfflineSaved = :isSaved, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateOfflineSaved(id: String, isSaved: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE first_aid_articles SET isOfflineSaved = :isSaved, updatedAt = :updatedAt")
    suspend fun updateAllOfflineSaved(isSaved: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM first_aid_articles WHERE id = :id")
    suspend fun deleteArticleById(id: String)

    @Query("SELECT COUNT(*) FROM first_aid_articles WHERE isDeleted = 0")
    suspend fun getArticleCount(): Int

    @Query("SELECT COUNT(*) FROM first_aid_articles WHERE isDeleted = 0")
    fun observeTotalArticleCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM first_aid_articles WHERE isDeleted = 0 AND isOfflineSaved = 1")
    fun observeOfflineSavedCount(): Flow<Int>
}

@Dao
interface EmergencyProtocolDao {
    @Query("SELECT * FROM saved_emergency_protocols WHERE isDeleted = 0 ORDER BY savedAt DESC")
    fun getAllProtocols(): Flow<List<SavedEmergencyProtocolEntity>>

    @Query("SELECT * FROM saved_emergency_protocols WHERE isDeleted = 0 AND isSaved = 1 ORDER BY savedAt DESC")
    fun getSavedProtocols(): Flow<List<SavedEmergencyProtocolEntity>>

    @Query(
        """
        SELECT * FROM saved_emergency_protocols
        WHERE isDeleted = 0
        AND (:category = 'همه' OR category = :category)
        AND (:onlySaved = 0 OR isSaved = 1)
        AND (
            :query = '' OR
            title LIKE '%' || :query || '%' OR
            category LIKE '%' || :query || '%' OR
            targetGroup LIKE '%' || :query || '%' OR
            criticalAction LIKE '%' || :query || '%' OR
            emergencyTip LIKE '%' || :query || '%'
        )
        ORDER BY savedAt DESC
        """
    )
    fun searchProtocols(
        query: String,
        category: String = "همه",
        onlySaved: Boolean = false
    ): Flow<List<SavedEmergencyProtocolEntity>>

    @Query("SELECT * FROM saved_emergency_protocols WHERE id = :id LIMIT 1")
    suspend fun getProtocolById(id: String): SavedEmergencyProtocolEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProtocol(protocol: SavedEmergencyProtocolEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProtocols(protocols: List<SavedEmergencyProtocolEntity>)

    @Query("UPDATE saved_emergency_protocols SET isSaved = :isSaved, savedAt = :savedAt WHERE id = :id")
    suspend fun updateSavedStatus(id: String, isSaved: Boolean, savedAt: Long = System.currentTimeMillis())

    @Query("UPDATE saved_emergency_protocols SET isSaved = :isSaved, savedAt = :savedAt")
    suspend fun updateAllSavedStatus(isSaved: Boolean, savedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM saved_emergency_protocols WHERE id = :id")
    suspend fun deleteProtocolById(id: String)

    @Query("SELECT COUNT(*) FROM saved_emergency_protocols WHERE isDeleted = 0")
    suspend fun getProtocolCount(): Int

    @Query("SELECT COUNT(*) FROM saved_emergency_protocols WHERE isDeleted = 0")
    fun observeTotalProtocolCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM saved_emergency_protocols WHERE isDeleted = 0 AND isSaved = 1")
    fun observeSavedProtocolCount(): Flow<Int>
}

@Dao
interface RedCrescentCenterDao {
    @Query("SELECT * FROM red_crescent_centers WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun getAllCenters(): Flow<List<RedCrescentCenterEntity>>

    @Query(
        """
        SELECT * FROM red_crescent_centers
        WHERE isDeleted = 0 AND (
            :query = '' OR
            province LIKE '%' || :query || '%' OR
            city LIKE '%' || :query || '%' OR
            title LIKE '%' || :query || '%' OR
            address LIKE '%' || :query || '%'
        )
        ORDER BY createdAt DESC
        """
    )
    fun searchCenters(query: String): Flow<List<RedCrescentCenterEntity>>

    @Query("SELECT * FROM red_crescent_centers WHERE id = :id LIMIT 1")
    suspend fun getCenterById(id: String): RedCrescentCenterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCenter(center: RedCrescentCenterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCenters(centers: List<RedCrescentCenterEntity>)

    @Query("DELETE FROM red_crescent_centers WHERE id = :id")
    suspend fun deleteCenterById(id: String)

    @Query("SELECT COUNT(*) FROM red_crescent_centers WHERE isDeleted = 0")
    suspend fun getCenterCount(): Int

    @Query("SELECT COUNT(*) FROM red_crescent_centers WHERE isDeleted = 0")
    fun observeCenterCount(): Flow<Int>

    @Query("SELECT * FROM red_crescent_centers WHERE syncStatus IN ('PENDING', 'FAILED') ORDER BY lastModified ASC")
    suspend fun getPendingSyncCenters(): List<RedCrescentCenterEntity>

    @Query("UPDATE red_crescent_centers SET syncStatus = 'SYNCED', serverId = :serverId, version = :version WHERE id = :id")
    suspend fun markSynced(id: String, serverId: String, version: Int)

    @Query("UPDATE red_crescent_centers SET syncStatus = 'FAILED' WHERE id = :id")
    suspend fun markSyncFailed(id: String)

    @Query("DELETE FROM red_crescent_centers WHERE isDeleted = 1 AND syncStatus = 'SYNCED'")
    suspend fun physicallyDeleteSyncedDeleted()
}

@Dao
interface EmergencySmsTemplateDao {
    @Query("SELECT * FROM emergency_sms_templates WHERE isDeleted = 0 ORDER BY usageCount DESC, isCustom DESC, updatedAt DESC")
    fun getAllTemplates(): Flow<List<EmergencySmsTemplateEntity>>

    @Query(
        """
        SELECT * FROM emergency_sms_templates
        WHERE isDeleted = 0
        AND (:category = 'همه' OR category = :category)
        AND (
            :query = '' OR
            title LIKE '%' || :query || '%' OR
            category LIKE '%' || :query || '%' OR
            messageBody LIKE '%' || :query || '%'
        )
        ORDER BY usageCount DESC, isCustom DESC, updatedAt DESC
        """
    )
    fun searchTemplates(query: String, category: String = "همه"): Flow<List<EmergencySmsTemplateEntity>>

    @Query("SELECT * FROM emergency_sms_templates WHERE id = :id LIMIT 1")
    suspend fun getTemplateById(id: String): EmergencySmsTemplateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(template: EmergencySmsTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplates(templates: List<EmergencySmsTemplateEntity>)

    @Query("UPDATE emergency_sms_templates SET usageCount = usageCount + 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun incrementUsageCount(id: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE emergency_sms_templates SET isDeleted = 1, syncStatus = 'PENDING', operationType = 'DELETE', lastModified = :now WHERE id = :id")
    suspend fun softDeleteTemplateById(id: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM emergency_sms_templates WHERE id = :id")
    suspend fun deleteTemplateById(id: String)

    @Query("SELECT COUNT(*) FROM emergency_sms_templates WHERE isDeleted = 0")
    suspend fun getTemplateCount(): Int

    @Query("SELECT COUNT(*) FROM emergency_sms_templates WHERE isDeleted = 0")
    fun observeTemplateCount(): Flow<Int>

    @Query("SELECT * FROM emergency_sms_templates WHERE syncStatus IN ('PENDING', 'FAILED') ORDER BY lastModified ASC")
    suspend fun getPendingSyncTemplates(): List<EmergencySmsTemplateEntity>

    @Query("UPDATE emergency_sms_templates SET syncStatus = 'SYNCED', serverId = :serverId, version = :version WHERE id = :id")
    suspend fun markSynced(id: String, serverId: String, version: Int)

    @Query("DELETE FROM emergency_sms_templates WHERE isDeleted = 1 AND syncStatus = 'SYNCED'")
    suspend fun physicallyDeleteSyncedDeleted()
}

@Dao
interface FirstAidProcedureDao {
    @Query("SELECT * FROM procedure_categories WHERE isDeleted = 0 ORDER BY priorityOrder ASC, title ASC")
    fun observeAllCategories(): Flow<List<ProcedureCategoryEntity>>

    @Transaction
    @Query("SELECT * FROM procedure_categories WHERE isDeleted = 0 ORDER BY priorityOrder ASC, title ASC")
    fun observeCategoriesWithProcedures(): Flow<List<CategoryWithProceduresAndSteps>>

    @Transaction
    @Query(
        """
        SELECT * FROM first_aid_procedures
        WHERE isDeleted = 0
        AND (:categoryId = 'ALL' OR categoryId = :categoryId)
        AND (:onlyPinned = 0 OR isPinnedQuickAccess = 1)
        AND (
            :query = '' OR
            title LIKE '%' || :query || '%' OR
            summary LIKE '%' || :query || '%' OR
            criticalNotice LIKE '%' || :query || '%' OR
            targetGroup LIKE '%' || :query || '%' OR
            keywords LIKE '%' || :query || '%' OR
            EXISTS (
                SELECT 1 FROM procedure_steps s
                WHERE s.procedureId = first_aid_procedures.id
                AND (
                    s.title LIKE '%' || :query || '%' OR
                    s.instruction LIKE '%' || :query || '%' OR
                    s.cautionNote LIKE '%' || :query || '%'
                )
            )
        )
        ORDER BY
            CASE severity WHEN 'CRITICAL' THEN 0 WHEN 'HIGH' THEN 1 ELSE 2 END,
            isPinnedQuickAccess DESC,
            title ASC
        """
    )
    fun searchProceduresWithSteps(
        query: String,
        categoryId: String = "ALL",
        onlyPinned: Boolean = false
    ): Flow<List<ProcedureWithSteps>>

    @Query(
        """
        SELECT
            s.*,
            p.title AS procedureTitle,
            p.categoryId AS categoryId,
            c.title AS categoryTitle,
            p.severity AS severity,
            p.emergencyNumber AS emergencyNumber
        FROM procedure_steps s
        INNER JOIN first_aid_procedures p ON s.procedureId = p.id
        INNER JOIN procedure_categories c ON p.categoryId = c.id
        WHERE p.isDeleted = 0 AND c.isDeleted = 0
        AND (:categoryId = 'ALL' OR p.categoryId = :categoryId)
        AND (
            :query = '' OR
            s.title LIKE '%' || :query || '%' OR
            s.instruction LIKE '%' || :query || '%' OR
            s.cautionNote LIKE '%' || :query || '%' OR
            p.title LIKE '%' || :query || '%' OR
            p.keywords LIKE '%' || :query || '%' OR
            c.title LIKE '%' || :query || '%'
        )
        ORDER BY
            s.isCriticalStep DESC,
            CASE p.severity WHEN 'CRITICAL' THEN 0 WHEN 'HIGH' THEN 1 ELSE 2 END,
            s.stepOrder ASC
        """
    )
    fun searchEmergencySteps(
        query: String,
        categoryId: String = "ALL"
    ): Flow<List<SearchableStepResult>>

    @Transaction
    @Query("SELECT * FROM first_aid_procedures WHERE id = :procedureId LIMIT 1")
    suspend fun getProcedureWithStepsById(procedureId: String): ProcedureWithSteps?

    @Query("SELECT * FROM procedure_steps WHERE procedureId = :procedureId ORDER BY stepOrder ASC")
    fun observeStepsForProcedure(procedureId: String): Flow<List<ProcedureStepEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<ProcedureCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProcedures(procedures: List<FirstAidProcedureEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSteps(steps: List<ProcedureStepEntity>)

    @Transaction
    suspend fun replaceProcedureCatalog(
        categories: List<ProcedureCategoryEntity>,
        procedures: List<FirstAidProcedureEntity>,
        steps: List<ProcedureStepEntity>
    ) {
        upsertCategories(categories)
        upsertProcedures(procedures)
        upsertSteps(steps)
    }

    @Query("UPDATE first_aid_procedures SET isPinnedQuickAccess = :isPinned, lastUpdated = :updatedAt WHERE id = :procedureId")
    suspend fun updatePinnedQuickAccess(
        procedureId: String,
        isPinned: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM procedure_categories WHERE id = :categoryId")
    suspend fun deleteCategoryById(categoryId: String)

    @Query("DELETE FROM first_aid_procedures WHERE id = :procedureId")
    suspend fun deleteProcedureById(procedureId: String)

    @Query("SELECT COUNT(*) FROM procedure_categories WHERE isDeleted = 0")
    suspend fun getCategoryCount(): Int

    @Query("SELECT COUNT(*) FROM first_aid_procedures WHERE isDeleted = 0")
    suspend fun getProcedureCount(): Int

    @Query("SELECT COUNT(*) FROM procedure_steps")
    suspend fun getStepCount(): Int
}

@Dao
interface DownloadedFileDao {
    @Query("SELECT * FROM downloaded_files ORDER BY downloadedAt DESC")
    fun observeAllDownloadedFiles(): Flow<List<DownloadedFileEntity>>

    @Query("SELECT * FROM downloaded_files WHERE fileId = :fileId LIMIT 1")
    suspend fun getByFileId(fileId: String): DownloadedFileEntity?

    @Query("SELECT * FROM downloaded_files WHERE resourceId = :resourceId LIMIT 1")
    suspend fun getByResourceId(resourceId: String): DownloadedFileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(file: DownloadedFileEntity)

    @Query("DELETE FROM downloaded_files WHERE fileId = :fileId")
    suspend fun deleteByFileId(fileId: String)
}

@Dao
interface ExamAttemptDao {
    @Query("SELECT * FROM exam_attempts WHERE isDeleted = 0 ORDER BY completedAt DESC")
    fun observeAllAttempts(): Flow<List<ExamAttemptEntity>>

    @Query("SELECT * FROM exam_attempts WHERE isDeleted = 0 AND userNationalCode = :nationalCode ORDER BY completedAt DESC")
    fun observeUserAttempts(nationalCode: String): Flow<List<ExamAttemptEntity>>

    @Query("SELECT * FROM exam_attempts WHERE id = :id LIMIT 1")
    suspend fun getAttemptById(id: String): ExamAttemptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttempt(attempt: ExamAttemptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttempts(attempts: List<ExamAttemptEntity>)

    @Query("SELECT * FROM exam_attempts WHERE syncStatus IN ('PENDING', 'FAILED') ORDER BY lastModified ASC")
    suspend fun getPendingSyncAttempts(): List<ExamAttemptEntity>

    @Query("UPDATE exam_attempts SET syncStatus = 'SYNCED', serverId = :serverId, version = :version WHERE id = :id")
    suspend fun markSynced(id: String, serverId: String, version: Int)

    @Query("UPDATE exam_attempts SET syncStatus = 'FAILED' WHERE id = :id")
    suspend fun markSyncFailed(id: String)

    @Query("DELETE FROM exam_attempts WHERE isDeleted = 1 AND syncStatus = 'SYNCED'")
    suspend fun physicallyDeleteSyncedDeleted()
}

@Dao
interface SyncConflictDao {
    @Query("SELECT * FROM sync_conflicts WHERE status = 'OPEN' ORDER BY createdAt DESC")
    fun observeOpenConflicts(): Flow<List<SyncConflictEntity>>

    @Query("SELECT * FROM sync_conflicts WHERE status = 'OPEN' ORDER BY createdAt DESC")
    suspend fun getOpenConflictsOnce(): List<SyncConflictEntity>

    @Query("SELECT * FROM sync_conflicts WHERE id = :id LIMIT 1")
    suspend fun getConflictById(id: String): SyncConflictEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConflict(conflict: SyncConflictEntity)

    @Query("UPDATE sync_conflicts SET status = :status WHERE id = :id")
    suspend fun updateConflictStatus(id: String, status: String)

    @Query("DELETE FROM sync_conflicts WHERE status != 'OPEN'")
    suspend fun clearResolvedConflicts()
}
