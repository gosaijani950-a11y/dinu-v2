package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.StarBorder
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.offset
import com.example.ui.theme.CyanSpark
import kotlin.math.roundToInt
import com.example.data.local.FsrsCardEntity
import com.example.data.local.MistakeNoteEntity
import com.example.data.local.SavedAiAnswerEntity
import com.example.data.local.StudyFolderEntity
import com.example.data.local.VaultEntryEntity
import com.example.data.model.MultiAngleExplanationState
import com.example.data.model.NeetQuestion
import com.example.data.model.NeetSubject
import com.example.data.model.QuizDeliveryMode
import com.example.data.model.QuizDisplayLayout
import com.example.data.model.QuizLanguage
import com.example.data.seed.NeetQuestionBank
import com.example.ui.components.UniversalVaultButton
import com.example.ui.theme.ChemistryAmber
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.VioletAi
import com.example.ui.viewmodel.QuizSessionState
import java.util.Locale

@Composable
fun QuizOmrScreen(
    session: QuizSessionState,
    savedQuestionIds: Set<String> = emptySet(),
    starredQuestionIds: Set<String> = emptySet(),
    privateVaultRefs: Set<String> = emptySet(),
    explainStates: Map<String, MultiAngleExplanationState> = emptyMap(),
    onSelectOption: (Int, Int) -> Unit,
    onToggleTukka: (Int) -> Unit,
    onJumpTo: (Int) -> Unit,
    onToggleOmr: () -> Unit,
    onRequestHint: (NeetQuestion) -> Unit,
    onTapAiExplainNextAngle: (NeetQuestion, Int) -> Unit = { _, _ -> },
    onToggleActiveRecallBlur: (String) -> Unit = {},
    onSaveExplanationToMistakeVault: (NeetQuestion, Int) -> Unit = { _, _ -> },
    onReportQuestion: (NeetQuestion) -> Unit,
    onSaveToVault: (NeetQuestion, String) -> Unit,
    onSaveQuestionToPrivateVault: (NeetQuestion) -> Unit = {},
    onToggleSaveQuestion: (NeetQuestion) -> Unit = { q -> onSaveToVault(q, "SAVED") },
    onToggleStarQuestion: (NeetQuestion) -> Unit = { q -> onSaveToVault(q, "STARRED") },
    onTriggerStealthPanic: () -> Unit = {},
    onSubmit: () -> Unit,
    onExit: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val questions = session.questions
    if (questions.isEmpty()) return
    val idx = session.currentIndex.coerceIn(0, questions.lastIndex)
    val q = questions[idx]
    val selected = session.selectedAnswers[idx]
    val switchCount = session.optionSwitchCounts[idx] ?: 0
    val isTukka = session.tukkaQuestions.contains(idx)
    val qTimeSec = session.questionTimeSeconds[idx] ?: 0
    val isInstantMode = session.config.deliveryMode == QuizDeliveryMode.INSTANT
    val isScrollLayout = session.config.displayLayout == QuizDisplayLayout.SCROLL

    // Detect OMR Row-Shift risk: skipped question immediately preceding an answered question
    val rowShiftSkipIdx = remember(session.selectedAnswers, questions.size) {
        (1 until questions.size).firstOrNull { i ->
            session.selectedAnswers[i] != null && session.selectedAnswers[i - 1] == null
        }?.minus(1)
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        // CBT Top Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(session.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                val timerText = if (session.timerTotalSeconds > 0) {
                    "⏳ ${session.timerRemainingSeconds / 60}m:${(session.timerRemainingSeconds % 60).toString().padStart(2, '0')} left"
                } else {
                    "⏱ ${session.elapsedSeconds / 60}m:${(session.elapsedSeconds % 60).toString().padStart(2, '0')}"
                }
                Text(
                    "Q ${idx + 1}/${questions.size} • ${q.subject.label} • $timerText (Q: ${qTimeSec}s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (qTimeSec > 60 && !session.isSubmitted) DinuCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onTriggerStealthPanic) {
                Icon(Icons.Filled.VisibilityOff, contentDescription = "Stealth Panic Switch", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = onToggleOmr) {
                Icon(Icons.Filled.GridView, contentDescription = "OMR Sheet", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (session.showOmrGrid) "Paper" else "OMR")
            }
        }

        // Strava-Style Personal Best Ghost Pace Banner
        if (session.ghostBestAccuracyPct != null && session.ghostBestSecPerQ != null) {
            val answeredCount = session.selectedAnswers.size.coerceAtLeast(1)
            val currentSecPerQ = session.elapsedSeconds / answeredCount
            val ahead = currentSecPerQ <= session.ghostBestSecPerQ
            Surface(
                color = (if (ahead) EmeraldRank else GoldShield).copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            ) {
                Text(
                    "👻 Ghost Pace: Target ${session.ghostBestAccuracyPct}% Acc @ ${session.ghostBestSecPerQ}s/Q • You: ${currentSecPerQ}s/Q (${if (ahead) "Ahead!" else "Push Pace"})",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (ahead) EmeraldRank else GoldShield,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        if (qTimeSec > 60 && !session.isSubmitted) {
            Surface(
                color = DinuCrimson.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            ) {
                Text(
                    "⚠️ Time-Burn Alert (${qTimeSec}s on this Q): Consider marking & moving ahead to avoid Rank Drop!",
                    style = MaterialTheme.typography.labelSmall,
                    color = DinuCrimson,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (session.showOmrGrid) {
            // Live OMR (+4/-1) Bubble Grid + Row-Shift Warning
            Text("Live NTA OMR Bubble Sheet (+4 / -1)", style = MaterialTheme.typography.titleSmall)
            if (rowShiftSkipIdx != null && !session.isSubmitted) {
                Surface(
                    color = GoldShield.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                ) {
                    Text(
                        "⚠️ OMR Row-Shift Warning: Q.${rowShiftSkipIdx + 1} is unbubbled right before Q.${rowShiftSkipIdx + 2}. Verify you haven't shifted bubbles down a row!",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = GoldShield,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(questions.indices.toList()) { qIdx ->
                    val ans = session.selectedAnswers[qIdx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { onJumpTo(qIdx) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (ans == null) "Q.${qIdx + 1} •" else "Q.${qIdx + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (ans == null) DinuCrimson else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.width(52.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf("A", "B", "C", "D").forEachIndexed { optIdx, letter ->
                                val filled = ans == optIdx
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (filled) MaterialTheme.colorScheme.primary else Color.Transparent)
                                        .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                        .clickable(enabled = !session.isSubmitted) { onSelectOption(qIdx, optIdx) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        letter,
                                        color = if (filled) Color.White else MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Post-Submit 4D Analytics & Chess.com Game Review Card
                if (session.isSubmitted) {
                    item {
                        var brilliant = 0
                        var best = 0
                        var inaccuracy = 0
                        var mistake = 0
                        var blunder = 0
                        var switchDamage = 0
                        var correctCnt = 0
                        var wrongCnt = 0

                        questions.forEachIndexed { qI, itemQ ->
                            val pick = session.selectedAnswers[qI]
                            val sw = session.optionSwitchCounts[qI] ?: 0
                            val t = session.questionTimeSeconds[qI] ?: 0
                            val tuk = session.tukkaQuestions.contains(qI)
                            if (pick != null) {
                                if (pick == itemQ.correctIndex) {
                                    correctCnt++
                                    if (t <= 30 && sw == 0 && !tuk) brilliant++
                                    else if (!tuk) best++
                                    else inaccuracy++
                                } else {
                                    wrongCnt++
                                    if (sw > 0) {
                                        blunder++
                                        switchDamage++
                                    } else {
                                        mistake++
                                    }
                                }
                            }
                        }
                        val score = if (session.config.negativeMarking) correctCnt * 4 - wrongCnt else correctCnt * 4
                        val maxScore = questions.size * 4
                        val tukkaPct = if (session.selectedAnswers.isEmpty()) 0 else (session.tukkaQuestions.size * 100) / session.selectedAnswers.size

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth().border(1.5.dp, GoldShield.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("♟️ Chess.com Game Review & 4D Report", style = MaterialTheme.typography.titleSmall, color = GoldShield)
                                    Text("$score / $maxScore", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = EmeraldRank)
                                }
                                Text(
                                    "!! Brilliant: $brilliant • Best: $best • ?! Inaccuracy: $inaccuracy • ? Mistake: $mistake • ?? Blunder: $blunder",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    "Option-Switch Losses: $switchDamage • Negative-Risk (Tukka): $tukkaPct% • +$correctCnt / -$wrongCnt",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (tukkaPct > 25 || switchDamage > 0) DinuCrimson else EmeraldRank
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, CyanSpark.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "🔥 Per-Question Time & Accuracy Heatmap (Tap to Jump)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = CyanSpark
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    questions.indices.forEach { qIdx ->
                                        val pick = session.selectedAnswers[qIdx]
                                        val t = session.questionTimeSeconds[qIdx] ?: 0
                                        val isOk = pick != null && pick == questions[qIdx].correctIndex
                                        val cellColor = when {
                                            pick == null -> GoldShield
                                            isOk && t <= 35 -> EmeraldRank
                                            isOk -> CobaltAccent
                                            else -> DinuCrimson
                                        }
                                        Surface(
                                            color = cellColor.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .border(1.dp, cellColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onJumpTo(qIdx) }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    "Q${qIdx + 1}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = cellColor
                                                )
                                                Text("${t}s", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val displayIndices = if (isScrollLayout) questions.indices.toList() else listOf(idx)
                items(displayIndices, key = { it }) { qIdx ->
                    val itemQ = questions[qIdx]
                    val itemSelected = session.selectedAnswers[qIdx]
                    val itemSw = session.optionSwitchCounts[qIdx] ?: 0
                    val itemTukka = session.tukkaQuestions.contains(qIdx)
                    val itemTime = session.questionTimeSeconds[qIdx] ?: 0
                    val revealFeedback = session.isSubmitted || (isInstantMode && itemSelected != null)
                    val displayStem = if (session.config.language == QuizLanguage.HINDI && itemQ.hindiStem.isNotBlank()) {
                        itemQ.hindiStem
                    } else {
                        itemQ.stem
                    }
                    val isSaved = savedQuestionIds.contains(itemQ.id)
                    val isStarred = starredQuestionIds.contains(itemQ.id)

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = if (itemTukka) GoldShield.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.clickable { onToggleTukka(qIdx) }
                                ) {
                                    Text(
                                        text = if (itemTukka) "Q.${qIdx + 1} • 🎲 Tukka" else "Q.${qIdx + 1} • 🎲 Tukka • Sw:$itemSw",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleStarQuestion(itemQ)
                                        },
                                        modifier = Modifier.testTag("star_question_button")
                                    ) {
                                        Icon(
                                            if (isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                            contentDescription = if (isStarred) "Starred Question" else "Star Question",
                                            tint = if (isStarred) GoldShield else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    GlowingSaveButton(
                                        isSaved = isSaved,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onToggleSaveQuestion(itemQ)
                                        }
                                    )
                                    UniversalVaultButton(
                                        isInVault = privateVaultRefs.contains("q_${itemQ.id}"),
                                        onClick = { onSaveQuestionToPrivateVault(itemQ) },
                                        testTag = "vault_btn_quiz_${itemQ.id}"
                                    )
                                    IconButton(
                                        onClick = { onReportQuestion(itemQ) },
                                        modifier = Modifier.testTag("report_question_button")
                                    ) {
                                        Icon(Icons.Filled.Flag, contentDescription = "Report Question", tint = DinuCrimson)
                                    }
                                }
                            }

                            Text(displayStem, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            Text("${itemQ.ncertRef} • ${itemQ.basis.label}", style = MaterialTheme.typography.labelSmall, color = CobaltAccent)

                            itemQ.options.forEachIndexed { optIdx, optText ->
                                val isPicked = itemSelected == optIdx
                                val isCorrectOpt = optIdx == itemQ.correctIndex
                                val borderColor = when {
                                    revealFeedback && isCorrectOpt -> EmeraldRank
                                    revealFeedback && isPicked && !isCorrectOpt -> DinuCrimson
                                    isPicked -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                }
                                val bgColor = when {
                                    revealFeedback && isCorrectOpt -> EmeraldRank.copy(alpha = 0.14f)
                                    revealFeedback && isPicked && !isCorrectOpt -> DinuCrimson.copy(alpha = 0.14f)
                                    isPicked -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else -> MaterialTheme.colorScheme.surface
                                }
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = bgColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !session.isSubmitted && !(isInstantMode && itemSelected != null)) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectOption(qIdx, optIdx)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${'A' + optIdx}.", style = MaterialTheme.typography.titleSmall, color = borderColor)
                                        Spacer(Modifier.width(10.dp))
                                        Text(optText, style = MaterialTheme.typography.bodyLarge)
                                    }
                                }
                            }

                            val hint = session.socraticHints[itemQ.id]
                            if (!revealFeedback) {
                                OutlinedButton(
                                    onClick = { onRequestHint(itemQ) },
                                    enabled = !session.isHintLoading,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = GoldShield, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (session.isHintLoading) "DINU AI thinking..." else "Unlock AI Socratic Hint")
                                }
                                if (hint != null) {
                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = GoldShield.copy(alpha = 0.12f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("💡 $hint", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                                    }
                                }
                            } else {
                                val riskLabel = when {
                                    itemTukka || itemSw >= 2 -> "High-Risk Tukka"
                                    itemTime > 45 || itemSw == 1 -> "Calculated 50-50"
                                    else -> "Sure Shot"
                                }
                                val isAnswerCorrect = itemSelected == itemQ.correctIndex
                                val correctOptionLetter = ('A' + itemQ.correctIndex.coerceIn(0, 3)).toString()
                                val explainState = explainStates[itemQ.id]
                                val blurActive = explainState?.activeRecallBlurEnabled == true

                                fun maskForActiveRecall(text: String): String {
                                    if (!blurActive) return text
                                    return text
                                        .replace(Regex("π\\s*=\\s*[^,\\s।]+"), "[░░ सूत्र Tap to Reveal ░░]")
                                        .replace(Regex("\\b(CRT|nRT|NCERT)\\b"), "[░░ $1 ░░]")
                                }

                                val shortText = explainState?.shortExplanation?.takeIf { it.isNotBlank() }
                                    ?: itemQ.shortExplanation.ifBlank {
                                        itemQ.explanation.lines().filter { it.isNotBlank() }.take(2).joinToString(" ")
                                    }.ifBlank {
                                        "NCERT (${itemQ.chapter}) के मूल सूत्र के अनुसार विकल्प $correctOptionLetter (${itemQ.options.getOrElse(itemQ.correctIndex) { "" }}) पूर्णतः सही है।"
                                    }

                                val nextAngleLabel = when {
                                    explainState == null || !explainState.hasLoadedDeepLevel2 -> "✨ AI Explain"
                                    else -> "✨ AI Explain → Angle #${explainState.currentAngleNumber + 1}"
                                }

                                // Universal 3-Stage Multi-Angle AI Explain Card (Matches 1796041723725_ac73f1ed.png)
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1424)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            1.4.dp,
                                            GoldShield.copy(alpha = 0.65f),
                                            RoundedCornerShape(16.dp)
                                        )
                                        .testTag("quiz_multi_angle_explain_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        // Top Row: ✓ Correct / ✕ Wrong + Source Badge on Left, ✨ AI Explain Button on Right
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (isAnswerCorrect) {
                                                        "✓ Correct (+4 • $riskLabel)"
                                                    } else {
                                                        "✕ Wrong • Correct Option: $correctOptionLetter"
                                                    },
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = if (isAnswerCorrect) EmeraldRank else DinuCrimson
                                                )
                                                Text(
                                                    text = "Source: ${itemQ.sourceBadge} • ${itemQ.ncertRef}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF94A3B8)
                                                )
                                            }

                                            // Top-right Glowing Purple Pill Button: ✨ AI Explain / Explain Again
                                            Surface(
                                                color = Color(0xFF6D28D9),
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier
                                                    .border(1.2.dp, Color(0xFFC084FC), RoundedCornerShape(50))
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable(enabled = explainState?.isLoadingDeepOrAngle != true) {
                                                        onTapAiExplainNextAngle(itemQ, itemSelected ?: itemQ.correctIndex)
                                                    }
                                                    .testTag("quiz_ai_explain_button")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    if (explainState?.isLoadingDeepOrAngle == true) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(13.dp),
                                                            strokeWidth = 2.dp,
                                                            color = Color.White
                                                        )
                                                    } else {
                                                        Icon(
                                                            Icons.Filled.AutoAwesome,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = if (explainState?.isLoadingDeepOrAngle == true) "Thinking..." else nextAngleLabel,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }

                                        // STAGE 1: Instant Auto 2-Line Crisp Short Explanation
                                        if (explainState?.isLoadingShort == true) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp,
                                                    color = GoldShield
                                                )
                                                Text(
                                                    text = "Instant 2-line Hindi explanation तैयार हो रही है...",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = GoldShield
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = maskForActiveRecall(shortText),
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                color = Color(0xFFF8FAFC)
                                            )
                                        }

                                        if (itemQ.shortcutTrick.isNotBlank() && explainState?.hasLoadedDeepLevel2 != true) {
                                            Text(
                                                text = "⚡ Shortcut: ${maskForActiveRecall(itemQ.shortcutTrick)}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = EmeraldRank
                                            )
                                        }

                                        // STAGE 2: Tap 1 on ✨ AI Explain -> Deep Structured Explanation (Level 2)
                                        if (explainState?.hasLoadedDeepLevel2 == true) {
                                            Surface(
                                                color = Color(0xFF151C32),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .border(1.dp, Color(0xFF6366F1).copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                                ) {
                                                    Text(
                                                        text = "Angle #1 • AI Deeper Explanation & Memory Trick",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = Color(0xFFA5B4FC)
                                                    )
                                                    Text(
                                                        text = "• छात्र की गलती (ट्रैप): ${maskForActiveRecall(explainState.deepTrapAnalysis)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color(0xFFFCA5A5)
                                                    )
                                                    Text(
                                                        text = "• NCERT का मूल नियम: ${maskForActiveRecall(explainState.deepNcertRule)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color(0xFFE2E8F0)
                                                    )
                                                    Text(
                                                        text = "• याद रखने की सुपर-ईज़ी ट्रिक: ${maskForActiveRecall(explainState.deepMemoryTrick)}",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                        color = EmeraldRank
                                                    )
                                                }
                                            }
                                        }

                                        // STAGE 3: Tap 2, 3, 4+ -> Completely Different Pedagogical Angles (Never Repeats)
                                        explainState?.extraAngles?.forEach { angleEntry ->
                                            Surface(
                                                color = Color(0xFF19132E),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .border(1.dp, Color(0xFFA855F7).copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Text(
                                                        text = "✨ ${angleEntry.angleTitle}",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = Color(0xFFD8B4FE)
                                                    )
                                                    Text(
                                                        text = maskForActiveRecall(angleEntry.explanationHindi),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color(0xFFF8FAFC)
                                                    )
                                                }
                                            }
                                        }

                                        // Bottom CTA Bar: Full-Width Purple Angle #2 / #3 Button + Active Recall Blur + Save to Mistake Vault
                                        Button(
                                            onClick = {
                                                onTapAiExplainNextAngle(itemQ, itemSelected ?: itemQ.correctIndex)
                                            },
                                            enabled = explainState?.isLoadingDeepOrAngle != true,
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF7C3AED),
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(42.dp)
                                                .testTag("quiz_explain_again_angle_button")
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (explainState == null || !explainState.hasLoadedDeepLevel2) {
                                                    "AI Explain → Deep NCERT + Trap + Trick"
                                                } else {
                                                    "AI Explain → Angle #${explainState.currentAngleNumber + 1} / #${explainState.currentAngleNumber + 2}"
                                                },
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                color = if (blurActive) GoldShield.copy(alpha = 0.22f) else Color(0xFF192236),
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier
                                                    .border(
                                                        1.dp,
                                                        if (blurActive) GoldShield else Color(0xFF334155),
                                                        RoundedCornerShape(50)
                                                    )
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable { onToggleActiveRecallBlur(itemQ.id) }
                                                    .testTag("active_recall_blur_toggle")
                                            ) {
                                                Text(
                                                    text = if (blurActive) "⚙️ Active Recall Blur: ON" else "⚙️ Active Recall Blur",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = GoldShield,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }

                                            Surface(
                                                color = Color(0xFF17253B),
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier
                                                    .border(1.dp, CyanSpark.copy(alpha = 0.6f), RoundedCornerShape(50))
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable {
                                                        onSaveExplanationToMistakeVault(itemQ, itemSelected ?: itemQ.correctIndex)
                                                    }
                                                    .testTag("save_to_mistake_vault_button")
                                            ) {
                                                Text(
                                                    text = "📒 Save to Mistake Vault",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = CyanSpark,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!isScrollLayout) {
                OutlinedButton(
                    onClick = { if (idx > 0) onJumpTo(idx - 1) },
                    enabled = idx > 0,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Prev") }
            }

            if (!session.isSubmitted) {
                Button(
                    onClick = onSubmit,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("submit_quiz_button")
                ) { Text("Submit") }
            } else {
                Button(
                    onClick = onExit,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Finish") }
            }

            if (!isScrollLayout) {
                OutlinedButton(
                    onClick = { if (idx < questions.lastIndex) onJumpTo(idx + 1) },
                    enabled = idx < questions.lastIndex,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Next") }
            }
        }
    }
}

@Composable
private fun GlowingSaveButton(
    isSaved: Boolean,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "save_glow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050),
            repeatMode = RepeatMode.Reverse
        ),
        label = "save_glow_alpha"
    )

    Box(
        modifier = Modifier
            .then(
                if (isSaved) {
                    Modifier.drawBehind {
                        val r = (size.maxDimension * 0.75f).coerceAtLeast(1f)
                        if (size.maxDimension > 0f) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        CyanSpark.copy(alpha = glowAlpha * 0.72f),
                                        CobaltAccent.copy(alpha = glowAlpha * 0.35f),
                                        Color.Transparent
                                    ),
                                    radius = r
                                ),
                                radius = r
                            )
                        }
                    }
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(50))
            .background(
                if (isSaved) CyanSpark.copy(alpha = 0.24f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            )
            .border(
                width = if (isSaved) 1.5.dp else 1.dp,
                color = if (isSaved) CyanSpark else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("save_question_button"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = if (isSaved) "Saved Question" else "Save Question",
                tint = if (isSaved) CyanSpark else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (isSaved) "Saved" else "Save",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSaved) FontWeight.ExtraBold else FontWeight.Medium
                ),
                color = if (isSaved) CyanSpark else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun FsrsRecallScreen(
    cards: List<FsrsCardEntity>,
    privateVaultRefs: Set<String> = emptySet(),
    onSaveToPrivateVault: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onRateCard: (FsrsCardEntity, Int) -> Unit
) {
    var idx by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val haptics = LocalHapticFeedback.current

    if (cards.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("All FSRS cards reviewed!")
        }
        return
    }
    val card = cards[idx % cards.size]
    val decayPct = (100 - (card.reps * 12)).coerceIn(20, 95)

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("SM-2 / FSRS Active Recall & Tinder Swipe Deck", style = MaterialTheme.typography.titleLarge)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Decay Risk: $decayPct%", style = MaterialTheme.typography.labelMedium, color = GoldShield)
            LinearProgressIndicator(progress = { decayPct / 100f }, modifier = Modifier.weight(1f))
        }
        Text(
            "Swipe → Mastered • Swipe ← Review 3d • Swipe ↑ Mistake Vault",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
                .border(
                    1.5.dp,
                    when {
                        dragX > 90f -> EmeraldRank
                        dragX < -90f -> GoldShield
                        dragY < -90f -> DinuCrimson
                        else -> VioletAi.copy(alpha = 0.5f)
                    },
                    RoundedCornerShape(22.dp)
                )
                .pointerInput(card.id) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragX += dragAmount.x
                            dragY += dragAmount.y
                        },
                        onDragEnd = {
                            when {
                                dragX > 140f -> {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onRateCard(card, 4)
                                    flipped = false
                                    idx++
                                }
                                dragX < -140f -> {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRateCard(card, 2)
                                    flipped = false
                                    idx++
                                }
                                dragY < -140f -> {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onRateCard(card, 1)
                                    flipped = false
                                    idx++
                                }
                            }
                            dragX = 0f
                            dragY = 0f
                        },
                        onDragCancel = {
                            dragX = 0f
                            dragY = 0f
                        }
                    )
                }
                .clickable { flipped = !flipped }
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(22.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = VioletAi.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                        Text(
                            "${card.subject} • ${card.ncertPage}",
                            style = MaterialTheme.typography.labelSmall,
                            color = VioletAi,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    UniversalVaultButton(
                        isInVault = privateVaultRefs.contains("fsrs_${card.id}"),
                        onClick = {
                            onSaveToPrivateVault(
                                "Note",
                                "fsrs_${card.id}",
                                "${card.subject} • ${card.ncertPage}",
                                card.frontPrompt,
                                card.backAnswer,
                                "FSRS, ${card.subject}"
                            )
                        },
                        testTag = "vault_btn_fsrs_${card.id}"
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = if (!flipped) card.frontPrompt else card.backAnswer,
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = if (!flipped) "Tap card to reveal NCERT answer" else "Stability: ${"%.1f".format(card.stabilityDays)} days • Reps: ${card.reps}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1 to "Again", 2 to "Hard", 3 to "Good", 4 to "Easy").forEach { (r, label) ->
                Button(
                    onClick = {
                        onRateCard(card, r)
                        flipped = false
                        idx++
                    },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text(label) }
            }
        }
    }
}

@Composable
fun MistakeNotebookScreen(
    mistakes: List<MistakeNoteEntity>,
    privateVaultRefs: Set<String> = emptySet(),
    onSaveToPrivateVault: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onResolve: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Smart Mistake Notebook (3 / 7 / 21-Day Auto-Revision)", style = MaterialTheme.typography.titleLarge)
            Text(
                "Wrong answers from CBT/OMR drills are automatically captured here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (mistakes.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Zero unmastered mistakes right now! Take a Rapid Mock Drill to test your trap accuracy.", modifier = Modifier.padding(16.dp))
                }
            }
        } else {
            items(mistakes, key = { it.questionId }) { m ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().border(1.dp, DinuCrimson.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${m.subject} • ${m.chapter} • Day-${m.nextReviewDay} Cycle", style = MaterialTheme.typography.labelSmall, color = DinuCrimson)
                        Text(m.questionStem, style = MaterialTheme.typography.titleSmall)
                        Text("Your pick: ${m.selectedOption}", style = MaterialTheme.typography.bodySmall, color = DinuCrimson)
                        Text("Correct: ${m.correctOption}", style = MaterialTheme.typography.bodySmall, color = EmeraldRank)
                        Text("${m.ncertRef}: ${m.explanation}", style = MaterialTheme.typography.bodySmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { onResolve(m.questionId) }) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldRank, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Mark Mastered")
                            }
                            UniversalVaultButton(
                                isInVault = privateVaultRefs.contains("q_${m.questionId}"),
                                onClick = {
                                    onSaveToPrivateVault(
                                        "Quiz",
                                        "q_${m.questionId}",
                                        "${m.subject} • ${m.chapter}",
                                        m.questionStem,
                                        "Correct: ${m.correctOption}\n${m.ncertRef}: ${m.explanation}",
                                        "Mistake Notebook, ${m.subject}"
                                    )
                                },
                                testTag = "vault_btn_mistake_${m.questionId}"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NcertDecoderScreen(
    privateVaultRefs: Set<String> = emptySet(),
    onSaveToPrivateVault: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> }
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("NCERT Line-by-Line Trap Decoder", style = MaterialTheme.typography.titleLarge)
        }
        items(NeetQuestionBank.ncertDecoderLines) { (ref, line, trap) ->
            val refId = "ncert_${ref.hashCode()}"
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().border(1.dp, GoldShield.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(ref, style = MaterialTheme.typography.labelMedium, color = CobaltAccent, modifier = Modifier.weight(1f))
                        UniversalVaultButton(
                            isInVault = privateVaultRefs.contains(refId),
                            onClick = {
                                onSaveToPrivateVault("Note", refId, ref, line, "⚠️ $trap", "NCERT Decoder")
                            },
                            testTag = "vault_btn_$refId"
                        )
                    }
                    Text(line, style = MaterialTheme.typography.bodyLarge)
                    Surface(color = GoldShield.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                        Text("⚠️ $trap", style = MaterialTheme.typography.labelSmall, color = GoldShield, modifier = Modifier.padding(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun OrganicLabScreen(
    privateVaultRefs: Set<String> = emptySet(),
    onSaveToPrivateVault: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> }
) {
    var idx by remember { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf<Int?>(null) }
    val node = NeetQuestionBank.organicChains[idx % NeetQuestionBank.organicChains.size]
    val refId = "org_${node.title.hashCode()}"

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("🧪 Organic Reaction Chain-Builder", style = MaterialTheme.typography.titleLarge)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth().border(1.dp, ChemistryAmber.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(node.title, style = MaterialTheme.typography.titleMedium, color = ChemistryAmber, modifier = Modifier.weight(1f))
                    UniversalVaultButton(
                        isInVault = privateVaultRefs.contains(refId),
                        onClick = {
                            onSaveToPrivateVault(
                                "Note",
                                refId,
                                node.title,
                                "${node.startCompound} ──[${node.reagentOptions.getOrElse(node.correctReagentIndex) { "?" }}]──▶ ${node.productCompound}",
                                node.mechanismNote,
                                "Organic Lab, Chemistry"
                            )
                        },
                        testTag = "vault_btn_organic"
                    )
                }
                Text("${node.startCompound}  ───[ ? ]──▶  ${node.productCompound}", style = MaterialTheme.typography.titleSmall)
                node.reagentOptions.forEachIndexed { rIdx, opt ->
                    val ok = picked != null && rIdx == node.correctReagentIndex
                    val bad = picked == rIdx && rIdx != node.correctReagentIndex
                    OutlinedButton(
                        onClick = { picked = rIdx },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = opt + if (ok) " ✓" else if (bad) " ✗" else "",
                            color = when {
                                ok -> EmeraldRank
                                bad -> DinuCrimson
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
                if (picked != null) {
                    Text(node.mechanismNote, style = MaterialTheme.typography.bodySmall, color = EmeraldRank)
                }
            }
        }
        Button(onClick = { picked = null; idx++ }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text("Next Reaction Chain")
        }
    }
}

@Composable
fun ConceptWebScreen() {
    var selectedNode by remember { mutableStateOf("ATP & Bioenergetics") }
    val nodes = listOf(
        "ATP & Bioenergetics" to "Links Physics Thermodynamics (ΔG = ΔH - TΔS), Chemistry Electrochemistry (E° = -ΔG/nF), and Botany Cellular Respiration (38 ATP)!",
        "Optics & Human Eye" to "Links Physics Lens Maker (1/f) with Zoology Photoreceptors (Rods/Cones, Rhodopsin + Vitamin A)!",
        "Nernst & Action Potential" to "Links Chemistry Nernst Equation (0.059/n log Q) with Zoology Axonal Resting Potential (-70 mV)!",
        "Nuclear & Radiocarbon" to "Links Physics First-Order Decay (N = N₀e^-λt) with Chemistry Chemical Kinetics & Botany Fossil Dating!"
    )

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("🕸️ Cross-Chapter Concept Web", style = MaterialTheme.typography.titleLarge)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF0B1120))
                .border(1.dp, CobaltAccent.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val targets = listOf(
                    Offset(size.width * 0.2f, size.height * 0.25f),
                    Offset(size.width * 0.8f, size.height * 0.25f),
                    Offset(size.width * 0.2f, size.height * 0.75f),
                    Offset(size.width * 0.8f, size.height * 0.75f)
                )
                targets.forEach { pt ->
                    drawLine(CobaltAccent.copy(alpha = 0.55f), center, pt, strokeWidth = 4f)
                    drawCircle(EmeraldRank, radius = 16f, center = pt)
                }
                drawCircle(GoldShield, radius = 24f, center = center)
            }
            Text("NEET 720 CORE", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.Center))
        }
        nodes.forEach { (title, desc) ->
            FilterChip(selected = selectedNode == title, onClick = { selectedNode = title }, label = { Text(title) })
            if (selectedNode == title) {
                Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(desc, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                }
            }
        }
    }
}

@Composable
fun VoiceRevisionScreen(cards: List<FsrsCardEntity>) {
    val context = LocalContext.current
    var idx by remember { mutableIntStateOf(0) }
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.US
                ttsReady = true
            }
        }
        engine
    }
    DisposableEffect(Unit) {
        onDispose { tts.stop(); tts.shutdown() }
    }

    val card = cards.getOrNull(idx % cards.size.coerceAtLeast(1))
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("🎙️ Voice Walking Revision & 3-Min Podcast", style = MaterialTheme.typography.titleLarge)
        if (card != null) {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${card.subject} • ${card.ncertPage}", style = MaterialTheme.typography.labelMedium, color = EmeraldRank)
                    Text(card.frontPrompt, style = MaterialTheme.typography.titleMedium)
                    Text(card.backAnswer, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (ttsReady) {
                            tts.speak("${card.frontPrompt}. Answer: ${card.backAnswer}", TextToSpeech.QUEUE_FLUSH, null, "dinu_rev")
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.VolumeUp, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Speak Aloud")
                }
                OutlinedButton(
                    onClick = { tts.stop(); idx++ },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Next Card") }
            }
        }
    }
}

@Composable
fun SnapToCloneScreen(
    isLoading: Boolean,
    onGenerateFromImage: (String, Int, Bitmap?, String) -> Unit
) {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var extraPrompt by remember { mutableStateOf("Focus on tricky NTA NCERT concepts") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("📷 Snap-to-Clone (AI Question Cloner)", style = MaterialTheme.typography.titleLarge)
        Text("Pick a photo of any textbook or sheet question — Gemini generates 5 fresh Ultra-Advanced Hindi Medium NEET clones!", style = MaterialTheme.typography.bodySmall)

        Button(
            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Filled.CameraAlt, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Pick Question Photo (Zero-Permission)")
        }

        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = "Picked question",
                modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(14.dp))
            )
        }

        OutlinedTextField(
            value = extraPrompt,
            onValueChange = { extraPrompt = it },
            label = { Text("Custom Instructions / Chapter") },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = { onGenerateFromImage(extraPrompt, 5, bitmap, "Snap-to-Clone 5 MCQs") },
            enabled = !isLoading && bitmap != null,
            colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            if (isLoading) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White)
            else Text("Generate 5 Hindi NEET Clone MCQs")
        }
    }
}

