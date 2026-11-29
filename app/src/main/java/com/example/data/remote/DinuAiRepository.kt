package com.example.data.remote

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.MasteryLevel
import com.example.data.model.NeetQuestion
import com.example.data.model.NeetSubject
import com.example.data.model.QuestionBasis
import com.example.data.model.StudioDifficultyTier
import com.example.data.model.StudioGenerationRequest
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

class DinuAiRepository {

    companion object {
        private const val TAG = "DinuAiRepo"
        private const val MODEL_NAME = "gemini-3.8-flash"
        private const val MAX_INLINE_BYTES = 14 * 1024 * 1024
    }

    private val generalModel by lazy {
        Firebase.ai.generativeModel(modelName = MODEL_NAME)
    }

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "subject" to Schema.enumeration(listOf("PHYSICS", "CHEMISTRY", "BOTANY", "ZOOLOGY")),
                        "chapter" to Schema.string(description = "Official NCERT chapter name in English (e.g., Rotational Motion, Thermodynamics, Chemical Bonding)"),
                        "basis" to Schema.enumeration(listOf("CONCEPT", "NCERT_LINE", "ASSERTION_REASON", "STATEMENT_1_2", "MULTI_STATEMENT", "NUMERICAL_TRAP", "MATCH_FOLLOWING")),
                        "stem" to Schema.string(description = "Ultra-Advanced NEET 2027 question stem in 100% pure, typo-free Hindi Medium (Devanagari script)"),
                        "options" to Schema.array(items = Schema.string(), description = "Exactly 4 options in 100% pure, accurate Hindi Medium"),
                        "correctIndex" to Schema.integer(description = "0-based index 0..3"),
                        "ncertRef" to Schema.string(description = "Exact NCERT Class and Chapter/Page reference in pure Hindi Medium"),
                        "explanation" to Schema.string(description = "Thorough step-by-step NEET solution and trap breakdown in 100% pure Hindi Medium"),
                        "shortcutTrick" to Schema.string(description = "Exam shortcut or mnemonic in 100% pure Hindi Medium")
                    )
                )
            )
        )
    )

    private val structuredQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
            }
        )
    }

    fun streamDoubtAnswer(
        prompt: String,
        attachedImage: Bitmap? = null,
        modeLabel: String = "Step-by-Step NCERT",
        attachmentBytes: ByteArray? = null,
        attachmentMimeType: String? = null
    ): Flow<AiUiState> = flow {
        emit(AiUiState.Loading)
        val accumulated = StringBuilder()
        val isTextAttachment = attachmentBytes != null &&
            attachmentMimeType?.startsWith("text/", ignoreCase = true) == true
        val extractedTextNote = if (isTextAttachment && attachmentBytes != null) {
            "\n\nAttached Document Content:\n" + attachmentBytes.decodeToString().take(45_000)
        } else {
            ""
        }
        val safeInlineBytes = if (!isTextAttachment && attachmentBytes != null && attachmentBytes.size <= MAX_INLINE_BYTES) {
            attachmentBytes
        } else {
            null
        }

        val systemPrompt = """
            You are DINU AI, an elite NEET UG 2027 Mentor (Physics, Chemistry, Botany, Zoology).
            Mode: $modeLabel.
            LANGUAGE & QUALITY RULES (MANDATORY):
            1. Write your ENTIRE answer in 100% pure, grammatically accurate Hindi Medium (Devanagari script) with zero spelling mistakes or lazy transliteration.
            2. Keep chapter/topic names and standard scientific units/formulas/symbols clear (e.g., Rotational Motion, Thermodynamics, ΔG = ΔH - TΔS).
            3. Enforce ZERO word limit: deliver a complete, crystal-clear, step-by-step derivation/explanation, exact NCERT line reference, common NTA exam traps to avoid, and a fast memory trick.
            Student Question / Request: $prompt$extractedTextNote
        """.trimIndent()

        try {
            withTimeout(75_000L) {
                val inputContent = content {
                    text(systemPrompt)
                    if (attachedImage != null) {
                        image(attachedImage)
                    }
                    if (safeInlineBytes != null && !attachmentMimeType.isNullOrBlank()) {
                        inlineData(safeInlineBytes, attachmentMimeType)
                    }
                }
                generalModel.generateContentStream(inputContent).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated.append(piece)
                        emit(AiUiState.Streaming(accumulated.toString()))
                    }
                }
            }
            if (accumulated.isNotBlank()) {
                emit(AiUiState.Success(accumulated.toString()))
            } else {
                emit(AiUiState.Error("DINU AI ने खाली उत्तर लौटाया। कृपया पुनः प्रयास करें।"))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI streaming timed out", e)
            emit(AiUiState.Error("DINU AI का समय समाप्त हो गया। इंटरनेट जांचकर पुनः प्रयास करें।"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI streaming failed", e)
            emit(AiUiState.Error(e.localizedMessage ?: "DINU AI अनुरोध विफल रहा।"))
        }
    }

    suspend fun generateSocraticHint(question: NeetQuestion): Result<String> {
        return try {
            val response = withTimeout(45_000L) {
                generalModel.generateContent(
                    "इस NEET प्रश्न के लिए 100% शुद्ध और सटीक हिंदी माध्यम में 2 वाक्यों का Socratic Hint दें, लेकिन सही विकल्प (A/B/C/D) बिल्कुल न बताएं। Chapter: ${question.chapter}. प्रश्न: ${question.stem}. NCERT Ref: ${question.ncertRef}"
                )
            }
            val text = response.text?.trim()
            if (!text.isNullOrBlank()) {
                Result.success(text)
            } else {
                Result.failure(IllegalStateException("Empty hint returned."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Socratic hint failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateCommunityDinuReply(doubtText: String): Result<String> {
        return try {
            val response = withTimeout(45_000L) {
                generalModel.generateContent(
                    "आप NEET 2027 Student Community में @dinu मेंटर हैं। 100% शुद्ध और त्रुटिरहित हिंदी माध्यम में (NCERT संदर्भ सहित, 140 शब्दों के भीतर) सटीक और उच्च-स्तरीय उत्तर दें: $doubtText"
                )
            }
            val text = response.text?.trim()
            if (!text.isNullOrBlank()) Result.success(text)
            else Result.failure(IllegalStateException("Empty @dinu reply"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Community @dinu failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateStructuredMcqsFromTopicOrImage(
        sourcePrompt: String,
        count: Int = 5,
        attachedImage: Bitmap? = null,
        attachmentBytes: ByteArray? = null,
        attachmentMimeType: String? = null
    ): Result<List<NeetQuestion>> {
        return try {
            val isTextAttachment = attachmentBytes != null &&
                attachmentMimeType?.startsWith("text/", ignoreCase = true) == true
            val extractedDocText = if (isTextAttachment && attachmentBytes != null) {
                "\n\nUploaded Document Content:\n" + attachmentBytes.decodeToString().take(45_000)
            } else {
                ""
            }
            val safeInlineBytes = if (!isTextAttachment && attachmentBytes != null && attachmentBytes.size <= MAX_INLINE_BYTES) {
                attachmentBytes
            } else {
                null
            }

            val fullPrompt = """
                Analyze all provided text/URL/image/PDF/video material and generate $count ULTRA-ADVANCED NEET UG 2027-pattern MCQs.
                STRICT RULES:
                1. Write EVERY question stem, all 4 options, ncertRef, explanation, and shortcutTrick in 100% PURE, grammatically accurate HINDI MEDIUM (Devanagari script) with zero spelling errors.
                2. Keep the "chapter" field as the official English chapter name (e.g., Rotational Motion, Chemical Bonding, Molecular Basis of Inheritance).
                3. Enforce Ultra-Advanced NEET 2027 difficulty: mix Statement I & II (कथन I एवं कथन II), Assertion-Reason (अभिकथन-कारण), Match the Following (सुमेलित कीजिए), multi-concept numericals with unit/sign/boundary traps, and NCERT exception traps. Never generate trivial 1-line basic questions.
                Source / Topic Instructions: $sourcePrompt$extractedDocText
            """.trimIndent()

            val response = withTimeout(75_000L) {
                structuredQuizModel.generateContent(
                    content {
                        text(fullPrompt)
                        if (attachedImage != null) {
                            image(attachedImage)
                        }
                        if (safeInlineBytes != null && !attachmentMimeType.isNullOrBlank()) {
                            inlineData(safeInlineBytes, attachmentMimeType)
                        }
                    }
                )
            }
            val jsonStr = response.text ?: throw IllegalStateException("Empty JSON response from Gemini.")
            val root = JSONObject(jsonStr)
            val arr = root.getJSONArray("questions")
            val parsed = (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                val subj = NeetSubject.entries.firstOrNull {
                    it.name == obj.optString("subject", "BOTANY")
                } ?: NeetSubject.BOTANY
                val basis = QuestionBasis.entries.firstOrNull {
                    it.name == obj.optString("basis", "CONCEPT")
                } ?: QuestionBasis.CONCEPT
                val optsArr = obj.getJSONArray("options")
                val opts = (0 until optsArr.length()).map { optsArr.getString(it) }
                    .let { if (it.size >= 4) it.take(4) else listOf("विकल्प A", "विकल्प B", "विकल्प C", "विकल्प D") }
                val stemText = obj.optString("stem", "NEET 2027 प्रश्न")
                NeetQuestion(
                    id = "ai_${UUID.randomUUID().toString().take(8)}",
                    subject = subj,
                    chapter = obj.optString("chapter", "AI Custom Paper"),
                    level = MasteryLevel.RANK_BOOSTER,
                    stem = stemText,
                    options = opts,
                    correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, 3),
                    ncertRef = obj.optString("ncertRef", "NCERT उच्च-स्तरीय संदर्भ"),
                    explanation = obj.optString("explanation", ""),
                    shortcutTrick = obj.optString("shortcutTrick", ""),
                    isTrapQuestion = basis == QuestionBasis.NUMERICAL_TRAP || basis == QuestionBasis.ASSERTION_REASON,
                    basis = basis,
                    hindiStem = stemText
                )
            }
            if (parsed.isEmpty()) Result.failure(IllegalStateException("No questions generated."))
            else Result.success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Structured MCQ generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateStudioMcqs(
        request: StudioGenerationRequest,
        attachedImage: Bitmap? = null,
        attachmentBytes: ByteArray? = null,
        attachmentMimeType: String? = null
    ): Result<List<NeetQuestion>> {
        val totalRequested = request.questionCount.coerceIn(1, 180)
        val batchSize = 20
        val collected = mutableListOf<NeetQuestion>()
        val targetLevel = request.difficultyTier.masteryLevel

        val subjectInstruction = request.subject?.label ?: "All Subjects (Physics, Chemistry, Botany, Zoology balanced)"
        val chapterInstruction = if (request.chapter == "All 102 Chapters" || request.chapter.isBlank()) {
            "Official NEET 2027 NCERT Syllabus Chapters (output chapter field in English)"
        } else {
            request.chapter
        }
        val basisInstruction = if (request.basis == QuestionBasis.ALL) {
            "All Patterns Mix: include Statement I & II (कथन I एवं कथन II), Assertion-Reason (अभिकथन-कारण), Multi-Statement, Match the Following (सुमेलित कीजिए), NCERT Line-by-Line, and Numerical & Trap questions"
        } else {
            request.basis.label
        }

        val ytContext = if (request.youtubeUrl.isNotBlank()) {
            "\nYouTube Lecture URL Reference: ${request.youtubeUrl}"
        } else ""

        val focusContext = if (request.specialFocus.isNotBlank()) {
            "\nSpecial Topic / NCERT Page / Trap Instructions: ${request.specialFocus}"
        } else ""

        return try {
            var remaining = totalRequested
            var batchIndex = 1
            while (remaining > 0) {
                val askCount = minOf(remaining, batchSize)
                val avoidance = if (collected.isNotEmpty()) {
                    "\nDo NOT repeat these already generated stems:\n" + collected.takeLast(12).joinToString("\n") { "- ${it.stem.take(90)}" }
                } else ""

                val studioPrompt = """
                    Quiz Title: ${request.title.ifBlank { "NEET 2027 AIR-1 Ranker" }}
                    Batch #$batchIndex: Generate EXACTLY $askCount unique NEET UG 2027 MCQs.
                    Subject Scope: $subjectInstruction
                    Chapter Scope (MUST keep "chapter" JSON field in English): $chapterInstruction
                    Difficulty Tier: ${request.difficultyTier.label}
                    Required Question Basis / Pattern: $basisInstruction$ytContext$focusContext$avoidance
                    
                    MANDATORY HINDI MEDIUM QUALITY RULES:
                    1. Write EVERY "stem", all 4 "options", "ncertRef", "explanation", and "shortcutTrick" in 100% PURE, grammatically accurate HINDI MEDIUM (Devanagari script) with zero typos or lazy transliteration.
                    2. Keep standard scientific notation, IUPAC/chemical formulas, SI units, and the English "chapter" field exact.
                    3. Match Difficulty (${request.difficultyTier.label}) and Pattern ($basisInstruction) authentically with multi-concept depth and NCERT exception traps.
                """.trimIndent()

                val batchResult = generateStructuredMcqsFromTopicOrImage(
                    sourcePrompt = studioPrompt,
                    count = askCount,
                    attachedImage = if (batchIndex == 1) attachedImage else null,
                    attachmentBytes = if (batchIndex == 1) attachmentBytes else null,
                    attachmentMimeType = if (batchIndex == 1) attachmentMimeType else null
                )
                val batchQs = batchResult.getOrElse { err ->
                    if (collected.isNotEmpty()) break
                    return Result.failure(err)
                }.map { q ->
                    q.copy(
                        subject = request.subject ?: q.subject,
                        chapter = if (request.chapter != "All 102 Chapters" && request.chapter.isNotBlank()) request.chapter else q.chapter,
                        level = if (request.difficultyTier == StudioDifficultyTier.MIX) q.level else targetLevel,
                        isTrapQuestion = request.difficultyTier == StudioDifficultyTier.ULTRA ||
                            request.basis == QuestionBasis.NUMERICAL_TRAP ||
                            request.basis == QuestionBasis.ASSERTION_REASON ||
                            q.isTrapQuestion
                    )
                }
                collected.addAll(batchQs)
                remaining -= batchQs.size.coerceAtLeast(1)
                batchIndex++
                if (batchIndex > 10) break
            }
            if (collected.isEmpty()) Result.failure(IllegalStateException("AI Quiz Studio could not generate questions."))
            else Result.success(collected.take(totalRequested))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Studio MCQ batch generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun regenerateSingleQuestion(
        request: StudioGenerationRequest,
        existingStem: String
    ): Result<NeetQuestion> {
        val singleReq = request.copy(
            questionCount = 1,
            specialFocus = (request.specialFocus + "\nGenerate 1 completely fresh replacement question DIFFERENT from: ${existingStem.take(120)}").trim()
        )
        return generateStudioMcqs(singleReq).map { list ->
            list.first()
        }
    }

    /**
     * Generates 100% Pure Hindi Medium study material for AI Upload & Modules Studio:
     * - mode = "DETAILED_NOTES" -> Detailed Hindi Notes with NCERT page/line highlights
     * - mode = "SHORT_NOTES_1PAGE" -> Ultra-concise 1-Page Formula & High-Yield Revision Sheet
     * - mode = "EXCEPTIONS_TRAPS" -> Special Exceptions, Inorganic/Organic/Bio Traps & Tricky NCERT Lines
     */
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
        return try {
            val modeInstruction = when (mode) {
                "SHORT_NOTES_1PAGE" -> """
                    कार्य: अध्याय '$chapter' (${subject.label}) के लिए '1-Page Short Notes (एक-पृष्ठ त्वरित पुनरावृत्ति पत्रक)' तैयार करें।
                    - सभी मुख्य सूत्र (Formulas), मानक मान (Standard Values), क्रम (Trends), और उच्च-उपज बिंदु (High-Yield Bullet Points) संक्षिप्त एवं सटीक रूप में लिखें।
                    - 100% शुद्ध, व्याकरणिक रूप से त्रुटिरहित हिंदी माध्यम का प्रयोग करें (अध्याय और वैज्ञानिक/तकनीकी शब्दों के नाम कोष्ठक में English में रख सकते हैं)।
                """.trimIndent()
                "EXCEPTIONS_TRAPS" -> """
                    कार्य: अध्याय '$chapter' (${subject.label}) से सभी 'Special Exceptions & NTA Traps (विशेष अपवाद एवं NTA के संभावित जाल)' निकालें।
                    - वे सभी NCERT पंक्तियाँ जहाँ छात्र अक्सर 'सत्य/असत्य', 'केवल/सभी', 'बढ़ता/घटता क्रम' या अपवादात्मक उदाहरणों में गलती करते हैं, उन्हें क्रमबद्ध करें।
                    - प्रत्येक अपवाद के साथ कारण और '⚡ Topper Memory Trick' स्पष्ट हिंदी में दें।
                """.trimIndent()
                else -> """
                    कार्य: अध्याय '$chapter' (${subject.label}) के लिए 'Detailed Hindi Notes (विस्तृत NCERT लाइन-बाय-लाइन हिंदी नोट्स)' तैयार करें।
                    - संपूर्ण अवधारणाओं, परिभाषाओं, अभिक्रियाओं/सूत्रों, NCERT सारांश बिंदुओं और महत्वपूर्ण उदाहरणों को 100% शुद्ध, स्पष्ट हिंदी माध्यम में विस्तार से समझाएँ।
                    - जहाँ आवश्यक हो, सटीक NCERT कक्षा 11/12 संदर्भ (पृष्ठ/अनुभाग) का उल्लेख करें।
                """.trimIndent()
            }

            val promptText = buildString {
                appendLine(modeInstruction)
                if (customTopic.isNotBlank()) {
                    appendLine("विशेष उप-विषय / फोकस (Custom Topic Focus): $customTopic")
                }
                if (deepNcertExpansion) {
                    appendLine("Deep NCERT Expansion: सक्रिय (NCERT की छिपी हुई पंक्तियों, आरेख लेबलों और तालिकाओं का गहराई से समावेश करें)।")
                }
                if (sourceText.isNotBlank()) {
                    appendLine("\nअपलोड किए गए मॉड्यूल / दस्तावेज़ का संदर्भ पाठ:\n${sourceText.take(6000)}")
                }
            }

            val inputContent = content {
                if (attachedImage != null) {
                    image(attachedImage)
                }
                if (attachmentBytes != null && !attachmentMimeType.isNullOrBlank()) {
                    inlineData(attachmentBytes, attachmentMimeType)
                }
                text(promptText)
            }

            val response = generalModel.generateContent(inputContent)
            val out = response.text?.trim().orEmpty()
            if (out.isNotBlank()) {
                Result.success(out)
            } else {
                Result.failure(IllegalStateException("Empty AI response"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "generateModuleHindiContent fallback: ${e.message}", e)
            val fallback = buildFallbackHindiModuleNotes(mode, subject, chapter, customTopic)
            Result.success(fallback)
        }
    }

    private fun buildFallbackHindiModuleNotes(
        mode: String,
        subject: NeetSubject,
        chapter: String,
        customTopic: String
    ): String {
        val topicLine = if (customTopic.isNotBlank()) " • विशेष फोकस: $customTopic" else ""
        return when (mode) {
            "SHORT_NOTES_1PAGE" -> """
                ⚡ 1-Page Short Notes: $chapter (${subject.label})$topicLine
                
                1. मुख्य NCERT सूत्र एवं मानक संबंध:
                • प्रत्येक भौतिक/रासायनिक राशि की SI इकाई एवं विमीय सूत्र (Dimensional Formula) की जाँच पहले चरण में करें।
                • ग्राफ का ढाल (Slope = dy/dx) तथा क्षेत्रफल (Area = ∫y dx) सीधे NTA के संख्यात्मक प्रश्नों को 15 सेकंड में हल करते हैं।
                
                2. उच्च-उपज (High-Yield) NCERT बिंदु:
                • NCERT तालिकाओं में दिए गए उदाहरणों और वैज्ञानिक नामों को यथावत् याद रखें।
                • सीमांत स्थितियाँ (Limiting Cases: r → 0, r → ∞, T = 298 K) परीक्षा में सर्वाधिक पूछी जाती हैं।
                
                3. अंतिम 5-मिनट पुनरावृत्ति मंत्र:
                • प्रश्न में 'सत्य नहीं है' (Incorrect) या 'अपवाद' (Exception) शब्द को तुरंत रेखांकित करें।
            """.trimIndent()
            "EXCEPTIONS_TRAPS" -> """
                🚨 Special Exceptions & NTA Traps: $chapter (${subject.label})$topicLine
                
                1. NTA का क्लासिक शब्द-जाल (Word Trap):
                • 'केवल (Only)', 'सदैव (Always)', और 'कभी नहीं (Never)' वाले कथन NCERT में 85% मामलों में असत्य होते हैं — जब तक कि वह कोई सार्वत्रिक नियम न हो।
                
                2. प्रमुख NCERT अपवाद (Must-Know Exceptions):
                • सामान्य प्रवृत्ति (General Trend) के विपरीत व्यवहार करने वाले तत्वों/उदाहरणों को अलग से चिह्नित करें।
                • अभिकथन-कारण (Assertion-Reason) में यदि दोनों कथन सत्य हों, तो 'क्योंकि (Because)' लगाकर जाँचें कि कारण वास्तव में अभिकथन की व्याख्या करता है या नहीं।
                
                3. ⚡ Topper Shortcut Trick:
                • विकल्पों को हटाने (Elimination Method) के लिए NCERT के मूल उदाहरणों का मिलान सबसे पहले करें।
            """.trimIndent()
            else -> """
                📘 Detailed Hindi Notes: $chapter (${subject.label})$topicLine
                
                1. NCERT अवधारणा एवं मूल सिद्धांत:
                • यह अध्याय NEET 2027 के लिए अत्यंत महत्वपूर्ण है। NCERT की प्रत्येक पंक्ति और सारांश (Summary) से सीधे बहु-कथनीय प्रश्न पूछे जाते हैं।
                
                2. विस्तृत व्याख्या एवं महत्वपूर्ण बिंदु:
                • मूल नियम और उनकी प्रयोज्यता की शर्तें (Conditions of Validity) स्पष्ट रूप से समझें।
                • NCERT पाठ्यपुस्तक के हल किए गए उदाहरण (Solved Examples) और आरेखों के नीचे लिखे शीर्षक (Figure Captions) अवश्य पढ़ें।
                
                3. परीक्षा-उन्मुख सारांश (NCERT Reference):
                • अध्याय के अंत में दिए गए 'Points to Ponder' एवं 'Summary' के प्रत्येक बिंदु को अपनी Mistake Notebook के साथ मिलाकर दोहराएँ।
            """.trimIndent()
        }
    }
}
