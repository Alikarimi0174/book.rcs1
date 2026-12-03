package com.example.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.local.DownloadedFileEntity
import com.example.data.local.SecureTokenStorage
import com.example.data.remote.MtDevApiClient
import com.example.data.remote.MtDevApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class ResourceDownloadResult(
    val success: Boolean,
    val localFilePath: String = "",
    val checksumSha256: String = "",
    val fromCache: Boolean = false,
    val message: String = ""
)

/**
 * Checksum-verified file download manager storing downloaded course resources in internal
 * app storage (zero external storage permissions required) and indexing them in Room's
 * downloaded_files table.
 */
class FileDownloadManager(
    private val context: Context,
    private val database: AppDatabase,
    private val apiService: MtDevApiService = MtDevApiClient.apiService
) {
    private val cacheRoot: File by lazy {
        File(context.filesDir, "resources_cache").apply { mkdirs() }
    }

    suspend fun downloadOrGetCached(
        fileId: String,
        resourceId: String,
        fallbackFileName: String
    ): ResourceDownloadResult = withContext(Dispatchers.IO) {
        val downloadedDao = database.downloadedFileDao()
        val resourceDao = database.cachedResourceDao()

        return@withContext try {
            val metaResp = apiService.getFileMetadata(fileId)
            if (!metaResp.isSuccessful || metaResp.body() == null) {
                return@withContext ResourceDownloadResult(
                    success = false,
                    message = "دریافت اطلاعات فایل از سرور ناموفق بود (${metaResp.code()})."
                )
            }

            val meta = metaResp.body()!!
            val existing = downloadedDao.getByFileId(fileId)
            if (existing != null &&
                existing.checksumSha256.equals(meta.checksumSha256, ignoreCase = true) &&
                File(existing.localPath).exists()
            ) {
                downloadedDao.upsert(existing.copy(lastVerifiedAt = System.currentTimeMillis()))
                return@withContext ResourceDownloadResult(
                    success = true,
                    localFilePath = existing.localPath,
                    checksumSha256 = existing.checksumSha256,
                    fromCache = true,
                    message = "فایل از حافظه کش محلی آماده نمایش است."
                )
            }

            // Invalidate old stale copy if server checksum changed
            if (existing != null) {
                runCatching { File(existing.localPath).delete() }
                downloadedDao.deleteByFileId(fileId)
            }

            val dlResp = apiService.downloadFile(fileId)
            val body = dlResp.body()
            if (!dlResp.isSuccessful || body == null) {
                return@withContext ResourceDownloadResult(
                    success = false,
                    message = "خطا در دانلود فایل از سرور (${dlResp.code()})."
                )
            }

            val safeName = sanitizeFileName(meta.fileName.ifBlank { fallbackFileName })
            val targetFile = File(cacheRoot, "${fileId}_${meta.checksumSha256.take(12)}_$safeName")
            val digest = MessageDigest.getInstance("SHA-256")

            body.byteStream().use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(8192)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                    }
                    output.flush()
                }
            }

            val computedChecksum = digest.digest().joinToString("") { "%02x".format(it) }
            if (meta.checksumSha256.isNotBlank() &&
                !computedChecksum.equals(meta.checksumSha256, ignoreCase = true)
            ) {
                targetFile.delete()
                return@withContext ResourceDownloadResult(
                    success = false,
                    message = "اعتبارسنجی یکپارچگی فایل (SHA-256) ناموفق بود."
                )
            }

            downloadedDao.upsert(
                DownloadedFileEntity(
                    fileId = fileId,
                    resourceId = resourceId,
                    fileName = safeName,
                    mimeType = meta.mimeType,
                    sizeBytes = targetFile.length(),
                    checksumSha256 = computedChecksum,
                    localPath = targetFile.absolutePath
                )
            )

            resourceDao.getResourceById(resourceId)?.let { res ->
                resourceDao.upsertResource(
                    res.copy(
                        localFilePath = targetFile.absolutePath,
                        isCachedLocally = true,
                        checksumSha256 = computedChecksum
                    )
                )
            }

            ResourceDownloadResult(
                success = true,
                localFilePath = targetFile.absolutePath,
                checksumSha256 = computedChecksum,
                fromCache = false,
                message = "فایل «$safeName» با موفقیت دانلود و تایید شد."
            )
        } catch (e: Exception) {
            ResourceDownloadResult(
                success = false,
                message = e.message ?: "خطا در دانلود فایل آموزشی."
            )
        }
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9._\\-\\u0600-\\u06FF]"), "_").take(80).ifBlank { "resource.bin" }
}

class ResourceDownloadWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val fileId = inputData.getString(KEY_FILE_ID) ?: return Result.failure()
        val resourceId = inputData.getString(KEY_RESOURCE_ID) ?: fileId
        val fileName = inputData.getString(KEY_FILE_NAME) ?: "resource.bin"

        val tokenStorage = SecureTokenStorage(applicationContext)
        MtDevApiClient.initTokenStorage(tokenStorage)

        val manager = FileDownloadManager(
            context = applicationContext,
            database = AppDatabase.getInstance(applicationContext),
            apiService = MtDevApiClient.apiService
        )
        val result = manager.downloadOrGetCached(fileId, resourceId, fileName)
        return if (result.success) Result.success() else Result.retry()
    }

    companion object {
        const val KEY_FILE_ID = "file_id"
        const val KEY_RESOURCE_ID = "resource_id"
        const val KEY_FILE_NAME = "file_name"

        fun enqueueDownload(context: Context, fileId: String, resourceId: String, fileName: String) {
            val data = Data.Builder()
                .putString(KEY_FILE_ID, fileId)
                .putString(KEY_RESOURCE_ID, resourceId)
                .putString(KEY_FILE_NAME, fileName)
                .build()

            val request = OneTimeWorkRequestBuilder<ResourceDownloadWorker>()
                .setInputData(data)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
                .build()

            runCatching {
                WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                    "download_resource_$fileId",
                    ExistingWorkPolicy.KEEP,
                    request
                )
            }
        }
    }
}