@Composable
fun VideoDocQuizScreen(
    isLoading: Boolean,
    onGenerateFromText: (String, Int, Bitmap?, String, ByteArray?, String?) -> Unit,
    onSummarizeMedia: (String, Bitmap?, ByteArray?, String?, String) -> Unit = { _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    var urlOrNotes by remember { mutableStateOf("") }
    var count by remember { mutableIntStateOf(5) }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachmentBytes by remember { mutableStateOf<ByteArray?>(null) }
    var attachmentMime by remember { mutableStateOf<String?>(null) }
    var mediaLabel by remember { mutableStateOf("TEXT") }
    var attachmentLabel by remember { mutableStateOf<String?>(null) }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
            attachedBitmap = null
            attachmentBytes = bytes.take(12_000_000).toByteArray()
            attachmentMime = context.contentResolver.getType(uri) ?: "application/pdf"
            mediaLabel = "PDF"
            attachmentLabel = "Document / PDF attached (${bytes.size / 1024} KB)"
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            attachmentBytes = null
            attachmentMime = null
            mediaLabel = "PHOTO"
            attachmentLabel = "Question / Page Photo attached"
            attachedBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
            attachedBitmap = null
            attachmentBytes = bytes.take(12_000_000).toByteArray()
            attachmentMime = context.contentResolver.getType(uri) ?: "video/mp4"
            mediaLabel = "VIDEO"
            attachmentLabel = "Video attached (${bytes.size / 1024} KB)"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("🎬 Video & Doc AI Quiz Studio", style = MaterialTheme.typography.titleLarge)
        Text(
            "Upload PDF/Docs, Photos, or Videos — or paste a YouTube lecture link — to generate Ultra-Advanced Hindi Medium NEET MCQs, key concept summaries & NTA trap alerts.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Upload Controls: PDF / Doc, Photo, Video
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { docPicker.launch(arrayOf("application/pdf", "text/plain", "text/markdown", "text/*")) },
                modifier = Modifier.height(48.dp).testTag("upload_doc_button")
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = "Upload PDF or Doc", tint = DinuCrimson, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Upload PDF / Doc")
            }
            OutlinedButton(
                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.height(48.dp).testTag("upload_photo_button")
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Upload Photo", tint = CobaltAccent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Upload Photo")
            }
            OutlinedButton(
                onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                modifier = Modifier.height(48.dp).testTag("upload_video_button")
            ) {
                Icon(Icons.Filled.Videocam, contentDescription = "Upload Video", tint = VioletAi, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Upload Video")
            }
        }

        if (attachmentLabel != null) {
            Surface(color = CobaltAccent.copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("📎 $attachmentLabel", style = MaterialTheme.typography.labelSmall, color = CobaltAccent)
                    TextButton(onClick = {
                        attachedBitmap = null
                        attachmentBytes = null
                        attachmentMime = null
                        attachmentLabel = null
                        mediaLabel = "TEXT"
                    }) { Text("Clear") }
                }
            }
        }

        if (attachedBitmap != null) {
            Image(
                bitmap = attachedBitmap!!.asImageBitmap(),
                contentDescription = "Uploaded study photo",
                modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(14.dp))
            )
        }

        OutlinedTextField(
            value = urlOrNotes,
            onValueChange = { urlOrNotes = it },
            label = { Text("YouTube URL / Chapter Name / Study Notes") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 10, 15).forEach { c ->
                FilterChip(selected = count == c, onClick = { count = c }, label = { Text("$c Qs") })
            }
        }

        val resolvedPrompt = urlOrNotes.ifBlank {
            if (attachedBitmap != null || attachmentBytes != null) {
                "Analyze the uploaded study file/media and focus on NTA NEET 2027 traps & multi-concept questions."
            } else {
                "Molecular Basis of Inheritance & Thermodynamics High-Yield NEET 2027"
            }
        }

        Button(
            onClick = {
                onGenerateFromText(
                    resolvedPrompt,
                    count,
                    attachedBitmap,
                    "AI Studio Drill ($count Qs)",
                    attachmentBytes,
                    attachmentMime
                )
            },
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(containerColor = CobaltAccent),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("generate_video_doc_quiz_button")
        ) {
            if (isLoading) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White)
            else {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Generate Hindi NEET Quiz ($count Qs)")
            }
        }

        OutlinedButton(
            onClick = {
                onSummarizeMedia(
                    resolvedPrompt,
                    attachedBitmap,
                    attachmentBytes,
                    attachmentMime,
                    mediaLabel
                )
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("summarize_video_doc_button")
        ) {
            Icon(Icons.Filled.Psychology, contentDescription = null, tint = VioletAi)
            Spacer(Modifier.width(6.dp))
            Text("Generate Key Summary & NTA Traps")
        }
    }
}

