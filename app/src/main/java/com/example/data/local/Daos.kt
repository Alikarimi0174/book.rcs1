package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LessonDao {
    @Query("SELECT * FROM lessons ORDER BY lastUpdated DESC")
    fun getAllLessons(): Flow<List<LessonEntity>>

    @Query(
        """
        SELECT * FROM lessons
        WHERE (:category = 'همه' OR category = :category)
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

    @Query("SELECT * FROM lessons WHERE id = :id LIMIT 1")
    suspend fun getLessonById(id: String): LessonEntity?

    @Query("SELECT * FROM lessons WHERE isDownloaded = 1")
    fun getDownloadedLessons(): Flow<List<LessonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(lessons: List<LessonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLesson(lesson: LessonEntity)

    @Query("UPDATE lessons SET isDownloaded = :isDownloaded WHERE id = :id")
    suspend fun updateDownloadStatus(id: String, isDownloaded: Boolean)

    @Query("UPDATE lessons SET isDownloaded = :isDownloaded")
    suspend fun updateAllDownloadStatus(isDownloaded: Boolean)

    @Query("UPDATE lessons SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun updateCompletionStatus(id: String, isCompleted: Boolean)

    @Query("SELECT COUNT(*) FROM lessons")
    suspend fun getLessonCount(): Int

    @Query("SELECT COUNT(*) FROM lessons WHERE isDownloaded = 1")
    fun observeDownloadedCount(): Flow<Int>
}

@Dao
interface EmergencyScenarioDao {
    @Query("SELECT * FROM emergency_scenarios")
    fun getAllScenarios(): Flow<List<EmergencyScenarioEntity>>

    @Query(
        """
        SELECT * FROM emergency_scenarios
        WHERE (:category = 'همه' OR category = :category)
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

    @Query("SELECT COUNT(*) FROM emergency_scenarios")
    suspend fun getScenarioCount(): Int
}

@Dao
interface UserAccountDao {
    @Query("SELECT * FROM registered_users WHERE nationalCode = :nationalCode LIMIT 1")
    suspend fun findByNationalCode(nationalCode: String): RegisteredUserEntity?

    @Query("SELECT * FROM registered_users WHERE mobileNumber = :mobileNumber LIMIT 1")
    suspend fun findByMobile(mobileNumber: String): RegisteredUserEntity?

    @Query("SELECT * FROM registered_users WHERE nationalCode = :nationalCode AND mobileNumber = :mobileNumber AND role = :role LIMIT 1")
    suspend fun authenticate(nationalCode: String, mobileNumber: String, role: String): RegisteredUserEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM registered_users WHERE nationalCode = :nationalCode)")
    suspend fun isNationalCodeRegistered(nationalCode: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM registered_users WHERE mobileNumber = :mobileNumber)")
    suspend fun isMobileRegistered(mobileNumber: String): Boolean

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: RegisteredUserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: RegisteredUserEntity)

    @Query("UPDATE registered_users SET role = :role, licenseId = :licenseId, activityProvince = :activityProvince, birthPlace = :birthPlace WHERE nationalCode = :nationalCode")
    suspend fun updateRoleAndLicense(
        nationalCode: String,
        role: String,
        licenseId: String,
        activityProvince: String,
        birthPlace: String
    )

    @Query("SELECT * FROM registered_users")
    fun getAllRegisteredUsers(): Flow<List<RegisteredUserEntity>>

    @Query("DELETE FROM registered_users")
    suspend fun deleteAllUsers()
}

@Dao
interface CachedResourceDao {
    @Query("SELECT * FROM cached_resources")
    fun getAllResources(): Flow<List<CachedResourceEntity>>

    @Query("SELECT * FROM cached_resources")
    suspend fun getAllResourcesOnce(): List<CachedResourceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResources(resources: List<CachedResourceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResource(resource: CachedResourceEntity)

    @Update
    suspend fun updateResource(resource: CachedResourceEntity)

    @Query("UPDATE cached_resources SET allowDownload = :allowDownload WHERE id = :id")
    suspend fun updateDownloadPermission(id: String, allowDownload: Boolean)

    @Query("UPDATE cached_resources SET downloadCount = downloadCount + 1 WHERE id = :id")
    suspend fun incrementDownloadCount(id: String)

    @Query("DELETE FROM cached_resources WHERE id = :id")
    suspend fun deleteResource(id: String)
}

@Dao
interface CachedExamDao {
    @Query("SELECT * FROM cached_exams")
    fun getAllExams(): Flow<List<CachedExamEntity>>

