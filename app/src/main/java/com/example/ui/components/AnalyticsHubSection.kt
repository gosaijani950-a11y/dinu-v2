package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ConceptMasteryStat
import com.example.data.model.DailyTelemetryPoint
import com.example.data.model.PracticeAnalyticsDashboard
import com.example.data.model.SubjectAnalyticsStat
import com.example.ui.theme.BiologyEmerald
import com.example.ui.theme.ChemistryAmber
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.PhysicsBlue
import com.example.ui.theme.VioletAi

@Composable
fun AnalyticsHubSection(
    dashboard: PracticeAnalyticsDashboard,
    onDrillWeakConcept: (ConceptMasteryStat) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("analytics_hub_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + KPI Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(CyanSpark.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Analytics, contentDescription = "Practice Analytics", tint = CyanSpark, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text(
                        text = "Practice & Mastery Analytics Hub",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "4-Graph Live Telemetry • Weak Concept Auto-Radar",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // KPI Summary Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnalyticsKpiChip("Solved", "${dashboard.totalQuestionsSolved} Qs", CobaltAccent, Modifier.weight(1f))
            AnalyticsKpiChip("Accuracy", "${dashboard.overallAccuracyPct}%", EmeraldRank, Modifier.weight(1f))
            AnalyticsKpiChip("Syllabus", "${dashboard.syllabusCompletionPct}%", VioletAi, Modifier.weight(1f))
            AnalyticsKpiChip("Streak", "${dashboard.currentStreakDays}d", GoldShield, Modifier.weight(1f))
        }

        // Graph 1: Daily Questions & Accuracy Dual Trend
        DailyTrendLineChartCard(points = dashboard.dailyTrend)

        // Graph 2: Subject Breakdown Bar Chart
        SubjectBreakdownBarCard(stats = dashboard.subjectStats)

        // Graph 3: 30-Day Consistency Heatmap Matrix
        ConsistencyHeatmapCard(
            points = dashboard.dailyTrend,
            streakDays = dashboard.currentStreakDays
        )

        // Graph 4: Syllabus & Concept Mastery Radial + Stacked Bars + Weak Concept Drill
        ConceptMasteryRadialAndDrillCard(
            dashboard = dashboard,
            onDrillWeakConcept = onDrillWeakConcept
        )
    }
}

@Composable
private fun AnalyticsKpiChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DailyTrendLineChartCard(points: List<DailyTelemetryPoint>) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CyanSpark.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.TrendingUp, contentDescription = "Trend Chart", tint = CyanSpark, modifier = Modifier.size(18.dp))
                    Text("1. Daily Accuracy & Volume Trend", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Text(
                    text = if (points.isEmpty()) "Waiting for 1st Quiz" else "Last ${points.size} days",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanSpark
                )
            }

            if (points.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Attempt a quick 4Q or 20Q drill to unlock your live Accuracy & Speed curve!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0A1122))
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    // Horizontal guide lines (25%, 50%, 75%, 100%)
                    listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                        val y = h * (1f - frac)
                        drawLine(
                            color = Color.White.copy(alpha = 0.08f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val stepX = if (points.size <= 1) w / 2f else w / (points.size - 1).toFloat()
                    val maxQ = points.maxOf { it.totalQuestions }.coerceAtLeast(10).toFloat()

                    // Volume bars at bottom
                    val barWidth = (w / (points.size * 2.2f)).coerceIn(6.dp.toPx(), 18.dp.toPx())
                    points.forEachIndexed { idx, pt ->
                        val cx = if (points.size == 1) w / 2f else idx * stepX
                        val barH = (pt.totalQuestions / maxQ) * (h * 0.65f)
                        drawRoundRect(
                            color = VioletAi.copy(alpha = 0.42f),
                            topLeft = Offset(cx - barWidth / 2f, h - barH),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }

                    // Accuracy line & area
                    val linePath = Path()
                    val fillPath = Path()
                    val coords = points.mapIndexed { idx, pt ->
                        val cx = if (points.size == 1) w / 2f else idx * stepX
                        val cy = h - (pt.accuracyPct.coerceIn(0, 100) / 100f) * (h * 0.86f) - (h * 0.06f)
                        Offset(cx, cy)
                    }
                    coords.forEachIndexed { idx, pt ->
                        if (idx == 0) {
                            linePath.moveTo(pt.x, pt.y)
                            fillPath.moveTo(pt.x, h)
                            fillPath.lineTo(pt.x, pt.y)
                        } else {
                            linePath.lineTo(pt.x, pt.y)
                            fillPath.lineTo(pt.x, pt.y)
                        }
                    }
                    fillPath.lineTo(coords.last().x, h)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(CyanSpark.copy(alpha = 0.28f), Color.Transparent)
                        )
                    )
                    if (coords.size > 1) {
                        drawPath(
                            path = linePath,
                            color = CyanSpark,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    coords.forEachIndexed { idx, pt ->
                        val accColor = if (points[idx].accuracyPct >= 75) EmeraldRank else GoldShield
                        drawCircle(color = accColor, radius = 4.dp.toPx(), center = pt)
                        drawCircle(color = Color(0xFF0A1122), radius = 1.8.dp.toPx(), center = pt)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Cyan Line = Accuracy %", style = MaterialTheme.typography.labelSmall, color = CyanSpark)
                    Text("Violet Bars = Qs Attempted", style = MaterialTheme.typography.labelSmall, color = VioletAi)
                }
            }
        }
    }
}