@Composable
fun StudyLibraryScreen(
    category: String,
    subjectFilter: NeetSubject?,
    privateVaultRefs: Set<String> = emptySet(),
    onSaveToVault: (String, String, String) -> Unit,
    onSaveToPrivateVault: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onPracticeSubject: (NeetSubject) -> Unit
) {
    val itemsList = NeetQuestionBank.studyLibraryItems.filter {
        (category == "ALL" || it.category == category) && (subjectFilter == null || it.subject == subjectFilter)
    }.ifEmpty { NeetQuestionBank.studyLibraryItems }
    var blurMode by remember { mutableStateOf(false) }
    var revealedKeys by remember { mutableStateOf(setOf<String>()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Study Library • $category", style = MaterialTheme.typography.titleLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Blur Recall", style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(6.dp))
                    Switch(checked = blurMode, onCheckedChange = { blurMode = it; revealedKeys = emptySet() })
                }
            }
        }
        items(itemsList, key = { it.id }) { item ->
            val srcType = when (item.category.uppercase()) {
                "PYQS" -> "PYQ"
                "MODULES" -> "Module"
                else -> "Note"
            }
            val refId = "lib_${item.id}"
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().border(1.dp, CobaltAccent.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${item.subject.label} • ${item.ncertRef}", style = MaterialTheme.typography.labelSmall, color = CobaltAccent, modifier = Modifier.weight(1f))
                        UniversalVaultButton(
                            isInVault = privateVaultRefs.contains(refId),
                            onClick = {
                                val fullContent = buildString {
                                    append(item.summary)
                                    if (item.bulletPoints.isNotEmpty()) {
                                        append("\n\n")
                                        item.bulletPoints.forEach { append("• $it\n") }
                                    }
                                }.trim()
                                onSaveToPrivateVault(
                                    srcType,
                                    refId,
                                    item.title,
                                    fullContent,
                                    item.ncertRef,
                                    "${item.subject.label}, ${item.category}"
                                )
                            },
                            testTag = "vault_btn_lib_${item.id}"
                        )
                    }
                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                    Text(item.summary, style = MaterialTheme.typography.bodySmall)
                    item.bulletPoints.forEachIndexed { bIdx, bp ->
                        val key = "${item.id}_$bIdx"
                        val masked = blurMode && !revealedKeys.contains(key)
                        Surface(
                            color = if (masked) VioletAi.copy(alpha = 0.16f) else Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = masked) { revealedKeys = revealedKeys + key }
                        ) {
                            Text(
                                text = if (masked) "• [Hidden Key Fact — Tap to Reveal & Grade]" else "• $bp",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (masked) VioletAi else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(if (masked) 6.dp else 0.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onSaveToVault("SAVED", item.title, item.summary) }) {
                            Text("Save Offline")
                        }
                        Button(onClick = { onPracticeSubject(item.subject) }) {
                            Text("Practice ${item.subject.label}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProVaultScreen(
    folders: List<StudyFolderEntity>,
    entries: List<VaultEntryEntity>,
    savedAiAnswers: List<SavedAiAnswerEntity>,
    onCreateFolder: (String) -> Unit,
    onAddCustomEntry: (String, String, String, String) -> Unit = { _, _, _, _ -> }
) {
    var folderName by remember { mutableStateOf("") }
    var customType by remember { mutableStateOf("NOTE") }
    var customTitle by remember { mutableStateOf("") }
    var customContent by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("👑 Personal Study Vault (100% Phone Offline)", style = MaterialTheme.typography.titleLarge)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("New Custom Folder") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { onCreateFolder(folderName); folderName = "" }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Folder")
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Personal Backlink Note / YouTube Lecture", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("NOTE", "YOUTUBE", "SPECIAL").forEach { t ->
                            FilterChip(selected = customType == t, onClick = { customType = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        label = { Text("Title / Chapter Backlink") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customContent,
                        onValueChange = { customContent = it },
                        label = { Text("Shortcut Trick / YouTube URL / Key Formula") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (customTitle.isNotBlank() && customContent.isNotBlank()) {
                                val targetFolder = folders.firstOrNull()?.id ?: "folder_default"
                                onAddCustomEntry(targetFolder, customType, customTitle, customContent)
                                customTitle = ""
                                customContent = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save to Local Vault") }
                }
            }
        }

        item {
            Text("Folders (${folders.size})", style = MaterialTheme.typography.titleSmall)
        }
        items(folders, key = { it.id }) { f ->
            Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text("📁 ${f.name}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(12.dp))
            }
        }

        item {
            Text("Starred, Saved & Backlink Items (${entries.size})", style = MaterialTheme.typography.titleSmall)
        }
        items(entries, key = { it.id }) { e ->
            Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${e.itemType} • ${e.title}", style = MaterialTheme.typography.labelLarge, color = GoldShield)
                    Text(e.content, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            Text("Saved DINU AI Solutions (${savedAiAnswers.size} • Zero Server Storage)", style = MaterialTheme.typography.titleSmall)
        }
        items(savedAiAnswers, key = { it.id }) { ans ->
            Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Q: ${ans.prompt}", style = MaterialTheme.typography.labelLarge, color = VioletAi)
                    Text(ans.answer, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun TrapHunterLauncherScreen(
    isLoadingAi: Boolean,
    onStartTrapDrill: (com.example.data.model.NeetSubject?, Int) -> Unit,
    onGenerateAiTraps: (com.example.data.model.NeetSubject?, Int) -> Unit,
    onOpenNcertDecoder: () -> Unit,
    onOpenMistakeNotebook: () -> Unit
) {
    var selectedSubject by remember { mutableStateOf<com.example.data.model.NeetSubject?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("🎯 NCERT Trap Hunter Engine", style = MaterialTheme.typography.titleLarge, color = DinuCrimson)
        Text(
            "Target Assertion-Reason, Incorrect-Statement, Except/Not-True, and NCERT Footnote traps across Physics, Chemistry, Botany & Zoology.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DinuCrimson.copy(alpha = 0.12f)),
            modifier = Modifier.fillMaxWidth().border(1.dp, DinuCrimson.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select Trap Target Subject", style = MaterialTheme.typography.titleSmall, color = GoldShield)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedSubject == null,
                        onClick = { selectedSubject = null },
                        label = { Text("All NEET") }
                    )
                    com.example.data.model.NeetSubject.entries.forEach { subj ->
                        FilterChip(
                            selected = selectedSubject == subj,
                            onClick = { selectedSubject = subj },
                            label = { Text(subj.label) }
                        )
                    }
                }
                Button(
                    onClick = { onStartTrapDrill(selectedSubject, 20) },
                    colors = ButtonDefaults.buttonColors(containerColor = DinuCrimson),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Launch NCERT Trap Hunter (20 Qs)", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onStartTrapDrill(selectedSubject, 10) },
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("10 Qs Rapid Trap Sprint")
                }
                Button(
                    onClick = { onGenerateAiTraps(selectedSubject, 15) },
                    enabled = !isLoadingAi,
                    colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (isLoadingAi) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI Generate 15 Fresh Hindi Traps")
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onOpenNcertDecoder, modifier = Modifier.weight(1f).height(46.dp)) {
                Text("NCERT Decoder")
            }
            OutlinedButton(onClick = onOpenMistakeNotebook, modifier = Modifier.weight(1f).height(46.dp)) {
                Text("Mistake Notebook")
            }
        }
    }
}

