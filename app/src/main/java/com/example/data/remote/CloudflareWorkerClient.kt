package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.AdminAuditLogEntry
import com.example.data.model.MasteryLevel
import com.example.data.model.NeetQuestion
import com.example.data.model.NeetSubject
import com.example.data.model.QuestionBasis
import com.example.data.model.SmartAccessKey
import com.example.data.model.UnifiedStudentCrmItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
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

data class WorkerHealthStatus(
    val ok: Boolean,
    val workerName: String,
    val d1Ok: Boolean,
    val r2Ok: Boolean,
    val aiRelayConfigured: Boolean,
    val latencyMs: Long,
    val url: String,
    val message: String = ""
)

class CloudflareWorkerClient(
    baseUrl: String = BuildConfig.CLOUDFLARE_WORKER_URL
) {
    companion object {
        private const val TAG = "CfWorkerClient"
        const val DEFAULT_WORKER_URL = "https://dinuv2.finu352.workers.dev"

        fun normalizeWorkerUrl(raw: String?): String {
            val cleaned = raw.orEmpty().trim().trimEnd('/')
            return if (cleaned.startsWith("http") && !cleaned.contains("your-subdomain")) {
                cleaned
            } else {
                DEFAULT_WORKER_URL
            }
        }
    }

    @Volatile
    private var activeBaseUrl: String = normalizeWorkerUrl(baseUrl)

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun updateBaseUrl(newUrl: String) {
        if (newUrl.isNotBlank()) {
            activeBaseUrl = normalizeWorkerUrl(newUrl)
        }
    }

    fun currentBaseUrl(): String = activeBaseUrl

    val isConfigured: Boolean
        get() = activeBaseUrl.startsWith("http") && !activeBaseUrl.contains("your-subdomain")

    suspend fun checkHealth(): Result<WorkerHealthStatus> = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        runCatching {
            val req = Request.Builder()
                .url("${activeBaseUrl.trimEnd('/')}/health")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val latency = System.currentTimeMillis() - start
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@runCatching WorkerHealthStatus(
                        ok = false,
                        workerName = "dinuv2",
                        d1Ok = false,
                        r2Ok = false,
                        aiRelayConfigured = false,
                        latencyMs = latency,
                        url = activeBaseUrl,
                        message = "HTTP ${resp.code}: ${raw.take(120)}"
                    )
                }
                val json = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
                WorkerHealthStatus(
                    ok = json.optBoolean("ok", true),
                    workerName = json.optString("worker", "dinuv2"),
                    d1Ok = json.optBoolean("d1Ok", false),
                    r2Ok = json.optBoolean("r2Ok", false),
                    aiRelayConfigured = json.optBoolean("aiRelayConfigured", false),
                    latencyMs = latency,
                    url = activeBaseUrl,
                    message = "Edge Online (${latency}ms)"
                )
            }
        }
    }

    suspend fun relayAiGenerate(
        parts: JSONArray,
        primaryModel: String,
        fallbackModel: String,
        temperature: Double,
        adminKeyOverride: String = ""
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("parts", parts)
                put("primaryModel", primaryModel.ifBlank { "gemini-2.5-flash" })
                put("fallbackModel", fallbackModel.ifBlank { "gemini-2.5-flash-lite" })
                put("temperature", temperature)
                if (adminKeyOverride.isNotBlank()) {
                    put("adminKeyOverride", adminKeyOverride.trim())
                }
            }.toString()

            val builder = Request.Builder()
                .url("${activeBaseUrl.trimEnd('/')}/api/ai/generate")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            if (adminKeyOverride.isNotBlank()) {
                builder.header("X-Admin-Gemini-Key", adminKeyOverride.trim())
            }
            client.newCall(builder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
                if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                    val err = json.optString("error").ifBlank { "Worker AI HTTP ${resp.code}: ${raw.take(180)}" }
                    throw IllegalStateException(err)
                }
                val modelUsed = json.optString("modelUsed", primaryModel)
                val text = json.optString("text", "")
                require(text.isNotBlank()) { "Worker AI returned empty response." }
                modelUsed to text
            }
        }
    }

    suspend fun fetchLiveConfig(): Result<JSONObject> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${activeBaseUrl.trimEnd('/')}/api/config/live")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                val raw = resp.body?.string().orEmpty()
                JSONObject(raw)
            }
        }
    }

    suspend fun pushLiveConfig(config: JSONObject, version: Long = 1L): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply {
                put("config", config)
                put("version", version)
            }.toString()
            val req = Request.Builder()
                .url("${activeBaseUrl.trimEnd('/')}/api/config/live")
                .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Push config HTTP ${resp.code}")
                JSONObject(raw).optLong("version", version)
            }
        }
    }

    suspend fun fetchAccessKeys(): Result<List<SmartAccessKey>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${activeBaseUrl.trimEnd('/')}/api/keys")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("keys") ?: JSONArray()
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    SmartAccessKey(
                        id = o.optString("id"),
                        accessKey = o.optString("access_key"),
                        keyType = o.optString("key_type", "UNLIMITED"),
                        usesRemaining = o.optInt("uses_remaining", 1),
                        maxUses = o.optInt("max_uses", 1),
                        expiresAtMillis = o.optLong("expires_at", 0L),
                        createdBy = o.optString("created_by", "Admin"),
                        createdAtMillis = o.optLong("created_at", System.currentTimeMillis()),
                        isRevoked = o.optInt("is_revoked", 0) == 1
                    )
                }
            }
        }
    }

    suspend fun upsertAccessKey(key: SmartAccessKey): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("id", key.id)
                put("accessKey", key.accessKey)
                put("keyType", key.keyType)
                put("usesRemaining", key.usesRemaining)
                put("maxUses", key.maxUses)
                put("expiresAtMillis", key.expiresAtMillis)
                put("createdBy", key.createdBy)
            }.toString()
            val req = Request.Builder()
                .url("${activeBaseUrl.trimEnd('/')}/api/keys")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Key sync HTTP ${resp.code}")
            }
            Unit
        }
    }

    suspend fun revokeAccessKey(keyId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("id", keyId)
                put("revoke", true)
            }.toString()
            val req = Request.Builder()
                .url("${activeBaseUrl.trimEnd('/')}/api/keys")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Key revoke HTTP ${resp.code}")
            }
            Unit
        }
    }

    suspend fun redeemAccessKey(accessKey: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply { put("accessKey", accessKey.trim().uppercase()) }.toString()
            val req = Request.Builder()
                .url("${activeBaseUrl.trimEnd('/')}/api/keys/redeem")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching false
                val o = JSONObject(resp.body?.string().orEmpty())
                o.optBoolean("valid", false)
            }
        }
    }

    suspend fun syncCrmAction(
        userId: String?,
        payloadJson: String?,
        audit: AdminAuditLogEntry?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply {
                if (!userId.isNullOrBlank() && !payloadJson.isNullOrBlank()) {
                    put("userId", userId)
                    put("payloadJson", payloadJson)
                }
                if (audit != null) {
                    put("audit", JSONObject().apply {
                        put("id", audit.id)
                        put("adminLabel", audit.adminLabel)
                        put("action", audit.action)
                        put("targetUserId", audit.targetUserId)
                        put("targetLabel", audit.targetLabel)
                        put("details", audit.details)
                    })
                }
            }.toString()
            val req = Request.Builder()
                .url("${activeBaseUrl.trimEnd('/')}/api/crm/students/action")
                .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("CRM sync HTTP ${resp.code}")
            }
            Unit
        }
    }

    suspend fun fetchCrmStudents(): Result<List<UnifiedStudentCrmItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${activeBaseUrl.trimEnd('/')}/api/crm/students")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("CRM fetch HTTP ${resp.code}")
                val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("students") ?: JSONArray()
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val p = o.optString("payload_json")
                    if (p.isBlank()) null else UnifiedStudentCrmItem.fromJson(JSONObject(p))
                }
            }
        }
    }

    suspend fun fetchCrmAuditLogs(): Result<List<AdminAuditLogEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${activeBaseUrl.trimEnd('/')}/api/crm/audit")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Audit fetch HTTP ${resp.code}")
                val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("logs") ?: JSONArray()
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    AdminAuditLogEntry(
                        id = o.optString("id"),
                        adminLabel = o.optString("admin_label", "Admin"),
                        action = o.optString("action"),
                        targetUserId = o.optString("target_user_id"),
                        targetLabel = o.optString("target_label"),
                        details = o.optString("details"),
                        createdAtMillis = o.optLong("created_at", System.currentTimeMillis())
                    )
                }
            }
        }
    }

    suspend fun fetchModuleVersions(): Result<List<ModuleVersionMeta>> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.success(emptyList())
        try {
            val req = Request.Builder()
                .url("${activeBaseUrl.trimEnd('/')}/api/sync/versions")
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

    suspend fun fetchPaginatedMcqs(
        subject: String? = null,
        moduleId: String? = null,
        sinceVersion: Int = 0,
        limit: Int = 45,
        offset: Int = 0
    ): Result<List<NeetQuestion>> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.success(emptyList())
        runCatching {
            val params = buildList {
                add("sinceVersion=$sinceVersion")
                add("limit=$limit")
                add("offset=$offset")
                if (!subject.isNullOrBlank()) add("subject=${subject.uppercase()}")
                if (!moduleId.isNullOrBlank()) add("moduleId=$moduleId")
            }.joinToString("&")
            val req = Request.Builder()
                .url("${activeBaseUrl.trimEnd('/')}/api/mcqs?$params")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("questions") ?: JSONArray()
                (0 until arr.length()).mapNotNull { idx ->
                    val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                    val optsArr = runCatching { JSONArray(o.optString("options_json", "[]")) }.getOrNull()
                    val opts = if (optsArr != null && optsArr.length() >= 4) {
                        (0 until 4).map { optsArr.optString(it, "विकल्प ${it + 1}") }
                    } else listOf("विकल्प A", "विकल्प B", "विकल्प C", "विकल्प D")
                    val subj = NeetSubject.entries.firstOrNull {
                        it.name.equals(o.optString("subject"), ignoreCase = true)
                    } ?: NeetSubject.BOTANY
                    val lvl = MasteryLevel.entries.firstOrNull { it.level == o.optInt("level", 2) } ?: MasteryLevel.PYQ
                    NeetQuestion(
                        id = o.optString("id"),
                        subject = subj,
                        chapter = o.optString("chapter", "NCERT Chapter"),
                        level = lvl,
                        stem = o.optString("stem"),
                        options = opts,
                        correctIndex = o.optInt("correct_index", 0).coerceIn(0, 3),
                        ncertRef = o.optString("ncert_ref", "NCERT संदर्भ"),
                        explanation = o.optString("explanation", ""),
                        shortcutTrick = o.optString("shortcut_trick", ""),
                        isTrapQuestion = o.optInt("is_trap", 0) == 1,
                        basis = QuestionBasis.CONCEPT,
                        hindiStem = o.optString("stem")
                    )
                }
            }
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
                .addFormDataPart("file", "ephemeral_$now", bytes.toRequestBody(mimeType.toMediaType()))
                .build()

            val req = Request.Builder()
                .url("${activeBaseUrl.trimEnd('/')}/api/media/upload")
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
                .url("${activeBaseUrl.trimEnd('/')}/api/reports")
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
        if (!isConfigured) return@withContext Result.success(1)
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
                .url("${activeBaseUrl.trimEnd('/')}/api/mcqs/bulk")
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
