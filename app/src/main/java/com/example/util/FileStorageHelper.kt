package com.example.util

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.example.model.ClassResource
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

data class PickedLocalFile(
    val localFilePath: String,
    val fileName: String,
    val fileSizeText: String,
    val fileType: String,
    val mimeType: String
)

data class DeviceSaveResult(
    val success: Boolean,
    val message: String,
    val savedLocation: String = ""
)

object FileStorageHelper {

    private const val MATERIALS_DIR = "class_materials"

    fun copyUriToInternalStorage(context: Context, uri: Uri): PickedLocalFile? {
        return try {
            val resolver = context.contentResolver
            val rawName = resolveDisplayName(context, uri) ?: "document_${System.currentTimeMillis()}"
            val mimeType = resolver.getType(uri) ?: inferMimeType(rawName)
            val safeName = rawName.replace(Regex("[^a-zA-Z0-9._\\-\\u0600-\\u06FF]"), "_")

            val dir = File(context.filesDir, MATERIALS_DIR)
            if (!dir.exists()) dir.mkdirs()

            val targetFile = File(dir, "${UUID.randomUUID().toString().take(8)}_$safeName")
            var totalBytes = 0L
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        totalBytes += read
                    }
                    output.flush()
                }
            } ?: return null

            val detectedType = detectFileType(rawName, mimeType)
            PickedLocalFile(
                localFilePath = targetFile.absolutePath,
                fileName = rawName,
                fileSizeText = formatFileSize(totalBytes),
                fileType = detectedType,
                mimeType = mimeType
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun deleteInternalFile(localFilePath: String) {
        if (localFilePath.isBlank()) return
        try {
            val file = File(localFilePath)
            if (file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {}
    }

    fun saveResourceToDeviceDownloads(context: Context, resource: ClassResource): DeviceSaveResult {
        if (!resource.allowDownload) {
            return DeviceSaveResult(
                success = false,
                message = "مجوز دانلود این مطلب توسط مربی غیرفعال شده است. تنها امکان مشاهده درون‌برنامه‌ای وجود دارد."
            )
        }

        val sourceFile = if (resource.localFilePath.isNotBlank()) File(resource.localFilePath) else null
        val mime = resource.mimeType.ifBlank { inferMimeType(resource.fileName) }
        val cleanFileName = resource.fileName.ifBlank { "${resource.title.replace(" ", "_")}.txt" }

        return try {
            val bytesToWrite: ByteArray = if (sourceFile != null && sourceFile.exists() && sourceFile.length() > 0) {
                FileInputStream(sourceFile).use { it.readBytes() }
            } else {
                // Fallback for text/summary resource without binary attachment
                buildString {
                    appendLine("سامانه آموزش امداد و نجات هلال احمر")
                    appendLine("عنوان: ${resource.title}")
                    appendLine("مربی: ${resource.instructorName} (${resource.province})")
                    appendLine("نوع فایل: ${resource.fileType}")
                    appendLine("تاریخ بارگذاری: ${resource.uploadDate}")
                    appendLine("----------------------------------------")
                    appendLine(resource.description)
                }.toByteArray(Charsets.UTF_8)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, cleanFileName)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/RedCrescent_FirstAid")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(bytesToWrite)
                        out.flush()
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    DeviceSaveResult(
                        success = true,
                        message = "فایل «$cleanFileName» با موفقیت در پوشه Downloads/RedCrescent_FirstAid ذخیره شد.",
                        savedLocation = "Downloads/RedCrescent_FirstAid/$cleanFileName"
                    )
                } else {
                    saveToAppExternalDownloads(context, cleanFileName, bytesToWrite)
                }
            } else {
                saveToAppExternalDownloads(context, cleanFileName, bytesToWrite)
            }
        } catch (e: Exception) {
            saveToAppExternalDownloads(
                context,
                cleanFileName,
                if (sourceFile != null && sourceFile.exists()) sourceFile.readBytes()
                else "${resource.title}\n${resource.description}".toByteArray(Charsets.UTF_8)
            )
        }
    }

    private fun saveToAppExternalDownloads(
        context: Context,
        fileName: String,
        bytes: ByteArray
    ): DeviceSaveResult {
        return try {
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(context.filesDir, "downloads")
            val targetDir = File(baseDir, "RedCrescent_FirstAid")
            if (!targetDir.exists()) targetDir.mkdirs()
            val outFile = File(targetDir, fileName)
            FileOutputStream(outFile).use {
                it.write(bytes)
                it.flush()
            }
            DeviceSaveResult(
                success = true,
                message = "فایل «$fileName» در حافظه دستگاه ذخیره شد.",
                savedLocation = outFile.absolutePath
            )
        } catch (e: Exception) {
            DeviceSaveResult(
                success = false,
                message = "خطا در ذخیره‌سازی فایل: ${e.message ?: "خطای نامشخص"}"
            )
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        var name: String? = null
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) name = cursor.getString(idx)
                }
            }
        } catch (_: Exception) {}
        return name ?: uri.lastPathSegment?.substringAfterLast('/')
    }

    fun detectFileType(fileName: String, mimeType: String): String {
        val lower = fileName.lowercase(Locale.US)
        val mime = mimeType.lowercase(Locale.US)
        return when {
            lower.endsWith(".pdf") || mime.contains("pdf") -> "PDF"
            lower.endsWith(".pptx") || mime.contains("presentationml") -> "PPTX"
            lower.endsWith(".ppt") || mime.contains("ms-powerpoint") -> "PPT"
            lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
                lower.endsWith(".webp") || lower.endsWith(".gif") || mime.startsWith("image/") -> "IMAGE"
            lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".webm") ||
                lower.endsWith(".3gp") || mime.startsWith("video/") -> "VIDEO"
            else -> "DOCUMENT"
        }
    }

    fun inferMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        return when (ext) {
            "pdf" -> "application/pdf"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "ppt" -> "application/vnd.ms-powerpoint"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            "mp4" -> "video/mp4"
            "txt" -> "text/plain"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "doc" -> "application/msword"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "کمتر از ۱ کیلوبایت"
        val kb = bytes / 1024.0
        if (kb < 1024.0) {
            return String.format(Locale.US, "%.1f KB", kb)
        }
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.2f MB", mb)
    }
}
