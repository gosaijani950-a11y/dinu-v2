package com.example.data.analytics

import com.example.data.local.CustomChapterEntity
import com.example.data.local.DinuVaultDao
import com.example.data.local.FsrsCardEntity
import com.example.data.local.MistakeNoteEntity
import com.example.data.local.PersonalBestEntity
import com.example.data.local.PracticeAttemptEntity
import com.example.data.local.PrivateVaultItemEntity
import com.example.data.local.SavedAiAnswerEntity
import com.example.data.local.StudioQuizEntity
import com.example.data.local.StudyActivityLogEntity
import com.example.data.local.StudyFolderEntity
import com.example.data.local.StudyVaultFolderEntity
import com.example.data.local.StudyVaultLinkEntity
import com.example.data.local.ThreeDFolderEntity
import com.example.data.local.ThreeDModelEntity
import com.example.data.local.UploadedModuleEntity
import com.example.data.local.VaultEntryEntity
import org.json.JSONArray
import org.json.JSONObject

data class BackupMergeReport(
    val importedAttempts: Int = 0,
    val skippedDuplicateAttempts: Int = 0,
    val importedStudyLogs: Int = 0,
    val mergedFsrsCards: Int = 0,
    val mergedMistakes: Int = 0,
    val mergedPersonalBests: Int = 0,
    val importedVaultItems: Int = 0,
    val importedModulesAndQuizzes: Int = 0,
    val importedThreeDModels: Int = 0,
    val importedChapters: Int = 0,
    val restoredRegisteredAtMillis: Long = 0L
) {
    val totalNewOrMerged: Int
        get() = importedAttempts + importedStudyLogs + mergedFsrsCards + mergedMistakes +
            mergedPersonalBests + importedVaultItems + importedModulesAndQuizzes +
            importedThreeDModels + importedChapters

    fun summaryText(): String =
        "Merged: +$importedAttempts Q-attempts (${skippedDuplicateAttempts} duplicates skipped), " +
            "+$importedStudyLogs study logs, $mergedFsrsCards FSRS, $mergedMistakes mistakes, " +
            "$importedVaultItems vault items, $importedThreeDModels 3D models."
}

object BackupSyncEngine {

    const val SCHEMA_VERSION = 2

