package com.example.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class LocalSavedBlob(
    val absolutePath: String,
    val fileName: String,
    val mimeType: String,
    val byteSize: Long
)

class PrivateVaultBlobStorage(private val context: Context) {

    private val blobDir: File
        get() = File(context.filesDir, "private_vault_blobs").apply {
            if (!exists()) mkdirs()
        }

    fun saveUriToLocalVault(uri: Uri, fallbackMime: String, prefix: String): LocalSavedBlob? {
        return runCatching {
            val mime = context.contentResolver.getType(uri) ?: fallbackMime
            val displayName = resolveDisplayName(uri) ?: "${prefix}_${System.currentTimeMillis()}"
            val ext = extensionFor(displayName, mime, prefix)
            val safeId = UUID.randomUUID().toString().replace("-", "").take(12)
            val outFile = File(blobDir, "${prefix}_${safeId}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            LocalSavedBlob(
                absolutePath = outFile.absolutePath,
                fileName = displayName,
                mimeType = mime,
                byteSize = outFile.length()
            )
        }.getOrNull()
    }

    fun saveBytesToLocalVault(bytes: ByteArray, fileName: String, mimeType: String, prefix: String): LocalSavedBlob? {
        return runCatching {
            val ext = extensionFor(fileName, mimeType, prefix)
            val safeId = UUID.randomUUID().toString().replace("-", "").take(12)
            val outFile = File(blobDir, "${prefix}_${safeId}.$ext")
            outFile.writeBytes(bytes)
            LocalSavedBlob(
                absolutePath = outFile.absolutePath,
                fileName = fileName,
                mimeType = mimeType,
                byteSize = outFile.length()
            )
        }.getOrNull()
    }

    fun deleteBlobFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val f = File(path)
            if (f.exists()) f.delete()
        }
    }

    fun totalBlobBytes(): Long {
        return runCatching {
            blobDir.listFiles()?.sumOf { it.length() } ?: 0L
        }.getOrDefault(0L)
    }

    fun readTextPreview(path: String, maxChars: Int = 20_000): String? {
        return runCatching {
            val f = File(path)
            if (!f.exists()) return null
            f.readText().take(maxChars)
        }.getOrNull()
    }

    fun exportMetadataJson(
        folders: List<StudyFolderEntity>,
        items: List<PrivateVaultItemEntity>
    ): String {
        val root = JSONObject()
        root.put("app", "DINU_NEET_2027_V2_PRIVATE_VAULT")
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("serverStorageBytes", 0)

        val foldersArr = JSONArray()
        folders.forEach { f ->
            foldersArr.put(
                JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("parentFolderId", f.parentFolderId ?: JSONObject.NULL)
                    put("createdAtMillis", f.createdAtMillis)
                }
            )
        }
        root.put("folders", foldersArr)

        val itemsArr = JSONArray()
        items.forEach { item ->
            itemsArr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("folderId", item.folderId)
                    put("sourceType", item.sourceType)
                    put("title", item.title)
                    put("content", item.content)
                    put("explanation", item.explanation)
                    put("tags", item.tags)
                    put("mediaType", item.mediaType)
                    put("externalUrl", item.externalUrl)
                    put("byteSize", item.byteSize)
                    put("createdAtMillis", item.createdAtMillis)
                }
            )
        }
        root.put("items", itemsArr)
        return root.toString(2)
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun extensionFor(fileName: String, mimeType: String, prefix: String): String {
        val fromName = fileName.substringAfterLast('.', "").lowercase().filter { it.isLetterOrDigit() }
        if (fromName.length in 2..5) return fromName
        return when {
            mimeType.contains("pdf") -> "pdf"
            mimeType.contains("png") -> "png"
            mimeType.contains("webp") -> "webp"
            mimeType.contains("jpeg") || mimeType.contains("jpg") -> "jpg"
            mimeType.contains("webm") -> "webm"
            mimeType.contains("video") || prefix == "vid" -> "mp4"
            mimeType.contains("audio") || prefix == "aud" -> "m4a"
            mimeType.contains("markdown") -> "md"
            mimeType.contains("text") -> "txt"
            else -> "bin"
        }
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            return when {
                bytes < 1024L -> "$bytes B"
                bytes < 1024L * 1024L -> "${"%.1f".format(bytes / 1024.0)} KB"
                else -> "${"%.2f".format(bytes / (1024.0 * 1024.0))} MB"
            }
        }
    }
}
