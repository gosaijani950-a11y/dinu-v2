package com.example.data.remote

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import com.example.data.model.NeetQuestion
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ModuleVersionMeta(
    val moduleId: String,
    val subject: String,
    val chapter: String,
    val versionNumber: Int,
    val questionCount: Int
)

data class EphemeralMediaUploadResult(
    val mediaId: String,
    val expiresAtMillis: Long,
    val relativeUrl: String
)

class CloudflareWorkerClient(
    private val baseUrl: String = ""
) {
    companion object {
        private const val TAG = "CfWorkerClient"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && baseUrl.startsWith("http")

    suspend fun fetchModuleVersions(): Result<List<ModuleVersionMeta>> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.success(emptyList())
        }
        try {
            val req = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/api/sync/versions")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                val json = JSONObject(resp.body?.string().orEmpty())
                val arr = json.optJSONArray("modules") ?: return@withContext Result.success(emptyList())
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    ModuleVersionMeta(
                        moduleId = o.optString("module_id"),
                        subject = o.optString("subject"),
                        chapter = o.optString("chapter"),
                        versionNumber = o.optInt("version_number", 1),
                        questionCount = o.optInt("question_count", 0)
                    )
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Delta version check skipped/offline: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun uploadEphemeralMedia(
        uid: String,
        username: String,
        roomId: String,
        mediaType: String,
        mimeType: String,
        bytes: ByteArray,
        durationSeconds: Int = 0
    ): Result<EphemeralMediaUploadResult> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!isConfigured) {
            // Local offline/demo fallback enforcing strict 90-second expiry metadata
            return@withContext Result.success(
                EphemeralMediaUploadResult(
                    mediaId = "med_local_${now.toString().takeLast(8)}",
                    expiresAtMillis = now + 90_000L,
                    relativeUrl = ""
                )
            )
        }
        try {
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("roomId", roomId)
                .addFormDataPart("mediaType", mediaType)
                .addFormDataPart("durationSeconds", durationSeconds.toString())
                .addFormDataPart(
                    "file",
                    "ephemeral_${now}",
                    bytes.toRequestBody(mimeType.toMediaType())
                )
                .build()

            val req = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/api/media/upload")
                .header("X-User-Id", uid)
                .header("X-Username", username)
                .post(body)
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Media upload HTTP ${resp.code}: $raw"))
                }
                val json = JSONObject(raw)
                Result.success(
                    EphemeralMediaUploadResult(
                        mediaId = json.getString("mediaId"),
                        expiresAtMillis = json.getLong("expiresAt"),
                        relativeUrl = json.optString("url")
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitQuestionReport(
        uid: String,
        username: String,
        questionId: String,
        moduleId: String,
        reason: String,
        note: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.success(Unit)
        try {
            val payload = JSONObject().apply {
                put("questionId", questionId)
                put("moduleId", moduleId)
                put("reason", reason)
                put("note", note)
            }.toString()
            val req = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/api/reports")
                .header("X-User-Id", uid)
                .header("X-Username", username)
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) Result.success(Unit)
                else Result.failure(IllegalStateException("Worker report HTTP ${resp.code}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun publishModuleToD1(
        moduleId: String,
        subject: String,
        chapter: String,
        questions: List<NeetQuestion>,
        adminSecret: String = ""
    ): Result<Int> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.success(1)
        }
        try {
            val qArray = JSONArray()
            questions.take(200).forEach { q ->
                qArray.put(
                    JSONObject().apply {
                        put("id", q.id)
                        put("level", q.level.level)
                        put("stem", q.stem)
                        put("options", JSONArray(q.options.take(4)))
                        put("correctIndex", q.correctIndex)
                        put("ncertRef", q.ncertRef)
                        put("explanation", q.explanation)
                        put("shortcutTrick", q.shortcutTrick)
                        put("isTrap", q.isTrapQuestion)
                    }
                )
            }
            val payload = JSONObject().apply {
                put("moduleId", moduleId)
                put("subject", subject.uppercase())
                put("chapter", chapter)
                put("questions", qArray)
            }.toString()

            val builder = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/api/mcqs/bulk")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            if (adminSecret.isNotBlank()) {
                builder.header("Authorization", "Bearer $adminSecret")
            }
            client.newCall(builder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("D1 publish HTTP ${resp.code}: $raw"))
                }
                val json = JSONObject(raw)
                Result.success(json.optInt("versionNumber", 1))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Cloudflare D1 publish error: ${e.message}")
            Result.failure(e)
        }
    }
}
