package com.example.data.analytics

import com.example.data.local.CustomChapterEntity
import com.example.data.local.FsrsCardEntity
import com.example.data.local.MistakeNoteEntity
import com.example.data.local.PracticeAttemptEntity
import com.example.data.local.StudyActivityLogEntity
import com.example.data.model.NeetSubject
import com.example.data.seed.NeetQuestionBank
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class AnalyticsTimeRange(val label: String) {
    ALL_TIME("All Time (Start→Now)"),
    LAST_30D("Last 30d"),
    LAST_7D("Last 7d"),
    TODAY("Today")
}

enum class ChapterCoverageStatus(val label: String) {
    UNTOUCHED("Untouched"),
    STARTED("Started"),
    IN_PROGRESS("In Progress"),
    MASTERED("Mastered")
}

enum class ConceptStrengthTier(val label: String) {
    STRONG("Strong"),
    MODERATE("Moderate"),
    WEAK("Weak"),
    UNTOUCHED("Untouched")
}

data class DailyTimelinePoint(
    val dayKey: String,
    val shortLabel: String,
    val solvedCount: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val trapCount: Int,
    val accuracyPct: Float,
    val rollingAccuracyPct: Float,
    val studyMinutes: Int
)

data class SubjectAnalyticsSummary(
    val subject: NeetSubject,
    val totalChapters: Int,
    val masteredChapters: Int,
    val inProgressChapters: Int,
    val startedChapters: Int,
    val untouchedChapters: Int,
    val syllabusPct: Float,
    val solvedCount: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val trapCount: Int,
    val accuracyPct: Float,
    val avgSecPerQ: Float,
    val avgConceptStrengthPct: Float
)

data class DistributionBoxStat(
    val label: String,
    val sampleCount: Int,
    val minPct: Float,
    val q1Pct: Float,
    val medianPct: Float,
    val q3Pct: Float,
    val maxPct: Float,
    val currentAccPct: Float
)

data class ConceptMasteryItem(
    val subject: NeetSubject,
    val chapter: String,
    val attemptsCount: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val trapCount: Int,
    val unresolvedMistakesCount: Int,
    val avgFsrsStabilityDays: Float,
    val rawAccuracyPct: Float,
    val confidenceWeight: Float,
    val mistakePenalty: Float,
    val recallBonus: Float,
    val strengthScorePct: Float,
    val coverageStatus: ChapterCoverageStatus,
    val tier: ConceptStrengthTier
)

data class PracticeAnalyticsSnapshot(
    val timeRange: AnalyticsTimeRange = AnalyticsTimeRange.ALL_TIME,
    val subjectFilter: NeetSubject? = null,
    val startDayKey: String = "",
    val todayDayKey: String = "",
    val activeDaysCount: Int = 0,
    val totalSolvedAllTime: Int = 0,
    val totalSolvedInRange: Int = 0,
    val todaySolvedCount: Int = 0,
    val overallAccuracyPct: Float = 0f,
    val totalStudyMinutes: Int = 0,
    val totalTrapAttempted: Int = 0,
    val totalMistakesOpen: Int = 0,
    val overallSyllabusPct: Float = 0f,
    val totalSyllabusChapters: Int = 0,
    val masteredChaptersCount: Int = 0,
    val inProgressChaptersCount: Int = 0,
    val startedChaptersCount: Int = 0,
    val remainingChaptersCount: Int = 0,
    val strongConceptsCount: Int = 0,
    val moderateConceptsCount: Int = 0,
    val weakConceptsCount: Int = 0,
    val timeline: List<DailyTimelinePoint> = emptyList(),
    val heatmapDays: List<DailyTimelinePoint> = emptyList(),
    val subjectSummaries: List<SubjectAnalyticsSummary> = emptyList(),
    val subjectBoxes: List<DistributionBoxStat> = emptyList(),
    val difficultyBoxes: List<DistributionBoxStat> = emptyList(),
    val conceptMasteries: List<ConceptMasteryItem> = emptyList(),
    val weakConcepts: List<ConceptMasteryItem> = emptyList(),
    val remainingChapters: List<ConceptMasteryItem> = emptyList()
)

object PracticeAnalyticsEngine {

    private const val DAY_MILLIS = 86_400_000L

