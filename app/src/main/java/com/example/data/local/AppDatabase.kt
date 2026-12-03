package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LessonEntity::class,
        EmergencyScenarioEntity::class,
        RegisteredUserEntity::class,
        CachedResourceEntity::class,
        CachedExamEntity::class,
        FirstAidArticleEntity::class,
        SavedEmergencyProtocolEntity::class,
        RedCrescentCenterEntity::class,
        EmergencySmsTemplateEntity::class,
        ProcedureCategoryEntity::class,
        FirstAidProcedureEntity::class,
        ProcedureStepEntity::class,
        DownloadedFileEntity::class,
        ExamAttemptEntity::class,
        SyncConflictEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun lessonDao(): LessonDao
    abstract fun emergencyScenarioDao(): EmergencyScenarioDao
    abstract fun userAccountDao(): UserAccountDao
    abstract fun cachedResourceDao(): CachedResourceDao
    abstract fun cachedExamDao(): CachedExamDao
    abstract fun firstAidArticleDao(): FirstAidArticleDao
    abstract fun emergencyProtocolDao(): EmergencyProtocolDao
    abstract fun redCrescentCenterDao(): RedCrescentCenterDao
    abstract fun emergencySmsTemplateDao(): EmergencySmsTemplateDao
    abstract fun firstAidProcedureDao(): FirstAidProcedureDao
    abstract fun downloadedFileDao(): DownloadedFileDao
    abstract fun examAttemptDao(): ExamAttemptDao
    abstract fun syncConflictDao(): SyncConflictDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "first_aid_caching_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