@Composable
private fun SubjectBreakdownBarCard(stats: List<SubjectAnalyticsStat>) {
    val subjectColors = listOf(PhysicsBlue, ChemistryAmber, BiologyEmerald, VioletAi)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CobaltAccent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("2. Subject-Wise Accuracy & Load", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text("PCBZ Breakdown", style = MaterialTheme.typography.labelSmall, color = CobaltAccent)
            }

            val items = if (stats.isEmpty()) {
                listOf("Physics", "Chemistry", "Botany", "Zoology").map { SubjectAnalyticsStat(it, 0, 0, 0) }
            } else stats

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A1122))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                val w = size.width
                val h = size.height
                val slotW = w / items.size.coerceAtLeast(1)
                val barW = (slotW * 0.48f).coerceAtMost(44.dp.toPx())
                items.forEachIndexed { idx, s ->
                    val col = subjectColors[idx % subjectColors.size]
                    val left = idx * slotW + (slotW - barW) / 2f
                    // Background track
                    drawRoundRect(
                        color = col.copy(alpha = 0.14f),
                        topLeft = Offset(left, 0f),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                    // Active fill
                    val fillFrac = (s.accuracyPct.coerceIn(0, 100) / 100f).coerceAtLeast(if (s.totalQuestions > 0) 0.08f else 0.04f)
                    val barH = h * fillFrac
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(left, h - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                items.forEachIndexed { idx, s ->
                    val col = subjectColors[idx % subjectColors.size]
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(s.subject, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = col)
                        Text("${s.accuracyPct}% (${s.totalQuestions}Q)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsistencyHeatmapCard(
    points: List<DailyTelemetryPoint>,
    streakDays: Int
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, EmeraldRank.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.LocalFireDepartment, contentDescription = "Streak Heatmap", tint = GoldShield, modifier = Modifier.size(18.dp))
                    Text("3. 30-Day Consistency Heatmap", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Text("🔥 $streakDays-day streak", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldRank)
            }

            // Build 30 cells combining historical telemetry & active streak
            val qCounts = points.takeLast(30).map { it.totalQuestions }
            val padded = List((30 - qCounts.size).coerceAtLeast(0)) { idx ->
                val daysFromEnd = 30 - idx
                if (daysFromEnd <= streakDays) 12 else 0
            } + qCounts

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A1122))
                    .padding(10.dp)
            ) {
                val cols = 10
                val rows = 3
                val gap = 4.dp.toPx()
                val cellW = (size.width - gap * (cols - 1)) / cols
                val cellH = (size.height - gap * (rows - 1)) / rows
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val idx = r * cols + c
                        val vol = padded.getOrElse(idx) { 0 }
                        val cellColor = when {
                            vol >= 45 -> EmeraldRank
                            vol >= 20 -> EmeraldRank.copy(alpha = 0.72f)
                            vol >= 5 -> EmeraldRank.copy(alpha = 0.42f)
                            vol > 0 -> EmeraldRank.copy(alpha = 0.24f)
                            else -> Color.White.copy(alpha = 0.08f)
                        }
                        drawRoundRect(
                            color = cellColor,
                            topLeft = Offset(c * (cellW + gap), r * (cellH + gap)),
                            size = Size(cellW, cellH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("30-Day Study Matrix", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Less", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf(0.1f, 0.35f, 0.65f, 1f).forEach { alpha ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (alpha <= 0.15f) Color.White.copy(alpha = 0.12f) else EmeraldRank.copy(alpha = alpha))
                        )
                    }
                    Text("Peak", style = MaterialTheme.typography.labelSmall, color = EmeraldRank)
                }
            }
        }
    }
}

