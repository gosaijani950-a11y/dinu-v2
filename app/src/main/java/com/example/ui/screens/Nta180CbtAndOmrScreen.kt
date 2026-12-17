package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.NeetQuestion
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
import com.example.ui.viewmodel.QuizSessionState
import java.io.File
import java.util.Locale

@Composable
fun Nta180CbtScreen(
    session: QuizSessionState,
    onSelectOption: (Int, Int) -> Unit,
    onToggleTukka: (Int) -> Unit,
    onJumpTo: (Int) -> Unit,
    onRequestHint: (NeetQuestion) -> Unit,
    onReportQuestion: (NeetQuestion) -> Unit,
    onSubmit: () -> Unit,
    onExit: () -> Unit
) {
    val questions = session.questions
    if (questions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("No NTA 180-Q Mock active.", style = MaterialTheme.typography.titleMedium)
                Button(onClick = onExit) { Text("Return") }
            }
        }
        return
    }

    val idx = session.currentIndex.coerceIn(0, questions.lastIndex)
    val q = questions[idx]
    val markedForReview = remember { mutableStateMapOf<Int, Boolean>() }
    var showPaletteDialog by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var activeSubjectTab by remember(idx) {
        mutableIntStateOf((idx / 45).coerceIn(0, 3))
    }

    val subjectSections = listOf(
        Triple("Physics", 0..44, PhysicsBlue),
        Triple("Chemistry", 45..89, ChemistryAmber),
        Triple("Botany", 90..134, BiologyEmerald),
        Triple("Zoology", 135..179, VioletAi)
    )

    val displaySec = if (session.timerTotalSeconds > 0) session.timerRemainingSeconds else session.elapsedSeconds
    val hrs = displaySec / 3600
    val mins = (displaySec % 3600) / 60
    val secs = displaySec % 60
    val timerText = String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)

    val answeredCount = session.selectedAnswers.size
    val reviewCount = markedForReview.count { it.value }
    val posInSubject = idx % 45
    val isSectionB = posInSubject >= 35
    val subjectRange = subjectSections[activeSubjectTab].second
    val sectionBStart = subjectRange.first + 35
    val sectionBAttemptedInSubj = (sectionBStart..subjectRange.last).count { session.selectedAnswers.containsKey(it) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // NTA Header Bar
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CobaltAccent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onExit, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit CBT")
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text(
                            "NTA 180-Q CBT Simulator",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Answered $answeredCount/${questions.size} • Review $reviewCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = if (displaySec < 600 && session.timerTotalSeconds > 0) DinuCrimson.copy(alpha = 0.2f) else EmeraldRank.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Timer, contentDescription = null, tint = EmeraldRank, modifier = Modifier.size(14.dp))
                            Text(timerText, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = EmeraldRank)
                        }
                    }
                    IconButton(
                        onClick = { showPaletteDialog = true },
                        modifier = Modifier.size(38.dp).testTag("nta_cbt_palette_btn")
                    ) {
                        Icon(Icons.Filled.GridView, contentDescription = "Question Palette", tint = CyanSpark)
                    }
                }
            }
        }

        // 4 Subject Section Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            subjectSections.forEachIndexed { sIdx, (label, range, color) ->
                val subAns = range.count { it < questions.size && session.selectedAnswers.containsKey(it) }
                FilterChip(
                    selected = activeSubjectTab == sIdx,
                    onClick = {
                        activeSubjectTab = sIdx
                        if (range.first < questions.size) onJumpTo(range.first)
                    },
                    label = {
                        Text(
                            "$label ($subAns/${(range.last.coerceAtMost(questions.lastIndex) - range.first + 1).coerceAtLeast(0)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activeSubjectTab == sIdx) color else MaterialTheme.colorScheme.onSurface
                        )
                    }
                )
            }
        }

        if (!session.isSubmitted) {
            // Section A / B Indicator Bar
            Surface(
                color = (if (isSectionB) GoldShield else PhysicsBlue).copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isSectionB) "Section B (Q36–45) • Attempted $sectionBAttemptedInSubj/10" else "Section A (Q1–35) • Mandatory",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isSectionB) GoldShield else PhysicsBlue
                    )
                    val qSec = session.questionTimeSeconds[idx] ?: 0
                    Text(
                        text = "Q.${idx + 1} • ${qSec}s spent",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanSpark
                    )
                }
            }

            // Active Question Card
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${q.subject.label} • ${q.chapter}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyanSpark,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    FilterChip(
                                        selected = markedForReview[idx] == true,
                                        onClick = { markedForReview[idx] = !(markedForReview[idx] ?: false) },
                                        label = { Text("Review", style = MaterialTheme.typography.labelSmall) }
                                    )
                                    FilterChip(
                                        selected = session.tukkaQuestions.contains(idx),
                                        onClick = { onToggleTukka(idx) },
                                        label = { Text("Tukka", style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }

                            Text(
                                "Q.${idx + 1}: ${q.hindiStem.ifBlank { q.stem }}",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                            )

                            val selected = session.selectedAnswers[idx]
                            q.options.forEachIndexed { optIdx, optText ->
                                val isSel = selected == optIdx
                                val letter = listOf("A", "B", "C", "D").getOrElse(optIdx) { "?" }
                                Surface(
                                    color = if (isSel) CobaltAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            width = if (isSel) 1.5.dp else 1.dp,
                                            color = if (isSel) CobaltAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectOption(idx, optIdx) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (isSel) CobaltAccent else MaterialTheme.colorScheme.surface),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                letter,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Text(optText, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(onClick = { onRequestHint(q) }, enabled = !session.isHintLoading) {
                                    Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = GoldShield, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (session.isHintLoading) "Thinking..." else "AI Socratic Hint")
                                }
                                TextButton(onClick = { onReportQuestion(q) }) {
                                    Icon(Icons.Filled.Flag, contentDescription = null, tint = DinuCrimson, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Report")
                                }
                            }
                            session.socraticHints[q.id]?.let { hint ->
                                Surface(
                                    color = GoldShield.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("💡 $hint", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Navigation Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { if (idx > 0) onJumpTo(idx - 1) },
                    enabled = idx > 0,
                    modifier = Modifier.weight(1f).height(46.dp)
                ) { Text("Prev") }

                Button(
                    onClick = { showSubmitConfirm = true },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank),
                    modifier = Modifier.weight(1f).height(46.dp).testTag("nta_cbt_submit_btn")
                ) { Text("Submit CBT") }

                Button(
                    onClick = { if (idx < questions.lastIndex) onJumpTo(idx + 1) },
                    enabled = idx < questions.lastIndex,
                    modifier = Modifier.weight(1f).height(46.dp)
                ) { Text("Save & Next") }
            }
        } else {
            // Post-Submit NTA Scorecard + Per-Question Time Heatmap
            val totalCorrect = questions.indices.count { session.selectedAnswers[it] == questions[it].correctIndex }
            val totalWrong = questions.indices.count {
                val sel = session.selectedAnswers[it]
                sel != null && sel != questions[it].correctIndex
            }
            val totalScore = totalCorrect * 4 - totalWrong
            val maxScore = questions.size * 4
            var inspectedIdx by remember { mutableIntStateOf(0) }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = EmeraldRank.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, EmeraldRank.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("🏁 NTA CBT Scorecard", style = MaterialTheme.typography.titleMedium, color = EmeraldRank)
                            Text(
                                "$totalScore / $maxScore Marks",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                "Correct: +$totalCorrect (${totalCorrect * 4}) • Wrong: -$totalWrong • Skipped: ${questions.size - totalCorrect - totalWrong}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                // Subject-Wise Marks Breakdown
                item {
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Subject-Wise Marks & Average Speed", style = MaterialTheme.typography.titleSmall)
                            subjectSections.forEach { (label, range, color) ->
                                val validRange = range.filter { it < questions.size }
                                val c = validRange.count { session.selectedAnswers[it] == questions[it].correctIndex }
                                val w = validRange.count { val s = session.selectedAnswers[it]; s != null && s != questions[it].correctIndex }
                                val sc = c * 4 - w
                                val avgSec = if (validRange.isEmpty()) 0 else validRange.sumOf { session.questionTimeSeconds[it] ?: 0 } / validRange.size
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, color = color)
                                    Text("$sc/${validRange.size * 4} • +$c/-$w • ~${avgSec}s/Q", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                // Per-Question Time & Blunder Heatmap Grid
                item {
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("🔥 Per-Question Time & Accuracy Heatmap (Tap cell)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Green = Fast Correct • Amber = Slow (>60s) or Tukka • Red = Wrong (-1) • Grey = Skipped",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val chunked = questions.indices.chunked(9)
                            chunked.forEach { rowIndices ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    rowIndices.forEach { qIdx ->
                                        val sel = session.selectedAnswers[qIdx]
                                        val isRight = sel == questions[qIdx].correctIndex
                                        val sec = session.questionTimeSeconds[qIdx] ?: 0
                                        val cellColor = when {
                                            sel == null -> Color(0xFF475569)
                                            !isRight -> DinuCrimson
                                            sec > 60 || session.tukkaQuestions.contains(qIdx) -> ChemistryAmber
                                            else -> EmeraldRank
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(30.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(cellColor.copy(alpha = if (inspectedIdx == qIdx) 0.95f else 0.55f))
                                                .border(
                                                    width = if (inspectedIdx == qIdx) 1.5.dp else 0.dp,
                                                    color = Color.White,
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                                .clickable { inspectedIdx = qIdx },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "${qIdx + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White
                                            )
                                        }
                                    }
                                    repeat(9 - rowIndices.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }

                // Inspected Question Solution Card
                item {
                    val iq = questions[inspectedIdx]
                    val sel = session.selectedAnswers[inspectedIdx]
                    val sec = session.questionTimeSeconds[inspectedIdx] ?: 0
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "Inspect Q.${inspectedIdx + 1} (${iq.chapter}) • ${sec}s spent",
                                style = MaterialTheme.typography.titleSmall,
                                color = CyanSpark
                            )
                            Text(iq.hindiStem.ifBlank { iq.stem }, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Your answer: ${sel?.let { iq.options.getOrElse(it) { "-" } } ?: "Skipped"} | Correct: ${iq.options.getOrElse(iq.correctIndex) { "" }}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (sel == iq.correctIndex) EmeraldRank else DinuCrimson
                            )
                            Text(iq.explanation, style = MaterialTheme.typography.bodySmall)
                            if (iq.shortcutTrick.isNotBlank()) {
                                Text("⚡ ${iq.shortcutTrick}", style = MaterialTheme.typography.labelSmall, color = GoldShield)
                            }
                        }
                    }
                }
            }

            Button(onClick = onExit, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text("Finish & Save to Analytics")
            }
        }
    }

    if (showPaletteDialog) {
        AlertDialog(
            onDismissRequest = { showPaletteDialog = false },
            title = { Text("NTA Question Palette (${questions.size} Qs)") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val range = subjectSections[activeSubjectTab].second.filter { it < questions.size }
                    range.chunked(5).forEach { rowIds ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowIds.forEach { qIdx ->
                                val answered = session.selectedAnswers.containsKey(qIdx)
                                val review = markedForReview[qIdx] == true
                                val visited = session.visitedQuestions.contains(qIdx)
                                val bg = when {
                                    answered && review -> VioletAi
                                    answered -> EmeraldRank
                                    review -> GoldShield
                                    visited -> DinuCrimson.copy(alpha = 0.7f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(bg)
                                        .clickable {
                                            showPaletteDialog = false
                                            onJumpTo(qIdx)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${qIdx + 1}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                            repeat(5 - rowIds.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPaletteDialog = false }) { Text("Close") } }
        )
    }

    if (showSubmitConfirm) {
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("Submit NTA 180-Q CBT?") },
            text = {
                Text("Answered: $answeredCount / ${questions.size}. Marked for Review: $reviewCount. Submitting will record all attempts to Analytics & Mistake Notebook.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitConfirm = false
                        onSubmit()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank)
                ) { Text("Submit Final") }
            },
            dismissButton = { TextButton(onClick = { showSubmitConfirm = false }) { Text("Continue Test") } }
        )
    }
}

@Composable
fun PhysicalOmrScannerScreen(
    onAnalyzeOmrPhoto: (Bitmap, Int, (Result<Map<Int, Int>>) -> Unit) -> Unit,
    onCommitOmrToRoom: (String, NeetSubject, String, Map<Int, Int>, Map<Int, Int>) -> Unit,
    onBack: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val camPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
        if (!granted) onShowToast("Camera denied — you can still upload an OMR photo from Gallery.")
    }

    var questionCount by remember { mutableIntStateOf(20) }
    var selectedSubject by remember { mutableStateOf(NeetSubject.PHYSICS) }
    var testTitle by remember { mutableStateOf("Offline Mock Test OMR") }
    var chapterTitle by remember { mutableStateOf("Full Syllabus / Mix") }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    var cameraLiveActive by remember { mutableStateOf(false) }
    val imageCaptureRef = remember { mutableStateOf<ImageCapture?>(null) }

    val detectedAnswers = remember { mutableStateMapOf<Int, Int>() }
    val answerKey = remember(questionCount) {
        mutableStateMapOf<Int, Int>().apply {
            for (i in 0 until questionCount) put(i, i % 4)
        }
    }
    var answerKeyText by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
            capturedBitmap = bmp
            cameraLiveActive = false
            isScanning = true
            onAnalyzeOmrPhoto(bmp, questionCount) { res ->
                isScanning = false
                res.onSuccess { map ->
                    detectedAnswers.clear()
                    detectedAnswers.putAll(map)
                    onShowToast("✅ Detected ${map.size} OMR bubbles! Verify & commit score.")
                }.onFailure { err ->
                    onShowToast("OMR Vision parse issue: ${err.localizedMessage}. Tap bubbles manually below.")
                }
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
                    Text("📷 Physical OMR Camera Scanner", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "CameraX Live Scan + AI Bubble Grading + +4/-1 Analytics Sync",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldRank
                    )
                }
            }
        }

        // CameraX Live Preview / Captured OMR Sheet
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyanSpark.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (cameraLiveActive && hasCameraPermission) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black)
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    val previewView = PreviewView(ctx)
                                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                                    providerFuture.addListener({
                                        runCatching {
                                            val provider = providerFuture.get()
                                            val preview = Preview.Builder().build().also {
                                                it.surfaceProvider = previewView.surfaceProvider
                                            }
                                            val cap = ImageCapture.Builder().build()
                                            imageCaptureRef.value = cap
                                            provider.unbindAll()
                                            provider.bindToLifecycle(
                                                lifecycleOwner,
                                                CameraSelector.DEFAULT_BACK_CAMERA,
                                                preview,
                                                cap
                                            )
                                        }
                                    }, ContextCompat.getMainExecutor(ctx))
                                    previewView
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                            // Alignment framing overlay
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val pad = 24f
                                drawRect(
                                    color = Color(0xFF22D3EE),
                                    topLeft = Offset(pad, pad),
                                    size = androidx.compose.ui.geometry.Size(size.width - pad * 2, size.height - pad * 2),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val cap = imageCaptureRef.value ?: return@Button
                                    val outFile = File(context.cacheDir, "omr_cap_${System.currentTimeMillis()}.jpg")
                                    val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
                                    isScanning = true
                                    cap.takePicture(
                                        opts,
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageSavedCallback {
                                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                                val bmp = BitmapFactory.decodeFile(outFile.absolutePath)
                                                outFile.delete()
                                                if (bmp != null) {
                                                    capturedBitmap = bmp
                                                    cameraLiveActive = false
                                                    onAnalyzeOmrPhoto(bmp, questionCount) { res ->
                                                        isScanning = false
                                                        res.onSuccess { map ->
                                                            detectedAnswers.clear()
                                                            detectedAnswers.putAll(map)
                                                            onShowToast("✅ Scanned ${map.size} OMR responses!")
                                                        }.onFailure { err ->
                                                            onShowToast("AI OMR note: ${err.localizedMessage}")
                                                        }
                                                    }
                                                } else {
                                                    isScanning = false
                                                }
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                isScanning = false
                                                onShowToast("Capture failed: ${exception.message}")
                                            }
                                        }
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank),
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Capture & Grade")
                            }
                            OutlinedButton(
                                onClick = { cameraLiveActive = false },
                                modifier = Modifier.height(46.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close Camera")
                            }
                        }
                    } else {
                        if (capturedBitmap != null) {
                            Image(
                                bitmap = capturedBitmap!!.asImageBitmap(),
                                contentDescription = "Captured OMR",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    if (hasCameraPermission) cameraLiveActive = true
                                    else camPermLauncher.launch(Manifest.permission.CAMERA)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CobaltAccent),
                                modifier = Modifier.weight(1f).height(46.dp).testTag("omr_live_camera_btn")
                            ) {
                                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Live Camera")
                            }
                            OutlinedButton(
                                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.weight(1f).height(46.dp).testTag("omr_gallery_pick_btn")
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pick OMR Photo")
                            }
                        }
                    }

                    if (isScanning) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(Modifier.size(20.dp), color = EmeraldRank)
                            Text("AI reading filled OMR bubbles...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Question Count & Subject Config
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("OMR Configuration & Answer Key", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(10, 20, 45, 90, 180).forEach { cnt ->
                            FilterChip(
                                selected = questionCount == cnt,
                                onClick = { questionCount = cnt },
                                label = { Text("${cnt}Q") }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NeetSubject.entries.forEach { subj ->
                            FilterChip(
                                selected = selectedSubject == subj,
                                onClick = { selectedSubject = subj },
                                label = { Text(subj.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = testTitle,
                        onValueChange = { testTitle = it },
                        label = { Text("Mock Paper Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = answerKeyText,
                        onValueChange = { raw ->
                            answerKeyText = raw.uppercase().filter { it in "ABCD1234" }
                            answerKeyText.forEachIndexed { i, ch ->
                                if (i < questionCount) {
                                    val opt = when (ch) {
                                        'A', '1' -> 0
                                        'B', '2' -> 1
                                        'C', '3' -> 2
                                        'D', '4' -> 3
                                        else -> 0
                                    }
                                    answerKey[i] = opt
                                }
                            }
                        },
                        label = { Text("Paste Quick Answer Key (e.g. ABCDACBD...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Editable Scanned OMR Grid + Live Score Preview
        item {
            val previewCorrect = (0 until questionCount).count { detectedAnswers[it] != null && detectedAnswers[it] == answerKey[it] }
            val previewWrong = (0 until questionCount).count { detectedAnswers[it] != null && detectedAnswers[it] != answerKey[it] }
            val previewScore = previewCorrect * 4 - previewWrong

            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, EmeraldRank.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Verified OMR Sheet", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "$previewScore/${questionCount * 4} (+$previewCorrect / -$previewWrong)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldRank
                        )
                    }
                    Text(
                        "Tap left A/B/C/D for your marked bubble; right badge shows Answer Key (tap to cycle).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val visibleCount = questionCount.coerceAtMost(45)
                    for (qIdx in 0 until visibleCount) {
                        val picked = detectedAnswers[qIdx]
                        val keyOpt = answerKey[qIdx] ?: 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Q.${qIdx + 1}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(38.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("A", "B", "C", "D").forEachIndexed { optIdx, lbl ->
                                    val isSel = picked == optIdx
                                    val bubbleColor = when {
                                        isSel && optIdx == keyOpt -> EmeraldRank
                                        isSel -> DinuCrimson
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(bubbleColor)
                                            .clickable {
                                                if (picked == optIdx) detectedAnswers.remove(qIdx)
                                                else detectedAnswers[qIdx] = optIdx
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            lbl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = GoldShield.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { answerKey[qIdx] = (keyOpt + 1) % 4 }
                            ) {
                                Text(
                                    "Key: ${listOf("A", "B", "C", "D")[keyOpt]}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldShield,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onCommitOmrToRoom(
                                testTitle,
                                selectedSubject,
                                chapterTitle,
                                detectedAnswers.toMap(),
                                answerKey.toMap()
                            )
                        },
                        enabled = detectedAnswers.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("commit_scanned_omr_btn")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Commit OMR Score to Analytics")
                    }
                }
            }
        }
    }
}
