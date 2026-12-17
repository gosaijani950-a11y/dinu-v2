package com.example.data.remote

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.AiRuntimeConfig
import com.example.data.model.MasteryLevel
import com.example.data.model.NeetQuestion
import com.example.data.model.NeetSubject
import com.example.data.model.QuestionBasis
import com.example.data.model.StudioGenerationRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

data class GeneratedThreeDAsset(
    val title: String,
    val descriptionHindi: String,
    val ncertRef: String,
    val interactiveHtmlCode: String,
    val hotspotLabelsHindi: List<String>
)

class DinuAiRepository(
    @Volatile var workerClient: CloudflareWorkerClient? = null
) {

    companion object {
        private const val TAG = "DinuAiRepo"

        fun stripMarkdownCodeFences(raw: String): String {
            var s = raw.trim()
            if (s.startsWith("```json", ignoreCase = true)) s = s.removePrefix("```json").trim()
            else if (s.startsWith("```html", ignoreCase = true)) s = s.removePrefix("```html").trim()
            else if (s.startsWith("```")) s = s.removePrefix("```").trim()
            if (s.endsWith("```")) s = s.removeSuffix("```").trim()
            return s
        }

        fun extractJsonArrayFromAiText(raw: String): JSONArray? {
            val cleaned = stripMarkdownCodeFences(raw)
            // Try direct array
            runCatching { return JSONArray(cleaned) }
            // Try object wrapping questions array
            runCatching {
                val obj = JSONObject(cleaned)
                obj.optJSONArray("questions")?.let { return it }
            }
            // Slice first '[' to last ']'
            val startIdx = cleaned.indexOf('[')
            val endIdx = cleaned.lastIndexOf(']')
            if (startIdx >= 0 && endIdx > startIdx) {
                runCatching { return JSONArray(cleaned.substring(startIdx, endIdx + 1)) }
            }
            return null
        }

        fun extractJsonObjectFromAiText(raw: String): JSONObject? {
            val cleaned = stripMarkdownCodeFences(raw)
            runCatching { return JSONObject(cleaned) }
            val startIdx = cleaned.indexOf('{')
            val endIdx = cleaned.lastIndexOf('}')
            if (startIdx >= 0 && endIdx > startIdx) {
                runCatching { return JSONObject(cleaned.substring(startIdx, endIdx + 1)) }
            }
            return null
        }

        fun parseMcqsFromJsonText(
            rawText: String,
            defaultSubject: NeetSubject = NeetSubject.BOTANY,
            defaultChapter: String = "NCERT Chapter",
            defaultLevel: MasteryLevel = MasteryLevel.RANK_BOOSTER,
            defaultBasis: QuestionBasis = QuestionBasis.CONCEPT
        ): List<NeetQuestion> {
            val arr = extractJsonArrayFromAiText(rawText) ?: return emptyList()
            val out = mutableListOf<NeetQuestion>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val stem = o.optString("stem").ifBlank { o.optString("question") }.trim()
                if (stem.isBlank()) continue

                val opts = mutableListOf<String>()
                val optsArr = o.optJSONArray("options")
                if (optsArr != null) {
                    for (k in 0 until minOf(4, optsArr.length())) {
                        opts.add(optsArr.optString(k).trim())
                    }
                }
                if (opts.size < 4) {
                    val keys = listOf("optionA", "optionB", "optionC", "optionD")
                    keys.forEachIndexed { idx, key ->
                        if (opts.size <= idx) {
                            val v = o.optString(key).trim()
                            if (v.isNotBlank()) opts.add(v)
                        }
                    }
                }
                while (opts.size < 4) {
                    opts.add("विकल्प ${'A' + opts.size}")
                }

                val subjStr = o.optString("subject", defaultSubject.name)
                val parsedSubj = NeetSubject.entries.firstOrNull {
                    it.name.equals(subjStr, ignoreCase = true) || it.label.equals(subjStr, ignoreCase = true)
                } ?: defaultSubject

                val basisStr = o.optString("basis", defaultBasis.name)
                val parsedBasis = QuestionBasis.entries.firstOrNull {
                    it.name.equals(basisStr, ignoreCase = true) || it.label.equals(basisStr, ignoreCase = true)
                } ?: defaultBasis

                out.add(
                    NeetQuestion(
                        id = o.optString("id").ifBlank { "ai_${UUID.randomUUID().toString().take(8)}" },
                        subject = parsedSubj,
                        chapter = o.optString("chapter").ifBlank { defaultChapter },
                        level = defaultLevel,
                        stem = stem,
                        options = opts.take(4),
                        correctIndex = o.optInt("correctIndex", 0).coerceIn(0, 3),
                        ncertRef = o.optString("ncertRef").ifBlank { "NCERT Class 11/12" },
                        explanation = o.optString("explanation").ifBlank { "NCERT आधारित विस्तृत स्पष्टीकरण।" },
                        shortcutTrick = o.optString("shortcutTrick").ifBlank { "⚡ NCERT की मुख्य पंक्ति से सीधे मिलान करें।" },
                        isTrapQuestion = o.optBoolean("isTrapQuestion", false),
                        trapHint = o.optString("trapHint", ""),
                        basis = parsedBasis,
                        hindiStem = o.optString("hindiStem").ifBlank { stem }
                    )
                )
            }
            return out
        }
    }

    @Volatile
    var runtimeConfig: AiRuntimeConfig = AiRuntimeConfig()

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(75, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun bindWorkerClient(worker: CloudflareWorkerClient) {
        this.workerClient = worker
    }

    fun updateRuntimeConfig(config: AiRuntimeConfig) {
        this.runtimeConfig = config
    }

    private fun resolveEffectiveApiKey(): String {
        val adminKey = runtimeConfig.geminiApiKey.trim()
        if (adminKey.isNotBlank() && !adminKey.startsWith("your_")) return adminKey
        val buildKey = BuildConfig.GEMINI_API_KEY.trim()
        if (buildKey.isNotBlank() && !buildKey.startsWith("your_")) return buildKey
        return ""
    }

    private fun encodeBitmapPart(bitmap: Bitmap): JSONObject? = runCatching {
        val maxDim = 1280
        val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
            val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt().coerceAtLeast(1),
                (bitmap.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else bitmap
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos)
        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        JSONObject().put(
            "inlineData",
            JSONObject().put("mimeType", "image/jpeg").put("data", b64)
        )
    }.getOrNull()

    fun buildMultimodalParts(
        prompt: String,
        attachedImage: Bitmap? = null,
        attachmentBytes: ByteArray? = null,
        attachmentMimeType: String? = null
    ): JSONArray {
        val parts = JSONArray()
        attachedImage?.let { bmp ->
            encodeBitmapPart(bmp)?.let { parts.put(it) }
        }
        if (attachmentBytes != null && attachmentBytes.isNotEmpty()) {
            val mime = attachmentMimeType.orEmpty().lowercase().ifBlank { "application/octet-stream" }
            if (mime.startsWith("text/") || mime.contains("csv") || mime.contains("json")) {
                val decoded = runCatching {
                    attachmentBytes.toString(Charsets.UTF_8).take(24_000)
                }.getOrDefault("")
                if (decoded.isNotBlank()) {
                    parts.put(JSONObject().put("text", "[संलग्न दस्तावेज़ सामग्री]\n$decoded"))
                }
            } else if (attachmentBytes.size <= 14 * 1024 * 1024) {
                val safeMime = when {
                    mime.startsWith("image/") -> mime
                    mime.startsWith("audio/") -> mime
                    mime.startsWith("video/") -> mime
                    mime == "application/pdf" -> "application/pdf"
                    else -> "application/pdf"
                }
                val b64 = Base64.encodeToString(attachmentBytes, Base64.NO_WRAP)
                parts.put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject().put("mimeType", safeMime).put("data", b64)
                    )
                )
            }
        }
        parts.put(JSONObject().put("text", prompt))
        return parts
    }

    private suspend fun callUnifiedAi(parts: JSONArray): Result<String> = withContext(Dispatchers.IO) {
        val cfg = runtimeConfig
        val effectiveKey = resolveEffectiveApiKey()
        val worker = workerClient

        // 1. Try Cloudflare Worker AI Relay first if enabled & configured
        if (cfg.relayViaWorker && worker != null && worker.isConfigured) {
            val relayRes = worker.relayAiGenerate(
                parts = parts,
                primaryModel = cfg.primaryModel,
                fallbackModel = cfg.fallbackModel,
                temperature = cfg.temperature,
                adminKeyOverride = effectiveKey
            )
            if (relayRes.isSuccess) {
                return@withContext Result.success(relayRes.getOrThrow().second)
            } else {
                Log.w(TAG, "Worker AI relay failed, falling back to direct Gemini if key present: ${relayRes.exceptionOrNull()?.message}")
                if (effectiveKey.isBlank()) {
                    val reason = relayRes.exceptionOrNull()?.message ?: "Worker unavailable"
                    return@withContext Result.failure(
                        IllegalStateException(
                            "DINU AI सेवा अभी उपलब्ध नहीं है ($reason)। Admin अपने Cloud & API Hub में Gemini Key या Worker Secret अपडेट कर सकते हैं।"
                        )
                    )
                }
            }
        }

        // 2. Direct Gemini REST call with multi-model fallback chain (NO student API key prompt ever!)
        if (effectiveKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "DINU AI सेवा अभी Admin द्वारा सक्रिय नहीं की गई है। कृपया थोड़ी देर बाद प्रयास करें।"
                )
            )
        }

        val models = listOf(
            cfg.primaryModel.ifBlank { "gemini-2.5-flash" },
            cfg.fallbackModel.ifBlank { "gemini-2.5-flash-lite" },
            "gemini-2.0-flash"
        ).distinct()

        var lastError = "AI server unreachable"
        for (model in models) {
            for (attempt in 1..2) {
                try {
                    val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$effectiveKey"
                    val jsonBody = JSONObject().apply {
                        put("contents", JSONArray().put(JSONObject().put("parts", parts)))
                        put("generationConfig", JSONObject().apply {
                            put("temperature", cfg.temperature)
                        })
                    }.toString()

                    val req = Request.Builder()
                        .url(url)
                        .post(jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
                        .build()

                    client.newCall(req).execute().use { resp ->
                        val bodyStr = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) {
                            lastError = "HTTP ${resp.code} ($model): ${bodyStr.take(180)}"
                            if (resp.code == 429 || resp.code >= 500) {
                                Thread.sleep(350L * attempt)
                                return@use
                            }
                            return@use
                        }
                        val root = JSONObject(bodyStr)
                        val candidates = root.optJSONArray("candidates")
                        if (candidates != null && candidates.length() > 0) {
                            val cand = candidates.getJSONObject(0)
                            val respParts = cand.optJSONObject("content")?.optJSONArray("parts")
                            if (respParts != null && respParts.length() > 0) {
                                val combined = buildString {
                                    for (i in 0 until respParts.length()) {
                                        val t = respParts.optJSONObject(i)?.optString("text").orEmpty()
                                        if (t.isNotBlank()) {
                                            if (isNotEmpty()) append('\n')
                                            append(t)
                                        }
                                    }
                                }.trim()
                                if (combined.isNotBlank()) {
                                    return@withContext Result.success(combined)
                                }
                            }
                        }
                        lastError = "Empty AI candidate from $model"
                    }
                } catch (e: Exception) {
                    lastError = e.localizedMessage ?: "Network timeout"
                }
            }
        }
        Result.failure(IllegalStateException("DINU AI अनुरोध विफल: $lastError"))
    }

    suspend fun testAiConnection(): Result<String> {
        val parts = buildMultimodalParts("Reply in one crisp sentence in Hindi: DINU AI NEET 2027 Engine Active.")
        return callUnifiedAi(parts)
    }

    fun streamDoubtAnswer(
        prompt: String,
        attachedImage: Bitmap? = null,
        modeLabel: String = "Step-by-Step NCERT",
        attachmentBytes: ByteArray? = null,
        attachmentMimeType: String? = null
    ): Flow<AiUiState> = flow {
        emit(AiUiState.Loading)
        try {
            val fullPrompt = buildString {
                appendLine("You are DINU AI, elite NEET UG 2027 Mentor for Hindi Medium aspirants.")
                appendLine("Mode: $modeLabel")
                appendLine("Rules:")
                appendLine("- Explain clearly in pure, natural Hindi with NCERT scientific terms in English brackets where helpful.")
                appendLine("- If image, PDF, voice, or video is attached, analyze every visible formula, diagram, reaction, or spoken doubt accurately.")
                appendLine("- Highlight high-yield NTA exam traps and give a crisp summary box at the end.")
                appendLine("\nStudent Doubt / Prompt:\n$prompt")
            }
            val parts = buildMultimodalParts(fullPrompt, attachedImage, attachmentBytes, attachmentMimeType)
            val result = withTimeout(70_000L) {
                callUnifiedAi(parts).getOrThrow()
            }
            emit(AiUiState.Success(result))
        } catch (e: TimeoutCancellationException) {
            emit(AiUiState.Error("DINU AI का समय समाप्त हो गया। कृपया नेटवर्क जांचकर Retry दबाएं।"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(AiUiState.Error(e.localizedMessage ?: "DINU AI से उत्तर प्राप्त करने में त्रुटि हुई।"))
        }
    }.flowOn(Dispatchers.IO)

    suspend fun generateSocraticHint(question: NeetQuestion): Result<String> {
        val prompt = """
            इस NEET प्रश्न के लिए 100% शुद्ध हिंदी में 2 वाक्यों का Socratic Hint दें।
            सीधा सही विकल्प या उत्तर न बताएं — केवल विद्यार्थी को सही NCERT अवधारणा तक सोचने में मदद करें।
            विषय: ${question.subject.label} | अध्याय: ${question.chapter} | NCERT: ${question.ncertRef}
            प्रश्न: ${question.stem}
        """.trimIndent()
        return callUnifiedAi(buildMultimodalParts(prompt))
    }

    suspend fun generateCommunityDinuReply(
        askingUsername: String,
        doubtText: String,
        recentMessagesContext: List<String> = emptyList()
    ): Result<String> {
        val ctxText = if (recentMessagesContext.isEmpty()) "" else
            "हाल की बातचीत का संदर्भ:\n${recentMessagesContext.takeLast(5).joinToString("\n")}\n\n"
        val prompt = """
            आप NEET 2027 Community Chat के '@dinu' AI Mentor हैं।
            ${ctxText}@$askingUsername का प्रश्न: $doubtText
            कृपया 100% सटीक, सरल हिंदी में 4–6 पंक्तियों में उत्तर दें और अंत में 1 NCERT Pro Tip लिखें।
        """.trimIndent()
        return callUnifiedAi(buildMultimodalParts(prompt)).map { "@$askingUsername\n$it" }
    }

    suspend fun polishStudyMaterialWithCustomPrompt(
        sectionCategory: String,
        subject: NeetSubject,
        chapter: String,
        topic: String,
        customAdminPrompt: String,
        rawText: String = "",
        attachedImage: Bitmap? = null,
        attachmentBytes: ByteArray? = null,
        attachmentMimeType: String? = null
    ): Result<String> {
        val prompt = """
            Admin AI Polish for NEET UG 2027 ($sectionCategory)
            Subject: ${subject.label} | Chapter: $chapter | Topic: $topic
            Admin Instruction: $customAdminPrompt
            Raw Source Material:
            ${rawText.take(18_000)}
            
            Output clean, well-structured Hindi medium study content formatted with clear headings, formulas, NCERT line citations, and memory tricks.
        """.trimIndent()
        val parts = buildMultimodalParts(prompt, attachedImage, attachmentBytes, attachmentMimeType)
        return callUnifiedAi(parts)
    }

    suspend fun generateInteractiveThreeDModelCode(
        subjectName: String,
        chapterName: String,
        topicName: String,
        adminPrompt: String
    ): Result<GeneratedThreeDAsset> {
        val prompt = """
            Build a self-contained single-file interactive HTML5 Canvas / SVG 3D-projection educational diagram for NEET UG 2027 in Hindi Medium.
            Subject: $subjectName
            Chapter: $chapterName
            Topic: $topicName
            Extra Instructions: $adminPrompt
            
            Return ONLY valid JSON (no markdown commentary outside JSON) with this exact schema:
            {
              "title": "Hindi + English title",
              "descriptionHindi": "2-3 sentence NCERT explanation in Hindi",
              "ncertRef": "NCERT Class/Page reference",
              "hotspotLabelsHindi": ["Label 1", "Label 2", "Label 3", "Label 4"],
              "interactiveHtmlCode": "<!DOCTYPE html><html>...full working touch-drag rotate + zoom + clickable hotspots dark-navy (#070B14) self-contained HTML without external CDN dependencies...</html>"
            }
        """.trimIndent()
        return callUnifiedAi(buildMultimodalParts(prompt)).mapCatching { raw ->
            val obj = extractJsonObjectFromAiText(raw)
                ?: throw IllegalStateException("3D AI response JSON parse failed")
            val html = obj.optString("interactiveHtmlCode").trim()
            require(html.contains("<html", ignoreCase = true) || html.contains("<canvas", ignoreCase = true) || html.contains("<svg", ignoreCase = true)) {
                "Generated 3D HTML was incomplete"
            }
            val hotspotsArr = obj.optJSONArray("hotspotLabelsHindi")
            val hotspots = if (hotspotsArr != null) {
                (0 until hotspotsArr.length()).mapNotNull { hotspotsArr.optString(it).takeIf { s -> s.isNotBlank() } }
            } else listOf("मुख्य संरचना", "NCERT बिंदु", "क्रियाविधि")

            GeneratedThreeDAsset(
                title = obj.optString("title").ifBlank { "$topicName — 3D Model" },
                descriptionHindi = obj.optString("descriptionHindi").ifBlank { "$topicName का इंटरैक्टिव 3D NCERT मॉडल।" },
                ncertRef = obj.optString("ncertRef").ifBlank { "NCERT $subjectName • $chapterName" },
                interactiveHtmlCode = html,
                hotspotLabelsHindi = hotspots.ifEmpty { listOf("मुख्य भाग", "सक्रिय स्थल") }
            )
        }
    }

    suspend fun generateStructuredMcqsFromTopicOrImage(
        sourcePrompt: String,
        count: Int = 5,
        attachedImage: Bitmap? = null,
        attachmentBytes: ByteArray? = null,
        attachmentMimeType: String? = null
    ): Result<List<NeetQuestion>> {
        val safeCount = count.coerceIn(1, 30)
        val prompt = """
            Generate exactly $safeCount authentic NEET UG 2027 multiple-choice questions in pure Hindi Medium based on the prompt and any attached image/PDF/notes.
            Source / Topic Request: $sourcePrompt
            
            Return ONLY a valid JSON array of objects (no extra prose) matching:
            [
              {
                "subject": "PHYSICS | CHEMISTRY | BOTANY | ZOOLOGY",
                "chapter": "Chapter name",
                "stem": "Detailed NEET question stem in Hindi",
                "options": ["Option A", "Option B", "Option C", "Option D"],
                "correctIndex": 0,
                "ncertRef": "NCERT Class & Page/Line ref",
                "explanation": "Clear Hindi step-by-step explanation",
                "shortcutTrick": "Fast exam memory trick or formula",
                "isTrapQuestion": true,
                "trapHint": "Why students make mistake here",
                "basis": "NCERT_LINE | CONCEPT | ASSERTION_REASON | STATEMENT_1_2 | NUMERICAL_TRAP"
              }
            ]
        """.trimIndent()

        val parts = buildMultimodalParts(prompt, attachedImage, attachmentBytes, attachmentMimeType)
        val firstAttempt = callUnifiedAi(parts).getOrElse { return Result.failure(it) }
        val parsed = parseMcqsFromJsonText(firstAttempt)
        if (parsed.isNotEmpty()) return Result.success(parsed)

        // One automatic JSON repair attempt if model wrapped prose around output
        val repairPrompt = "Convert the following MCQs strictly into a valid JSON array with keys stem, options (4 strings), correctIndex (0..3), ncertRef, explanation, shortcutTrick, subject, chapter:\n\n${firstAttempt.take(12_000)}"
        val repaired = callUnifiedAi(buildMultimodalParts(repairPrompt)).getOrElse { return Result.failure(it) }
        val reparsed = parseMcqsFromJsonText(repaired)
        return if (reparsed.isNotEmpty()) Result.success(reparsed)
        else Result.failure(IllegalStateException("AI से प्राप्त प्रश्न JSON फॉर्मेट में नहीं थे। कृपया पुनः प्रयास करें।"))
    }

    suspend fun generateStudioMcqs(
        request: StudioGenerationRequest,
        attachedImage: Bitmap? = null,
        attachmentBytes: ByteArray? = null,
        attachmentMimeType: String? = null
    ): Result<List<NeetQuestion>> {
        val safeCount = request.questionCount.coerceIn(1, 45)
        val subjLabel = request.subject?.label ?: "Full NEET Mix (Physics, Chemistry, Botany, Zoology)"
        val prompt = """
            Create a high-yield NEET UG 2027 mock quiz of $safeCount questions in pure Hindi Medium.
            Title: ${request.title}
            Subject: $subjLabel
            Chapter: ${request.chapter}
            Difficulty: ${request.difficultyTier.label}
            Question Basis: ${request.basis.label}
            ${if (request.specialFocus.isNotBlank()) "Special Focus: ${request.specialFocus}" else ""}
            ${if (request.youtubeUrl.isNotBlank()) "Reference Lecture Topic URL: ${request.youtubeUrl}" else ""}
            ${if (request.sourceExtractText.isNotBlank()) "Source Notes:\n${request.sourceExtractText.take(15_000)}" else ""}
            
            Return ONLY a valid JSON array where each element has:
            subject, chapter, stem, options (exact 4 items), correctIndex (0..3), ncertRef, explanation, shortcutTrick, isTrapQuestion (boolean), trapHint, basis.
        """.trimIndent()

        val parts = buildMultimodalParts(prompt, attachedImage, attachmentBytes, attachmentMimeType)
        val raw = callUnifiedAi(parts).getOrElse { return Result.failure(it) }
        val defaultSubj = request.subject ?: NeetSubject.BOTANY
        val parsed = parseMcqsFromJsonText(
            rawText = raw,
            defaultSubject = defaultSubj,
            defaultChapter = request.chapter,
            defaultLevel = request.difficultyTier.masteryLevel,
            defaultBasis = request.basis
        )
        return if (parsed.isNotEmpty()) Result.success(parsed)
        else Result.failure(IllegalStateException("AI Studio MCQ पार्सिंग विफल रही। कृपया पुनः Generate करें।"))
    }

    suspend fun regenerateSingleQuestion(
        request: StudioGenerationRequest,
        existingStem: String
    ): Result<NeetQuestion> {
        val subjLabel = request.subject?.label ?: "NEET Mix"
        val prompt = """
            Generate 1 brand-new replacement NEET UG 2027 MCQ in pure Hindi Medium.
            Subject: $subjLabel | Chapter: ${request.chapter} | Difficulty: ${request.difficultyTier.label} | Basis: ${request.basis.label}
            Must be DIFFERENT from this existing question: "$existingStem"
            Return ONLY a 1-element JSON array with keys: subject, chapter, stem, options (4 strings), correctIndex, ncertRef, explanation, shortcutTrick, isTrapQuestion, trapHint, basis.
        """.trimIndent()
        val raw = callUnifiedAi(buildMultimodalParts(prompt)).getOrElse { return Result.failure(it) }
        val parsed = parseMcqsFromJsonText(
            rawText = raw,
            defaultSubject = request.subject ?: NeetSubject.BOTANY,
            defaultChapter = request.chapter,
            defaultLevel = request.difficultyTier.masteryLevel,
            defaultBasis = request.basis
        )
        return if (parsed.isNotEmpty()) Result.success(parsed.first())
        else Result.failure(IllegalStateException("नया प्रश्न जनरेट नहीं हो पाया।"))
    }

    suspend fun generateModuleHindiContent(
        mode: String,
        subject: NeetSubject,
        chapter: String,
        customTopic: String,
        deepNcertExpansion: Boolean,
        sourceText: String = "",
        attachedImage: Bitmap? = null,
        attachmentBytes: ByteArray? = null,
        attachmentMimeType: String? = null
    ): Result<String> {
        val depthNote = if (deepNcertExpansion) {
            "Include Deep NCERT Line-by-Line expansion, common NTA traps, solved formula box, and assertion-reason points."
        } else {
            "Keep it crisp, bulleted, and rapid-revision friendly."
        }
        val prompt = """
            You are DINU AI Mentor for NEET UG 2027.
            Task Mode: $mode
            Subject: ${subject.label} | Chapter: $chapter | Topic: $customTopic
            $depthNote
            Source Text / Extract:
            ${sourceText.take(18_000)}
            
            Write 100% clear Hindi Medium output with clean section headers, emojis/markers for readability, and scientific English keywords where helpful.
        """.trimIndent()
        val parts = buildMultimodalParts(prompt, attachedImage, attachmentBytes, attachmentMimeType)
        return callUnifiedAi(parts)
    }
}
