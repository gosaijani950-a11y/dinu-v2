package com.example.data.local

import com.example.BuildConfig
import com.example.data.model.BackupMergeSummary
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

object BackupMergeEngine {

    private fun canonicalKey(vararg parts: String): String {
        val normalized = parts.joinToString("|") {
            it.trim().lowercase().replace(Regex("\\s+"), " ")
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }

    suspend fun exportBackupJson(
        prefsState: AppPrefsState,
        vaultDao: DinuVaultDao
    ): String = runCatching {
        val now = System.currentTimeMillis()
        val folders = vaultDao.getAllFoldersSnapshot()
        val vaultItems = vaultDao.getAllPrivateVaultItemsSnapshot()
        val vaultEntries = vaultDao.getAllVaultEntriesSnapshot()
        val aiAnswers = vaultDao.getAllAiAnswersSnapshot()
        val mistakes = vaultDao.getAllMistakeNotesSnapshot()
        val fsrsCards = vaultDao.getAllFsrsCardsSnapshot()
        val studioQuizzes = vaultDao.getAllStudioQuizzesSnapshot()
        val uploadedModules = vaultDao.getAllUploadedModulesSnapshot()
        val customChapters = vaultDao.getAllCustomChaptersSnapshot()
        val telemetry = vaultDao.getAllPracticeTelemetrySnapshot()
        val mastery = vaultDao.getAllConceptMasterySnapshot()
        val bests = vaultDao.getAllPersonalBestsSnapshot()

        JSONObject().apply {
            put("app", "DINU NEET 2027")
            put("schemaVersion", 2)
            put("exportedAtMillis", now)

            put("preferences", JSONObject().apply {
                put("darkTheme", prefsState.darkTheme)
                put("warmReaderMode", prefsState.warmReaderMode)
                put("fontScale", prefsState.fontScale.toDouble())
                put("watermarkEnabled", prefsState.watermarkEnabled)
                put("dailyStudyMinutes", prefsState.dailyStudyMinutes)
                put("dailyTargetMinutes", prefsState.dailyTargetMinutes)
                put("eyeGuardEnabled", prefsState.eyeGuardEnabled)
                put("streakFreezesLeft", prefsState.streakFreezesLeft)
                put("headerTapConfigJson", prefsState.headerTapConfigJson)
                put("authSession", JSONObject().apply {
                    put("userId", prefsState.authSession.userId)
                    put("fullName", prefsState.authSession.fullName)
                    put("username", prefsState.authSession.username)
                    put("targetYear", prefsState.authSession.targetYear)
                })
            })

            put("studyFolders", JSONArray().apply {
                folders.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("name", f.name)
                        put("colorHex", f.colorHex)
                        put("parentFolderId", f.parentFolderId ?: JSONObject.NULL)
                        put("createdAtMillis", f.createdAtMillis)
                    })
                }
            })

            put("privateVaultItems", JSONArray().apply {
                vaultItems.forEach { v ->
                    put(JSONObject().apply {
                        put("id", v.id)
                        put("folderId", v.folderId)
                        put("sourceType", v.sourceType)
                        put("sourceRefId", v.sourceRefId)
                        put("title", v.title)
                        put("content", v.content)
                        put("optionsJson", v.optionsJson)
                        put("correctIndex", v.correctIndex)
                        put("explanation", v.explanation)
                        put("tags", v.tags)
                        put("mediaType", v.mediaType)
                        put("externalUrl", v.externalUrl)
                        put("createdAtMillis", v.createdAtMillis)
                    })
                }
            })