    @Query("SELECT * FROM cached_exams")
    suspend fun getAllExamsOnce(): List<CachedExamEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExams(exams: List<CachedExamEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExam(exam: CachedExamEntity)

    @Query("UPDATE cached_exams SET isActive = :isActive WHERE id = :id")
    suspend fun updateExamStatus(id: String, isActive: Boolean)

    @Query("UPDATE cached_exams SET isPremium = :isPremium WHERE id = :id")
    suspend fun updateExamPremium(id: String, isPremium: Boolean)

    @Query("DELETE FROM cached_exams WHERE id = :id")
    suspend fun deleteExam(id: String)
}

@Dao
interface FirstAidArticleDao {
    @Query("SELECT * FROM first_aid_articles ORDER BY updatedAt DESC")
    fun getAllArticles(): Flow<List<FirstAidArticleEntity>>

    @Query("SELECT * FROM first_aid_articles WHERE isOfflineSaved = 1 ORDER BY updatedAt DESC")
    fun getOfflineSavedArticles(): Flow<List<FirstAidArticleEntity>>

    @Query(
        """
        SELECT * FROM first_aid_articles
        WHERE (:category = 'همه' OR category = :category)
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

    @Query("SELECT COUNT(*) FROM first_aid_articles")
    suspend fun getArticleCount(): Int

    @Query("SELECT COUNT(*) FROM first_aid_articles")
    fun observeTotalArticleCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM first_aid_articles WHERE isOfflineSaved = 1")
    fun observeOfflineSavedCount(): Flow<Int>
}

@Dao
interface EmergencyProtocolDao {
    @Query("SELECT * FROM saved_emergency_protocols ORDER BY savedAt DESC")
    fun getAllProtocols(): Flow<List<SavedEmergencyProtocolEntity>>

    @Query("SELECT * FROM saved_emergency_protocols WHERE isSaved = 1 ORDER BY savedAt DESC")
    fun getSavedProtocols(): Flow<List<SavedEmergencyProtocolEntity>>

    @Query(
        """
        SELECT * FROM saved_emergency_protocols
        WHERE (:category = 'همه' OR category = :category)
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

    @Query("SELECT COUNT(*) FROM saved_emergency_protocols")
    suspend fun getProtocolCount(): Int

    @Query("SELECT COUNT(*) FROM saved_emergency_protocols")
    fun observeTotalProtocolCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM saved_emergency_protocols WHERE isSaved = 1")
    fun observeSavedProtocolCount(): Flow<Int>
}

@Dao
interface RedCrescentCenterDao {
    @Query("SELECT * FROM red_crescent_centers ORDER BY createdAt DESC")
    fun getAllCenters(): Flow<List<RedCrescentCenterEntity>>

    @Query(
        """
        SELECT * FROM red_crescent_centers
        WHERE :query = '' OR
            province LIKE '%' || :query || '%' OR
            city LIKE '%' || :query || '%' OR
            title LIKE '%' || :query || '%' OR
            address LIKE '%' || :query || '%'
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

    @Query("SELECT COUNT(*) FROM red_crescent_centers")
    suspend fun getCenterCount(): Int

    @Query("SELECT COUNT(*) FROM red_crescent_centers")
    fun observeCenterCount(): Flow<Int>
}

@Dao
interface EmergencySmsTemplateDao {
    @Query("SELECT * FROM emergency_sms_templates ORDER BY usageCount DESC, isCustom DESC, updatedAt DESC")
    fun getAllTemplates(): Flow<List<EmergencySmsTemplateEntity>>

    @Query(
        """
        SELECT * FROM emergency_sms_templates
        WHERE (:category = 'همه' OR category = :category)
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

    @Query("DELETE FROM emergency_sms_templates WHERE id = :id")
    suspend fun deleteTemplateById(id: String)

    @Query("SELECT COUNT(*) FROM emergency_sms_templates")
    suspend fun getTemplateCount(): Int

    @Query("SELECT COUNT(*) FROM emergency_sms_templates")
    fun observeTemplateCount(): Flow<Int>
}

