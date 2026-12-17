package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.analytics.AnalyticsTimeRange
import com.example.data.analytics.BackupSyncEngine
import com.example.data.analytics.ChapterCoverageStatus
import com.example.data.analytics.ConceptStrengthTier
import com.example.data.analytics.PracticeAnalyticsEngine
import com.example.data.local.CustomChapterEntity
import com.example.data.local.DinuDatabase
import com.example.data.local.FsrsCardEntity
import com.example.data.local.MistakeNoteEntity
import com.example.data.local.PhysicsChemSimEntity
import com.example.data.local.PracticeAttemptEntity
import com.example.data.local.StudyActivityLogEntity
import com.example.data.local.StudyFolderEntity
import com.example.data.local.ThreeDFolderEntity
import com.example.data.local.ThreeDModelEntity
import com.example.data.model.NeetSubject
import com.example.data.remote.DinuAiRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AnalyticsAndBackupTest {

    private lateinit var sourceDb: DinuDatabase
    private lateinit var targetDb: DinuDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        sourceDb = Room.inMemoryDatabaseBuilder(context, DinuDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        targetDb = Room.inMemoryDatabaseBuilder(context, DinuDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        sourceDb.close()
        targetDb.close()
    }

    @Test
    fun `analytics engine applies confidence smoothing mistake penalty and syllabus coverage`() {
        val now = 1_780_000_000_000L
        val dayMs = 86_400_000L
        val twoDaysAgo = now - 2 * dayMs
        val todayKey = PracticeAnalyticsEngine.dayKeyFor(now)
        val twoDaysAgoKey = PracticeAnalyticsEngine.dayKeyFor(twoDaysAgo)

        // 1 correct answer on Rotational Motion must NOT report 100% strength due to Bayesian confidence smoothing
        val singleCorrect = listOf(
            PracticeAttemptEntity(
                id = "att_1",
                sessionId = "s1",
                questionId = "q_rot_1",
                subject = NeetSubject.PHYSICS.label,
                chapter = "Rotational Motion",
                difficulty = "MEDIUM",
                basis = "PYQ",
                isCorrect = true,
                isTrapQuestion = false,
                timeSpentSec = 40,
                timestampMillis = twoDaysAgo,
                dayKey = twoDaysAgoKey
            )
        )

        // 16 correct answers + high FSRS stability on Electrostatics -> Mastered & Strong
        val strongPhysics = (1..16).map { idx ->
            PracticeAttemptEntity(
                id = "att_elec_$idx",
                sessionId = "s2",
                questionId = "q_elec_$idx",
                subject = NeetSubject.PHYSICS.label,
                chapter = "Electrostatics",
                difficulty = "HARD",
                basis = "CONCEPT",
                isCorrect = true,
                isTrapQuestion = idx % 4 == 0,
                timeSpentSec = 35,
                timestampMillis = now - idx * 1000L,
                dayKey = todayKey
            )
        }

        // Weak Chemistry chapter with unresolved mistakes
        val weakChem = (1..6).map { idx ->
            PracticeAttemptEntity(
                id = "att_chem_$idx",
                sessionId = "s3",
                questionId = "q_chem_$idx",
                subject = NeetSubject.CHEMISTRY.label,
                chapter = "Electrochemistry",
                difficulty = "MEDIUM",
                basis = "NCERT",
                isCorrect = idx <= 2,
                isTrapQuestion = true,
                timeSpentSec = 70,
                timestampMillis = now - idx * 2000L,
                dayKey = todayKey
            )
        }

        val mistakes = listOf(
            MistakeNoteEntity(
                questionId = "q_chem_3",
                subject = NeetSubject.CHEMISTRY.label,
                chapter = "Electrochemistry",
                questionStem = "Nernst equation sign",
                selectedOption = "A",
                correctOption = "B",
                ncertRef = "NCERT Class 12",
                explanation = "Check log Q sign",
                wrongCount = 3,
                lastAttemptMillis = now
            )
        )

        val fsrs = listOf(
            FsrsCardEntity(
                id = "fsrs_elec",
                subject = NeetSubject.PHYSICS.label,
                frontPrompt = "Gauss law Electrostatics",
                backAnswer = "q/eps0",
                ncertPage = "NCERT 12",
                stabilityDays = 14f,
                reps = 4,
                dueAtMillis = now + dayMs
            )
        )

        val logs = listOf(
            StudyActivityLogEntity(
                id = "log_1",
                activityType = "QUIZ_SESSION",
                subject = NeetSubject.PHYSICS.label,
                chapter = "Electrostatics",
                minutesSpent = 30,
                questionsCount = 16,
                correctCount = 16,
                timestampMillis = now,
                dayKey = todayKey
            )
        )

        val snapshot = PracticeAnalyticsEngine.buildSnapshot(
            attempts = singleCorrect + strongPhysics + weakChem,
            activityLogs = logs,
            mistakes = mistakes,
            fsrsCards = fsrs,
            customChapters = listOf(
                CustomChapterEntity(id = "cc_1", subject = NeetSubject.BOTANY.label, chapterName = "Custom Genetics Lab")
            ),
            registeredAtMillis = twoDaysAgo,
            timeRange = AnalyticsTimeRange.ALL_TIME,
            subjectFilter = null,
            nowMillis = now
        )

        assertEquals(23, snapshot.totalSolvedAllTime)
        assertEquals(22, snapshot.todaySolvedCount)
        assertEquals(twoDaysAgoKey, snapshot.startDayKey)
        assertTrue(snapshot.timeline.size >= 3)
        assertEquals(30, snapshot.totalStudyMinutes)

        val rotConcept = snapshot.conceptMasteries.first { it.chapter == "Rotational Motion" }
        assertTrue("1 correct must be damped below 65%, got ${rotConcept.strengthScorePct}", rotConcept.strengthScorePct < 65f)
        assertEquals(ChapterCoverageStatus.STARTED, rotConcept.coverageStatus)

        val elecConcept = snapshot.conceptMasteries.first { it.chapter == "Electrostatics" }
        assertTrue("16/16 + FSRS bonus should be >= 80%, got ${elecConcept.strengthScorePct}", elecConcept.strengthScorePct >= 80f)
        assertEquals(ChapterCoverageStatus.MASTERED, elecConcept.coverageStatus)
        assertEquals(ConceptStrengthTier.STRONG, elecConcept.tier)

        val chemConcept = snapshot.conceptMasteries.first { it.chapter == "Electrochemistry" }
        assertEquals(ConceptStrengthTier.WEAK, chemConcept.tier)
        assertTrue(chemConcept.mistakePenalty > 0f)

        // Box-whisker stats should include subjects with attempts
        assertTrue(snapshot.subjectBoxes.any { it.label == "Physics" && it.sampleCount == 17 })
        assertTrue(snapshot.difficultyBoxes.isNotEmpty())
    }

    @Test
    fun `backup export and idempotent zero duplicate merge preserves data across reset`() = runTest {
        val daoA = sourceDb.vaultDao()
        val daoB = targetDb.vaultDao()
        val now = 1_780_000_000_000L
        val dayKey = PracticeAnalyticsEngine.dayKeyFor(now)

        // Populate source DB (like long-term student progress)
        daoA.insertPracticeAttemptsIfMissing(
            listOf(
                PracticeAttemptEntity(
                    id = "pa_1",
                    sessionId = "sess_1",
                    questionId = "q_1",
                    subject = "Physics",
                    chapter = "Electrostatics",
                    isCorrect = true,
                    timestampMillis = now,
                    dayKey = dayKey
                ),
                PracticeAttemptEntity(
                    id = "pa_2",
                    sessionId = "sess_1",
                    questionId = "q_2",
                    subject = "Chemistry",
                    chapter = "Solutions",
                    isCorrect = false,
                    timestampMillis = now,
                    dayKey = dayKey
                )
            )
        )
        daoA.insertStudyActivityLogIfMissing(
            StudyActivityLogEntity(
                id = "sal_1",
                activityType = "BOOSTER_45M",
                minutesSpent = 45,
                timestampMillis = now,
                dayKey = dayKey
            )
        )
        daoA.upsertFsrsCard(
            FsrsCardEntity(
                id = "fsrs_seed_1",
                subject = "Biology",
                frontPrompt = "Mitochondria ATP",
                backAnswer = "Cristae",
                ncertPage = "NCERT 11",
                stabilityDays = 9.5f,
                reps = 5,
                dueAtMillis = now + 86_400_000L
            )
        )
        daoA.insertFolder(StudyFolderEntity(id = "folder_default", name = "Default Revision", colorHex = 0xFF10B981L))
        daoA.upsertThreeDFolder(
            ThreeDFolderEntity(
                id = "3df_chem_org",
                subjectName = "Chemistry",
                chapterName = "Hydrocarbons",
                topicName = "Benzene",
                createdAtMillis = now
            )
        )
        daoA.upsertThreeDModel(
            ThreeDModelEntity(
                id = "3dm_benzene",
                folderId = "3df_chem_org",
                subjectName = "Chemistry",
                chapterName = "Hydrocarbons",
                topicName = "Benzene",
                title = "Benzene Ring 3D",
                descriptionHindi = "Aromatic ring",
                ncertRef = "NCERT Class 11",
                sourceType = "AI_GENERATED",
                codeOrUrl = "<html></html>",
                createdAtMillis = now
            )
        )

        val backupJson = BackupSyncEngine.exportFullBackupJson(
            dao = daoA,
            userId = "user_dinu",
            username = "dinu_topper",
            registeredAtMillis = now - 5 * 86_400_000L,
            dailyStudyMinutes = 90,
            streakFreezesLeft = 2
        )

        // Pre-seed target DB with same default folder & older seeded FSRS card (simulating fresh install/reset seed)
        daoB.insertFolder(StudyFolderEntity(id = "folder_default", name = "Default Revision", colorHex = 0xFF10B981L))
        daoB.upsertFsrsCard(
            FsrsCardEntity(
                id = "fsrs_seed_1",
                subject = "Biology",
                frontPrompt = "Mitochondria ATP",
                backAnswer = "Cristae",
                ncertPage = "NCERT 11",
                stabilityDays = 1.0f,
                reps = 0,
                dueAtMillis = now
            )
        )

        // 1st import into freshly seeded DB
        val report1 = BackupSyncEngine.importAndMergeBackupJson(daoB, backupJson).getOrThrow()
        assertEquals(2, report1.importedAttempts)
        assertEquals(0, report1.skippedDuplicateAttempts)
        assertEquals(1, report1.importedStudyLogs)
        assertEquals(1, report1.importedThreeDModels)

        // Higher progress FSRS card wins without duplicating rows
        val mergedFsrs = daoB.getFsrsCardsSnapshot()
        assertEquals(1, mergedFsrs.size)
        assertEquals(5, mergedFsrs.first().reps)
        assertEquals(1, daoB.getAllFoldersSnapshot().size)

        // 2nd import of the SAME backup JSON must be 100% idempotent with zero duplicates
        val report2 = BackupSyncEngine.importAndMergeBackupJson(daoB, backupJson).getOrThrow()
        assertEquals(0, report2.importedAttempts)
        assertEquals(2, report2.skippedDuplicateAttempts)
        assertEquals(2, daoB.getPracticeAttemptsSnapshot().size)
        assertEquals(1, daoB.getStudyActivityLogsSnapshot().size)
        assertEquals(1, daoB.getThreeDModelsSnapshot().size)
    }

    @Test
    fun `physics chem simulator entity CRUD and offline 3D HTML synthesis work reliably`() = runTest {
        val repo = DinuAiRepository()
        val generated = repo.buildOfflineInteractivePhysicsChemSim(
            subject = "Physics",
            chapter = "Moving Charges & Magnetism",
            titlePrompt = "3D Cyclotron & Lorentz Helix"
        )
        assertTrue(generated.interactiveHtml.contains("<canvas"))
        assertTrue(generated.interactiveHtml.contains("CYCLOTRON"))

        val dao = sourceDb.vaultDao()
        val entity = PhysicsChemSimEntity(
            id = generated.id,
            title = generated.title,
            subject = generated.subject,
            chapter = generated.chapter,
            descriptionHindi = generated.descriptionHindi,
            formulaTag = generated.formulaTag,
            ncertRef = generated.ncertRef,
            sourceType = generated.sourceType.name,
            interactiveHtml = generated.interactiveHtml,
            controlsSummary = generated.controlsSummary,
            isPublished = false
        )
        dao.upsertPhysicsChemSim(entity)
        assertEquals(1, dao.countPhysicsChemSims())
        assertFalse(dao.getPhysicsChemSimsSnapshot().first().isPublished)

        dao.upsertPhysicsChemSim(entity.copy(isPublished = true))
        assertTrue(dao.getPhysicsChemSimsSnapshot().first().isPublished)

        dao.deletePhysicsChemSim(entity.id)
        assertEquals(0, dao.countPhysicsChemSims())
    }

    @Test
    fun `ai capability tiers and lightweight model catalog map accurately for high traffic`() {
        val low = com.example.data.remote.AiCapabilityTier.fromId("low")
        assertEquals(com.example.data.remote.AiCapabilityTier.LOW, low)
        assertEquals(0, low.thinkingBudget)
        assertEquals(1024, low.maxOutputTokens)

        val ultra = com.example.data.remote.AiCapabilityTier.fromId("ULTRA")
        assertEquals(8192, ultra.maxOutputTokens)
        assertEquals(8192, ultra.thinkingBudget)

        val fallback = com.example.data.remote.AiCapabilityTier.fromId("unknown_tier")
        assertEquals(com.example.data.remote.AiCapabilityTier.MEDIUM, fallback)

        assertTrue(DinuAiRepository.AVAILABLE_MODELS.any { it.id == "gemini-2.5-flash-lite" })
        assertTrue(DinuAiRepository.AVAILABLE_MODELS.any { it.id == "gemini-2.5-flash" })
    }
}