            put("vaultEntries", JSONArray().apply {
                vaultEntries.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("folderId", e.folderId)
                        put("itemType", e.itemType)
                        put("title", e.title)
                        put("content", e.content)
                        put("refId", e.refId)
                        put("createdAtMillis", e.createdAtMillis)
                    })
                }
            })

            put("savedAiAnswers", JSONArray().apply {
                aiAnswers.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("prompt", a.prompt)
                        put("answer", a.answer)
                        put("mediaType", a.mediaType)
                        put("createdAtMillis", a.createdAtMillis)
                    })
                }
            })

            put("mistakeNotes", JSONArray().apply {
                mistakes.forEach { m ->
                    put(JSONObject().apply {
                        put("questionId", m.questionId)
                        put("subject", m.subject)
                        put("chapter", m.chapter)
                        put("questionStem", m.questionStem)
                        put("selectedOption", m.selectedOption)
                        put("correctOption", m.correctOption)
                        put("ncertRef", m.ncertRef)
                        put("explanation", m.explanation)
                        put("wrongCount", m.wrongCount)
                        put("nextReviewDay", m.nextReviewDay)
                        put("lastAttemptMillis", m.lastAttemptMillis)
                    })
                }
            })

            put("fsrsCards", JSONArray().apply {
                fsrsCards.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("subject", c.subject)
                        put("frontPrompt", c.frontPrompt)
                        put("backAnswer", c.backAnswer)
                        put("ncertPage", c.ncertPage)
                        put("stabilityDays", c.stabilityDays.toDouble())
                        put("difficulty", c.difficulty.toDouble())
                        put("reps", c.reps)
                        put("dueAtMillis", c.dueAtMillis)
                    })
                }
            })

            put("studioQuizzes", JSONArray().apply {
                studioQuizzes.forEach { q ->
                    put(JSONObject().apply {
                        put("id", q.id)
                        put("title", q.title)
                        put("subject", q.subject)
                        put("chapter", q.chapter)
                        put("difficulty", q.difficulty)
                        put("basis", q.basis)
                        put("timerMinutes", q.timerMinutes)
                        put("questionsJson", q.questionsJson)
                        put("questionCount", q.questionCount)
                        put("lastAttemptIndex", q.lastAttemptIndex)
                        put("isAdminPublished", q.isAdminPublished)
                        put("versionNumber", q.versionNumber)
                        put("createdAtMillis", q.createdAtMillis)
                        put("updatedAtMillis", q.updatedAtMillis)
                    })
                }
            })

            put("uploadedModules", JSONArray().apply {
                uploadedModules.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("fileName", m.fileName)
                        put("subject", m.subject)
                        put("chapter", m.chapter)
                        put("customTopic", m.customTopic)
                        put("pageCount", m.pageCount)
                        put("scanCount", m.scanCount)
                        put("extractedText", m.extractedText)
                        put("questionsJson", m.questionsJson)
                        put("questionCount", m.questionCount)
                        put("detailedNotesHindi", m.detailedNotesHindi)
                        put("shortNotesHindi", m.shortNotesHindi)
                        put("exceptionsHindi", m.exceptionsHindi)
                        put("notesCount", m.notesCount)
                        put("shortNotesCount", m.shortNotesCount)
                        put("exceptionsCount", m.exceptionsCount)
                        put("isStarred", m.isStarred)
                        put("createdAtMillis", m.createdAtMillis)
                        put("updatedAtMillis", m.updatedAtMillis)
                    })
                }
            })

            put("customChapters", JSONArray().apply {
                customChapters.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("subject", c.subject)
                        put("chapterName", c.chapterName)
                        put("createdAtMillis", c.createdAtMillis)
                    })
                }
            })

            put("practiceTelemetry", JSONArray().apply {
                telemetry.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("dateKey", t.dateKey)
                        put("subject", t.subject)
                        put("chapter", t.chapter)
                        put("conceptTag", t.conceptTag)
                        put("questionsAttempted", t.questionsAttempted)
                        put("correctCount", t.correctCount)
                        put("wrongCount", t.wrongCount)
                        put("timeSpentSec", t.timeSpentSec)
                        put("studyMinutes", t.studyMinutes)
                        put("updatedAtMillis", t.updatedAtMillis)
                    })
                }
            })

            put("conceptMastery", JSONArray().apply {
                mastery.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("subject", c.subject)
                        put("chapter", c.chapter)
                        put("concept", c.concept)
                        put("attempts", c.attempts)
                        put("correctCount", c.correctCount)
                        put("masteryPct", c.masteryPct)
                        put("lastPracticedMillis", c.lastPracticedMillis)
                        put("updatedAtMillis", c.updatedAtMillis)
                    })
                }
            })

            put("personalBests", JSONArray().apply {
                bests.forEach { b ->
                    put(JSONObject().apply {
                        put("topicKey", b.topicKey)
                        put("bestAccuracyPct", b.bestAccuracyPct)
                        put("bestAvgSecPerQ", b.bestAvgSecPerQ)
                        put("bestScore", b.bestScore)
                        put("updatedAtMillis", b.updatedAtMillis)
                    })
                }
            })
        }.toString(2)
    }.getOrElse { "{}" }

    fun exportSafeEnvTemplate(prefsState: AppPrefsState): String {
        val workerUrl = prefsState.workerUrlOverride.ifBlank {
            val b = BuildConfig.CLOUDFLARE_WORKER_URL.trim().trimEnd('/')
            if (b.startsWith("http") && !b.contains("your-subdomain")) b else "https://dinuv2.finu352.workers.dev"
        }
        val supaUrl = prefsState.supabaseUrlOverride.ifBlank { BuildConfig.SUPABASE_URL.trim().trimEnd('/') }
        val supaKey = prefsState.supabaseAnonKeyOverride.ifBlank { BuildConfig.SUPABASE_ANON_KEY.trim() }
        return buildString {
            appendLine("# DINU NEET 2027 Safe Environment Configuration")
            appendLine("# NOTE: Never put SUPABASE_SERVICE_ROLE_KEY in client .env files.")
            appendLine("SUPABASE_URL=$supaUrl")
            appendLine("SUPABASE_ANON_KEY=$supaKey")
            appendLine("CLOUDFLARE_WORKER_URL=$workerUrl")
            appendLine("AI_PRIMARY_MODEL=${prefsState.aiRuntimeConfig.primaryModel}")
            appendLine("AI_FALLBACK_MODEL=${prefsState.aiRuntimeConfig.fallbackModel}")
            appendLine("# GEMINI_API_KEY is managed by Admin inside Cloud & API Hub / Cloudflare Secrets")
        }
    }

    suspend fun importBackupOrEnv(
        rawContent: String,
        prefs: UserPreferences,
        vaultDao: DinuVaultDao,
        isAdmin: Boolean
    ): Result<BackupMergeSummary> = runCatching {
        val trimmed = rawContent.trim()
        require(trimmed.isNotBlank()) { "Imported file is empty." }

        // Detect .env format
        if (!trimmed.startsWith("{")) {
            var updatedCount = 0
            var workerUrl: String? = null
            var supaUrl: String? = null
            var supaAnon: String? = null
            var primaryModel: String? = null
            var fallbackModel: String? = null
            var geminiKey: String? = null

            trimmed.lineSequence().forEach { line ->
                val clean = line.trim()
                if (clean.isEmpty() || clean.startsWith("#")) return@forEach
                val eqIdx = clean.indexOf('=')
                if (eqIdx <= 0) return@forEach
                val k = clean.substring(0, eqIdx).trim().uppercase()
                val v = clean.substring(eqIdx + 1).trim().removeSurrounding("\"").removeSurrounding("'")
                if (v.isBlank() || v.contains("your_")) return@forEach
                when (k) {
                    "CLOUDFLARE_WORKER_URL" -> {
                        if (v.startsWith("http")) {
                            workerUrl = v.trimEnd('/')
                            updatedCount++
                        }
                    }
                    "SUPABASE_URL" -> {
                        if (v.startsWith("http")) {
                            supaUrl = v.trimEnd('/')
                            updatedCount++
                        }
                    }
                    "SUPABASE_ANON_KEY" -> {
                        supaAnon = v
                        updatedCount++
                    }
                    "AI_PRIMARY_MODEL" -> {
                        primaryModel = v
                        updatedCount++
                    }
                    "AI_FALLBACK_MODEL" -> {
                        fallbackModel = v
                        updatedCount++
                    }
                    "GEMINI_API_KEY" -> {
                        if (isAdmin) {
                            geminiKey = v
                            updatedCount++
                        }
                    }
                }
            }

            if (workerUrl != null || supaUrl != null || supaAnon != null) {
                prefs.saveCloudOverrides(workerUrl = workerUrl, supabaseUrl = supaUrl, supabaseAnonKey = supaAnon)
            }
            if (primaryModel != null || fallbackModel != null || geminiKey != null) {
                val cur = prefs.prefsFlow
                // Safe merge via existing fields
                prefs.saveAiRuntimeConfig(
                    com.example.data.model.AiRuntimeConfig(
                        geminiApiKey = geminiKey.orEmpty(),
                        primaryModel = primaryModel ?: "gemini-2.5-flash",
                        fallbackModel = fallbackModel ?: "gemini-2.5-flash-lite",
                        relayViaWorker = true,
                        updatedBy = if (isAdmin) "Admin (.env import)" else "Config (.env)",
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            prefs.recordBackupTimestamp(isExport = false)
            return@runCatching BackupMergeSummary(envKeysUpdated = updatedCount)
        }

        // JSON Backup Import with Strict Zero-Duplicate Canonical Merge
        val root = JSONObject(trimmed)
        var quizzesMerged = 0
        var mistakesMerged = 0
        var fsrsMerged = 0
        var foldersMerged = 0
        var vaultItemsMerged = 0
        var vaultEntriesMerged = 0
        var aiAnswersMerged = 0
        var uploadedModulesMerged = 0
        var telemetryMerged = 0
        var conceptMasteryMerged = 0
        var duplicatesSkipped = 0

        // Preferences
        root.optJSONObject("preferences")?.let { p ->
            if (p.has("darkTheme")) prefs.toggleDarkTheme(p.optBoolean("darkTheme", true))
            if (p.has("warmReaderMode")) prefs.setWarmReader(p.optBoolean("warmReaderMode", false))
            if (p.has("fontScale")) prefs.setFontScale(p.optDouble("fontScale", 1.0).toFloat())
            if (p.has("watermarkEnabled")) prefs.setWatermark(p.optBoolean("watermarkEnabled", true))
            if (p.has("dailyStudyMinutes") && p.has("dailyTargetMinutes")) {
                prefs.setDailyTargetAndMinutes(
                    dailyMinutes = p.optInt("dailyStudyMinutes", 31),
                    dailyTarget = p.optInt("dailyTargetMinutes", 45)
                )
            }
            if (p.has("eyeGuardEnabled")) prefs.setEyeGuard(p.optBoolean("eyeGuardEnabled", true))
        }

        // 1. Folders (canonical by id OR normalized name+parentFolderId)
        val existingFolders = vaultDao.getAllFoldersSnapshot().toMutableList()
        val folderKeyToId = mutableMapOf<String, String>()
        existingFolders.forEach { f ->
            folderKeyToId[canonicalKey(f.name, f.parentFolderId ?: "root")] = f.id
        }
        val folderIdRemap = mutableMapOf<String, String>()
        root.optJSONArray("studyFolders")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { continue }
                val name = o.optString("name").ifBlank { continue }
                val parent = if (o.isNull("parentFolderId")) null else o.optString("parentFolderId").ifBlank { null }
                val key = canonicalKey(name, parent ?: "root")
                val existingById = existingFolders.firstOrNull { it.id == id }
                val existingIdByKey = folderKeyToId[key]
                when {
                    existingById != null -> {
                        duplicatesSkipped++
                        folderIdRemap[id] = existingById.id
                    }
                    existingIdByKey != null -> {
                        duplicatesSkipped++
                        folderIdRemap[id] = existingIdByKey
                    }
                    else -> {
                        val entity = StudyFolderEntity(
                            id = id,
                            name = name,
                            colorHex = o.optLong("colorHex", 0xFF06B6D4L),
                            parentFolderId = parent?.let { folderIdRemap[it] ?: it },
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                        vaultDao.insertFolder(entity)
                        existingFolders.add(entity)
                        folderKeyToId[key] = id
                        folderIdRemap[id] = id
                        foldersMerged++
                    }
                }
            }
        }

        // 2. Private Vault Items (canonical by id OR folder+title+sourceType+content)
        val existingVault = vaultDao.getAllPrivateVaultItemsSnapshot()
        val vaultIds = existingVault.associateBy { it.id }.toMutableMap()
        val vaultHashes = existingVault.associateBy {
            canonicalKey(it.sourceType, it.title, it.content.take(240))
        }.toMutableMap()
        root.optJSONArray("privateVaultItems")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { continue }
                val rawFolder = o.optString("folderId", "folder_default")
                val targetFolder = folderIdRemap[rawFolder] ?: rawFolder
                val title = o.optString("title")
                val content = o.optString("content")
                val sourceType = o.optString("sourceType", "Note")
                val hash = canonicalKey(sourceType, title, content.take(240))
                val createdAt = o.optLong("createdAtMillis", System.currentTimeMillis())
                val matched = vaultIds[id] ?: vaultHashes[hash]
                if (matched != null) {
                    if (createdAt > matched.createdAtMillis && title.isNotBlank()) {
                        vaultDao.upsertPrivateVaultItem(
                            matched.copy(
                                title = title,
                                content = content,
                                explanation = o.optString("explanation", matched.explanation),
                                tags = o.optString("tags", matched.tags)
                            )
                        )
                        vaultItemsMerged++
                    } else {
                        duplicatesSkipped++
                    }
                } else {
                    val entity = PrivateVaultItemEntity(
                        id = id,
                        folderId = targetFolder,
                        sourceType = sourceType,
                        sourceRefId = o.optString("sourceRefId", ""),
                        title = title,
                        content = content,
                        optionsJson = o.optString("optionsJson", ""),
                        correctIndex = o.optInt("correctIndex", -1),
                        explanation = o.optString("explanation", ""),
                        tags = o.optString("tags", ""),
                        mediaType = o.optString("mediaType", ""),
                        externalUrl = o.optString("externalUrl", ""),
                        createdAtMillis = createdAt
                    )
                    vaultDao.upsertPrivateVaultItem(entity)
                    vaultIds[id] = entity
                    vaultHashes[hash] = entity
                    vaultItemsMerged++
                }
            }
        }

        // 3. Vault Entries
        val existingEntries = vaultDao.getAllVaultEntriesSnapshot()
        val entryIds = existingEntries.map { it.id }.toMutableSet()
        val entryHashes = existingEntries.map { canonicalKey(it.itemType, it.title, it.content.take(200)) }.toMutableSet()
        root.optJSONArray("vaultEntries")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { continue }
                val title = o.optString("title")
                val content = o.optString("content")
                val itemType = o.optString("itemType", "SAVED")
                val hash = canonicalKey(itemType, title, content.take(200))
                if (id in entryIds || hash in entryHashes) {
                    duplicatesSkipped++
                } else {
                    val rawFolder = o.optString("folderId", "folder_default")
                    vaultDao.insertVaultEntry(
                        VaultEntryEntity(
                            id = id,
                            folderId = folderIdRemap[rawFolder] ?: rawFolder,
                            itemType = itemType,
                            title = title,
                            content = content,
                            refId = o.optString("refId", ""),
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                    entryIds.add(id)
                    entryHashes.add(hash)
                    vaultEntriesMerged++
                }
            }
        }

        // 4. Saved AI Answers
        val existingAi = vaultDao.getAllAiAnswersSnapshot()
        val aiIds = existingAi.map { it.id }.toMutableSet()
        val aiHashes = existingAi.map { canonicalKey(it.prompt, it.answer.take(200)) }.toMutableSet()
        root.optJSONArray("savedAiAnswers")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { continue }
                val prompt = o.optString("prompt")
                val answer = o.optString("answer")
                val hash = canonicalKey(prompt, answer.take(200))
                if (id in aiIds || hash in aiHashes) {
                    duplicatesSkipped++
                } else {
                    vaultDao.insertAiAnswer(
                        SavedAiAnswerEntity(
                            id = id,
                            prompt = prompt,
                            answer = answer,
                            mediaType = o.optString("mediaType", "TEXT"),
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                    aiIds.add(id)
                    aiHashes.add(hash)
                    aiAnswersMerged++
                }
            }
        }

        // 5. Mistake Notes (canonical by questionId OR subject+normalized stem; newest lastAttemptMillis wins)
        val existingMistakes = vaultDao.getAllMistakeNotesSnapshot()
        val mistakeById = existingMistakes.associateBy { it.questionId }.toMutableMap()
        val mistakeByStem = existingMistakes.associateBy { canonicalKey(it.subject, it.questionStem) }.toMutableMap()
        root.optJSONArray("mistakeNotes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val qId = o.optString("questionId").ifBlank { continue }
                val subj = o.optString("subject", "Biology")
                val stem = o.optString("questionStem")
                val stemKey = canonicalKey(subj, stem)
                val lastAttempt = o.optLong("lastAttemptMillis", System.currentTimeMillis())
                val wrongCnt = o.optInt("wrongCount", 1)
                val existing = mistakeById[qId] ?: mistakeByStem[stemKey]
                if (existing != null) {
                    if (lastAttempt > existing.lastAttemptMillis || wrongCnt > existing.wrongCount) {
                        val updated = existing.copy(
                            wrongCount = maxOf(existing.wrongCount, wrongCnt),
                            nextReviewDay = o.optInt("nextReviewDay", existing.nextReviewDay),
                            lastAttemptMillis = maxOf(existing.lastAttemptMillis, lastAttempt)
                        )
                        vaultDao.upsertMistakeNote(updated)
                        mistakeById[existing.questionId] = updated
                        mistakesMerged++
                    } else {
                        duplicatesSkipped++
                    }
                } else {
                    val entity = MistakeNoteEntity(
                        questionId = qId,
                        subject = subj,
                        chapter = o.optString("chapter", ""),
                        questionStem = stem,
                        selectedOption = o.optString("selectedOption", ""),
                        correctOption = o.optString("correctOption", ""),
                        ncertRef = o.optString("ncertRef", ""),
                        explanation = o.optString("explanation", ""),
                        wrongCount = wrongCnt,
                        nextReviewDay = o.optInt("nextReviewDay", 3),
                        lastAttemptMillis = lastAttempt
                    )
                    vaultDao.upsertMistakeNote(entity)
                    mistakeById[qId] = entity
                    mistakeByStem[stemKey] = entity
                    mistakesMerged++
                }
            }
        }

        // 6. FSRS Cards (matches pre-seeded cards by normalized frontPrompt hash too!)
        val existingFsrs = vaultDao.getAllFsrsCardsSnapshot()
        val fsrsById = existingFsrs.associateBy { it.id }.toMutableMap()
        val fsrsByPrompt = existingFsrs.associateBy { canonicalKey(it.subject, it.frontPrompt) }.toMutableMap()
        root.optJSONArray("fsrsCards")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { continue }
                val subj = o.optString("subject", "Botany")
                val front = o.optString("frontPrompt")
                val pKey = canonicalKey(subj, front)
                val reps = o.optInt("reps", 0)
                val existing = fsrsById[id] ?: fsrsByPrompt[pKey]
                if (existing != null) {
                    if (reps > existing.reps) {
                        val updated = existing.copy(
                            stabilityDays = o.optDouble("stabilityDays", existing.stabilityDays.toDouble()).toFloat(),
                            difficulty = o.optDouble("difficulty", existing.difficulty.toDouble()).toFloat(),
                            reps = reps,
                            dueAtMillis = o.optLong("dueAtMillis", existing.dueAtMillis)
                        )
                        vaultDao.upsertFsrsCard(updated)
                        fsrsMerged++
                    } else {
                        duplicatesSkipped++
                    }
                } else {
                    val entity = FsrsCardEntity(
                        id = id,
                        subject = subj,
                        frontPrompt = front,
                        backAnswer = o.optString("backAnswer"),
                        ncertPage = o.optString("ncertPage"),
                        stabilityDays = o.optDouble("stabilityDays", 1.0).toFloat(),
                        difficulty = o.optDouble("difficulty", 5.0).toFloat(),
                        reps = reps,
                        dueAtMillis = o.optLong("dueAtMillis", System.currentTimeMillis())
                    )
                    vaultDao.upsertFsrsCard(entity)
                    fsrsById[id] = entity
                    fsrsByPrompt[pKey] = entity
                    fsrsMerged++
                }
            }
        }

        // 7. Studio Quizzes (canonical by id OR normalized title+subject+chapter+questionCount)
        val existingQuizzes = vaultDao.getAllStudioQuizzesSnapshot()
        val quizById = existingQuizzes.associateBy { it.id }.toMutableMap()
        val quizByHash = existingQuizzes.associateBy {
            canonicalKey(it.title, it.subject, it.chapter, it.questionCount.toString())
        }.toMutableMap()
        root.optJSONArray("studioQuizzes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { continue }
                val title = o.optString("title")
                val subj = o.optString("subject", "ALL")
                val chap = o.optString("chapter", "")
                val qCount = o.optInt("questionCount", 0)
                val updatedAt = o.optLong("updatedAtMillis", System.currentTimeMillis())
                val hash = canonicalKey(title, subj, chap, qCount.toString())
                val existing = quizById[id] ?: quizByHash[hash]
                if (existing != null) {
                    if (updatedAt > existing.updatedAtMillis) {
                        val updated = existing.copy(
                            questionsJson = o.optString("questionsJson", existing.questionsJson),
                            lastAttemptIndex = maxOf(existing.lastAttemptIndex, o.optInt("lastAttemptIndex", 0)),
                            versionNumber = maxOf(existing.versionNumber, o.optInt("versionNumber", 1)),
                            updatedAtMillis = updatedAt
                        )
                        vaultDao.upsertStudioQuiz(updated)
                        quizzesMerged++
                    } else {
                        duplicatesSkipped++
                    }
                } else {
                    val entity = StudioQuizEntity(
                        id = id,
                        title = title,
                        subject = subj,
                        chapter = chap,
                        difficulty = o.optString("difficulty", "MIX"),
                        basis = o.optString("basis", "ALL"),
                        timerMinutes = o.optInt("timerMinutes", 20),
                        questionsJson = o.optString("questionsJson", "[]"),
                        questionCount = qCount,
                        lastAttemptIndex = o.optInt("lastAttemptIndex", 0),
                        isAdminPublished = o.optBoolean("isAdminPublished", false),
                        versionNumber = o.optInt("versionNumber", 1),
                        createdAtMillis = o.optLong("createdAtMillis", updatedAt),
                        updatedAtMillis = updatedAt
                    )
                    vaultDao.upsertStudioQuiz(entity)
                    quizById[id] = entity
                    quizByHash[hash] = entity
                    quizzesMerged++
                }
            }
        }

        // 8. Uploaded Modules (matches pre-seeded defaults like umod_current_elec cleanly!)
        val existingModules = vaultDao.getAllUploadedModulesSnapshot()
        val modById = existingModules.associateBy { it.id }.toMutableMap()
        val modByHash = existingModules.associateBy {
            canonicalKey(it.fileName, it.subject, it.chapter, it.customTopic)
        }.toMutableMap()
        root.optJSONArray("uploadedModules")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { continue }
                val fileName = o.optString("fileName")
                val subj = o.optString("subject", "PHYSICS")
                val chap = o.optString("chapter", "")
                val topic = o.optString("customTopic", "")
                val updatedAt = o.optLong("updatedAtMillis", System.currentTimeMillis())
                val hash = canonicalKey(fileName, subj, chap, topic)
                val existing = modById[id] ?: modByHash[hash]
                if (existing != null) {
                    if (updatedAt > existing.updatedAtMillis) {
                        vaultDao.upsertUploadedModule(
                            existing.copy(
                                extractedText = o.optString("extractedText", existing.extractedText),
                                questionsJson = o.optString("questionsJson", existing.questionsJson),
                                questionCount = maxOf(existing.questionCount, o.optInt("questionCount", 0)),
                                detailedNotesHindi = o.optString("detailedNotesHindi", existing.detailedNotesHindi),
                                shortNotesHindi = o.optString("shortNotesHindi", existing.shortNotesHindi),
                                exceptionsHindi = o.optString("exceptionsHindi", existing.exceptionsHindi),
                                updatedAtMillis = updatedAt
                            )
                        )
                        uploadedModulesMerged++
                    } else {
                        duplicatesSkipped++
                    }
                } else {
                    val entity = UploadedModuleEntity(
                        id = id,
                        fileName = fileName,
                        subject = subj,
                        chapter = chap,
                        customTopic = topic,
                        pageCount = o.optInt("pageCount", 1),
                        scanCount = o.optInt("scanCount", 0),
                        extractedText = o.optString("extractedText", ""),
                        questionsJson = o.optString("questionsJson", ""),
                        questionCount = o.optInt("questionCount", 0),
                        detailedNotesHindi = o.optString("detailedNotesHindi", ""),
                        shortNotesHindi = o.optString("shortNotesHindi", ""),
                        exceptionsHindi = o.optString("exceptionsHindi", ""),
                        notesCount = o.optInt("notesCount", 0),
                        shortNotesCount = o.optInt("shortNotesCount", 0),
                        exceptionsCount = o.optInt("exceptionsCount", 0),
                        isStarred = o.optBoolean("isStarred", false),
                        createdAtMillis = o.optLong("createdAtMillis", updatedAt),
                        updatedAtMillis = updatedAt
                    )
                    vaultDao.upsertUploadedModule(entity)
                    modById[id] = entity
                    modByHash[hash] = entity
                    uploadedModulesMerged++
                }
            }
        }

        // 9. Custom Chapters
        val existingChapters = vaultDao.getAllCustomChaptersSnapshot().map { canonicalKey(it.subject, it.chapterName) }.toMutableSet()
        root.optJSONArray("customChapters")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val subj = o.optString("subject")
                val name = o.optString("chapterName")
                val hash = canonicalKey(subj, name)
                if (hash !in existingChapters && name.isNotBlank()) {
                    vaultDao.upsertCustomChapter(
                        CustomChapterEntity(
                            id = o.optString("id").ifBlank { "ch_${hash.take(10)}" },
                            subject = subj,
                            chapterName = name,
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                    existingChapters.add(hash)
                }
            }
        }

        // 10. Practice Telemetry Logs (newest/highest counts win per dateKey+subject+chapter)
        val existingTelemetry = vaultDao.getAllPracticeTelemetrySnapshot().associateBy { it.id }.toMutableMap()
        root.optJSONArray("practiceTelemetry")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { continue }
                val attempted = o.optInt("questionsAttempted", 0)
                val updatedAt = o.optLong("updatedAtMillis", System.currentTimeMillis())
                val existing = existingTelemetry[id]
                if (existing != null) {
                    if (attempted > existing.questionsAttempted || updatedAt > existing.updatedAtMillis) {
                        val merged = existing.copy(
                            questionsAttempted = maxOf(existing.questionsAttempted, attempted),
                            correctCount = maxOf(existing.correctCount, o.optInt("correctCount", 0)),
                            wrongCount = maxOf(existing.wrongCount, o.optInt("wrongCount", 0)),
                            timeSpentSec = maxOf(existing.timeSpentSec, o.optInt("timeSpentSec", 0)),
                            studyMinutes = maxOf(existing.studyMinutes, o.optInt("studyMinutes", 0)),
                            updatedAtMillis = maxOf(existing.updatedAtMillis, updatedAt)
                        )
                        vaultDao.upsertPracticeTelemetry(merged)
                        existingTelemetry[id] = merged
                        telemetryMerged++
                    } else {
                        duplicatesSkipped++
                    }
                } else {
                    val entity = PracticeTelemetryEntity(
                        id = id,
                        dateKey = o.optString("dateKey"),
                        subject = o.optString("subject", "Biology"),
                        chapter = o.optString("chapter", "General"),
                        conceptTag = o.optString("conceptTag", ""),
                        questionsAttempted = attempted,
                        correctCount = o.optInt("correctCount", 0),
                        wrongCount = o.optInt("wrongCount", 0),
                        timeSpentSec = o.optInt("timeSpentSec", 0),
                        studyMinutes = o.optInt("studyMinutes", 0),
                        updatedAtMillis = updatedAt
                    )
                    vaultDao.upsertPracticeTelemetry(entity)
                    existingTelemetry[id] = entity
                    telemetryMerged++
                }
            }
        }

        // 11. Concept Mastery Stats
        val existingMastery = vaultDao.getAllConceptMasterySnapshot().associateBy { it.id }.toMutableMap()
        root.optJSONArray("conceptMastery")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { continue }
                val attempts = o.optInt("attempts", 0)
                val updatedAt = o.optLong("updatedAtMillis", System.currentTimeMillis())
                val existing = existingMastery[id]
                if (existing != null) {
                    if (attempts > existing.attempts || updatedAt > existing.updatedAtMillis) {
                        val merged = existing.copy(
                            attempts = maxOf(existing.attempts, attempts),
                            correctCount = maxOf(existing.correctCount, o.optInt("correctCount", 0)),
                            masteryPct = o.optInt("masteryPct", existing.masteryPct),
                            lastPracticedMillis = maxOf(existing.lastPracticedMillis, o.optLong("lastPracticedMillis", updatedAt)),
                            updatedAtMillis = maxOf(existing.updatedAtMillis, updatedAt)
                        )
                        vaultDao.upsertConceptMastery(merged)
                        existingMastery[id] = merged
                        conceptMasteryMerged++
                    } else {
                        duplicatesSkipped++
                    }
                } else {
                    val entity = ConceptMasteryEntity(
                        id = id,
                        subject = o.optString("subject", "Biology"),
                        chapter = o.optString("chapter", "General"),
                        concept = o.optString("concept", "Core Concept"),
                        attempts = attempts,
                        correctCount = o.optInt("correctCount", 0),
                        masteryPct = o.optInt("masteryPct", 0),
                        lastPracticedMillis = o.optLong("lastPracticedMillis", updatedAt),
                        updatedAtMillis = updatedAt
                    )
                    vaultDao.upsertConceptMastery(entity)
                    existingMastery[id] = entity
                    conceptMasteryMerged++
                }
            }
        }

        // 12. Personal Bests
        val existingBests = vaultDao.getAllPersonalBestsSnapshot().associateBy { it.topicKey }
        root.optJSONArray("personalBests")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val key = o.optString("topicKey").ifBlank { continue }
                val score = o.optInt("bestScore", 0)
                val cur = existingBests[key]
                if (cur == null || score > cur.bestScore) {
                    vaultDao.upsertPersonalBest(
                        PersonalBestEntity(
                            topicKey = key,
                            bestAccuracyPct = maxOf(cur?.bestAccuracyPct ?: 0, o.optInt("bestAccuracyPct", 0)),
                            bestAvgSecPerQ = o.optInt("bestAvgSecPerQ", cur?.bestAvgSecPerQ ?: 35),
                            bestScore = maxOf(cur?.bestScore ?: 0, score),
                            updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
        }

        prefs.recordBackupTimestamp(isExport = false)

        BackupMergeSummary(
            quizzesMerged = quizzesMerged,
            mistakesMerged = mistakesMerged,
            fsrsMerged = fsrsMerged,
            foldersMerged = foldersMerged,
            vaultItemsMerged = vaultItemsMerged,
            vaultEntriesMerged = vaultEntriesMerged,
            aiAnswersMerged = aiAnswersMerged,
            uploadedModulesMerged = uploadedModulesMerged,
            telemetryMerged = telemetryMerged,
            conceptMasteryMerged = conceptMasteryMerged,
            duplicatesSkipped = duplicatesSkipped
        )
    }
}
