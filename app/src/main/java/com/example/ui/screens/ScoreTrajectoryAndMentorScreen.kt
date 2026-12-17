package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.analytics.PracticeAnalyticsSnapshot
import com.example.data.local.FsrsCardEntity
import com.example.data.local.MistakeNoteEntity
import com.example.data.local.PracticeAttemptEntity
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
import java.util.Locale
import kotlin.math.roundToInt

private fun estimateNeetRankBand(score: Int): Pair<String, String> {
    return when {
        score >= 695 -> "AIR 1 – 250" to "AIIMS Delhi / MAMC Zone"
        score >= 665 -> "AIR 250 – 2,200" to "Top Central Institutes / AIIMS"
        score >= 635 -> "AIR 2,200 – 9,500" to "Top State Govt Medical Colleges"
        score >= 600 -> "AIR 9,500 – 24,000" to "Govt MBBS Seat Safe Zone"
        score >= 540 -> "AIR 24,000 – 65,000" to "Borderline Govt / Push +70 Marks"
        else -> "AIR 65,000+" to "Foundation & Precision Build Phase"
    }
}

@Composable
fun ScoreTrajectoryScreen(
    snapshot: PracticeAnalyticsSnapshot,
    onLaunchWeakChapterDrill: (NeetSubject, String) -> Unit,
    onOpenCbtMock: () -> Unit,
    onBack: () -> Unit
) {
    val summaryMap = snapshot.subjectSummaries.associateBy { it.subject }
    val phyAcc = (summaryMap[NeetSubject.PHYSICS]?.accuracyPct ?: snapshot.overallAccuracyPct).coerceIn(0f, 100f)
    val chemAcc = (summaryMap[NeetSubject.CHEMISTRY]?.accuracyPct ?: snapshot.overallAccuracyPct).coerceIn(0f, 100f)
    val botAcc = (summaryMap[NeetSubject.BOTANY]?.accuracyPct ?: snapshot.overallAccuracyPct).coerceIn(0f, 100f)
    val zooAcc = (summaryMap[NeetSubject.ZOOLOGY]?.accuracyPct ?: snapshot.overallAccuracyPct).coerceIn(0f, 100f)

    // Convert NEET +4/-1 accuracy into /180 marks per subject
    fun projectedMarks(accPct: Float, solved: Int): Int {
        if (snapshot.totalSolvedAllTime == 0 && solved == 0) return 0
        val effectiveAcc = accPct / 100f
        val coverageBoost = (snapshot.overallSyllabusPct / 100f).coerceIn(0.35f, 1f)
        val raw = (45 * effectiveAcc * 4f - 45 * (1f - effectiveAcc) * 0.72f) * (0.72f + 0.28f * coverageBoost)
        return raw.roundToInt().coerceIn(0, 180)
    }

    val basePhy = projectedMarks(phyAcc, summaryMap[NeetSubject.PHYSICS]?.solvedCount ?: 0)
    val baseChem = projectedMarks(chemAcc, summaryMap[NeetSubject.CHEMISTRY]?.solvedCount ?: 0)
    val baseBot = projectedMarks(botAcc, summaryMap[NeetSubject.BOTANY]?.solvedCount ?: 0)
    val baseZoo = projectedMarks(zooAcc, summaryMap[NeetSubject.ZOOLOGY]?.solvedCount ?: 0)
    val baseTotal = (basePhy + baseChem + baseBot + baseZoo).coerceIn(0, 720)

    var negReductionPct by remember { mutableFloatStateOf(25f) }
    var phyGainPct by remember { mutableFloatStateOf(8f) }
    var chemGainPct by remember { mutableFloatStateOf(8f) }
    var bioGainPct by remember { mutableFloatStateOf(6f) }

    val simPhy = projectedMarks((phyAcc + phyGainPct + negReductionPct * 0.12f).coerceIn(0f, 100f), 1)
    val simChem = projectedMarks((chemAcc + chemGainPct + negReductionPct * 0.12f).coerceIn(0f, 100f), 1)
    val simBot = projectedMarks((botAcc + bioGainPct + negReductionPct * 0.1f).coerceIn(0f, 100f), 1)
    val simZoo = projectedMarks((zooAcc + bioGainPct + negReductionPct * 0.1f).coerceIn(0f, 100f), 1)
    val simulatedScore = (simPhy + simChem + simBot + simZoo).coerceIn(baseTotal, 720)
    val (rankBand, collegeTier) = estimateNeetRankBand(baseTotal)
    val (simRankBand, _) = estimateNeetRankBand(simulatedScore)

    val weakestConcept = snapshot.weakConcepts.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("🎯 720-Score Trajectory & Rank Predictor", style = MaterialTheme.typography.titleLarge)
                    Text("Live Room Telemetry → Projected NEET UG 2027 AIR", style = MaterialTheme.typography.labelSmall, color = CyanSpark)
                }
            }
        }

        // Current Projected Score & AIR Hero Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, EmeraldRank.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Current Projected Score", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$baseTotal / 720",
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = EmeraldRank
                            )
                        }
                        Surface(
                            color = GoldShield.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.End) {
                                Text(rankBand, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = GoldShield)
                                Text(collegeTier, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (baseTotal / 720f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = EmeraldRank
                    )
                    Text(
                        "Computed from ${snapshot.totalSolvedAllTime} solved questions, ${snapshot.overallAccuracyPct.roundToInt()}% accuracy & ${snapshot.overallSyllabusPct.roundToInt()}% syllabus coverage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Trajectory Canvas Graph (Start -> Live Now -> May 2027 Simulated)
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📈 Score Trajectory (Start → Live Now → May 2027)", style = MaterialTheme.typography.titleSmall)
                    val timelineScores = remember(snapshot.timeline, baseTotal, simulatedScore) {
                        val pts = snapshot.timeline.takeLast(6).map { day ->
                            ((day.rollingAccuracyPct / 100f) * 720f - (1f - day.rollingAccuracyPct / 100f) * 140f)
                                .roundToInt()
                                .coerceIn(120, 720)
                        }
                        if (pts.isEmpty()) listOf((baseTotal - 45).coerceAtLeast(180), baseTotal, simulatedScore)
                        else pts + baseTotal + simulatedScore
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                            .padding(top = 8.dp, bottom = 4.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        // Cutoff dashed lines at 605 & 680
                        val y605 = h * (1f - 605f / 720f)
                        val y680 = h * (1f - 680f / 720f)
                        drawLine(Color(0xFFF59E0B).copy(alpha = 0.55f), Offset(0f, y605), Offset(w, y605), strokeWidth = 2f, pathEffect = dash)
                        drawLine(Color(0xFF10B981).copy(alpha = 0.65f), Offset(0f, y680), Offset(w, y680), strokeWidth = 2f, pathEffect = dash)

                        val path = Path()
                        val stepX = if (timelineScores.size <= 1) w else w / (timelineScores.size - 1).toFloat()
                        timelineScores.forEachIndexed { idx, sc ->
                            val x = idx * stepX
                            val y = h * (1f - (sc / 720f).coerceIn(0f, 1f))
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, color = Color(0xFF38BDF8), style = Stroke(width = 5f, cap = StrokeCap.Round))
                        timelineScores.forEachIndexed { idx, sc ->
                            val x = idx * stepX
                            val y = h * (1f - (sc / 720f).coerceIn(0f, 1f))
                            val ptColor = if (idx == timelineScores.lastIndex) Color(0xFF10B981) else Color(0xFF38BDF8)
                            drawCircle(ptColor, radius = if (idx == timelineScores.lastIndex) 9f else 6f, center = Offset(x, y))
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Dashed Amber: 605 Govt Cutoff", style = MaterialTheme.typography.labelSmall, color = ChemistryAmber)
                        Text("Dashed Green: 680 AIIMS Zone", style = MaterialTheme.typography.labelSmall, color = EmeraldRank)
                    }
                }
            }
        }

        // What-If Score Simulator Sliders
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, VioletAi.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🧪 What-If Score Simulator", style = MaterialTheme.typography.titleSmall, color = VioletAi)
                        Text(
                            "Target: $simulatedScore/720 ($simRankBand)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldRank
                        )
                    }
                    Text("Reduce Negative Mistakes: -${negReductionPct.roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = negReductionPct,
                        onValueChange = { negReductionPct = it },
                        valueRange = 0f..80f,
                        colors = SliderDefaults.colors(thumbColor = EmeraldRank, activeTrackColor = EmeraldRank)
                    )
                    Text("Physics Boost: +${phyGainPct.roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                    Slider(value = phyGainPct, onValueChange = { phyGainPct = it }, valueRange = 0f..35f)
                    Text("Chemistry Boost: +${chemGainPct.roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                    Slider(value = chemGainPct, onValueChange = { chemGainPct = it }, valueRange = 0f..35f)
                    Text("Botany + Zoology Boost: +${bioGainPct.roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                    Slider(value = bioGainPct, onValueChange = { bioGainPct = it }, valueRange = 0f..25f)
                }
            }
        }

        // Subject /180 Split + Action CTAs
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Subject-Wise Projected Marks (/180 each)", style = MaterialTheme.typography.titleSmall)
                    listOf(
                        Triple("Physics", basePhy, PhysicsBlue),
                        Triple("Chemistry", baseChem, ChemistryAmber),
                        Triple("Botany", baseBot, BiologyEmerald),
                        Triple("Zoology", baseZoo, VioletAi)
                    ).forEach { (name, sc, clr) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(name, style = MaterialTheme.typography.labelLarge, color = clr)
                            Text("$sc / 180", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                        LinearProgressIndicator(
                            progress = { (sc / 180f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = clr
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (weakestConcept != null) {
                            Button(
                                onClick = { onLaunchWeakChapterDrill(weakestConcept.subject, weakestConcept.chapter) },
                                colors = ButtonDefaults.buttonColors(containerColor = DinuCrimson),
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Text("Fix ${weakestConcept.chapter.take(14)}", maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenCbtMock,
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Text("180-Q CBT Mock")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiMentorHubScreen(
    attempts: List<PracticeAttemptEntity>,
    mistakes: List<MistakeNoteEntity>,
    fsrsCards: List<FsrsCardEntity>,
    snapshot: PracticeAnalyticsSnapshot,
    onRequestSocraticTurn: (String, String, String, String, (Result<String>) -> Unit) -> Unit,
    onStartConceptDrill: (NeetSubject, String) -> Unit,
    onOpenFsrsRecall: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val wrongAttempts = remember(attempts) { attempts.filter { !it.isCorrect } }
    val speedErrors = remember(wrongAttempts) { wrongAttempts.count { it.timeSpentSec < 20 && !it.isTukka } }
    val switchPanic = remember(wrongAttempts) { wrongAttempts.count { it.optionSwitchCount >= 1 } }
    val trapTukka = remember(wrongAttempts) { wrongAttempts.count { it.isTrapQuestion || it.isTukka } }
    val conceptGaps = remember(wrongAttempts, speedErrors, switchPanic, trapTukka) {
        (wrongAttempts.size - speedErrors - switchPanic - trapTukka).coerceAtLeast(mistakes.size)
    }

    val dominantPattern = remember(speedErrors, switchPanic, trapTukka, conceptGaps) {
        listOf(
            "Silly / Speed Errors (<20s)" to speedErrors,
            "Option-Switch Panic" to switchPanic,
            "Trap & Tukka Blunders" to trapTukka,
            "Core Concept Gaps" to conceptGaps
        ).maxByOrNull { it.second }?.first ?: "Core Concept Gaps"
    }

    val dueFsrsCount = remember(fsrsCards) {
        val now = System.currentTimeMillis()
        fsrsCards.count { it.dueAtMillis <= now }.let { if (it == 0 && fsrsCards.isNotEmpty()) fsrsCards.size.coerceAtMost(5) else it }
    }
    val weakestConcept = snapshot.weakConcepts.firstOrNull()

    // Socratic Voice Tutor state + TextToSpeech
    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale("hi", "IN")
                ttsReady = true
            }
        }
        instance
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
        }
    }

    var tutorTopic by remember(weakestConcept) {
        mutableStateOf(weakestConcept?.chapter ?: mistakes.firstOrNull()?.chapter ?: "Cell Cycle & Division")
    }
    var studentReply by remember { mutableStateOf("") }
    var tutorLoading by remember { mutableStateOf(false) }
    val tutorTurns = remember { mutableStateListOf<Pair<String, String>>() }

    fun speakText(text: String) {
        if (!ttsReady) return
        isSpeaking = true
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "dinu_socratic")
    }

    fun triggerTutor(reply: String) {
        tutorLoading = true
        val summary = mistakes.take(3).joinToString(" | ") { "${it.chapter}: ${it.questionStem.take(80)}" }
            .ifBlank { "Wrong attempts: ${wrongAttempts.size}, Dominant Error DNA: $dominantPattern" }
        onRequestSocraticTurn(tutorTopic, dominantPattern, summary, reply) { res ->
            tutorLoading = false
            res.onSuccess { aiMsg ->
                tutorTurns.add(Pair(reply.ifBlank { "Start Socratic Diagnosis" }, aiMsg))
                speakText(aiMsg)
            }.onFailure { err ->
                tutorTurns.add(Pair(reply.ifBlank { "Error" }, "DINU Tutor issue: ${err.localizedMessage}"))
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("🧬 AI Error DNA & Socratic Voice Tutor", style = MaterialTheme.typography.titleLarge)
                    Text("Diagnostic Mistake DNA • Voice Coaching • Dynamic Daily Plan", style = MaterialTheme.typography.labelSmall, color = VioletAi)
                }
            }
        }

        // 1. Error DNA Profiling Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DinuCrimson.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🔬 Your Live NEET Error DNA (${wrongAttempts.size} wrong attempts)", style = MaterialTheme.typography.titleSmall, color = DinuCrimson)
                    val totalDna = (speedErrors + switchPanic + trapTukka + conceptGaps).coerceAtLeast(1)
                    val buckets = listOf(
                        Triple("Silly / Speed (<20s)", speedErrors, ChemistryAmber),
                        Triple("Option-Switch Panic", switchPanic, VioletAi),
                        Triple("Trap & Tukka Blunders", trapTukka, DinuCrimson),
                        Triple("Core Concept Gaps", conceptGaps, PhysicsBlue)
                    )
                    // Stacked Horizontal DNA Bar
                    Canvas(modifier = Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(8.dp))) {
                        var cursorX = 0f
                        buckets.forEach { (_, count, clr) ->
                            val segW = size.width * (count.toFloat() / totalDna)
                            if (segW > 0f) {
                                drawRect(clr, topLeft = Offset(cursorX, 0f), size = androidx.compose.ui.geometry.Size(segW, size.height))
                                cursorX += segW
                            }
                        }
                    }
                    buckets.forEach { (label, count, clr) ->
                        val pct = ((count * 100f) / totalDna).roundToInt()
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("● $label", style = MaterialTheme.typography.labelMedium, color = clr)
                            Text("$count ($pct%)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                    Text(
                        "Primary Bottleneck: $dominantPattern",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = GoldShield
                    )
                }
            }
        }

        // 2. Dynamic Daily Micro-Study Planner (Live Roadmap)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, EmeraldRank.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = EmeraldRank, modifier = Modifier.size(18.dp))
                        Text("📅 Dynamic Micro-Study Roadmap (Today)", style = MaterialTheme.typography.titleSmall, color = EmeraldRank)
                    }
                    // Block 1: FSRS Recall
                    Surface(color = CobaltAccent.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Block 1 • FSRS Active Recall ($dueFsrsCount due)", style = MaterialTheme.typography.labelLarge)
                                Text("12 mins • Lock memory retention before forgetting curve drops", style = MaterialTheme.typography.labelSmall)
                            }
                            Button(onClick = onOpenFsrsRecall, modifier = Modifier.height(36.dp)) { Text("Start") }
                        }
                    }
                    // Block 2: Weakest Concept Fix
                    val wSubj = weakestConcept?.subject ?: NeetSubject.PHYSICS
                    val wChap = weakestConcept?.chapter ?: "Current Electricity"
                    Surface(color = DinuCrimson.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Block 2 • Fix Weak Chapter ($wChap)", style = MaterialTheme.typography.labelLarge)
                                Text("20 mins • Target ${weakestConcept?.rawAccuracyPct?.roundToInt() ?: 40}% accuracy → 80%+", style = MaterialTheme.typography.labelSmall)
                            }
                            Button(
                                onClick = { onStartConceptDrill(wSubj, wChap) },
                                colors = ButtonDefaults.buttonColors(containerColor = DinuCrimson),
                                modifier = Modifier.height(36.dp)
                            ) { Text("Drill") }
                        }
                    }
                    // Block 3: Speed / Trap Cure
                    Surface(color = GoldShield.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Block 3 • Cure $dominantPattern", style = MaterialTheme.typography.labelLarge)
                                Text("15 mins • 15-Q high-precision NCERT Line drill", style = MaterialTheme.typography.labelSmall)
                            }
                            Button(
                                onClick = { onStartConceptDrill(NeetSubject.BOTANY, "Cell Cycle and Cell Division") },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldShield),
                                modifier = Modifier.height(36.dp)
                            ) { Text("Go") }
                        }
                    }
                }
            }
        }

        // 3. Socratic Voice Tutor (AI + TTS)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, VioletAi.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = VioletAi, modifier = Modifier.size(20.dp))
                            Text("🎙️ Socratic Voice Tutor", style = MaterialTheme.typography.titleSmall, color = VioletAi)
                        }
                        if (isSpeaking) {
                            OutlinedButton(
                                onClick = {
                                    tts.stop()
                                    isSpeaking = false
                                },
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Mute Voice", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = tutorTopic,
                        onValueChange = { tutorTopic = it },
                        label = { Text("Chapter / Concept for Voice Coaching") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { triggerTutor("") },
                        enabled = !tutorLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("start_socratic_tutor_btn")
                    ) {
                        if (tutorLoading) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = Color.White)
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Start Socratic Voice Diagnosis")
                    }

                    tutorTurns.forEach { (userTurn, aiReply) ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("You: $userTurn", style = MaterialTheme.typography.labelSmall, color = CyanSpark)
                                Text(aiReply, style = MaterialTheme.typography.bodySmall)
                                IconButton(onClick = { speakText(aiReply) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Filled.VolumeUp, contentDescription = "Speak reply", tint = VioletAi, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = studentReply,
                            onValueChange = { studentReply = it },
                            label = { Text("Answer DINU Tutor's question...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (studentReply.isNotBlank()) {
                                    val r = studentReply
                                    studentReply = ""
                                    triggerTutor(r)
                                }
                            },
                            enabled = !tutorLoading && studentReply.isNotBlank(),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Reply")
                        }
                    }
                }
            }
        }
    }
}