    fun dayKeyFor(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(millis))
    }

    fun shortDayLabel(dayKey: String): String {
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val formatter = SimpleDateFormat("dd MMM", Locale.US)
            val date = parser.parse(dayKey) ?: return dayKey.takeLast(5)
            formatter.format(date)
        }.getOrDefault(dayKey.takeLast(5))
    }

    fun buildSnapshot(
        attempts: List<PracticeAttemptEntity>,
        activityLogs: List<StudyActivityLogEntity>,
        mistakes: List<MistakeNoteEntity>,
        fsrsCards: List<FsrsCardEntity>,
        customChapters: List<CustomChapterEntity>,
        registeredAtMillis: Long,
        timeRange: AnalyticsTimeRange,
        subjectFilter: NeetSubject?,
        nowMillis: Long = System.currentTimeMillis()
    ): PracticeAnalyticsSnapshot {
        val todayKey = dayKeyFor(nowMillis)

        // Earliest event or registration time determines Start -> Now origin
        val earliestAttempt = attempts.minOfOrNull { it.timestampMillis }
        val earliestLog = activityLogs.minOfOrNull { it.timestampMillis }
        val originMillis = listOfNotNull(
            registeredAtMillis.takeIf { it > 0L },
            earliestAttempt,
            earliestLog
        ).minOrNull() ?: nowMillis
        val startDayKey = dayKeyFor(originMillis)

        val rangeCutoffMillis = when (timeRange) {
            AnalyticsTimeRange.ALL_TIME -> 0L
            AnalyticsTimeRange.LAST_30D -> nowMillis - 29L * DAY_MILLIS
            AnalyticsTimeRange.LAST_7D -> nowMillis - 6L * DAY_MILLIS
            AnalyticsTimeRange.TODAY -> startOfDayMillis(nowMillis)
        }

        // Filter by subject + time range for charts/KPIs
        val subjectScopedAttempts = attempts.filter { attempt ->
            subjectFilter == null || attempt.subject.equals(subjectFilter.label, ignoreCase = true) ||
                attempt.subject.equals(subjectFilter.name, ignoreCase = true)
        }
        val rangedAttempts = subjectScopedAttempts.filter { attempt ->
            when (timeRange) {
                AnalyticsTimeRange.TODAY -> attempt.dayKey == todayKey || attempt.timestampMillis >= rangeCutoffMillis
                AnalyticsTimeRange.ALL_TIME -> true
                else -> attempt.timestampMillis >= rangeCutoffMillis
            }
        }
        val rangedLogs = activityLogs.filter { log ->
            val subjMatch = subjectFilter == null || log.subject.equals("All", ignoreCase = true) ||
                log.subject.equals(subjectFilter.label, ignoreCase = true) ||
                log.subject.equals(subjectFilter.name, ignoreCase = true)
            val timeMatch = when (timeRange) {
                AnalyticsTimeRange.TODAY -> log.dayKey == todayKey || log.timestampMillis >= rangeCutoffMillis
                AnalyticsTimeRange.ALL_TIME -> true
                else -> log.timestampMillis >= rangeCutoffMillis
            }
            subjMatch && timeMatch
        }

        val totalSolvedAllTime = attempts.size
        val totalSolvedInRange = rangedAttempts.size
        val todaySolvedCount = subjectScopedAttempts.count { it.dayKey == todayKey }
        val totalCorrectInRange = rangedAttempts.count { it.isCorrect }
        val overallAccuracyPct = if (totalSolvedInRange == 0) 0f else (totalCorrectInRange * 100f) / totalSolvedInRange
        val totalStudyMinutes = rangedLogs.sumOf { it.minutesSpent }
        val totalTrapAttempted = rangedAttempts.count { it.isTrapQuestion }

        // Build full day sequence for Start -> Now (or filtered window)
        val timeline = buildTimeline(
            rangedAttempts = rangedAttempts,
            rangedLogs = rangedLogs,
            originMillis = originMillis,
            rangeCutoffMillis = rangeCutoffMillis,
            timeRange = timeRange,
            nowMillis = nowMillis
        )
        val activeDaysCount = timeline.count { it.solvedCount > 0 || it.studyMinutes > 0 }

        // Build heatmap over ALL time (or last 84 days up to today if very long, preserving every active day)
        val heatmapOrigin = maxOf(
            startOfDayMillis(originMillis),
            startOfDayMillis(nowMillis) - 83L * DAY_MILLIS
        )
        val heatmapDays = buildTimeline(
            rangedAttempts = subjectScopedAttempts.filter { it.timestampMillis >= heatmapOrigin },
            rangedLogs = activityLogs.filter { it.timestampMillis >= heatmapOrigin },
            originMillis = heatmapOrigin,
            rangeCutoffMillis = heatmapOrigin,
            timeRange = AnalyticsTimeRange.ALL_TIME,
            nowMillis = nowMillis
        )

        // Build full Syllabus Chapter catalog (Seeded + Admin Custom Chapters, zero duplicates)
        val chapterCatalog = buildSyllabusCatalog(customChapters)

        // Compute per-chapter Concept Mastery across all catalog chapters + any attempt chapters
        val conceptMasteries = computeConceptMasteries(
            chapterCatalog = chapterCatalog,
            attempts = rangedAttempts,
            mistakes = mistakes,
            fsrsCards = fsrsCards
        )

        val scopedMasteries = if (subjectFilter == null) {
            conceptMasteries
        } else {
            conceptMasteries.filter { it.subject == subjectFilter }
        }

        val subjectSummaries = NeetSubject.entries.map { subj ->
            val subjChapters = conceptMasteries.filter { it.subject == subj }
            val subjAttempts = attempts.filter { attemptMatchesSubject(it.subject, subj) }
                .filter { timeRange == AnalyticsTimeRange.ALL_TIME || (if (timeRange == AnalyticsTimeRange.TODAY) it.dayKey == todayKey else it.timestampMillis >= rangeCutoffMillis) }
            val solved = subjAttempts.size
            val correct = subjAttempts.count { it.isCorrect }
            val wrong = solved - correct
            val traps = subjAttempts.count { it.isTrapQuestion }
            val acc = if (solved == 0) 0f else (correct * 100f) / solved
            val avgSec = if (solved == 0) 0f else subjAttempts.sumOf { it.timeSpentSec }.toFloat() / solved

            val mastered = subjChapters.count { it.coverageStatus == ChapterCoverageStatus.MASTERED }
            val inProgress = subjChapters.count { it.coverageStatus == ChapterCoverageStatus.IN_PROGRESS }
            val started = subjChapters.count { it.coverageStatus == ChapterCoverageStatus.STARTED }
            val untouched = subjChapters.count { it.coverageStatus == ChapterCoverageStatus.UNTOUCHED }
            val totalCh = subjChapters.size.coerceAtLeast(1)
            val syllabusWeighted = (mastered * 1.0f + inProgress * 0.65f + started * 0.25f) / totalCh * 100f
            val attemptedConcepts = subjChapters.filter { it.attemptsCount > 0 }
            val avgStrength = if (attemptedConcepts.isEmpty()) 0f else attemptedConcepts.map { it.strengthScorePct }.average().toFloat()

            SubjectAnalyticsSummary(
                subject = subj,
                totalChapters = subjChapters.size,
                masteredChapters = mastered,
                inProgressChapters = inProgress,
                startedChapters = started,
                untouchedChapters = untouched,
                syllabusPct = syllabusWeighted.coerceIn(0f, 100f),
                solvedCount = solved,
                correctCount = correct,
                wrongCount = wrong,
                trapCount = traps,
                accuracyPct = acc,
                avgSecPerQ = avgSec,
                avgConceptStrengthPct = avgStrength
            )
        }

        val totalChapters = scopedMasteries.size.coerceAtLeast(1)
        val masteredCount = scopedMasteries.count { it.coverageStatus == ChapterCoverageStatus.MASTERED }
        val inProgressCount = scopedMasteries.count { it.coverageStatus == ChapterCoverageStatus.IN_PROGRESS }
        val startedCount = scopedMasteries.count { it.coverageStatus == ChapterCoverageStatus.STARTED }
        val remainingCount = scopedMasteries.count { it.coverageStatus == ChapterCoverageStatus.UNTOUCHED }
        val overallSyllabusPct = ((masteredCount * 1.0f + inProgressCount * 0.65f + startedCount * 0.25f) / totalChapters * 100f).coerceIn(0f, 100f)

        val strongCount = scopedMasteries.count { it.tier == ConceptStrengthTier.STRONG }
        val moderateCount = scopedMasteries.count { it.tier == ConceptStrengthTier.MODERATE }
        val weakCount = scopedMasteries.count { it.tier == ConceptStrengthTier.WEAK }

        // Graph 4: Box-Whisker Distributions across Subjects & Difficulty Levels
        val subjectBoxes = NeetSubject.entries.map { subj ->
            val subjAttempts = rangedAttempts.filter { attemptMatchesSubject(it.subject, subj) }
            buildBoxDistribution(subj.label, subjAttempts)
        }
        val difficultyBoxes = listOf("FOUNDATION", "PYQ", "RANK_BOOSTER", "TRAP_ALERT").map { lvl ->
            val label = when (lvl) {
                "FOUNDATION" -> "L1 Easy"
                "PYQ" -> "L2 PYQ"
                "RANK_BOOSTER" -> "L3 Boost"
                else -> "L4 Trap"
            }
            val diffAttempts = rangedAttempts.filter {
                it.difficulty.equals(lvl, ignoreCase = true) ||
                    (lvl == "FOUNDATION" && it.difficulty.equals("EASY", true)) ||
                    (lvl == "PYQ" && it.difficulty.equals("MED", true)) ||
                    (lvl == "TRAP_ALERT" && it.isTrapQuestion)
            }
            buildBoxDistribution(label, diffAttempts)
        }

        val prioritizedConcepts = scopedMasteries.sortedWith(
            compareBy<ConceptMasteryItem> {
                when (it.tier) {
                    ConceptStrengthTier.WEAK -> 0
                    ConceptStrengthTier.MODERATE -> 1
                    ConceptStrengthTier.STRONG -> 2
                    ConceptStrengthTier.UNTOUCHED -> 3
                }
            }.thenBy { it.strengthScorePct }
                .thenByDescending { it.unresolvedMistakesCount }
        )

        val weakConcepts = scopedMasteries
            .filter { it.tier == ConceptStrengthTier.WEAK || it.tier == ConceptStrengthTier.MODERATE }
            .sortedWith(compareBy<ConceptMasteryItem> { it.strengthScorePct }.thenByDescending { it.unresolvedMistakesCount })

        val remainingChapters = scopedMasteries
            .filter { it.coverageStatus != ChapterCoverageStatus.MASTERED }
            .sortedWith(compareBy<ConceptMasteryItem> { it.coverageStatus.ordinal }.thenBy { it.strengthScorePct })

        val openMistakesCount = mistakes.count { m ->
            subjectFilter == null || attemptMatchesSubject(m.subject, subjectFilter)
        }

        return PracticeAnalyticsSnapshot(
            timeRange = timeRange,
            subjectFilter = subjectFilter,
            startDayKey = startDayKey,
            todayDayKey = todayKey,
            activeDaysCount = activeDaysCount,
            totalSolvedAllTime = totalSolvedAllTime,
            totalSolvedInRange = totalSolvedInRange,
            todaySolvedCount = todaySolvedCount,
            overallAccuracyPct = overallAccuracyPct,
            totalStudyMinutes = totalStudyMinutes,
            totalTrapAttempted = totalTrapAttempted,
            totalMistakesOpen = openMistakesCount,
            overallSyllabusPct = overallSyllabusPct,
            totalSyllabusChapters = scopedMasteries.size,
            masteredChaptersCount = masteredCount,
            inProgressChaptersCount = inProgressCount,
            startedChaptersCount = startedCount,
            remainingChaptersCount = remainingCount,
            strongConceptsCount = strongCount,
            moderateConceptsCount = moderateCount,
            weakConceptsCount = weakCount,
            timeline = timeline,
            heatmapDays = heatmapDays,
            subjectSummaries = subjectSummaries,
            subjectBoxes = subjectBoxes,
            difficultyBoxes = difficultyBoxes,
            conceptMasteries = prioritizedConcepts,
            weakConcepts = weakConcepts,
            remainingChapters = remainingChapters
        )
    }

    private fun buildTimeline(
        rangedAttempts: List<PracticeAttemptEntity>,
        rangedLogs: List<StudyActivityLogEntity>,
        originMillis: Long,
        rangeCutoffMillis: Long,
        timeRange: AnalyticsTimeRange,
        nowMillis: Long
    ): List<DailyTimelinePoint> {
        val startMillis = when (timeRange) {
            AnalyticsTimeRange.ALL_TIME -> startOfDayMillis(originMillis)
            AnalyticsTimeRange.TODAY -> startOfDayMillis(nowMillis)
            else -> maxOf(startOfDayMillis(originMillis), startOfDayMillis(rangeCutoffMillis))
        }
        val endMillis = startOfDayMillis(nowMillis)

        val attemptsByDay = rangedAttempts.groupBy { it.dayKey }
        val logsByDay = rangedLogs.groupBy { it.dayKey }

        // Build contiguous day keys from start to today (max 180 days rendered smoothly)
        val totalDays = (((endMillis - startMillis) / DAY_MILLIS).toInt() + 1).coerceIn(1, 180)
        val effectiveStart = endMillis - (totalDays - 1) * DAY_MILLIS

        val points = mutableListOf<DailyTimelinePoint>()
        val recentAccWindow = ArrayDeque<Float>()
        for (i in 0 until totalDays) {
            val dayMs = effectiveStart + i * DAY_MILLIS
            val key = dayKeyFor(dayMs)
            val dayAttempts = attemptsByDay[key].orEmpty()
            val dayLogs = logsByDay[key].orEmpty()
            val solved = dayAttempts.size
            val correct = dayAttempts.count { it.isCorrect }
            val wrong = solved - correct
            val trap = dayAttempts.count { it.isTrapQuestion }
            val acc = if (solved == 0) 0f else (correct * 100f) / solved
            if (solved > 0) {
                recentAccWindow.addLast(acc)
                if (recentAccWindow.size > 5) recentAccWindow.removeFirst()
            }
            val rolling = if (recentAccWindow.isEmpty()) 0f else recentAccWindow.average().toFloat()
            val minutes = dayLogs.sumOf { it.minutesSpent }
            points.add(
                DailyTimelinePoint(
                    dayKey = key,
                    shortLabel = shortDayLabel(key),
                    solvedCount = solved,
                    correctCount = correct,
                    wrongCount = wrong,
                    trapCount = trap,
                    accuracyPct = acc,
                    rollingAccuracyPct = rolling,
                    studyMinutes = minutes
                )
            )
        }
        return points
    }

    private fun buildBoxDistribution(label: String, list: List<PracticeAttemptEntity>): DistributionBoxStat {
        if (list.isEmpty()) {
            return DistributionBoxStat(label, 0, 0f, 0f, 0f, 0f, 0f, 0f)
        }
        // Group by sessionId (or dayKey) to compute distribution of accuracy across sessions/chapters
        val sessionScores = list.groupBy { it.sessionId.ifBlank { it.dayKey } }
            .values
            .map { grp -> (grp.count { it.isCorrect } * 100f) / grp.size.coerceAtLeast(1) }
            .sorted()

        val currentAcc = (list.count { it.isCorrect } * 100f) / list.size
        fun percentile(sorted: List<Float>, p: Float): Float {
            if (sorted.size == 1) return sorted.first()
            val idx = p * (sorted.size - 1)
            val lo = idx.toInt()
            val hi = (lo + 1).coerceAtMost(sorted.lastIndex)
            val frac = idx - lo
            return sorted[lo] * (1f - frac) + sorted[hi] * frac
        }
        return DistributionBoxStat(
            label = label,
            sampleCount = list.size,
            minPct = sessionScores.first(),
            q1Pct = percentile(sessionScores, 0.25f),
            medianPct = percentile(sessionScores, 0.50f),
            q3Pct = percentile(sessionScores, 0.75f),
            maxPct = sessionScores.last(),
            currentAccPct = currentAcc
        )
    }

    private fun buildSyllabusCatalog(customChapters: List<CustomChapterEntity>): Map<NeetSubject, List<String>> {
        val merged = mutableMapOf<NeetSubject, MutableList<String>>()
        NeetSubject.entries.forEach { subj ->
            merged[subj] = NeetQuestionBank.chaptersBySubject[subj].orEmpty().toMutableList()
        }
        customChapters.forEach { custom ->
            val subj = NeetSubject.entries.firstOrNull {
                it.name.equals(custom.subject, true) || it.label.equals(custom.subject, true)
            } ?: NeetSubject.BOTANY
            val list = merged.getOrPut(subj) { mutableListOf() }
            if (list.none { it.equals(custom.chapterName, ignoreCase = true) }) {
                list.add(custom.chapterName)
            }
        }
        return merged
    }

    private fun computeConceptMasteries(
        chapterCatalog: Map<NeetSubject, List<String>>,
        attempts: List<PracticeAttemptEntity>,
        mistakes: List<MistakeNoteEntity>,
        fsrsCards: List<FsrsCardEntity>
    ): List<ConceptMasteryItem> {
        val result = mutableListOf<ConceptMasteryItem>()

        chapterCatalog.forEach { (subject, chapters) ->
            chapters.forEach { chapter ->
                val chAttempts = attempts.filter {
                    attemptMatchesSubject(it.subject, subject) && chapterMatches(it.chapter, chapter)
                }
                val chMistakes = mistakes.filter {
                    attemptMatchesSubject(it.subject, subject) && chapterMatches(it.chapter, chapter)
                }
                val chFsrs = fsrsCards.filter {
                    attemptMatchesSubject(it.subject, subject) &&
                        (it.frontPrompt.contains(chapter, ignoreCase = true) ||
                            it.ncertPage.contains(chapter, ignoreCase = true))
                }

                result.add(scoreConcept(subject, chapter, chAttempts, chMistakes, chFsrs))
            }
        }

        return result
    }

    fun scoreConcept(
        subject: NeetSubject,
        chapter: String,
        attempts: List<PracticeAttemptEntity>,
        unresolvedMistakes: List<MistakeNoteEntity>,
        fsrsCards: List<FsrsCardEntity>
    ): ConceptMasteryItem {
        val n = attempts.size
        val correct = attempts.count { it.isCorrect }
        val wrong = n - correct
        val traps = attempts.count { it.isTrapQuestion }
        val mistakeCount = unresolvedMistakes.size
        val repeatedPenaltyWeight = unresolvedMistakes.sumOf { it.wrongCount.coerceAtLeast(1) }
        val avgStability = if (fsrsCards.isEmpty()) 0f else fsrsCards.map { it.stabilityDays }.average().toFloat()

        if (n == 0 && mistakeCount == 0) {
            return ConceptMasteryItem(
                subject = subject,
                chapter = chapter,
                attemptsCount = 0,
                correctCount = 0,
                wrongCount = 0,
                trapCount = 0,
                unresolvedMistakesCount = 0,
                avgFsrsStabilityDays = avgStability,
                rawAccuracyPct = 0f,
                confidenceWeight = 0f,
                mistakePenalty = 0f,
                recallBonus = 0f,
                strengthScorePct = 0f,
                coverageStatus = ChapterCoverageStatus.UNTOUCHED,
                tier = ConceptStrengthTier.UNTOUCHED
            )
        }

        val rawAcc = if (n == 0) 0f else (correct * 100f) / n
        // Bayesian / sample-size confidence smoothing: 1 Q gives confidence 1/6 = 0.167,
        // preventing 1 lucky right answer from falsely claiming 100% mastery.
        val confidence = n / (n + 5.0f)
        val smoothedAcc = (rawAcc * confidence) + (45f * (1f - confidence))
        val mistakePenalty = (repeatedPenaltyWeight * 6.0f).coerceAtMost(28f)
        val recallBonus = if (avgStability > 1f) ((avgStability.coerceAtMost(21f) / 21f) * 10f) else 0f
        val score = (smoothedAcc - mistakePenalty + recallBonus).coerceIn(0f, 100f)

        val coverage = when {
            n == 0 -> ChapterCoverageStatus.UNTOUCHED
            n < 5 -> ChapterCoverageStatus.STARTED
            n >= 10 && score >= 75f -> ChapterCoverageStatus.MASTERED
            else -> ChapterCoverageStatus.IN_PROGRESS
        }
        val tier = when {
            n == 0 && mistakeCount == 0 -> ConceptStrengthTier.UNTOUCHED
            score >= 75f -> ConceptStrengthTier.STRONG
            score >= 45f -> ConceptStrengthTier.MODERATE
            else -> ConceptStrengthTier.WEAK
        }

        return ConceptMasteryItem(
            subject = subject,
            chapter = chapter,
            attemptsCount = n,
            correctCount = correct,
            wrongCount = wrong,
            trapCount = traps,
            unresolvedMistakesCount = mistakeCount,
            avgFsrsStabilityDays = avgStability,
            rawAccuracyPct = (rawAcc * 10f).roundToInt() / 10f,
            confidenceWeight = confidence,
            mistakePenalty = mistakePenalty,
            recallBonus = recallBonus,
            strengthScorePct = (score * 10f).roundToInt() / 10f,
            coverageStatus = coverage,
            tier = tier
        )
    }

    private fun attemptMatchesSubject(raw: String, subject: NeetSubject): Boolean {
        val clean = raw.trim()
        return clean.equals(subject.label, ignoreCase = true) ||
            clean.equals(subject.name, ignoreCase = true) ||
            (clean.equals("Biology", ignoreCase = true) && (subject == NeetSubject.BOTANY || subject == NeetSubject.ZOOLOGY))
    }

    private fun chapterMatches(attemptChapter: String, catalogChapter: String): Boolean {
        val a = attemptChapter.trim()
        val b = catalogChapter.trim()
        return a.equals(b, ignoreCase = true) ||
            a.contains(b, ignoreCase = true) ||
            b.contains(a, ignoreCase = true)
    }

    private fun startOfDayMillis(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
