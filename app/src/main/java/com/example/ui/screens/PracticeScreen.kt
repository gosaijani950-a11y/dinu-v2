package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomChapterEntity
import com.example.data.model.MasteryLevel
import com.example.data.model.NeetSubject
import com.example.data.model.QuestionBasis
import com.example.data.model.QuizDeliveryMode
import com.example.data.model.QuizDifficulty
import com.example.data.model.QuizDisplayLayout
import com.example.data.model.QuizLanguage
import com.example.data.model.QuizSetupConfig
import com.example.data.model.QuizSourceMode
import com.example.data.model.SubScreen
import com.example.data.seed.NeetQuestionBank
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
fun PracticeScreen(
    isAdmin: Boolean = false,
    isGeneratingAiQuiz: Boolean = false,
    mistakeCount: Int,
    fsrsDueCount: Int,
    extraBankQuestionsCount: Int = 0,
    customChapters: List<CustomChapterEntity> = emptyList(),
    onNavigateHome: () -> Unit = {},
    onNavigateBack: () -> Unit = {},
    onAddCustomChapter: (NeetSubject, String) -> Unit = { _, _ -> },
    onStartConfiguredQuiz: (QuizSetupConfig) -> Unit,
    onGenerateFromQuizSetup: (
        config: QuizSetupConfig,
        extractedUploadText: String,
        attachedImage: Bitmap?,
        attachmentBytes: ByteArray?,
        attachmentMimeType: String?,
        publishToGlobalBank: Boolean,
        startAttemptImmediately: Boolean
    ) -> Unit = { cfg, _, _, _, _, _, _ -> onStartConfiguredQuiz(cfg) },
    onStartLevelQuiz: (MasteryLevel) -> Unit,
    onOpenSubScreen: (SubScreen) -> Unit,
    onOpenLiveOmr: () -> Unit
) {
    val context = LocalContext.current
    var config by remember { mutableStateOf(QuizSetupConfig()) }
    var chapterSearchQuery by remember { mutableStateOf("") }
    var customCountInput by remember { mutableStateOf("180") }
    var useCustomCount by remember { mutableStateOf(false) }
    var customTimerInput by remember { mutableStateOf("45") }
    var useCustomTimer by remember { mutableStateOf(false) }
    var advancedExpanded by remember { mutableStateOf(false) }

    // Admin "+ Add" Custom Chapter Modal
    var showAddChapterModal by remember { mutableStateOf(false) }
    var newChapterSubject by remember { mutableStateOf(NeetSubject.PHYSICS) }
    var newChapterName by remember { mutableStateOf("") }

    // Inline Upload Dropzone State (when Source = Upload)
    var uploadedFileName by remember { mutableStateOf("") }
    var uploadedPages by remember { mutableIntStateOf(0) }
    var uploadedScans by remember { mutableIntStateOf(0) }
    var uploadedExtractText by remember { mutableStateOf("") }
    var uploadedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var uploadedBytes by remember { mutableStateOf<ByteArray?>(null) }
    var uploadedMime by remember { mutableStateOf<String?>(null) }

    val inlineUploadLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            var pages = 0
            var scans = 0
            val names = mutableListOf<String>()
            val sb = StringBuilder()
            var firstBmp: Bitmap? = null
            var firstBytes: ByteArray? = null
            var firstMime: String? = null

            uris.forEach { uri ->
                val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                var fName = "Uploaded_File.pdf"
                runCatching {
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) {
                            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) fName = c.getString(idx) ?: fName
                        }
                    }
                }
                names.add(fName)
                when {
                    mime.contains("pdf", true) || fName.endsWith(".pdf", true) -> {
                        var pCount = 1
                        runCatching {
                            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                                PdfRenderer(pfd).use { r ->
                                    pCount = r.pageCount.coerceAtLeast(1)
                                    if (r.pageCount > 0 && firstBmp == null) {
                                        r.openPage(0).use { page ->
                                            val bmp = Bitmap.createBitmap(
                                                page.width.coerceIn(300, 1080),
                                                page.height.coerceIn(400, 1440),
                                                Bitmap.Config.ARGB_8888
                                            )
                                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                            firstBmp = bmp
                                        }
                                    }
                                }
                            }
                        }
                        pages += pCount
                        scans += 1
                        if (firstBytes == null) {
                            runCatching {
                                val b = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                if (b != null && b.size <= 8_000_000) {
                                    firstBytes = b
                                    firstMime = "application/pdf"
                                }
                            }
                        }
                        sb.appendLine("PDF: $fName ($pCount pages)")
                    }
                    mime.startsWith("image/", true) -> {
                        pages += 1
                        scans += 1
                        if (firstBmp == null) {
                            runCatching {
                                firstBmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                                } else {
                                    @Suppress("DEPRECATION")
                                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                                }
                            }
                        }
                        sb.appendLine("Image Scan: $fName")
                    }
                    else -> {
                        pages += 1
                        runCatching {
                            val txt = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                            if (txt.isNotBlank()) sb.appendLine(txt.take(6000))
                        }
                    }
                }
            }
            uploadedFileName = if (names.size == 1) names.first() else "${names.first()} (+${names.size - 1} files)"
            uploadedPages = pages.coerceAtLeast(1)
            uploadedScans = scans.coerceAtLeast(1)
            uploadedExtractText = sb.toString().trim()
            uploadedBitmap = firstBmp
            uploadedBytes = firstBytes
            uploadedMime = firstMime
        }
    }

    val allAvailableChaptersWithSubject: List<Pair<NeetSubject, String>> = remember(config.subject, customChapters) {
        val subjects = if (config.subject == null) NeetSubject.entries else listOf(config.subject!!)
        subjects.flatMap { subj ->
            val base = NeetQuestionBank.chaptersBySubject[subj].orEmpty()
            val extra = customChapters.filter { it.subject.equals(subj.name, ignoreCase = true) }.map { it.chapterName }
            (base + extra).distinct().map { ch -> subj to ch }
        }
    }

    val filteredChapterPairs = remember(allAvailableChaptersWithSubject, chapterSearchQuery) {
        val q = chapterSearchQuery.trim()
        if (q.isBlank()) allAvailableChaptersWithSubject
        else allAvailableChaptersWithSubject.filter { (subj, ch) ->
            ch.contains(q, ignoreCase = true) || subj.label.contains(q, ignoreCase = true)
        }
    }

    val totalBankReadyCount = remember(extraBankQuestionsCount, customChapters) {
        NeetQuestionBank.totalSeededBankReadyCount + extraBankQuestionsCount + (customChapters.size * 20)
    }

    val selectedScopeBankCount = remember(config.selectedChapters, allAvailableChaptersWithSubject, extraBankQuestionsCount) {
        if (config.selectedChapters.isEmpty()) {
            allAvailableChaptersWithSubject.sumOf { (_, ch) -> NeetQuestionBank.estimatedBankCountForChapter(ch) } + extraBankQuestionsCount
        } else {
            config.selectedChapters.sumOf { ch -> NeetQuestionBank.estimatedBankCountForChapter(ch) }
        }
    }

    val timerSummaryLabel = if (config.timerMinutes <= 0) "Off" else "${config.timerMinutes}m"
    val patternsCount = config.selectedPatterns.size.coerceAtLeast(1)
    val scoringSummary = if (config.negativeMarking) "+4/-1" else "Standard"
    val langSummary = if (config.language == QuizLanguage.HINDI) "Hindi" else "Bilingual"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Open AI Quiz & Publishing Studio Banner + Admin AI Upload & Modules Studio Banner
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = VioletAi.copy(alpha = 0.12f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.2.dp, VioletAi.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenSubScreen(SubScreen.AI_QUIZ_STUDIO) }
                        .testTag("practice_open_ai_studio_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = VioletAi, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "AI Quiz & Publishing Studio",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = if (isAdmin) "Admin Cloud Sync • Generate & Publish to All Students" else "100% Local Vault Sync • Pure Hindi NEET 2027 MCQs",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isAdmin) GoldShield else EmeraldRank
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onOpenSubScreen(SubScreen.AI_QUIZ_STUDIO) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(40.dp).testTag("practice_open_ai_studio_button")
                        ) {
                            Text("Open AI Studio", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (isAdmin) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = GoldShield.copy(alpha = 0.12f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.2.dp, GoldShield.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenSubScreen(SubScreen.AI_UPLOAD_STUDIO) }
                            .testTag("practice_open_upload_studio_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "👑 AI Upload & Modules Studio (Admin Only)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = GoldShield
                                )
                                Text(
                                    text = "Drop PDFs & Scans • 1-Click Real MCQs, Hindi Notes, 1-Page Sheet & Exceptions",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { onOpenSubScreen(SubScreen.AI_UPLOAD_STUDIO) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GoldShield, contentColor = Color.Black),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(40.dp)
                            ) {
                                Text("Upload Studio", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }

        // 1. NEET 2027 Ultra-Advanced Prep Suite (4 Smart Mode Tabs)
        item {
            Text(
                text = "NEET 2027 Ultra-Advanced Prep Suite",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrepModeCard("NTA 180-Q CBT", "Full 3h Exam Mock", Icons.Filled.Timer, DinuCrimson) {
                    onOpenSubScreen(SubScreen.NTA_180_CBT)
                }
                PrepModeCard("OMR Cam Scanner", "Scan Physical Sheet", Icons.Filled.DocumentScanner, GoldShield) {
                    onOpenSubScreen(SubScreen.OMR_SCANNER)
                }
                PrepModeCard("720 Predictor", "AIR & What-If Sim", Icons.Filled.TrendingUp, EmeraldRank) {
                    onOpenSubScreen(SubScreen.SCORE_TRAJECTORY)
                }
                PrepModeCard("Error DNA & Voice", "AI Socratic Mentor", Icons.Filled.Psychology, VioletAi) {
                    onOpenSubScreen(SubScreen.AI_MENTOR_HUB)
                }
                PrepModeCard("Phy/Chem Sim Lab", "Live Canvas Physics", Icons.Filled.Science, CyanSpark) {
                    onOpenSubScreen(SubScreen.PHYSICS_CHEM_SIM)
                }
                PrepModeCard("Video & Doc Quiz", "YouTube / PDF AI", Icons.Filled.OndemandVideo, CobaltAccent) {
                    onOpenSubScreen(SubScreen.VIDEO_DOC_QUIZ)
                }
                PrepModeCard("NCERT Trap Hunter", "Assertion & Except", Icons.Filled.Warning, DinuCrimson) {
                    onOpenSubScreen(SubScreen.TRAP_HUNTER)
                }
                PrepModeCard("FSRS Active Recall", "$fsrsDueCount Due Cards", Icons.Filled.Psychology, VioletAi) {
                    onOpenSubScreen(SubScreen.FSRS_RECALL)
                }
                PrepModeCard("Live OMR (+4/-1)", "4D CBT Simulator", Icons.Filled.GridView, EmeraldRank) {
                    onOpenLiveOmr()
                }
            }
        }

        // 2. ULTRA-PRO QUIZ SETUP ENGINE (Exact V1 Power + V2 Enhancements)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1) Top Header: ← Home & ← Back, Title Quiz Setup (NEET 2027 NCERT • All chapters), live bank counter
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = onNavigateHome,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp).testTag("quiz_setup_home_btn")
                            ) {
                                Icon(Icons.Filled.Home, contentDescription = "Home", modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("← Home", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = onNavigateBack,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp).testTag("quiz_setup_back_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("← Back", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Surface(
                            color = EmeraldRank.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "$totalBankReadyCount ready in Bank",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldRank,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Quiz Setup",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "NEET 2027 NCERT • ${if (config.selectedChapters.isEmpty()) "All chapters (${allAvailableChaptersWithSubject.size})" else "${config.selectedChapters.size} chapter(s) selected"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Subject Tabs: All, Physics, Chemistry, Botany, Zoology + Admin "+ Add" button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = config.subject == null,
                            onClick = {
                                config = config.copy(
                                    subject = null,
                                    chapter = "All ${NeetQuestionBank.all102Chapters.size + customChapters.size} Chapters",
                                    selectedChapters = emptyList()
                                )
                            },
                            label = { Text("All") }
                        )
                        NeetSubject.entries.forEach { subj ->
                            FilterChip(
                                selected = config.subject == subj,
                                onClick = {
                                    config = config.copy(
                                        subject = subj,
                                        chapter = "All ${subj.label} Chapters",
                                        selectedChapters = emptyList()
                                    )
                                },
                                label = { Text(subj.label) }
                            )
                        }
                        if (isAdmin) {
                            OutlinedButton(
                                onClick = {
                                    newChapterSubject = config.subject ?: NeetSubject.PHYSICS
                                    showAddChapterModal = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp).testTag("admin_add_chapter_btn")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = GoldShield, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+ Add", style = MaterialTheme.typography.labelSmall, color = GoldShield)
                            }
                        }
                    }

                    // 2) Chapter Multi-Selector (Chapters (All 119), search box, All & Clear buttons, scrollable checklist)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CobaltAccent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (config.selectedChapters.isEmpty()) {
                                        "Chapters (All ${allAvailableChaptersWithSubject.size})"
                                    } else {
                                        "Chapters (${config.selectedChapters.size} / ${allAvailableChaptersWithSubject.size} Selected)"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CobaltAccent
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val allNames = allAvailableChaptersWithSubject.map { it.second }
                                            config = config.copy(
                                                selectedChapters = allNames,
                                                chapter = "All ${allNames.size} Chapters"
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp).testTag("chapters_select_all_btn")
                                    ) {
                                        Text("All", style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            config = config.copy(
                                                selectedChapters = emptyList(),
                                                chapter = "All ${allAvailableChaptersWithSubject.size} Chapters"
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp).testTag("chapters_clear_btn")
                                    ) {
                                        Text("Clear", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = chapterSearchQuery,
                                onValueChange = { chapterSearchQuery = it },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                label = { Text("Search chapters...") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("chapter_102_selector_button")
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 210.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                filteredChapterPairs.forEach { (subj, chapterName) ->
                                    val isChecked = config.selectedChapters.isEmpty() || config.selectedChapters.contains(chapterName)
                                    val qCount = NeetQuestionBank.estimatedBankCountForChapter(chapterName)
                                    val subjColor = when (subj) {
                                        NeetSubject.PHYSICS -> PhysicsBlue
                                        NeetSubject.CHEMISTRY -> ChemistryAmber
                                        NeetSubject.BOTANY -> BiologyEmerald
                                        NeetSubject.ZOOLOGY -> VioletAi
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                val currentSet = config.selectedChapters.toMutableList()
                                                if (currentSet.contains(chapterName)) {
                                                    currentSet.remove(chapterName)
                                                } else {
                                                    currentSet.add(chapterName)
                                                }
                                                val summaryLabel = when {
                                                    currentSet.isEmpty() -> "All ${allAvailableChaptersWithSubject.size} Chapters"
                                                    currentSet.size == 1 -> currentSet.first()
                                                    else -> "${currentSet.size} Chapters Selected"
                                                }
                                                config = config.copy(
                                                    selectedChapters = currentSet,
                                                    chapter = summaryLabel
                                                )
                                            }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = if (isChecked) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                                contentDescription = null,
                                                tint = if (isChecked) CobaltAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Surface(
                                                color = subjColor.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = subj.label.take(3).uppercase(),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = subjColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = chapterName,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "$qCount Q",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = EmeraldRank
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3) 3-Mode Source Selector: Bank [count] | AI Gen | Upload
                    Text("Source", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = config.sourceMode == QuizSourceMode.BANK,
                            onClick = { config = config.copy(sourceMode = QuizSourceMode.BANK) },
                            label = { Text("Bank $selectedScopeBankCount") },
                            modifier = Modifier.testTag("source_mode_bank")
                        )
                        FilterChip(
                            selected = config.sourceMode == QuizSourceMode.AI_GEN,
                            onClick = { config = config.copy(sourceMode = QuizSourceMode.AI_GEN) },
                            label = { Text("✨ AI Gen") },
                            modifier = Modifier.testTag("source_mode_ai_gen")
                        )
                        FilterChip(
                            selected = config.sourceMode == QuizSourceMode.UPLOAD,
                            onClick = { config = config.copy(sourceMode = QuizSourceMode.UPLOAD) },
                            label = { Text("📄 Upload") },
                            modifier = Modifier.testTag("source_mode_upload")
                        )
                    }

                    // Inline Upload File Dropzone when Source = Upload
                    AnimatedVisibility(visible = config.sourceMode == QuizSourceMode.UPLOAD) {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = VioletAi.copy(alpha = 0.10f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, VioletAi.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = VioletAi, modifier = Modifier.size(28.dp))
                                Text(
                                    text = "Drop PDF, textbook scans, or notes",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Button(
                                    onClick = {
                                        inlineUploadLauncher.launch(arrayOf("application/pdf", "image/*", "text/plain"))
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("quiz_setup_choose_files_btn")
                                ) {
                                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Choose Files")
                                }
                                if (uploadedFileName.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "✅ Ready: $uploadedFileName • $uploadedPages page(s) • $uploadedScans scan(s)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = EmeraldRank,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                uploadedFileName = ""
                                                uploadedPages = 0
                                                uploadedScans = 0
                                                uploadedExtractText = ""
                                                uploadedBitmap = null
                                                uploadedBytes = null
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = "Remove file", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4) Full Granular Quiz Controls: Count, Difficulty, Basis/Focus, Timer, Mode
                    // Count: 20 / 40 / 60 / 100 / 500 / Custom
                    Text("Count", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(20, 40, 60, 100, 500).forEach { cnt ->
                            FilterChip(
                                selected = !useCustomCount && config.count == cnt,
                                onClick = {
                                    useCustomCount = false
                                    config = config.copy(count = cnt)
                                },
                                label = { Text("$cnt") }
                            )
                        }
                        FilterChip(
                            selected = useCustomCount,
                            onClick = {
                                useCustomCount = true
                                val parsed = customCountInput.toIntOrNull()?.coerceIn(1, 500) ?: 180
                                config = config.copy(count = parsed)
                            },
                            label = { Text("Custom") }
                        )
                    }
                    if (useCustomCount) {
                        OutlinedTextField(
                            value = customCountInput,
                            onValueChange = { raw ->
                                customCountInput = raw.filter { it.isDigit() }.take(3)
                                val parsed = customCountInput.toIntOrNull()?.coerceIn(1, 500) ?: 20
                                config = config.copy(count = parsed)
                            },
                            label = { Text("Custom Questions (1–500)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Difficulty: Easy / Med / Hard / Adv / Ultra / Mix
                    Text("Difficulty", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuizDifficulty.entries.forEach { diff ->
                            FilterChip(
                                selected = config.difficulty == diff,
                                onClick = { config = config.copy(difficulty = diff) },
                                label = { Text(diff.label) }
                            )
                        }
                    }

                    // Basis / Focus: All Basis, NCERT Line-by-Line, Concept Basis, Assertion-Reason, Statement I & II, Multi-Statement, Numerical & Trap
                    Text("Basis / Focus", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuestionBasis.entries.forEach { basis ->
                            FilterChip(
                                selected = config.basis == basis,
                                onClick = { config = config.copy(basis = basis) },
                                label = { Text(basis.label) }
                            )
                        }
                    }

                    // Timer: 15m / 30m / 60m / Off / Custom [min]
                    Text("Timer", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(15 to "15m", 30 to "30m", 60 to "60m", 0 to "Off").forEach { (mins, label) ->
                            FilterChip(
                                selected = !useCustomTimer && config.timerMinutes == mins,
                                onClick = {
                                    useCustomTimer = false
                                    config = config.copy(timerMinutes = mins)
                                },
                                label = { Text(label) }
                            )
                        }
                        FilterChip(
                            selected = useCustomTimer,
                            onClick = {
                                useCustomTimer = true
                                val parsed = customTimerInput.toIntOrNull()?.coerceIn(1, 240) ?: 45
                                config = config.copy(timerMinutes = parsed)
                            },
                            label = { Text("Custom") }
                        )
                    }
                    if (useCustomTimer) {
                        OutlinedTextField(
                            value = customTimerInput,
                            onValueChange = { raw ->
                                customTimerInput = raw.filter { it.isDigit() }.take(3)
                                val parsed = customTimerInput.toIntOrNull()?.coerceIn(1, 240) ?: 30
                                config = config.copy(timerMinutes = parsed)
                            },
                            label = { Text("Custom Timer [min]") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Mode: Instant vs Exam AND Scroll vs 1-Q
                    Text("Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuizDeliveryMode.entries.forEach { dm ->
                            FilterChip(
                                selected = config.deliveryMode == dm,
                                onClick = { config = config.copy(deliveryMode = dm) },
                                label = { Text(dm.label) }
                            )
                        }
                        QuizDisplayLayout.entries.forEach { dl ->
                            FilterChip(
                                selected = config.displayLayout == dl,
                                onClick = { config = config.copy(displayLayout = dl) },
                                label = { Text(dl.label) }
                            )
                        }
                    }

                    // 5) Expandable Advanced: NEET Patterns, +4/-1 Marking & Language Panel
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, VioletAi.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { advancedExpanded = !advancedExpanded }
                                    .testTag("quiz_setup_advanced_toggle"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Advanced: NEET Patterns, +4/-1 Marking & Language",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        color = VioletAi.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = "$patternsCount patterns • $scoringSummary • $langSummary",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = VioletAi,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = if (advancedExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = "Toggle Advanced"
                                    )
                                }
                            }

                            AnimatedVisibility(visible = advancedExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    // Patterns multi-select pills
                                    Text(
                                        "Patterns (Multi-Select)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf("NCERT Line", "Exception", "Assertion-Reason", "Statement I & II", "Numerical", "Diagram").forEach { pat ->
                                            val isSelected = config.selectedPatterns.contains(pat)
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    val next = config.selectedPatterns.toMutableSet()
                                                    if (!next.add(pat) && next.size > 1) {
                                                        next.remove(pat)
                                                    }
                                                    config = config.copy(selectedPatterns = next)
                                                },
                                                label = { Text(pat) }
                                            )
                                        }
                                    }

                                    // Scoring: NEET +4/-1 vs Standard
                                    Text(
                                        "Scoring",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = config.negativeMarking,
                                            onClick = { config = config.copy(negativeMarking = true, neetPattern = true) },
                                            label = { Text("NEET +4/-1") }
                                        )
                                        FilterChip(
                                            selected = !config.negativeMarking,
                                            onClick = { config = config.copy(negativeMarking = false, neetPattern = false) },
                                            label = { Text("Standard (+4 / 0)") }
                                        )
                                    }

                                    // Language: Hindi Only (default) vs Bilingual (Hindi + English)
                                    Text(
                                        "Language",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = config.language == QuizLanguage.HINDI,
                                            onClick = { config = config.copy(language = QuizLanguage.HINDI) },
                                            label = { Text("Hindi Only (Pure Hindi Medium)") }
                                        )
                                        FilterChip(
                                            selected = config.language != QuizLanguage.HINDI,
                                            onClick = { config = config.copy(language = QuizLanguage.ENGLISH) },
                                            label = { Text("Bilingual (Hindi + English)") }
                                        )
                                    }

                                    // V2 Pro Toggles: Show Ghost Pace, Live OMR Bubble Grid, Shuffle Options
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("👻 Show Ghost Pace (Personal Best)", style = MaterialTheme.typography.bodySmall)
                                        Switch(
                                            checked = config.showGhostPace,
                                            onCheckedChange = { config = config.copy(showGhostPace = it) }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("🫧 Live OMR Bubble Grid", style = MaterialTheme.typography.bodySmall)
                                        Switch(
                                            checked = config.liveOmrBubbleGrid,
                                            onCheckedChange = { config = config.copy(liveOmrBubbleGrid = it) }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("🔀 Shuffle Options", style = MaterialTheme.typography.bodySmall)
                                        Switch(
                                            checked = config.shuffleOptions,
                                            onCheckedChange = { config = config.copy(shuffleOptions = it) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isGeneratingAiQuiz) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp, color = VioletAi)
                            Text(
                                "DINU AI 3.8 is generating ${config.count} Pure Hindi NEET 2027 MCQs...",
                                style = MaterialTheme.typography.labelMedium,
                                color = VioletAi
                            )
                        }
                    }

                    // 6) Smart Dual Primary CTA (Student vs Admin)
                    val isAiOrUpload = config.sourceMode == QuizSourceMode.AI_GEN || config.sourceMode == QuizSourceMode.UPLOAD
                    val primaryCtaLabel = if (isAiOrUpload) {
                        "✨ Generate & Start — ${config.count} Qs • $timerSummaryLabel • ${config.difficulty.label}"
                    } else {
                        "⚡ Start Quiz — ${config.count} Qs • $timerSummaryLabel • ${config.difficulty.label}"
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isAiOrUpload) {
                                    onGenerateFromQuizSetup(
                                        config,
                                        uploadedExtractText,
                                        uploadedBitmap,
                                        uploadedBytes,
                                        uploadedMime,
                                        false,
                                        true
                                    )
                                } else {
                                    onStartConfiguredQuiz(config)
                                }
                            },
                            enabled = !isGeneratingAiQuiz,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isAiOrUpload) VioletAi else CobaltAccent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("start_instant_drill_button")
                        ) {
                            Text(
                                text = primaryCtaLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = { onOpenSubScreen(SubScreen.SNAP_TO_CLONE) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("snap_to_clone_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = "Snap to Clone", modifier = Modifier.size(18.dp))
                        }
                    }

                    // Additional Admin-Only Cloud Publish Buttons when Source = AI Gen or Upload
                    if (isAdmin && isAiOrUpload) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onGenerateFromQuizSetup(
                                        config,
                                        uploadedExtractText,
                                        uploadedBitmap,
                                        uploadedBytes,
                                        uploadedMime,
                                        true,
                                        false
                                    )
                                },
                                enabled = !isGeneratingAiQuiz,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GoldShield, contentColor = Color.Black),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("admin_generate_publish_bank_btn")
                            ) {
                                Text(
                                    "☁️ Generate & Publish to Bank",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = {
                                    onGenerateFromQuizSetup(
                                        config,
                                        uploadedExtractText,
                                        uploadedBitmap,
                                        uploadedBytes,
                                        uploadedMime,
                                        true,
                                        true
                                    )
                                },
                                enabled = !isGeneratingAiQuiz,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("admin_publish_and_attempt_both_btn")
                            ) {
                                Text(
                                    "🚀 Publish & Attempt Both",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. 4-Level Chapter Mastery Vault (Noob -> 720/720)
        item {
            Text(
                text = "4-Level Chapter Mastery Vault (Noob → 720/720)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MasteryLevel.entries.forEach { lvl ->
                    val count = NeetQuestionBank.questions.count { it.level == lvl }
                    val accent = when (lvl) {
                        MasteryLevel.FOUNDATION -> PhysicsBlue
                        MasteryLevel.PYQ -> ChemistryAmber
                        MasteryLevel.RANK_BOOSTER -> BiologyEmerald
                        MasteryLevel.TRAP_ALERT -> DinuCrimson
                    }
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onStartLevelQuiz(lvl) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lvl.label, style = MaterialTheme.typography.titleSmall, color = accent)
                                Text(
                                    "$count Curated High-Yield MCQs • +4/-1 NTA Marking",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(color = accent.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                                Text(
                                    "PRACTICE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Smart Mistake Notebook & NCERT Line-by-Line Decoder
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ToolFeatureCard(
                    title = "Mistake Notebook",
                    subtitle = "$mistakeCount errors • 3/7/21d",
                    icon = Icons.Filled.ErrorOutline,
                    accent = DinuCrimson,
                    modifier = Modifier.weight(1f)
                ) { onOpenSubScreen(SubScreen.MISTAKE_NOTEBOOK) }

                ToolFeatureCard(
                    title = "NCERT Decoder",
                    subtitle = "Line-by-Line Traps",
                    icon = Icons.Filled.MenuBook,
                    accent = GoldShield,
                    modifier = Modifier.weight(1f)
                ) { onOpenSubScreen(SubScreen.NCERT_DECODER) }
            }
        }

        // 5. Interactive Cognitive Labs
        item {
            Text(
                text = "Interactive Cognitive Labs",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToolFeatureCard(
                    title = "Organic Chain",
                    subtitle = "Reagent Lab",
                    icon = Icons.Filled.Science,
                    accent = ChemistryAmber,
                    modifier = Modifier.weight(1f)
                ) { onOpenSubScreen(SubScreen.ORGANIC_LAB) }

                ToolFeatureCard(
                    title = "Concept Web",
                    subtitle = "Cross-Chapter",
                    icon = Icons.Filled.Hub,
                    accent = CobaltAccent,
                    modifier = Modifier.weight(1f)
                ) { onOpenSubScreen(SubScreen.CONCEPT_WEB) }

                ToolFeatureCard(
                    title = "Voice Walk",
                    subtitle = "TTS Audio Rev",
                    icon = Icons.Filled.RecordVoiceOver,
                    accent = EmeraldRank,
                    modifier = Modifier.weight(1f)
                ) { onOpenSubScreen(SubScreen.VOICE_REVISION) }
            }
            Spacer(Modifier.height(8.dp))
            ToolFeatureCard(
                title = "3D/SVG Visual Lab • Weak-Link Mapper & Parent Report",
                subtitle = "Ray Optics Simulator, Root Gaps, 20-20-20 Eye Guard & Mentor Share Card",
                icon = Icons.Filled.Tune,
                accent = VioletAi,
                modifier = Modifier.fillMaxWidth()
            ) { onOpenSubScreen(SubScreen.VISUAL_LAB) }
        }
    }

    // Admin "+ Add" Custom Chapter Modal
    if (showAddChapterModal && isAdmin) {
        AlertDialog(
            onDismissRequest = { showAddChapterModal = false },
            title = { Text("👑 Add Custom Chapter / Topic (Admin)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NeetSubject.entries.forEach { subj ->
                            FilterChip(
                                selected = newChapterSubject == subj,
                                onClick = { newChapterSubject = subj },
                                label = { Text(subj.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newChapterName,
                        onValueChange = { newChapterName = it },
                        label = { Text("Chapter / Topic Name (English)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newChapterName.isNotBlank()) {
                        onAddCustomChapter(newChapterSubject, newChapterName)
                        newChapterName = ""
                        showAddChapterModal = false
                    }
                }) {
                    Text("+ Add Chapter")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddChapterModal = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PrepModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .width(152.dp)
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun ToolFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