    suspend fun exportFullBackupJson(
        dao: DinuVaultDao,
        userId: String,
        username: String,
        registeredAtMillis: Long,
        dailyStudyMinutes: Int,
        streakFreezesLeft: Int
    ): String {
        val root = JSONObject().apply {
            put("app", "DINU_NEET_2027_V2_FULL_BACKUP")
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAtMillis", System.currentTimeMillis())
            put("userId", userId)
            put("username", username)
            put("registeredAtMillis", registeredAtMillis)
            put("dailyStudyMinutes", dailyStudyMinutes)
            put("streakFreezesLeft", streakFreezesLeft)
        }

        root.put("practiceAttempts", JSONArray().apply {
            dao.getPracticeAttemptsSnapshot().forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("sessionId", a.sessionId)
                    put("questionId", a.questionId)
                    put("subject", a.subject)
                    put("chapter", a.chapter)
                    put("topic", a.topic)
                    put("difficulty", a.difficulty)
                    put("basis", a.basis)
                    put("isCorrect", a.isCorrect)
                    put("isTrapQuestion", a.isTrapQuestion)
                    put("timeSpentSec", a.timeSpentSec)
                    put("optionSwitchCount", a.optionSwitchCount)
                    put("isTukka", a.isTukka)
                    put("sourceType", a.sourceType)
                    put("timestampMillis", a.timestampMillis)
                    put("dayKey", a.dayKey)
                })
            }
        })

        root.put("studyActivityLogs", JSONArray().apply {
            dao.getStudyActivityLogsSnapshot().forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("activityType", l.activityType)
                    put("subject", l.subject)
                    put("chapter", l.chapter)
                    put("minutesSpent", l.minutesSpent)
                    put("questionsCount", l.questionsCount)
                    put("correctCount", l.correctCount)
                    put("scoreDelta", l.scoreDelta)
                    put("timestampMillis", l.timestampMillis)
                    put("dayKey", l.dayKey)
                })
            }
        })

        root.put("mistakeNotes", JSONArray().apply {
            dao.getMistakeNotesSnapshot().forEach { m ->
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

        root.put("fsrsCards", JSONArray().apply {
            dao.getFsrsCardsSnapshot().forEach { c ->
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

        root.put("personalBests", JSONArray().apply {
            dao.getPersonalBestsSnapshot().forEach { pb ->
                put(JSONObject().apply {
                    put("topicKey", pb.topicKey)
                    put("bestAccuracyPct", pb.bestAccuracyPct)
                    put("bestAvgSecPerQ", pb.bestAvgSecPerQ)
                    put("bestScore", pb.bestScore)
                    put("updatedAtMillis", pb.updatedAtMillis)
                })
            }
        })

        root.put("customChapters", JSONArray().apply {
            dao.getCustomChaptersSnapshot().forEach { ch ->
                put(JSONObject().apply {
                    put("id", ch.id)
                    put("subject", ch.subject)
                    put("chapterName", ch.chapterName)
                    put("createdAtMillis", ch.createdAtMillis)
                })
            }
        })

        root.put("studyFolders", JSONArray().apply {
            dao.getAllFoldersSnapshot().forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("colorHex", f.colorHex)
                    put("parentFolderId", f.parentFolderId ?: JSONObject.NULL)
                    put("createdAtMillis", f.createdAtMillis)
                })
            }
        })

        root.put("privateVaultItems", JSONArray().apply {
            dao.getPrivateVaultItemsSnapshot().forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("folderId", item.folderId)
                    put("sourceType", item.sourceType)
                    put("sourceRefId", item.sourceRefId)
                    put("title", item.title)
                    put("content", item.content)
                    put("optionsJson", item.optionsJson)
                    put("correctIndex", item.correctIndex)
                    put("explanation", item.explanation)
                    put("tags", item.tags)
                    put("mediaType", item.mediaType)
                    put("externalUrl", item.externalUrl)
                    put("createdAtMillis", item.createdAtMillis)
                })
            }
        })

        root.put("vaultEntries", JSONArray().apply {
            dao.getVaultEntriesSnapshot().forEach { e ->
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

        root.put("savedAiAnswers", JSONArray().apply {
            dao.getSavedAiAnswersSnapshot().forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("prompt", a.prompt)
                    put("answer", a.answer)
                    put("mediaType", a.mediaType)
                    put("createdAtMillis", a.createdAtMillis)
                })
            }
        })

        root.put("studioQuizzes", JSONArray().apply {
            dao.getStudioQuizzesSnapshot().forEach { q ->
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

        root.put("uploadedModules", JSONArray().apply {
            dao.getUploadedModulesSnapshot().forEach { m ->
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

        root.put("studyVaultFolders", JSONArray().apply {
            dao.getStudyVaultFoldersSnapshot().forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("description", f.description)
                    put("parentFolderId", f.parentFolderId ?: JSONObject.NULL)
                    put("isPinned", f.isPinned)
                    put("subjectTag", f.subjectTag)
                    put("createdAtMillis", f.createdAtMillis)
                })
            }
        })

        root.put("studyVaultLinks", JSONArray().apply {
            dao.getStudyVaultLinksSnapshot().forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("folderId", l.folderId)
                    put("title", l.title)
                    put("url", l.url)
                    put("subjectTag", l.subjectTag)
                    put("createdAtMillis", l.createdAtMillis)
                })
            }
        })

        root.put("threeDFolders", JSONArray().apply {
            dao.getThreeDFoldersSnapshot().forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("subjectName", f.subjectName)
                    put("chapterName", f.chapterName)
                    put("topicName", f.topicName)
                    put("createdAtMillis", f.createdAtMillis)
                })
            }
        })

        root.put("threeDModels", JSONArray().apply {
            dao.getThreeDModelsSnapshot().forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("folderId", m.folderId)
                    put("subjectName", m.subjectName)
                    put("chapterName", m.chapterName)
                    put("topicName", m.topicName)
                    put("title", m.title)
                    put("descriptionHindi", m.descriptionHindi)
                    put("ncertRef", m.ncertRef)
                    put("sourceType", m.sourceType)
                    put("presetKey", m.presetKey)
                    put("codeOrUrl", m.codeOrUrl)
                    put("hotspotLabelsJson", m.hotspotLabelsJson)
                    put("isPublic", m.isPublic)
                    put("createdAtMillis", m.createdAtMillis)
                })
            }
        })

        return root.toString(2)
    }

    suspend fun importAndMergeBackupJson(
        dao: DinuVaultDao,
        rawJson: String
    ): Result<BackupMergeReport> {
        return runCatching {
            val root = JSONObject(rawJson.trim())
            val registeredAt = root.optLong("registeredAtMillis", 0L)

            // 1. Practice Attempts (zero-duplicate by id OR canonical session+question+day+timestamp fingerprint)
            val existingAttempts = dao.getPracticeAttemptsSnapshot()
            val existingAttemptIds = existingAttempts.map { it.id }.toMutableSet()
            val existingAttemptFingerprints = existingAttempts.map { attemptFingerprint(it) }.toMutableSet()
            val newAttempts = mutableListOf<PracticeAttemptEntity>()
            var skippedAttempts = 0

            val attemptsArr = root.optJSONArray("practiceAttempts") ?: JSONArray()
            for (i in 0 until attemptsArr.length()) {
                val o = attemptsArr.getJSONObject(i)
                val entity = PracticeAttemptEntity(
                    id = o.optString("id"),
                    sessionId = o.optString("sessionId"),
                    questionId = o.optString("questionId"),
                    subject = o.optString("subject", "Botany"),
                    chapter = o.optString("chapter", ""),
                    topic = o.optString("topic", ""),
                    difficulty = o.optString("difficulty", "MIX"),
                    basis = o.optString("basis", "CONCEPT"),
                    isCorrect = o.optBoolean("isCorrect", false),
                    isTrapQuestion = o.optBoolean("isTrapQuestion", false),
                    timeSpentSec = o.optInt("timeSpentSec", 0),
                    optionSwitchCount = o.optInt("optionSwitchCount", 0),
                    isTukka = o.optBoolean("isTukka", false),
                    sourceType = o.optString("sourceType", "QUIZ"),
                    timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                    dayKey = o.optString("dayKey")
                )
                if (entity.id.isBlank() || entity.dayKey.isBlank()) continue
                val fp = attemptFingerprint(entity)
                if (existingAttemptIds.contains(entity.id) || existingAttemptFingerprints.contains(fp)) {
                    skippedAttempts++
                } else {
                    existingAttemptIds.add(entity.id)
                    existingAttemptFingerprints.add(fp)
                    newAttempts.add(entity)
                }
            }
            if (newAttempts.isNotEmpty()) dao.insertPracticeAttemptsIfMissing(newAttempts)

            // 2. Study Activity Logs (zero-duplicate by id OR fingerprint)
            val existingLogs = dao.getStudyActivityLogsSnapshot()
            val existingLogIds = existingLogs.map { it.id }.toMutableSet()
            val existingLogFps = existingLogs.map { logFingerprint(it) }.toMutableSet()
            val newLogs = mutableListOf<StudyActivityLogEntity>()
            val logsArr = root.optJSONArray("studyActivityLogs") ?: JSONArray()
            for (i in 0 until logsArr.length()) {
                val o = logsArr.getJSONObject(i)
                val entity = StudyActivityLogEntity(
                    id = o.optString("id"),
                    activityType = o.optString("activityType", "QUIZ_SESSION"),
                    subject = o.optString("subject", "All"),
                    chapter = o.optString("chapter", ""),
                    minutesSpent = o.optInt("minutesSpent", 0),
                    questionsCount = o.optInt("questionsCount", 0),
                    correctCount = o.optInt("correctCount", 0),
                    scoreDelta = o.optInt("scoreDelta", 0),
                    timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                    dayKey = o.optString("dayKey")
                )
                if (entity.id.isBlank() || entity.dayKey.isBlank()) continue
                val fp = logFingerprint(entity)
                if (!existingLogIds.contains(entity.id) && !existingLogFps.contains(fp)) {
                    existingLogIds.add(entity.id)
                    existingLogFps.add(fp)
                    newLogs.add(entity)
                }
            }
            if (newLogs.isNotEmpty()) dao.insertStudyActivityLogsIfMissing(newLogs)

            // 3. Mistake Notes (merge keeping higher wrongCount & latest attempt)
            val existingMistakes = dao.getMistakeNotesSnapshot().associateBy { it.questionId }
            var mergedMistakes = 0
            val mistakesArr = root.optJSONArray("mistakeNotes") ?: JSONArray()
            for (i in 0 until mistakesArr.length()) {
                val o = mistakesArr.getJSONObject(i)
                val qId = o.optString("questionId")
                if (qId.isBlank()) continue
                val incoming = MistakeNoteEntity(
                    questionId = qId,
                    subject = o.optString("subject", "Botany"),
                    chapter = o.optString("chapter", ""),
                    questionStem = o.optString("questionStem", ""),
                    selectedOption = o.optString("selectedOption", ""),
                    correctOption = o.optString("correctOption", ""),
                    ncertRef = o.optString("ncertRef", ""),
                    explanation = o.optString("explanation", ""),
                    wrongCount = o.optInt("wrongCount", 1),
                    nextReviewDay = o.optInt("nextReviewDay", 3),
                    lastAttemptMillis = o.optLong("lastAttemptMillis", System.currentTimeMillis())
                )
                val cur = existingMistakes[qId]
                if (cur == null) {
                    dao.upsertMistakeNote(incoming)
                    mergedMistakes++
                } else if (incoming.wrongCount > cur.wrongCount || incoming.lastAttemptMillis > cur.lastAttemptMillis) {
                    dao.upsertMistakeNote(
                        cur.copy(
                            wrongCount = maxOf(cur.wrongCount, incoming.wrongCount),
                            lastAttemptMillis = maxOf(cur.lastAttemptMillis, incoming.lastAttemptMillis),
                            nextReviewDay = maxOf(cur.nextReviewDay, incoming.nextReviewDay)
                        )
                    )
                    mergedMistakes++
                }
            }

            // 4. FSRS Cards (never duplicate seeded cards; match by id OR normalized subject+frontPrompt)
            val existingFsrs = dao.getFsrsCardsSnapshot()
            val fsrsById = existingFsrs.associateBy { it.id }
            val fsrsByPrompt = existingFsrs.associateBy { "${it.subject.lowercase()}|${it.frontPrompt.trim().lowercase()}" }
            var mergedFsrs = 0
            val fsrsArr = root.optJSONArray("fsrsCards") ?: JSONArray()
            for (i in 0 until fsrsArr.length()) {
                val o = fsrsArr.getJSONObject(i)
                val incoming = FsrsCardEntity(
                    id = o.optString("id"),
                    subject = o.optString("subject", "Biology"),
                    frontPrompt = o.optString("frontPrompt", ""),
                    backAnswer = o.optString("backAnswer", ""),
                    ncertPage = o.optString("ncertPage", ""),
                    stabilityDays = o.optDouble("stabilityDays", 1.0).toFloat(),
                    difficulty = o.optDouble("difficulty", 5.0).toFloat(),
                    reps = o.optInt("reps", 0),
                    dueAtMillis = o.optLong("dueAtMillis", System.currentTimeMillis())
                )
                if (incoming.id.isBlank() || incoming.frontPrompt.isBlank()) continue
                val key = "${incoming.subject.lowercase()}|${incoming.frontPrompt.trim().lowercase()}"
                val match = fsrsById[incoming.id] ?: fsrsByPrompt[key]
                if (match == null) {
                    dao.upsertFsrsCard(incoming)
                    mergedFsrs++
                } else if (incoming.reps > match.reps || incoming.stabilityDays > match.stabilityDays) {
                    dao.upsertFsrsCard(
                        match.copy(
                            reps = maxOf(match.reps, incoming.reps),
                            stabilityDays = maxOf(match.stabilityDays, incoming.stabilityDays),
                            dueAtMillis = maxOf(match.dueAtMillis, incoming.dueAtMillis)
                        )
                    )
                    mergedFsrs++
                }
            }

            // 5. Personal Bests (merge max score/accuracy, min non-zero avg sec)
            val existingBests = dao.getPersonalBestsSnapshot().associateBy { it.topicKey }
            var mergedBests = 0
            val bestsArr = root.optJSONArray("personalBests") ?: JSONArray()
            for (i in 0 until bestsArr.length()) {
                val o = bestsArr.getJSONObject(i)
                val key = o.optString("topicKey")
                if (key.isBlank()) continue
                val incoming = PersonalBestEntity(
                    topicKey = key,
                    bestAccuracyPct = o.optInt("bestAccuracyPct", 0),
                    bestAvgSecPerQ = o.optInt("bestAvgSecPerQ", 0),
                    bestScore = o.optInt("bestScore", 0),
                    updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                )
                val cur = existingBests[key]
                if (cur == null) {
                    dao.upsertPersonalBest(incoming)
                    mergedBests++
                } else if (incoming.bestScore > cur.bestScore || incoming.bestAccuracyPct > cur.bestAccuracyPct) {
                    dao.upsertPersonalBest(
                        cur.copy(
                            bestScore = maxOf(cur.bestScore, incoming.bestScore),
                            bestAccuracyPct = maxOf(cur.bestAccuracyPct, incoming.bestAccuracyPct),
                            bestAvgSecPerQ = listOf(cur.bestAvgSecPerQ, incoming.bestAvgSecPerQ).filter { it > 0 }.minOrNull() ?: 0,
                            updatedAtMillis = maxOf(cur.updatedAtMillis, incoming.updatedAtMillis)
                        )
                    )
                    mergedBests++
                }
            }

            // 6. Custom Chapters (match by normalized subject+chapter)
            val existingChapters = dao.getCustomChaptersSnapshot()
                .map { "${it.subject.lowercase()}|${it.chapterName.trim().lowercase()}" }.toMutableSet()
            var importedChapters = 0
            val chArr = root.optJSONArray("customChapters") ?: JSONArray()
            for (i in 0 until chArr.length()) {
                val o = chArr.getJSONObject(i)
                val ch = CustomChapterEntity(
                    id = o.optString("id"),
                    subject = o.optString("subject", "Botany"),
                    chapterName = o.optString("chapterName", ""),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
                val key = "${ch.subject.lowercase()}|${ch.chapterName.trim().lowercase()}"
                if (ch.id.isNotBlank() && ch.chapterName.isNotBlank() && existingChapters.add(key)) {
                    dao.insertCustomChapterIfMissing(ch)
                    importedChapters++
                }
            }

            // 7. Study Folders, Private Vault Items, Vault Entries, Saved AI Answers
            val existingFolderKeys = dao.getAllFoldersSnapshot()
                .map { "${it.parentFolderId.orEmpty()}|${it.name.trim().lowercase()}" }.toMutableSet()
            val foldersArr = root.optJSONArray("studyFolders") ?: JSONArray()
            for (i in 0 until foldersArr.length()) {
                val o = foldersArr.getJSONObject(i)
                val parentId = if (o.isNull("parentFolderId")) null else o.optString("parentFolderId").takeIf { it.isNotBlank() }
                val f = StudyFolderEntity(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    colorHex = o.optLong("colorHex", 0xFF3B82F6),
                    parentFolderId = parentId,
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
                val key = "${f.parentFolderId.orEmpty()}|${f.name.trim().lowercase()}"
                if (f.id.isNotBlank() && f.name.isNotBlank() && existingFolderKeys.add(key)) {
                    dao.insertFolderIfMissing(f)
                }
            }

            val existingVaultItems = dao.getPrivateVaultItemsSnapshot()
            val existingPvFps = existingVaultItems.map { "${it.sourceRefId}|${it.title.trim().lowercase()}|${it.content.take(80)}" }.toMutableSet()
            var importedVaultCount = 0
            val pvArr = root.optJSONArray("privateVaultItems") ?: JSONArray()
            for (i in 0 until pvArr.length()) {
                val o = pvArr.getJSONObject(i)
                val item = PrivateVaultItemEntity(
                    id = o.optString("id"),
                    folderId = o.optString("folderId", "folder_default"),
                    sourceType = o.optString("sourceType", "Note"),
                    sourceRefId = o.optString("sourceRefId", ""),
                    title = o.optString("title", ""),
                    content = o.optString("content", ""),
                    optionsJson = o.optString("optionsJson", ""),
                    correctIndex = o.optInt("correctIndex", -1),
                    explanation = o.optString("explanation", ""),
                    tags = o.optString("tags", ""),
                    mediaType = o.optString("mediaType", ""),
                    externalUrl = o.optString("externalUrl", ""),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
                val fp = "${item.sourceRefId}|${item.title.trim().lowercase()}|${item.content.take(80)}"
                if (item.id.isNotBlank() && existingPvFps.add(fp)) {
                    dao.insertPrivateVaultItemIfMissing(item)
                    importedVaultCount++
                }
            }

            val existingVeFps = dao.getVaultEntriesSnapshot().map { "${it.itemType}|${it.refId}|${it.title.lowercase()}" }.toMutableSet()
            val veArr = root.optJSONArray("vaultEntries") ?: JSONArray()
            for (i in 0 until veArr.length()) {
                val o = veArr.getJSONObject(i)
                val entry = VaultEntryEntity(
                    id = o.optString("id"),
                    folderId = o.optString("folderId", "folder_default"),
                    itemType = o.optString("itemType", "SAVED"),
                    title = o.optString("title", ""),
                    content = o.optString("content", ""),
                    refId = o.optString("refId", ""),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
                val fp = "${entry.itemType}|${entry.refId}|${entry.title.lowercase()}"
                if (entry.id.isNotBlank() && existingVeFps.add(fp)) {
                    dao.insertVaultEntryIfMissing(entry)
                    importedVaultCount++
                }
            }

            val existingAiFps = dao.getSavedAiAnswersSnapshot().map { "${it.prompt.take(60)}|${it.answer.take(80)}" }.toMutableSet()
            val aiArr = root.optJSONArray("savedAiAnswers") ?: JSONArray()
            for (i in 0 until aiArr.length()) {
                val o = aiArr.getJSONObject(i)
                val ans = SavedAiAnswerEntity(
                    id = o.optString("id"),
                    prompt = o.optString("prompt", ""),
                    answer = o.optString("answer", ""),
                    mediaType = o.optString("mediaType", "TEXT"),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
                val fp = "${ans.prompt.take(60)}|${ans.answer.take(80)}"
                if (ans.id.isNotBlank() && existingAiFps.add(fp)) {
                    dao.insertAiAnswerIfMissing(ans)
                    importedVaultCount++
                }
            }

            // 8. Studio Quizzes & Uploaded Modules & Study Vault Folders/Links (zero-duplicate)
            var importedModQuizCount = 0
            val existingQuizIds = dao.getStudioQuizzesSnapshot().map { it.id }.toMutableSet()
            val sqArr = root.optJSONArray("studioQuizzes") ?: JSONArray()
            for (i in 0 until sqArr.length()) {
                val o = sqArr.getJSONObject(i)
                val q = StudioQuizEntity(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    subject = o.optString("subject", "ALL"),
                    chapter = o.optString("chapter", ""),
                    difficulty = o.optString("difficulty", "MIX"),
                    basis = o.optString("basis", "ALL"),
                    timerMinutes = o.optInt("timerMinutes", 20),
                    questionsJson = o.optString("questionsJson", "[]"),
                    questionCount = o.optInt("questionCount", 0),
                    lastAttemptIndex = o.optInt("lastAttemptIndex", 0),
                    isAdminPublished = o.optBoolean("isAdminPublished", false),
                    versionNumber = o.optInt("versionNumber", 1),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                    updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                )
                if (q.id.isNotBlank() && existingQuizIds.add(q.id)) {
                    dao.insertStudioQuizIfMissing(q)
                    importedModQuizCount++
                }
            }

            val existingModKeys = dao.getUploadedModulesSnapshot().map { "${it.id}|${it.fileName.lowercase()}" }.toMutableSet()
            val modArr = root.optJSONArray("uploadedModules") ?: JSONArray()
            for (i in 0 until modArr.length()) {
                val o = modArr.getJSONObject(i)
                val m = UploadedModuleEntity(
                    id = o.optString("id"),
                    fileName = o.optString("fileName"),
                    subject = o.optString("subject"),
                    chapter = o.optString("chapter"),
                    customTopic = o.optString("customTopic", ""),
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
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                    updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                )
                val key = "${m.id}|${m.fileName.lowercase()}"
                if (m.id.isNotBlank() && existingModKeys.add(key)) {
                    dao.insertUploadedModuleIfMissing(m)
                    importedModQuizCount++
                }
            }

            val existingSvFolderNames = dao.getStudyVaultFoldersSnapshot().map { it.name.trim().lowercase() }.toMutableSet()
            val svfArr = root.optJSONArray("studyVaultFolders") ?: JSONArray()
            for (i in 0 until svfArr.length()) {
                val o = svfArr.getJSONObject(i)
                val f = StudyVaultFolderEntity(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    description = o.optString("description", ""),
                    parentFolderId = if (o.isNull("parentFolderId")) null else o.optString("parentFolderId").takeIf { it.isNotBlank() },
                    isPinned = o.optBoolean("isPinned", false),
                    subjectTag = o.optString("subjectTag", "All"),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
                if (f.id.isNotBlank() && existingSvFolderNames.add(f.name.trim().lowercase())) {
                    dao.insertStudyVaultFolderIfMissing(f)
                }
            }

            val existingSvLinkUrls = dao.getStudyVaultLinksSnapshot().map { "${it.folderId}|${it.url.trim().lowercase()}" }.toMutableSet()
            val svlArr = root.optJSONArray("studyVaultLinks") ?: JSONArray()
            for (i in 0 until svlArr.length()) {
                val o = svlArr.getJSONObject(i)
                val l = StudyVaultLinkEntity(
                    id = o.optString("id"),
                    folderId = o.optString("folderId"),
                    title = o.optString("title"),
                    url = o.optString("url"),
                    subjectTag = o.optString("subjectTag", "All"),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
                if (l.id.isNotBlank() && existingSvLinkUrls.add("${l.folderId}|${l.url.trim().lowercase()}")) {
                    dao.insertStudyVaultLinkIfMissing(l)
                }
            }

            // 9. Persistent 3D Library Folders & Models (zero-duplicate)
            val existing3DFolderKeys = dao.getThreeDFoldersSnapshot()
                .map { "${it.subjectName.lowercase()}|${it.chapterName.lowercase()}|${it.topicName.lowercase()}" }
                .toMutableSet()
            val tdfArr = root.optJSONArray("threeDFolders") ?: JSONArray()
            for (i in 0 until tdfArr.length()) {
                val o = tdfArr.getJSONObject(i)
                val f = ThreeDFolderEntity(
                    id = o.optString("id"),
                    subjectName = o.optString("subjectName"),
                    chapterName = o.optString("chapterName"),
                    topicName = o.optString("topicName"),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
                val key = "${f.subjectName.lowercase()}|${f.chapterName.lowercase()}|${f.topicName.lowercase()}"
                if (f.id.isNotBlank() && existing3DFolderKeys.add(key)) {
                    dao.insertThreeDFolderIfMissing(f)
                }
            }

            var imported3DModels = 0
            val existing3DModelIds = dao.getThreeDModelsSnapshot().map { it.id }.toMutableSet()
            val tdmArr = root.optJSONArray("threeDModels") ?: JSONArray()
            for (i in 0 until tdmArr.length()) {
                val o = tdmArr.getJSONObject(i)
                val m = ThreeDModelEntity(
                    id = o.optString("id"),
                    folderId = o.optString("folderId"),
                    subjectName = o.optString("subjectName"),
                    chapterName = o.optString("chapterName"),
                    topicName = o.optString("topicName"),
                    title = o.optString("title"),
                    descriptionHindi = o.optString("descriptionHindi"),
                    ncertRef = o.optString("ncertRef"),
                    sourceType = o.optString("sourceType", "AI_GENERATED"),
                    presetKey = o.optString("presetKey", ""),
                    codeOrUrl = o.optString("codeOrUrl", ""),
                    hotspotLabelsJson = o.optString("hotspotLabelsJson", "[]"),
                    isPublic = o.optBoolean("isPublic", true),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
                if (m.id.isNotBlank() && existing3DModelIds.add(m.id)) {
                    dao.insertThreeDModelIfMissing(m)
                    imported3DModels++
                }
            }

            BackupMergeReport(
                importedAttempts = newAttempts.size,
                skippedDuplicateAttempts = skippedAttempts,
                importedStudyLogs = newLogs.size,
                mergedFsrsCards = mergedFsrs,
                mergedMistakes = mergedMistakes,
                mergedPersonalBests = mergedBests,
                importedVaultItems = importedVaultCount,
                importedModulesAndQuizzes = importedModQuizCount,
                importedThreeDModels = imported3DModels,
                importedChapters = importedChapters,
                restoredRegisteredAtMillis = registeredAt
            )
        }
    }

    private fun attemptFingerprint(a: PracticeAttemptEntity): String =
        "${a.sessionId}|${a.questionId}|${a.dayKey}|${a.timestampMillis}"

    private fun logFingerprint(l: StudyActivityLogEntity): String =
        "${l.activityType}|${l.dayKey}|${l.timestampMillis}|${l.questionsCount}|${l.scoreDelta}"
}
