package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.analytics.AnalyticsTimeRange
import com.example.data.analytics.ChapterCoverageStatus
import com.example.data.analytics.ConceptMasteryItem
import com.example.data.analytics.ConceptStrengthTier
import com.example.data.analytics.DailyTimelinePoint
import com.example.data.analytics.DistributionBoxStat
import com.example.data.analytics.PracticeAnalyticsSnapshot
import com.example.data.analytics.SubjectAnalyticsSummary
import com.example.data.model.NeetSubject
import com.example.ui.theme.BiologyEmerald
import com.example.ui.theme.ChemistryAmber
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.PhysicsBlue
import com.example.ui.theme.VioletAi
import kotlin.math.roundToInt

@Composable
fun AnalyticsAndMasteryScreen(
    snapshot: PracticeAnalyticsSnapshot,
    onSelectTimeRange: (AnalyticsTimeRange) -> Unit,
    onSelectSubjectFilter: (NeetSubject?) -> Unit,
    onStartConceptDrill: (NeetSubject, String) -> Unit,
    onOpenBackupDialog: () -> Unit,
    onBack: () -> Unit
) {
    var activeSectionTab by remember { mutableIntStateOf(0) } // 0 = Graphs, 1 = Syllabus, 2 = Concept Strength
    var selectedSyllabusSubject by remember { mutableStateOf<NeetSubject?>(snapshot.subjectFilter) }
    var selectedConceptTierFilter by remember { mutableStateOf<ConceptStrengthTier?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("analytics_mastery_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text(
                            text = "Practice & Mastery Analytics",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = CyanSpark
                        )
                        Text(
                            text = "Start (${snapshot.startDayKey.ifBlank { "Today" }}) → Now (${snapshot.todayDayKey.ifBlank { "Live" }}) • ${snapshot.activeDaysCount} active days",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onOpenBackupDialog,
                    modifier = Modifier.size(48.dp).testTag("analytics_backup_button")
                ) {
                    Icon(Icons.Filled.Backup, contentDescription = "Backup & Merge", tint = GoldShield)
                }
            }
        }

        // Time Range Filter Chips
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnalyticsTimeRange.entries.forEach { range ->
                    FilterChip(
                        selected = snapshot.timeRange == range,
                        onClick = { onSelectTimeRange(range) },
                        label = { Text(range.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("range_${range.name.lowercase()}")
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = snapshot.subjectFilter == null,
                    onClick = { onSelectSubjectFilter(null); selectedSyllabusSubject = null },
                    label = { Text("All Subjects", style = MaterialTheme.typography.labelSmall) }
                )
                NeetSubject.entries.forEach { subj ->
                    FilterChip(
                        selected = snapshot.subjectFilter == subj,
                        onClick = { onSelectSubjectFilter(subj); selectedSyllabusSubject = subj },
                        label = { Text(subj.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        // Hero KPI Grid (Live Room Telemetry)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalyticsKpiCard(
                        title = "Total Solved",
                        value = "${snapshot.totalSolvedInRange}",
                        subtitle = "Today: ${snapshot.todaySolvedCount} • All-Time: ${snapshot.totalSolvedAllTime}",
                        accent = CyanSpark,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsKpiCard(
                        title = "Live Accuracy",
                        value = "${snapshot.overallAccuracyPct.roundToInt()}%",
                        subtitle = "${snapshot.totalStudyMinutes}m studied • ${snapshot.totalTrapAttempted} Traps",
                        accent = if (snapshot.overallAccuracyPct >= 75f) EmeraldRank else GoldShield,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalyticsKpiCard(
                        title = "Syllabus Done",
                        value = "${snapshot.overallSyllabusPct.roundToInt()}%",
                        subtitle = "${snapshot.masteredChaptersCount}/${snapshot.totalSyllabusChapters} Mastered • ${snapshot.remainingChaptersCount} Untouched",
                        accent = VioletAi,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsKpiCard(
                        title = "Concept Health",
                        value = "${snapshot.strongConceptsCount} Strong",
                        subtitle = "${snapshot.moderateConceptsCount} Mod • ${snapshot.weakConceptsCount} Weak • ${snapshot.totalMistakesOpen} Mistakes",
                        accent = if (snapshot.weakConceptsCount > 0) DinuCrimson else EmeraldRank,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Section Switcher: 5 Graphs / Syllabus / Concept Strength
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("5 Graphs", "Syllabus (${snapshot.overallSyllabusPct.roundToInt()}%)", "Concepts (${snapshot.weakConceptsCount} Weak)")
                    .forEachIndexed { idx, label ->
                        FilterChip(
                            selected = activeSectionTab == idx,
                            onClick = { activeSectionTab = idx },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                            modifier = Modifier.weight(1f).testTag("analytics_tab_$idx")
                        )
                    }
            }
        }

        if (activeSectionTab == 0) {
            // GRAPH 1: Multi-Series Line & Area Graph (Solved Count + Rolling Accuracy %)
            item {
                MultiSeriesLineAreaChartCard(timeline = snapshot.timeline)
            }

            // GRAPH 2: Grouped / Stacked Box-Column Bar Graph
            item {
                StackedColumnBarChartCard(
                    subjectSummaries = snapshot.subjectSummaries,
                    timeline = snapshot.timeline
                )
            }

            // GRAPH 3: Consistency Heatmap Box Grid (Calendar Matrix)
            item {
                ConsistencyHeatmapCard(heatmapDays = snapshot.heatmapDays)
            }

            // GRAPH 4: Comparison / Distribution Box-Whisker & Range Bar Chart
            item {
                BoxWhiskerDistributionCard(
                    subjectBoxes = snapshot.subjectBoxes,
                    difficultyBoxes = snapshot.difficultyBoxes
                )
            }

            // GRAPH 5: Syllabus & Concept Mastery Radial Rings + Segmented Bars
            item {
                SyllabusRingsAndSegmentedCard(
                    overallSyllabusPct = snapshot.overallSyllabusPct,
                    mastered = snapshot.masteredChaptersCount,
                    inProgress = snapshot.inProgressChaptersCount,
                    started = snapshot.startedChaptersCount,
                    untouched = snapshot.remainingChaptersCount,
                    subjectSummaries = snapshot.subjectSummaries,
                    onOpenSyllabus = { activeSectionTab = 1 }
                )
            }
        } else if (activeSectionTab == 1) {
            // SYLLABUS COMPLETION TRACKER
            item {
                SyllabusRingsAndSegmentedCard(
                    overallSyllabusPct = snapshot.overallSyllabusPct,
                    mastered = snapshot.masteredChaptersCount,
                    inProgress = snapshot.inProgressChaptersCount,
                    started = snapshot.startedChaptersCount,
                    untouched = snapshot.remainingChaptersCount,
                    subjectSummaries = snapshot.subjectSummaries,
                    onOpenSyllabus = {}
                )
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedSyllabusSubject == null,
                        onClick = { selectedSyllabusSubject = null },
                        label = { Text("All (${snapshot.conceptMasteries.size})") }
                    )
                    NeetSubject.entries.forEach { s ->
                        FilterChip(
                            selected = selectedSyllabusSubject == s,
                            onClick = { selectedSyllabusSubject = s },
                            label = { Text(s.label) }
                        )
                    }
                }
            }
            val syllabusChapters = snapshot.conceptMasteries
                .filter { selectedSyllabusSubject == null || it.subject == selectedSyllabusSubject }
                .sortedWith(compareBy<ConceptMasteryItem> { it.coverageStatus.ordinal }.thenBy { it.strengthScorePct })

            items(syllabusChapters, key = { "syl_${it.subject.name}_${it.chapter}" }) { ch ->
                ChapterSyllabusRowCard(item = ch, onDrill = { onStartConceptDrill(ch.subject, ch.chapter) })
            }
        } else {
            // CONCEPT STRENGTH & MASTERY TRACKER
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().border(1.dp, VioletAi.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Concept Strength Score Formula (Calibrated)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = VioletAi
                        )
                        Text(
                            "Confidence-smoothed Accuracy (n/(n+5) weight so 1 lucky Q != 100%) − Unresolved Mistake Penalty + FSRS Recall Stability Bonus. Strong ≥75% • Moderate 45–74% • Weak <45%.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedConceptTierFilter == null,
                                onClick = { selectedConceptTierFilter = null },
                                label = { Text("Prioritized All") }
                            )
                            ConceptStrengthTier.entries.forEach { t ->
                                FilterChip(
                                    selected = selectedConceptTierFilter == t,
                                    onClick = { selectedConceptTierFilter = t },
                                    label = { Text(t.label) }
                                )
                            }
                        }
                    }
                }
            }

            val filteredConcepts = snapshot.conceptMasteries.filter {
                selectedConceptTierFilter == null || it.tier == selectedConceptTierFilter
            }
            items(filteredConcepts, key = { "con_${it.subject.name}_${it.chapter}" }) { item ->
                ConceptStrengthDetailCard(item = item, onDrill = { onStartConceptDrill(item.subject, item.chapter) })
            }
        }

        // Local Backup & Merge Footer Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GoldShield.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Zero-Duplicate Local Backup & Merge",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = GoldShield
                        )
                        Text(
                            "Export JSON history, FSRS, mistakes & 3D library, or import on a reset device with idempotent deduplication.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onOpenBackupDialog,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldShield, contentColor = Color.Black),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Backup / Merge", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsKpiCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = accent)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * GRAPH 1: Multi-Series Line & Area Graph (Solved Count + Rolling Accuracy %)
 */
@Composable
private fun MultiSeriesLineAreaChartCard(timeline: List<DailyTimelinePoint>) {
    var inspectedIndex by remember(timeline) { mutableIntStateOf((timeline.lastIndex).coerceAtLeast(0)) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().border(1.dp, CyanSpark.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("1. Multi-Series Trend (Solved & Accuracy)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = CyanSpark)
                    Text("Tap chart to inspect any day from Start → Now", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = CyanSpark)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendDot(CyanSpark, "Questions Solved")
                LegendDot(EmeraldRank, "Rolling Accuracy %")
            }

            val totalAttemptedInTimeline = timeline.sumOf { it.solvedCount }
            if (timeline.isEmpty() || totalAttemptedInTimeline == 0) {
                EmptyGraphState("Solve your first quiz, FSRS card, or Mistake drill to plot your live Start → Now curve.")
            } else {
                val maxSolved = (timeline.maxOfOrNull { it.solvedCount } ?: 1).coerceAtLeast(5).toFloat()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .pointerInput(timeline) {
                            detectTapGestures { offset ->
                                if (timeline.size <= 1) {
                                    inspectedIndex = 0
                                } else {
                                    val padX = 24f
                                    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                                    val ratio = ((offset.x - padX) / usableW).coerceIn(0f, 1f)
                                    inspectedIndex = (ratio * (timeline.size - 1)).roundToInt().coerceIn(0, timeline.lastIndex)
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 14.dp)) {
                        val w = size.width
                        val h = size.height
                        val stepX = if (timeline.size <= 1) 0f else w / (timeline.size - 1).toFloat()

                        // Horizontal gridlines (25%, 50%, 75%, 100%)
                        listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                            val y = h * (1f - frac)
                            drawLine(
                                color = Color.Gray.copy(alpha = 0.2f),
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1.5f
                            )
                        }

                        val solvedPts = timeline.mapIndexed { i, pt ->
                            val x = if (timeline.size == 1) w / 2f else i * stepX
                            val y = h - (pt.solvedCount / maxSolved) * (h * 0.88f)
                            Offset(x, y)
                        }
                        val accPts = timeline.mapIndexed { i, pt ->
                            val x = if (timeline.size == 1) w / 2f else i * stepX
                            val y = h - (pt.rollingAccuracyPct / 100f) * (h * 0.88f)
                            Offset(x, y)
                        }

                        if (solvedPts.size >= 2) {
                            val areaPath = Path().apply {
                                moveTo(solvedPts.first().x, h)
                                solvedPts.forEach { lineTo(it.x, it.y) }
                                lineTo(solvedPts.last().x, h)
                                close()
                            }
                            drawPath(
                                path = areaPath,
                                brush = Brush.verticalGradient(listOf(CyanSpark.copy(alpha = 0.38f), Color.Transparent))
                            )
                            val linePath = Path().apply {
                                moveTo(solvedPts.first().x, solvedPts.first().y)
                                for (i in 1 until solvedPts.size) {
                                    val prev = solvedPts[i - 1]
                                    val cur = solvedPts[i]
                                    val midX = (prev.x + cur.x) / 2f
                                    cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                                }
                            }
                            drawPath(linePath, color = CyanSpark, style = Stroke(width = 4.5f, cap = StrokeCap.Round))

                            val accPath = Path().apply {
                                moveTo(accPts.first().x, accPts.first().y)
                                for (i in 1 until accPts.size) {
                                    val prev = accPts[i - 1]
                                    val cur = accPts[i]
                                    val midX = (prev.x + cur.x) / 2f
                                    cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                                }
                            }
                            drawPath(accPath, color = EmeraldRank, style = Stroke(width = 4f, cap = StrokeCap.Round))
                        }

                        // Inspected marker
                        val idx = inspectedIndex.coerceIn(0, timeline.lastIndex)
                        val sp = solvedPts[idx]
                        val ap = accPts[idx]
                        drawLine(Color.White.copy(alpha = 0.45f), Offset(sp.x, 0f), Offset(sp.x, h), strokeWidth = 2f)
                        drawCircle(CyanSpark, radius = 7f, center = sp)
                        drawCircle(EmeraldRank, radius = 6.5f, center = ap)
                    }
                }
                val sel = timeline[inspectedIndex.coerceIn(0, timeline.lastIndex)]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(timeline.first().shortLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${sel.shortLabel}: ${sel.solvedCount} Qs (${sel.correctCount}✓/${sel.wrongCount}✕) • Roll Acc ${sel.rollingAccuracyPct.roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyanSpark
                    )
                    Text(timeline.last().shortLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/**
 * GRAPH 2: Grouped / Stacked Box-Column Bar Graph (Correct vs Wrong vs Trap)
 */
@Composable
private fun StackedColumnBarChartCard(
    subjectSummaries: List<SubjectAnalyticsSummary>,
    timeline: List<DailyTimelinePoint>
) {
    var modeSubject by remember { mutableStateOf(true) }
    var selectedColIdx by remember { mutableIntStateOf(-1) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().border(1.dp, CobaltAccent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("2. Stacked Box-Column Breakdown", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = CobaltAccent)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = modeSubject, onClick = { modeSubject = true; selectedColIdx = -1 }, label = { Text("Subjects") })
                    FilterChip(selected = !modeSubject, onClick = { modeSubject = false; selectedColIdx = -1 }, label = { Text("Recent Days") })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendDot(EmeraldRank, "Correct")
                LegendDot(DinuCrimson, "Wrong")
                LegendDot(GoldShield, "Trap Qs")
            }

            data class ColItem(val label: String, val correct: Int, val wrong: Int, val trap: Int)
            val cols = remember(modeSubject, subjectSummaries, timeline) {
                if (modeSubject) {
                    subjectSummaries.map { ColItem(it.subject.label.take(4), it.correctCount, it.wrongCount, it.trapCount) }
                } else {
                    timeline.takeLast(10).map { ColItem(it.shortLabel.take(6), it.correctCount, it.wrongCount, it.trapCount) }
                }
            }

            val total = cols.sumOf { it.correct + it.wrong }
            if (total == 0) {
                EmptyGraphState("No attempted questions yet in this filter window.")
            } else {
                val maxVal = cols.maxOf { it.correct + it.wrong }.coerceAtLeast(1).toFloat()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(165.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .pointerInput(cols) {
                            detectTapGestures { offset ->
                                val idx = ((offset.x / size.width.coerceAtLeast(1)) * cols.size).toInt().coerceIn(0, cols.lastIndex)
                                selectedColIdx = idx
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                        val slotW = size.width / cols.size.coerceAtLeast(1)
                        val barW = (slotW * 0.56f).coerceIn(14f, 54f)
                        val h = size.height
                        cols.forEachIndexed { idx, col ->
                            val x = idx * slotW + (slotW - barW) / 2f
                            val sum = (col.correct + col.wrong).toFloat()
                            val totalH = (sum / maxVal) * (h * 0.9f)
                            val correctH = if (sum <= 0f) 0f else (col.correct / sum) * totalH
                            val wrongH = (totalH - correctH).coerceAtLeast(0f)
                            val trapOverlayH = if (sum <= 0f) 0f else (col.trap / sum) * totalH * 0.35f

                            // Base Wrong segment (top of stack)
                            if (wrongH > 0f) {
                                drawRoundRect(
                                    color = DinuCrimson,
                                    topLeft = Offset(x, h - totalH),
                                    size = Size(barW, wrongH),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                            }
                            // Correct segment (bottom)
                            if (correctH > 0f) {
                                drawRoundRect(
                                    color = EmeraldRank,
                                    topLeft = Offset(x, h - correctH),
                                    size = Size(barW, correctH),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                            }
                            // Trap indicator strip on left edge
                            if (trapOverlayH > 0f) {
                                drawRoundRect(
                                    color = GoldShield,
                                    topLeft = Offset(x, h - trapOverlayH),
                                    size = Size((barW * 0.26f).coerceAtLeast(5f), trapOverlayH),
                                    cornerRadius = CornerRadius(4f, 4f)
                                )
                            }
                            if (idx == selectedColIdx) {
                                drawRoundRect(
                                    color = Color.White,
                                    topLeft = Offset(x - 2f, h - totalH - 2f),
                                    size = Size(barW + 4f, totalH + 4f),
                                    cornerRadius = CornerRadius(6f, 6f),
                                    style = Stroke(width = 2.5f)
                                )
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    cols.forEachIndexed { idx, c ->
                        Text(
                            text = c.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (idx == selectedColIdx) CyanSpark else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (selectedColIdx in cols.indices) {
                    val c = cols[selectedColIdx]
                    Text(
                        "Inspect ${c.label}: ${c.correct} Correct • ${c.wrong} Wrong • ${c.trap} Trap Qs",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CobaltAccent
                    )
                }
            }
        }
    }
}

/**
 * GRAPH 3: Consistency Heatmap Box Grid (Calendar Matrix)
 */
@Composable
private fun ConsistencyHeatmapCard(heatmapDays: List<DailyTimelinePoint>) {
    var selectedDay by remember(heatmapDays) { mutableStateOf(heatmapDays.lastOrNull()) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().border(1.dp, EmeraldRank.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("3. Consistency Heatmap Matrix (Start → Today)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldRank)
            Text("Tap any box tile to see questions solved, accuracy & study minutes on that day", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            val days = heatmapDays.takeLast(84)
            if (days.isEmpty()) {
                EmptyGraphState("Daily activity boxes will appear starting from your registration day.")
            } else {
                val cols = ((days.size + 6) / 7).coerceAtLeast(1)
                val rows = 7
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .pointerInput(days) {
                            detectTapGestures { offset ->
                                val col = ((offset.x / size.width.coerceAtLeast(1)) * cols).toInt().coerceIn(0, cols - 1)
                                val row = ((offset.y / size.height.coerceAtLeast(1)) * rows).toInt().coerceIn(0, rows - 1)
                                val idx = col * rows + row
                                if (idx in days.indices) selectedDay = days[idx]
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        val gap = 4.dp.toPx()
                        val cellW = ((size.width - gap * (cols - 1)) / cols).coerceAtLeast(6f)
                        val cellH = ((size.height - gap * (rows - 1)) / rows).coerceAtLeast(6f)
                        days.forEachIndexed { idx, d ->
                            val c = idx / rows
                            val r = idx % rows
                            val x = c * (cellW + gap)
                            val y = r * (cellH + gap)
                            val intensityColor = when {
                                d.solvedCount == 0 && d.studyMinutes == 0 -> Color(0xFF1E293B)
                                d.solvedCount < 5 && d.studyMinutes < 15 -> EmeraldRank.copy(alpha = 0.32f)
                                d.solvedCount < 15 -> EmeraldRank.copy(alpha = 0.58f)
                                d.solvedCount < 35 -> EmeraldRank.copy(alpha = 0.82f)
                                else -> EmeraldRank
                            }
                            drawRoundRect(
                                color = intensityColor,
                                topLeft = Offset(x, y),
                                size = Size(cellW, cellH),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                            if (selectedDay?.dayKey == d.dayKey) {
                                drawRoundRect(
                                    color = GoldShield,
                                    topLeft = Offset(x, y),
                                    size = Size(cellW, cellH),
                                    cornerRadius = CornerRadius(4f, 4f),
                                    style = Stroke(width = 2.5f)
                                )
                            }
                        }
                    }
                }
                val sel = selectedDay
                if (sel != null) {
                    Text(
                        "${sel.shortLabel} (${sel.dayKey}): ${sel.solvedCount} Qs • ${sel.accuracyPct.roundToInt()}% Acc • ${sel.studyMinutes} min focus",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldRank
                    )
                }
            }
        }
    }
}

/**
 * GRAPH 4: Comparison / Distribution Box-Whisker & Range Bar Chart (with 75–90% Target Band)
 */
@Composable
private fun BoxWhiskerDistributionCard(
    subjectBoxes: List<DistributionBoxStat>,
    difficultyBoxes: List<DistributionBoxStat>
) {
    var showSubjects by remember { mutableStateOf(true) }
    val items = if (showSubjects) subjectBoxes else difficultyBoxes

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().border(1.dp, GoldShield.copy(alpha = 0.38f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("4. Accuracy Spread & Target Band (Box-Whisker)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = GoldShield)
                    Text("Min–Max whisker, Q1–Q3 box, Median line, Current dot & 75–90% Target Band", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = showSubjects, onClick = { showSubjects = true }, label = { Text("By Subject") })
                FilterChip(selected = !showSubjects, onClick = { showSubjects = false }, label = { Text("By Difficulty") })
            }

            if (items.all { it.sampleCount == 0 }) {
                EmptyGraphState("Complete quizzes across subjects or difficulty tiers to plot accuracy spread.")
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                        val h = size.height
                        val w = size.width
                        // Shaded 75% - 90% NEET Elite Target Band
                        val bandTop = h * (1f - 0.90f)
                        val bandBottom = h * (1f - 0.75f)
                        drawRect(
                            color = EmeraldRank.copy(alpha = 0.14f),
                            topLeft = Offset(0f, bandTop),
                            size = Size(w, bandBottom - bandTop)
                        )
                        drawLine(EmeraldRank.copy(alpha = 0.55f), Offset(0f, bandBottom), Offset(w, bandBottom), strokeWidth = 1.5f)
                        drawLine(EmeraldRank.copy(alpha = 0.55f), Offset(0f, bandTop), Offset(w, bandTop), strokeWidth = 1.5f)

                        val slotW = w / items.size.coerceAtLeast(1)
                        val boxW = (slotW * 0.44f).coerceIn(18f, 44f)
                        items.forEachIndexed { idx, box ->
                            val cx = idx * slotW + slotW / 2f
                            if (box.sampleCount > 0) {
                                fun yFor(pct: Float) = h * (1f - (pct / 100f).coerceIn(0f, 1f))
                                val yMin = yFor(box.minPct)
                                val yQ1 = yFor(box.q1Pct)
                                val yMed = yFor(box.medianPct)
                                val yQ3 = yFor(box.q3Pct)
                                val yMax = yFor(box.maxPct)
                                val yCur = yFor(box.currentAccPct)

                                // Whisker line (Min to Max)
                                drawLine(GoldShield.copy(alpha = 0.8f), Offset(cx, yMax), Offset(cx, yMin), strokeWidth = 3f)
                                drawLine(GoldShield, Offset(cx - 10f, yMax), Offset(cx + 10f, yMax), strokeWidth = 3f)
                                drawLine(GoldShield, Offset(cx - 10f, yMin), Offset(cx + 10f, yMin), strokeWidth = 3f)

                                // IQR Box (Q1 to Q3)
                                val topY = minOf(yQ3, yQ1)
                                val boxH = (kotlin.math.abs(yQ1 - yQ3)).coerceAtLeast(8f)
                                drawRoundRect(
                                    color = VioletAi.copy(alpha = 0.55f),
                                    topLeft = Offset(cx - boxW / 2f, topY),
                                    size = Size(boxW, boxH),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                                drawRoundRect(
                                    color = VioletAi,
                                    topLeft = Offset(cx - boxW / 2f, topY),
                                    size = Size(boxW, boxH),
                                    cornerRadius = CornerRadius(6f, 6f),
                                    style = Stroke(width = 2.5f)
                                )

                                // Median horizontal bar + Current accuracy dot
                                drawLine(Color.White, Offset(cx - boxW / 2f, yMed), Offset(cx + boxW / 2f, yMed), strokeWidth = 3.5f)
                                drawCircle(CyanSpark, radius = 6.5f, center = Offset(cx, yCur))
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    items.forEach { box ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(box.label.take(8), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                if (box.sampleCount == 0) "—" else "${box.currentAccPct.roundToInt()}% (${box.sampleCount})",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanSpark
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * GRAPH 5: Syllabus & Concept Mastery Radial Rings + Segmented Progress Bars
 */
@Composable
private fun SyllabusRingsAndSegmentedCard(
    overallSyllabusPct: Float,
    mastered: Int,
    inProgress: Int,
    started: Int,
    untouched: Int,
    subjectSummaries: List<SubjectAnalyticsSummary>,
    onOpenSyllabus: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, VioletAi.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenSyllabus)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("5. Syllabus & Concept Mastery Rings", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = VioletAi)
                    Text("$mastered Mastered • $inProgress In Progress • $started Started • $untouched Remaining", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("${overallSyllabusPct.roundToInt()}%", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = EmeraldRank)
            }

            // Segmented overall coverage bar
            val totalCh = (mastered + inProgress + started + untouched).coerceAtLeast(1).toFloat()
            Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
                val w = size.width
                val h = size.height
                val wM = w * (mastered / totalCh)
                val wI = w * (inProgress / totalCh)
                val wS = w * (started / totalCh)
                drawRoundRect(Color(0xFF1E293B), Offset.Zero, Size(w, h), CornerRadius(6f, 6f))
                if (wM > 0f) drawRect(EmeraldRank, Offset.Zero, Size(wM, h))
                if (wI > 0f) drawRect(GoldShield, Offset(wM, 0f), Size(wI, h))
                if (wS > 0f) drawRect(CyanSpark, Offset(wM + wI, 0f), Size(wS, h))
            }

            // 4 Subject Radial Rings
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                subjectSummaries.forEach { s ->
                    val subjColor = when (s.subject) {
                        NeetSubject.PHYSICS -> PhysicsBlue
                        NeetSubject.CHEMISTRY -> ChemistryAmber
                        NeetSubject.BOTANY -> BiologyEmerald
                        NeetSubject.ZOOLOGY -> VioletAi
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(subjColor.copy(alpha = 0.2f), 0f, 360f, false, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
                                drawArc(subjColor, -90f, 360f * (s.syllabusPct / 100f), false, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
                            }
                            Text("${s.syllabusPct.roundToInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = subjColor)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(s.subject.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        Text("${s.masteredChapters}/${s.totalChapters} Ch", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterSyllabusRowCard(
    item: ConceptMasteryItem,
    onDrill: () -> Unit
) {
    val badgeColor = when (item.coverageStatus) {
        ChapterCoverageStatus.MASTERED -> EmeraldRank
        ChapterCoverageStatus.IN_PROGRESS -> GoldShield
        ChapterCoverageStatus.STARTED -> CyanSpark
        ChapterCoverageStatus.UNTOUCHED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = badgeColor.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            item.coverageStatus.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(item.subject.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(item.chapter, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(
                    if (item.attemptsCount == 0) "Not practiced yet — start a 15-Q drill"
                    else "${item.attemptsCount} Qs • ${item.rawAccuracyPct.roundToInt()}% Raw Acc • Strength ${item.strengthScorePct.roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = onDrill,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Practice Chapter", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Drill", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun ConceptStrengthDetailCard(
    item: ConceptMasteryItem,
    onDrill: () -> Unit
) {
    val tierColor = when (item.tier) {
        ConceptStrengthTier.STRONG -> EmeraldRank
        ConceptStrengthTier.MODERATE -> GoldShield
        ConceptStrengthTier.WEAK -> DinuCrimson
        ConceptStrengthTier.UNTOUCHED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().border(1.dp, tierColor.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (item.tier == ConceptStrengthTier.WEAK) Icons.Filled.Warning else if (item.tier == ConceptStrengthTier.STRONG) Icons.Filled.CheckCircle else Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = tierColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text("${item.tier.label} • ${item.subject.label}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tierColor)
                    }
                    Text(item.chapter, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Text("${item.strengthScorePct.roundToInt()}%", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = tierColor)
            }

            LinearProgressIndicator(
                progress = { (item.strengthScorePct / 100f).coerceIn(0f, 1f) },
                color = tierColor,
                trackColor = tierColor.copy(alpha = 0.16f),
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Solved: ${item.attemptsCount} • Mistakes: ${item.unresolvedMistakesCount} • Conf: ${(item.confidenceWeight * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onDrill,
                    colors = ButtonDefaults.buttonColors(containerColor = tierColor),
                    modifier = Modifier.height(40.dp)
                ) {
                    Text(if (item.tier == ConceptStrengthTier.WEAK) "Fix Weak" else "Practice", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EmptyGraphState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Filled.Analytics, contentDescription = null, tint = CyanSpark, modifier = Modifier.size(22.dp))
            Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