@Composable
private fun ConceptMasteryRadialAndDrillCard(
    dashboard: PracticeAnalyticsDashboard,
    onDrillWeakConcept: (ConceptMasteryStat) -> Unit
) {
    val totalConcepts = (dashboard.strongCount + dashboard.developingCount + dashboard.weakCount).coerceAtLeast(1)
    val strongFrac = dashboard.strongCount.toFloat() / totalConcepts
    val devFrac = dashboard.developingCount.toFloat() / totalConcepts
    val weakFrac = dashboard.weakCount.toFloat() / totalConcepts

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, VioletAi.copy(alpha = 0.38f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Bolt, contentDescription = "Concept Mastery", tint = VioletAi, modifier = Modifier.size(18.dp))
                    Text("4. Syllabus & Weak Concept Radar", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Text("${dashboard.syllabusCompletionPct}%/119 Chs", style = MaterialTheme.typography.labelSmall, color = VioletAi)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(modifier = Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 9.dp.toPx()
                        if (dashboard.strongCount + dashboard.developingCount + dashboard.weakCount == 0) {
                            drawArc(
                                color = VioletAi.copy(alpha = 0.22f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        } else {
                            var start = -90f
                            val sSweep = 360f * strongFrac
                            val dSweep = 360f * devFrac
                            val wSweep = 360f * weakFrac
                            if (sSweep > 0f) {
                                drawArc(EmeraldRank, start, sSweep, false, style = Stroke(strokeW, cap = StrokeCap.Butt))
                                start += sSweep
                            }
                            if (dSweep > 0f) {
                                drawArc(GoldShield, start, dSweep, false, style = Stroke(strokeW, cap = StrokeCap.Butt))
                                start += dSweep
                            }
                            if (wSweep > 0f) {
                                drawArc(DinuCrimson, start, wSweep, false, style = Stroke(strokeW, cap = StrokeCap.Butt))
                            }
                        }
                    }
                    Text(
                        text = "${dashboard.overallAccuracyPct}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MasteryLegendRow("Strong (80%+)", dashboard.strongCount, EmeraldRank, strongFrac)
                    MasteryLegendRow("Developing (55–79%)", dashboard.developingCount, GoldShield, devFrac)
                    MasteryLegendRow("Weak (<55%)", dashboard.weakCount, DinuCrimson, weakFrac)
                }
            }

            if (dashboard.weakConcepts.isNotEmpty()) {
                Text(
                    text = "Tap any weak chapter for instant 1-Tap 15Q Remediation Drill:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    dashboard.weakConcepts.take(4).forEachIndexed { idx, item ->
                        Surface(
                            color = DinuCrimson.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, DinuCrimson.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onDrillWeakConcept(item) }
                                .testTag("drill_weak_concept_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.subject} • ${item.chapter}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Mastery: ${item.masteryPct}% (${item.attempts} attempts)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DinuCrimson
                                    )
                                }
                                Button(
                                    onClick = { onDrillWeakConcept(item) },
                                    colors = ButtonDefaults.buttonColors(containerColor = DinuCrimson),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("Drill", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MasteryLegendRow(
    label: String,
    count: Int,
    color: Color,
    fraction: Float
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
            Text("$count", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = color)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}
