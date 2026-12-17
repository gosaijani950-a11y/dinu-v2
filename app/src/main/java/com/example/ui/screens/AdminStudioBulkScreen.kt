package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DocOnlyOutputToggles
import com.example.data.model.NeetQuestion
import com.example.data.model.NeetSubject
import com.example.data.model.PolishDiffPreview
import com.example.data.model.PolishOptions
import com.example.data.model.PublishedBatchInfo
import com.example.data.model.StrictDocGeneratedPackage
import com.example.data.model.UploadPipelineMode
import com.example.data.model.UploadTargetCategory
import java.text.NumberFormat
import java.util.Locale

private val StudioBgTop = Color(0xFF060913)
private val StudioBgMid = Color(0xFF090D18)
private val StudioBgBottom = Color(0xFF070B14)
private val StudioCardDark = Color(0xFF0F1626)
private val StudioCardInner = Color(0xFF131C30)
private val StudioGold = Color(0xFFF59E0B)
private val StudioGoldBright = Color(0xFFFBBF24)
private val StudioPurple = Color(0xFF7C3AED)
private val StudioPurpleBright = Color(0xFFA855F7)
private val StudioEmerald = Color(0xFF10B981)
private val StudioEmeraldBright = Color(0xFF34D399)
private val StudioCyan = Color(0xFF06B6D4)
private val StudioCyanBright = Color(0xFF22D3EE)
private val StudioCrimson = Color(0xFFEF4444)
private val StudioTextPrimary = Color(0xFFF8FAFC)
private val StudioTextMuted = Color(0xFF94A3B8)

private fun formatIndianMcqCount(count: Int): String {
    if (count < 1000) return count.toString()
    val s = count.toString()
    val last3 = s.takeLast(3)
    val rest = s.dropLast(3)
    val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
    return "$groupedRest,$last3"
}

@Composable
fun AdminStudioBulkScreen(
    totalMcqCount: Int,
    previewQuestions: List<NeetQuestion>,
    strictDocPackage: StrictDocGeneratedPackage?,
    polishDiffPreview: PolishDiffPreview?,
    publishedBatches: List<PublishedBatchInfo>,
    isGeneratingOrWorking: Boolean,
    isPolishRunning: Boolean,
    isPublishing: Boolean,
    regeneratingQuestionIndex: Int?,
    isQuestionHashUnique: (NeetQuestion) -> Boolean,
    onParseVerbatimToPreview: (rawText: String, subject: NeetSubject, chapter: String) -> Unit,
    onGenerateStrictDocPackage: (
        sourceDocName: String,
        rawDocText: String,
        subject: NeetSubject,
        chapter: String,
        toggles: DocOnlyOutputToggles,
        questionCount: Int,
        duplicateShieldOn: Boolean,
        attachedImage: Bitmap?,
        attachmentBytes: ByteArray?,
        attachmentMimeType: String?
    ) -> Unit,
    onRequestAiPolishDiff: (
        rawText: String,
        subject: NeetSubject,
        chapter: String,
        options: PolishOptions
    ) -> Unit,
    onApplyAiPolish: () -> Unit,
    onDiscardAiPolish: (rawText: String, subject: NeetSubject, chapter: String) -> Unit,
    onEditInspectedQuestion: (index: Int, updated: NeetQuestion) -> Unit,
    onRegenerateInspectedQuestion: (index: Int, subject: NeetSubject, chapter: String) -> Unit,
    onDeleteInspectedQuestion: (index: Int) -> Unit,
    onGenerate180StudioBatch: (
        subject: NeetSubject,
        chapter: String,
        questionCount: Int,
        formatMix: Set<String>,
        autoGenerateHindiExplanations: Boolean
    ) -> Unit,
    onPublishVerifiedBatch: (
        title: String,
        subject: NeetSubject,
        chapter: String,
        sourceModeLabel: String,
        targetCategories: Set<UploadTargetCategory>,
        rawVerbatimNotes: String
    ) -> Unit,
    onValidateAndPushBulkBatch: (
        rawPayload: String,
        fileName: String,
        subject: NeetSubject,
        chapter: String,
        autoSkipDuplicatesAndFixSchema: Boolean,
        splitHeavyDiagramsToR2: Boolean
    ) -> Unit,
    onRollbackBatch: (batchId: String) -> Unit,
    onBack: () -> Unit = {},
    isEmbeddedInAdminHub: Boolean = false
) {
    if (!isEmbeddedInAdminHub) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = AI Upload Studio, 1 = 180-MCQ Studio, 2 = Bulk & Rollback

    // --- Tab 1 State (AI Upload Studio) ---
    var selectedCategories by remember {
        mutableStateOf(setOf(UploadTargetCategory.QUIZ_MCQS))
    }
    var pipelineMode by remember {
        mutableStateOf(UploadPipelineMode.STRICT_DOC_ONLY_AI)
    }
    var uploadSubject by remember { mutableStateOf(NeetSubject.CHEMISTRY) }
    var uploadChapter by remember { mutableStateOf("Solutions (विलयन)") }
    var uploadModuleTitle by remember { mutableStateOf("NEET 2027 Coaching Pack") }
    var uploadedFileName by remember { mutableStateOf("") }
    var rawUploadedText by remember {
        mutableStateOf(
            "Q1. परासरण दाब (π) और सांद्रता (C) के बीच सही संबंध, जो वांट हॉफ समीकरण द्वारा दिया जाता है, वह क्या है?\n" +
                "A) \\pi = CRT, B) \\piV = nRT, C) \\pi = \\frac{n}{V} RT, D) उपर्युक्त सभी\nANS: D"
        )
    }
    var showRawTextEditor by remember { mutableStateOf(false) }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachedBytes by remember { mutableStateOf<ByteArray?>(null) }
    var attachedMime by remember { mutableStateOf<String?>(null) }

    var docOnlyToggles by remember { mutableStateOf(DocOnlyOutputToggles()) }
    var duplicateAndSchemaShieldOn by remember { mutableStateOf(true) }
    var strictVerbatimLockSwitch by remember { mutableStateOf(true) }

    // --- AI Polish Studio Modal State ---
    var showAiPolishModal by remember { mutableStateOf(false) }
    var polishOptions by remember { mutableStateOf(PolishOptions()) }

    // --- Tab 2 State (180-MCQ Studio) ---
    var studioSubject by remember { mutableStateOf(NeetSubject.BOTANY) }
    var studioChapter by remember { mutableStateOf("Cell Cycle and Cell Division") }
    var studioCount by remember { mutableIntStateOf(180) }
    var studioFormatMix by remember {
        mutableStateOf(
            setOf("720/720 Multi-Concept", "Assertion-Reason", "Statement I & II")
        )
    }
    var autoGenerateShortAndDeepHindi by remember { mutableStateOf(true) }
    var showSubjectDropdown by remember { mutableStateOf(false) }
    var showChapterDropdown by remember { mutableStateOf(false) }

    // --- Inline Question Edit Dialog State ---
    var editingQuestionIndex by remember { mutableStateOf<Int?>(null) }
    var editingStem by remember { mutableStateOf("") }
    var editingOptA by remember { mutableStateOf("") }
    var editingOptB by remember { mutableStateOf("") }
    var editingOptC by remember { mutableStateOf("") }
    var editingOptD by remember { mutableStateOf("") }
    var editingCorrectIdx by remember { mutableIntStateOf(3) }
    var editingExplanation by remember { mutableStateOf("") }

    // --- Tab 3 State (Bulk & Rollback) ---
    var bulkFileName by remember { mutableStateOf("") }
    var bulkRawPayload by remember { mutableStateOf("") }
    var showBulkPasteEditor by remember { mutableStateOf(false) }
    var autoSkipDuplicatesAndFixSchema by remember { mutableStateOf(true) }
    var splitHeavyDiagramsToR2 by remember { mutableStateOf(true) }
    var pendingRollbackBatch by remember { mutableStateOf<PublishedBatchInfo?>(null) }

    // Document / PDF / JSON / CSV Picker
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "application/pdf"
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "Uploaded_Sheet.pdf"
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            val textContent = if (mime.startsWith("text") || name.endsWith(".json", true) || name.endsWith(".csv", true) || name.endsWith(".txt", true)) {
                bytes?.toString(Charsets.UTF_8).orEmpty()
            } else ""

            if (activeTab == 2) {
                bulkFileName = name
                if (textContent.isNotBlank()) {
                    bulkRawPayload = textContent
                }
            } else {
                uploadedFileName = name
                attachedBytes = bytes
                attachedMime = mime
                if (textContent.isNotBlank()) {
                    rawUploadedText = textContent
                }
                if (pipelineMode == UploadPipelineMode.DIRECT_VERBATIM_PUBLISH) {
                    onParseVerbatimToPreview(rawUploadedText, uploadSubject, uploadChapter)
                }
            }
        }
    }

    // Photo Picker for Coaching Scans / Handwritten Notes
    val visualMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            uploadedFileName = "Coaching_Scan_${System.currentTimeMillis() % 10000}.jpg"
            val bmp = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            }.getOrNull()
            attachedBitmap = bmp
            if (pipelineMode == UploadPipelineMode.DIRECT_VERBATIM_PUBLISH) {
                onParseVerbatimToPreview(rawUploadedText, uploadSubject, uploadChapter)
            }
        }
    }

    val sampleChaptersBySubject = remember {
        mapOf(
            NeetSubject.PHYSICS to listOf(
                "System of Particles and Rotational Motion",
                "Current Electricity",
                "Ray Optics and Optical Instruments",
                "Semiconductor Electronics",
                "Thermodynamics"
            ),
            NeetSubject.CHEMISTRY to listOf(
                "Solutions (विलयन)",
                "Electrochemistry (वैद्युत रसायन)",
                "Chemical Bonding and Molecular Structure",
                "Coordination Compounds",
                "Aldehydes, Ketones and Carboxylic Acids"
            ),
            NeetSubject.BOTANY to listOf(
                "Cell Cycle and Cell Division",
                "Principles of Inheritance and Variation",
                "Molecular Basis of Inheritance",
                "Photosynthesis in Higher Plants",
                "Plant Kingdom"
            ),
            NeetSubject.ZOOLOGY to listOf(
                "Human Reproduction",
                "Biotechnology: Principles and Processes",
                "Body Fluids and Circulation",
                "Breathing and Exchange of Gases",
                "Neural Control and Coordination"
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(StudioBgTop, StudioBgMid, StudioBgBottom)
                )
            )
    ) {
        // =====================================================================
        // TOP HEADER: Studio & Bulk Command — V2 Pro + 1,54,200 MCQs Live Pill
        // =====================================================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (!isEmbeddedInAdminHub) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = StudioTextPrimary
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Column {
                    Text(
                        text = "Studio & Bulk Command — V2 Pro",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = StudioTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (activeTab == 1) {
                        Text(
                            text = "180-MCQ Studio • Pure Hindi & NCERT Grounded",
                            fontSize = 12.sp,
                            color = StudioTextMuted
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF062E24),
                border = BorderStroke(1.2.dp, StudioEmerald),
                modifier = Modifier.testTag("live_mcq_count_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(StudioEmeraldBright)
                    )
                    Text(
                        text = "${formatIndianMcqCount(totalMcqCount)} MCQs Live",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = StudioEmeraldBright
                    )
                }
            }
        }

        // =====================================================================
        // 3-TAB SEGMENTED BAR: AI Upload Studio | 180-MCQ Studio | Bulk & Rollback
        // =====================================================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0D1322))
                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                Triple(0, "AI Upload Studio", StudioGold),
                Triple(1, "180-MCQ Studio", StudioPurpleBright),
                Triple(2, "Bulk & Rollback", StudioEmerald)
            )
            tabs.forEach { (idx, title, accent) ->
                val selected = activeTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) accent.copy(alpha = 0.18f) else Color.Transparent
                        )
                        .then(
                            if (selected) {
                                Modifier.border(1.5.dp, accent, RoundedCornerShape(10.dp))
                            } else Modifier
                        )
                        .clickable { activeTab = idx }
                        .padding(vertical = 11.dp)
                        .testTag("studio_bulk_tab_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (selected) {
                            when (idx) {
                                0 -> StudioGoldBright
                                1 -> Color(0xFFE9D5FF)
                                else -> StudioEmeraldBright
                            }
                        } else StudioTextMuted,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // =====================================================================
        // TAB CONTENT
        // =====================================================================
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                // =============================================================
                // TAB 1: AI UPLOAD STUDIO (UNIFIED DUAL-PIPELINE ENGINE)
                // =============================================================
                0 -> {
                    // 1. Target Content Category Selector Chips + Subject/Chapter Metadata
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = StudioCardDark),
                            border = BorderStroke(1.dp, Color(0xFF23304A)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "1. TARGET CONTENT CATEGORY & METADATA",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = StudioTextMuted,
                                    letterSpacing = 0.8.sp
                                )

                                // Multi-select category chips matching reference screenshot 1
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    UploadTargetCategory.entries.forEach { cat ->
                                        val isSelected = selectedCategories.contains(cat)
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isSelected) StudioGold.copy(alpha = 0.18f) else StudioCardInner,
                                            border = BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) StudioGold else Color(0xFF2C3A57)
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable {
                                                    selectedCategories = if (selectedCategories.contains(cat) && selectedCategories.size > 1) {
                                                        selectedCategories - cat
                                                    } else {
                                                        selectedCategories + cat
                                                    }
                                                }
                                        ) {
                                            Text(
                                                text = cat.shortChip,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) StudioGoldBright else StudioTextPrimary,
                                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }

                                // Subject selector chips
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    NeetSubject.entries.forEach { subj ->
                                        val sel = uploadSubject == subj
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (sel) StudioPurple.copy(alpha = 0.25f) else StudioCardInner,
                                            border = BorderStroke(
                                                1.dp,
                                                if (sel) StudioPurpleBright else Color(0xFF28354E)
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    uploadSubject = subj
                                                    uploadChapter = sampleChaptersBySubject[subj]?.firstOrNull() ?: uploadChapter
                                                }
                                        ) {
                                            Text(
                                                text = subj.label,
                                                fontSize = 12.sp,
                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                color = if (sel) Color(0xFFE9D5FF) else StudioTextMuted,
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = uploadChapter,
                                        onValueChange = { uploadChapter = it },
                                        label = { Text("Chapter (English/Hindi)", fontSize = 11.sp) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1.2f),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = StudioGold,
                                            unfocusedBorderColor = Color(0xFF2B3954)
                                        )
                                    )
                                    OutlinedTextField(
                                        value = uploadModuleTitle,
                                        onValueChange = { uploadModuleTitle = it },
                                        label = { Text("Module Title", fontSize = 11.sp) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = StudioGold,
                                            unfocusedBorderColor = Color(0xFF2B3954)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // 2. Unified 2-Mode Pipeline Switcher + Dashed Gold Dropzone + Active Mode Panel
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = StudioCardDark),
                            border = BorderStroke(1.2.dp, Color(0xFF26344E)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // 2-Mode Pipeline Switcher Pill Bar (Exact match to 1796040900955_03877592.png)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFF141C2E))
                                        .border(1.dp, Color(0xFF2A3752), RoundedCornerShape(50))
                                        .padding(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val isDocOnly = pipelineMode == UploadPipelineMode.STRICT_DOC_ONLY_AI
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                brush = if (isDocOnly) {
                                                    Brush.horizontalGradient(
                                                        listOf(Color(0xFF422C09), Color(0xFF63410B))
                                                    )
                                                } else {
                                                    Brush.horizontalGradient(
                                                        listOf(Color.Transparent, Color.Transparent)
                                                    )
                                                }
                                            )
                                            .then(
                                                if (isDocOnly) {
                                                    Modifier.border(1.5.dp, StudioGold, RoundedCornerShape(50))
                                                } else Modifier
                                            )
                                            .clickable {
                                                pipelineMode = UploadPipelineMode.STRICT_DOC_ONLY_AI
                                            }
                                            .padding(horizontal = 10.dp, vertical = 10.dp)
                                            .testTag("mode_strict_doc_only_ai"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Notes → Strict Doc-Only AI",
                                            fontSize = 12.sp,
                                            fontWeight = if (isDocOnly) FontWeight.ExtraBold else FontWeight.Medium,
                                            color = if (isDocOnly) StudioGoldBright else StudioTextMuted,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    val isVerbatim = pipelineMode == UploadPipelineMode.DIRECT_VERBATIM_PUBLISH
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                brush = if (isVerbatim) {
                                                    Brush.horizontalGradient(
                                                        listOf(Color(0xFF0E7490), Color(0xFF10B981))
                                                    )
                                                } else {
                                                    Brush.horizontalGradient(
                                                        listOf(Color.Transparent, Color.Transparent)
                                                    )
                                                }
                                            )
                                            .then(
                                                if (isVerbatim) {
                                                    Modifier.border(1.5.dp, StudioCyanBright, RoundedCornerShape(50))
                                                } else Modifier
                                            )
                                            .clickable {
                                                pipelineMode = UploadPipelineMode.DIRECT_VERBATIM_PUBLISH
                                                onParseVerbatimToPreview(rawUploadedText, uploadSubject, uploadChapter)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                            .testTag("mode_exact_verbatim_quiz"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "Question PDF → Exact\nVerbatim Quiz",
                                                fontSize = 12.sp,
                                                lineHeight = 14.sp,
                                                fontWeight = if (isVerbatim) FontWeight.ExtraBold else FontWeight.Medium,
                                                color = if (isVerbatim) Color.White else StudioTextMuted,
                                                textAlign = TextAlign.Center
                                            )
                                            if (isVerbatim) {
                                                Spacer(Modifier.width(6.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Dashed Gold Dropzone (Exact match to reference screenshots)
                                DashedGoldDropzone(
                                    title = if (pipelineMode == UploadPipelineMode.DIRECT_VERBATIM_PUBLISH) {
                                        if (uploadedFileName.isNotBlank()) "Loaded: $uploadedFileName (Zero AI Alteration)"
                                        else "Drop Question PDF (Zero AI Alteration)"
                                    } else {
                                        if (uploadedFileName.isNotBlank()) "Loaded: $uploadedFileName"
                                        else "Drop PDF, Coaching Sheet or Scan"
                                    },
                                    pillLabel = if (pipelineMode == UploadPipelineMode.DIRECT_VERBATIM_PUBLISH) {
                                        "PDF / Scan / Sheet"
                                    } else {
                                        "PDF / Image / Camera"
                                    },
                                    onPickPdfOrDoc = {
                                        documentPickerLauncher.launch(
                                            arrayOf("application/pdf", "text/*", "application/json")
                                        )
                                    },
                                    onPickImageOrScan = {
                                        visualMediaLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onToggleTextEditor = { showRawTextEditor = !showRawTextEditor }
                                )

                                AnimatedVisibility(visible = showRawTextEditor) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = rawUploadedText,
                                            onValueChange = {
                                                rawUploadedText = it
                                                if (pipelineMode == UploadPipelineMode.DIRECT_VERBATIM_PUBLISH) {
                                                    onParseVerbatimToPreview(it, uploadSubject, uploadChapter)
                                                }
                                            },
                                            label = {
                                                Text(
                                                    "PDF / Question Sheet Extracted Text (100% Preserved in Verbatim Mode)"
                                                )
                                            },
                                            minLines = 3,
                                            maxLines = 7,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                // =========================================================
                                // MODE A: NOTES -> STRICT DOC-ONLY AI (4-IN-1 GENERATOR)
                                // =========================================================
                                if (pipelineMode == UploadPipelineMode.STRICT_DOC_ONLY_AI) {
                                    Text(
                                        text = "AI GENERATION & PROCESSING OUTPUTS",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = StudioTextMuted,
                                        letterSpacing = 0.7.sp
                                    )

                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF111829)),
                                        border = BorderStroke(1.3.dp, StudioGold.copy(alpha = 0.65f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            DocOnlyOutputToggleRow(
                                                title = "1. Ultra-Advanced NEET MCQs (AR /\n    Statement / Multi-Concept)",
                                                checked = docOnlyToggles.ultraAdvancedMcqs,
                                                onCheckedChange = {
                                                    docOnlyToggles = docOnlyToggles.copy(ultraAdvancedMcqs = it)
                                                }
                                            )
                                            DocOnlyOutputToggleRow(
                                                title = "2. Detailed Hindi Medium Notes",
                                                checked = docOnlyToggles.detailedHindiNotes,
                                                onCheckedChange = {
                                                    docOnlyToggles = docOnlyToggles.copy(detailedHindiNotes = it)
                                                }
                                            )
                                            DocOnlyOutputToggleRow(
                                                title = "3. 1-Page Rapid Revision Sheet",
                                                checked = docOnlyToggles.onePageRevisionSheet,
                                                onCheckedChange = {
                                                    docOnlyToggles = docOnlyToggles.copy(onePageRevisionSheet = it)
                                                }
                                            )
                                            DocOnlyOutputToggleRow(
                                                title = "4. Special Exceptions & Trap Box",
                                                checked = docOnlyToggles.specialExceptionsTrapBox,
                                                onCheckedChange = {
                                                    docOnlyToggles = docOnlyToggles.copy(specialExceptionsTrapBox = it)
                                                }
                                            )
                                        }
                                    }

                                    // Duplicate & Schema Shield: ON Bar
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFF0E322D),
                                        border = BorderStroke(1.2.dp, StudioEmerald),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                duplicateAndSchemaShieldOn = !duplicateAndSchemaShieldOn
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 10.dp, horizontal = 14.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Filled.Security,
                                                contentDescription = null,
                                                tint = StudioEmeraldBright,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "Duplicate & Schema Shield: ",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = StudioEmeraldBright
                                            )
                                            Text(
                                                text = if (duplicateAndSchemaShieldOn) "ON" else "OFF",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = StudioEmeraldBright
                                            )
                                        }
                                    }

                                    // Gold CTA: ⚡ Generate & Inspect Package
                                    Button(
                                        onClick = {
                                            onGenerateStrictDocPackage(
                                                uploadedFileName.ifBlank { "$uploadChapter Coaching Sheet.pdf" },
                                                rawUploadedText,
                                                uploadSubject,
                                                uploadChapter,
                                                docOnlyToggles,
                                                5,
                                                duplicateAndSchemaShieldOn,
                                                attachedBitmap,
                                                attachedBytes,
                                                attachedMime
                                            )
                                        },
                                        enabled = !isGeneratingOrWorking,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = StudioGold,
                                            contentColor = Color(0xFF090D16)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("generate_and_inspect_package_button")
                                    ) {
                                        if (isGeneratingOrWorking) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.5.dp,
                                                color = Color(0xFF090D16)
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                "Generating Strict Doc-Only Package...",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.sp
                                            )
                                        } else {
                                            Icon(
                                                Icons.Filled.Bolt,
                                                contentDescription = null,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                "Generate & Inspect Package",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp
                                            )
                                        }
                                    }

                                    // Show generated 4-in-1 notes/sheets/exceptions if present
                                    if (strictDocPackage != null) {
                                        StrictDocPackagePreviewCard(
                                            pkg = strictDocPackage,
                                            onOpenAiPolish = {
                                                onRequestAiPolishDiff(
                                                    rawUploadedText,
                                                    uploadSubject,
                                                    uploadChapter,
                                                    polishOptions
                                                )
                                                showAiPolishModal = true
                                            }
                                        )
                                    }
                                } else {
                                    // =====================================================
                                    // MODE B: STRICT VERBATIM MODE (ZERO AI ALTERATION)
                                    // Exact match to 1796040900955_03877592.png
                                    // =====================================================
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1924)),
                                        border = BorderStroke(1.3.dp, StudioGold.copy(alpha = 0.7f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.Security,
                                                    contentDescription = null,
                                                    tint = StudioGold,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "STRICT VERBATIM MODE",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color(0xFFE2E8F0),
                                                    letterSpacing = 0.6.sp
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "AI Rewriting: OFF (100% Original PDF Text Preserved)",
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = StudioEmeraldBright
                                                    )
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                VerbatimPillSwitch(
                                                    checked = strictVerbatimLockSwitch,
                                                    onCheckedChange = { strictVerbatimLockSwitch = it },
                                                    activeColor = StudioEmerald
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                // Left button: ✨ AI Polish (Optional)
                                                Button(
                                                    onClick = {
                                                        onRequestAiPolishDiff(
                                                            rawUploadedText,
                                                            uploadSubject,
                                                            uploadChapter,
                                                            polishOptions
                                                        )
                                                        showAiPolishModal = true
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = StudioPurple,
                                                        contentColor = Color.White
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .border(
                                                            1.2.dp,
                                                            Color(0xFFC084FC),
                                                            RoundedCornerShape(12.dp)
                                                        )
                                                        .testTag("ai_polish_optional_button"),
                                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.AutoAwesome,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(5.dp))
                                                    Text(
                                                        text = "AI Polish (Optional)",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1
                                                    )
                                                }

                                                // Right button: Direct Publish
                                                Button(
                                                    onClick = {
                                                        onPublishVerifiedBatch(
                                                            uploadModuleTitle.ifBlank { "$uploadChapter Exact Verbatim" },
                                                            uploadSubject,
                                                            uploadChapter,
                                                            "Exact PDF (Unedited)",
                                                            selectedCategories,
                                                            rawUploadedText
                                                        )
                                                    },
                                                    enabled = !isPublishing,
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = StudioEmerald,
                                                        contentColor = Color(0xFF041E17)
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("direct_publish_verbatim_button"),
                                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                                ) {
                                                    Text(
                                                        text = if (isPublishing) "Publishing..." else "Direct Publish",
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // =========================================================
                                // INLINE PREVIEW & VERIFICATION SECTION
                                // =========================================================
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "INLINE PREVIEW & VERIFICATION",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = StudioTextMuted,
                                        letterSpacing = 0.6.sp
                                    )
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = "Verified",
                                        tint = StudioEmeraldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                previewQuestions.forEachIndexed { qIdx, q ->
                                    val isUnique = isQuestionHashUnique(q)
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Q${qIdx + 1} • Source: ${q.sourceBadge} • Duplicate Hash: ${if (isUnique) "Unique" else "Dup Alert"}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isUnique) StudioEmeraldBright else StudioGoldBright
                                            )
                                        }

                                        // Paper / Sheet Card Preview (Matches bottom of 1796040900955_03877592.png)
                                        Card(
                                            shape = RoundedCornerShape(14.dp),
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFF151E32)),
                                            border = BorderStroke(1.dp, Color(0xFF2B3B59)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = Color(0xFFF1F5F9),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(modifier = Modifier.padding(12.dp)) {
                                                        Text(
                                                            text = q.hindiStem.ifBlank { q.stem },
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFF0F172A)
                                                        )
                                                        Spacer(Modifier.height(6.dp))
                                                        Text(
                                                            text = q.options.mapIndexed { i, opt ->
                                                                "${'A' + i}) $opt"
                                                            }.joinToString("   "),
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = Color(0xFF334155)
                                                        )
                                                    }
                                                }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            editingQuestionIndex = qIdx
                                                            editingStem = q.hindiStem.ifBlank { q.stem }
                                                            editingOptA = q.options.getOrElse(0) { "" }
                                                            editingOptB = q.options.getOrElse(1) { "" }
                                                            editingOptC = q.options.getOrElse(2) { "" }
                                                            editingOptD = q.options.getOrElse(3) { "" }
                                                            editingCorrectIdx = q.correctIndex
                                                            editingExplanation = q.explanation
                                                        },
                                                        modifier = Modifier.weight(1f),
                                                        contentPadding = PaddingValues(vertical = 6.dp)
                                                    ) {
                                                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Edit", fontSize = 12.sp)
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            onRegenerateInspectedQuestion(qIdx, uploadSubject, uploadChapter)
                                                        },
                                                        enabled = regeneratingQuestionIndex != qIdx,
                                                        modifier = Modifier.weight(1f),
                                                        contentPadding = PaddingValues(vertical = 6.dp)
                                                    ) {
                                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(
                                                            if (regeneratingQuestionIndex == qIdx) "..." else "Regenerate",
                                                            fontSize = 12.sp
                                                        )
                                                    }
                                                    OutlinedButton(
                                                        onClick = { onDeleteInspectedQuestion(qIdx) },
                                                        border = BorderStroke(1.dp, StudioCrimson.copy(alpha = 0.7f)),
                                                        modifier = Modifier.weight(1f),
                                                        contentPadding = PaddingValues(vertical = 6.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Filled.Delete,
                                                            contentDescription = null,
                                                            tint = StudioCrimson,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Delete", fontSize = 12.sp, color = StudioCrimson)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Publish Verified Batch CTA at bottom of Tab 1
                                Button(
                                    onClick = {
                                        val modeLabel = if (pipelineMode == UploadPipelineMode.DIRECT_VERBATIM_PUBLISH) {
                                            previewQuestions.firstOrNull()?.sourceBadge ?: "Exact PDF (Unedited)"
                                        } else {
                                            "Strict Doc-AI"
                                        }
                                        onPublishVerifiedBatch(
                                            uploadModuleTitle.ifBlank { "$uploadChapter Verified Pack" },
                                            uploadSubject,
                                            uploadChapter,
                                            modeLabel,
                                            selectedCategories,
                                            rawUploadedText
                                        )
                                    },
                                    enabled = !isPublishing,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StudioPurple,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("tab1_publish_verified_batch_button")
                                ) {
                                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(19.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isPublishing) "Publishing Batch to Cloud..." else "Publish Verified Batch to Cloud",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // =============================================================
                // TAB 2: 180-MCQ STUDIO (Exact match to 1796040980727_15523e51.png)
                // =============================================================
                1 -> {
                    // Subject & Chapter Dropdown Selector Card
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = StudioCardDark),
                            border = BorderStroke(1.dp, Color(0xFF28354E)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showSubjectDropdown = true }
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row {
                                            Text(
                                                text = "Subject: ",
                                                fontSize = 15.sp,
                                                color = StudioTextMuted
                                            )
                                            Text(
                                                text = studioSubject.label,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = StudioTextPrimary
                                            )
                                        }
                                        Icon(
                                            Icons.Filled.ExpandMore,
                                            contentDescription = "Select Subject",
                                            tint = StudioTextMuted
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showSubjectDropdown,
                                        onDismissRequest = { showSubjectDropdown = false }
                                    ) {
                                        NeetSubject.entries.forEach { subj ->
                                            DropdownMenuItem(
                                                text = { Text(subj.label) },
                                                onClick = {
                                                    studioSubject = subj
                                                    studioChapter = sampleChaptersBySubject[subj]?.firstOrNull() ?: studioChapter
                                                    showSubjectDropdown = false
                                                }
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = Color(0xFF1E293B))

                                Box {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showChapterDropdown = true }
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Chapter: ",
                                                fontSize = 15.sp,
                                                color = StudioTextMuted
                                            )
                                            Text(
                                                text = studioChapter,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = StudioTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            Icons.Filled.ExpandMore,
                                            contentDescription = "Select Chapter",
                                            tint = StudioTextMuted
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showChapterDropdown,
                                        onDismissRequest = { showChapterDropdown = false }
                                    ) {
                                        (sampleChaptersBySubject[studioSubject] ?: listOf(studioChapter)).forEach { ch ->
                                            DropdownMenuItem(
                                                text = { Text(ch) },
                                                onClick = {
                                                    studioChapter = ch
                                                    showChapterDropdown = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Question Count (10 | 45 | 90 | 180) & Format Mix Card
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = StudioCardDark),
                            border = BorderStroke(1.dp, Color(0xFF28354E)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Question Count",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StudioTextPrimary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(10, 45, 90, 180).forEach { countOpt ->
                                        val selected = studioCount == countOpt
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (selected) StudioPurple.copy(alpha = 0.25f) else StudioCardInner,
                                            border = BorderStroke(
                                                width = if (selected) 1.8.dp else 1.dp,
                                                color = if (selected) StudioPurpleBright else Color(0xFF2D3B55)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(50))
                                                .clickable { studioCount = countOpt }
                                                .testTag("studio_count_$countOpt")
                                        ) {
                                            Text(
                                                text = countOpt.toString(),
                                                fontSize = 14.sp,
                                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                color = StudioTextPrimary,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "Format Mix",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StudioTextPrimary
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        "720/720 Multi-Concept",
                                        "Assertion-Reason",
                                        "Statement I & II",
                                        "Match-the-Following"
                                    ).forEach { fmt ->
                                        val sel = studioFormatMix.contains(fmt)
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (sel) StudioPurple.copy(alpha = 0.22f) else StudioCardInner,
                                            border = BorderStroke(
                                                1.dp,
                                                if (sel) StudioPurpleBright else Color(0xFF2D3B55)
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable {
                                                    studioFormatMix = if (sel && studioFormatMix.size > 1) {
                                                        studioFormatMix - fmt
                                                    } else {
                                                        studioFormatMix + fmt
                                                    }
                                                }
                                        ) {
                                            Text(
                                                text = fmt,
                                                fontSize = 12.sp,
                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                color = StudioTextPrimary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Auto-Generate Short + Deep Hindi Explanations Bar
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = StudioCardDark),
                            border = BorderStroke(1.dp, Color(0xFF28354E)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Auto-Generate Short + Deep Hindi Explanations",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = StudioTextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    VerbatimPillSwitch(
                                        checked = autoGenerateShortAndDeepHindi,
                                        onCheckedChange = { autoGenerateShortAndDeepHindi = it },
                                        activeColor = StudioEmerald
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        onGenerate180StudioBatch(
                                            studioSubject,
                                            studioChapter,
                                            studioCount,
                                            studioFormatMix,
                                            autoGenerateShortAndDeepHindi
                                        )
                                    },
                                    enabled = !isGeneratingOrWorking,
                                    border = BorderStroke(1.2.dp, StudioPurpleBright),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (isGeneratingOrWorking) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = StudioPurpleBright
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Generating Pure Hindi NEET MCQs...", color = StudioTextPrimary)
                                    } else {
                                        Icon(
                                            Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = StudioPurpleBright,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "Generate $studioCount-MCQ Batch into Inspector",
                                            color = StudioTextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Inline Question Inspector Card (Exact match to 1796040980727_15523e51.png)
                    itemsIndexed(previewQuestions) { qIdx, q ->
                        val isUnique = isQuestionHashUnique(q)
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = StudioCardDark),
                            border = BorderStroke(1.dp, Color(0xFF28354E)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (qIdx == 0) {
                                    Text(
                                        text = "Inline Question Inspector",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = StudioTextPrimary
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Q${qIdx + 1} • Duplicate Hash: ${if (isUnique) "Unique (0% Match)" else "Duplicate Alert"} • NCERT Ch-10",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = StudioTextMuted,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = "Unique Verified",
                                        tint = StudioEmeraldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                // 3 Action Buttons: Edit | Regenerate | Delete
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFF172036),
                                        border = BorderStroke(1.dp, Color(0xFF33446B)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                editingQuestionIndex = qIdx
                                                editingStem = q.hindiStem.ifBlank { q.stem }
                                                editingOptA = q.options.getOrElse(0) { "" }
                                                editingOptB = q.options.getOrElse(1) { "" }
                                                editingOptC = q.options.getOrElse(2) { "" }
                                                editingOptD = q.options.getOrElse(3) { "" }
                                                editingCorrectIdx = q.correctIndex
                                                editingExplanation = q.explanation
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Filled.Edit,
                                                contentDescription = null,
                                                tint = Color(0xFF818CF8),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text("Edit", fontSize = 13.sp, color = Color(0xFFA5B4FC), fontWeight = FontWeight.SemiBold)
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFF172036),
                                        border = BorderStroke(1.dp, Color(0xFF33446B)),
                                        modifier = Modifier
                                            .weight(1.1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(enabled = regeneratingQuestionIndex != qIdx) {
                                                onRegenerateInspectedQuestion(qIdx, studioSubject, studioChapter)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Filled.Refresh,
                                                contentDescription = null,
                                                tint = StudioTextMuted,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = if (regeneratingQuestionIndex == qIdx) "Working..." else "Regenerate",
                                                fontSize = 13.sp,
                                                color = StudioTextPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFF28121B),
                                        border = BorderStroke(1.dp, StudioCrimson.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onDeleteInspectedQuestion(qIdx) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Filled.Delete,
                                                contentDescription = null,
                                                tint = StudioCrimson,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text("Delete", fontSize = 13.sp, color = StudioCrimson, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }

                                // Question Stem
                                Text(
                                    text = q.hindiStem.ifBlank { q.stem },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StudioTextPrimary,
                                    lineHeight = 21.sp
                                )

                                // Correct Option Highlight Bar
                                val correctIdx = q.correctIndex.coerceIn(0, 3)
                                val correctLetter = ('A' + correctIdx).toString()
                                val correctText = q.options.getOrElse(correctIdx) { "उपर्युक्त सभी" }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF0A3628),
                                    border = BorderStroke(1.2.dp, StudioEmerald),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(StudioEmerald),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = correctLetter,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White
                                            )
                                        }
                                        Text(
                                            text = correctText,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = StudioTextPrimary
                                        )
                                    }
                                }

                                // Inline Explanation & Memory Trick Box
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF0B0F1C),
                                    border = BorderStroke(1.dp, Color(0xFF1F2B42)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "⊗ Wrong • Correct Option: $correctLetter",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = StudioCrimson
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = Color(0xFF1C1638),
                                                border = BorderStroke(1.dp, Color(0xFF6366F1))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.AutoAwesome,
                                                        contentDescription = null,
                                                        tint = Color(0xFFA5B4FC),
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = "AI Explain",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFFC7D2FE)
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = "AI Deeper Explanation & Memory Trick",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF818CF8)
                                        )
                                        Text(
                                            text = q.explanation.ifBlank {
                                                "• NCERT का मूल नियम: वांट हॉफ समीकरण के अनुसार परासरण दाब π = (n/V)RT = CRT होता है।"
                                            },
                                            fontSize = 13.sp,
                                            color = StudioTextPrimary,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Publish Verified Batch to Cloud CTA
                    item {
                        Button(
                            onClick = {
                                onPublishVerifiedBatch(
                                    "${studioSubject.label} $studioCount MCQs",
                                    studioSubject,
                                    studioChapter,
                                    "180-MCQ Studio",
                                    setOf(UploadTargetCategory.QUIZ_MCQS),
                                    ""
                                )
                            },
                            enabled = !isPublishing,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF5B45E0),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .border(1.5.dp, Color(0xFF818CF8), RoundedCornerShape(50))
                                .testTag("tab2_publish_verified_batch_button")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isPublishing) "Publishing Batch to Cloud..." else "Publish Verified Batch to Cloud",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                // =============================================================
                // TAB 3: BULK & ROLLBACK (Exact match to 1796040951894_486a4166.png)
                // =============================================================
                2 -> {
                    // Card 1: Bulk JSON / CSV / Notes Importer (Glowing Emerald Border)
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B191E)),
                            border = BorderStroke(1.6.dp, StudioEmerald),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Description,
                                        contentDescription = null,
                                        tint = StudioEmeraldBright,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = "Bulk JSON / CSV / Notes Importer",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = StudioTextPrimary
                                    )
                                }

                                Text(
                                    text = "Import large MCQ banks, notes, and diagrams directly into D1 Edge database & Supabase.",
                                    fontSize = 13.sp,
                                    color = Color(0xFFCBD5E1),
                                    lineHeight = 18.sp
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Left Box: Upload .json / .csv
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFF1F293D),
                                        border = BorderStroke(1.2.dp, Color(0xFF3B4A6B)),
                                        modifier = Modifier
                                            .weight(0.95f)
                                            .height(92.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                documentPickerLauncher.launch(
                                                    arrayOf("application/json", "text/*", "*/*")
                                                )
                                                showBulkPasteEditor = true
                                            }
                                            .testTag("upload_json_csv_button")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                Icons.Filled.AttachFile,
                                                contentDescription = null,
                                                tint = Color(0xFFCBD5E1),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (bulkFileName.isNotBlank()) bulkFileName else "Upload .json / .csv",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = StudioTextPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    // Right Column: 2 Toggle Switches
                                    Column(
                                        modifier = Modifier.weight(1.15f),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Auto-Skip Duplicates\n& Fix Schema",
                                                fontSize = 12.sp,
                                                lineHeight = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = StudioTextPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            VerbatimPillSwitch(
                                                checked = autoSkipDuplicatesAndFixSchema,
                                                onCheckedChange = { autoSkipDuplicatesAndFixSchema = it },
                                                activeColor = StudioEmerald
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Split Heavy Diagrams\nto Cloudflare R2",
                                                fontSize = 12.sp,
                                                lineHeight = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = StudioTextPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            VerbatimPillSwitch(
                                                checked = splitHeavyDiagramsToR2,
                                                onCheckedChange = { splitHeavyDiagramsToR2 = it },
                                                activeColor = StudioEmerald
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = showBulkPasteEditor) {
                                    OutlinedTextField(
                                        value = bulkRawPayload,
                                        onValueChange = { bulkRawPayload = it },
                                        label = { Text("Paste Raw JSON Array or CSV Blocks (Optional)") },
                                        minLines = 3,
                                        maxLines = 6,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                // Validate & Push Batch CTA
                                Button(
                                    onClick = {
                                        onValidateAndPushBulkBatch(
                                            bulkRawPayload,
                                            bulkFileName.ifBlank { "${uploadSubject.label}_Bulk.json" },
                                            uploadSubject,
                                            uploadChapter,
                                            autoSkipDuplicatesAndFixSchema,
                                            splitHeavyDiagramsToR2
                                        )
                                        bulkRawPayload = ""
                                        showBulkPasteEditor = false
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF05B869),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .border(1.2.dp, StudioEmeraldBright, RoundedCornerShape(50))
                                        .testTag("validate_and_push_batch_button")
                                ) {
                                    Text(
                                        text = "Validate & Push Batch",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }

                    // Card 2: Published Batches & 1-Tap Rollback
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1424)),
                            border = BorderStroke(
                                1.5.dp,
                                Brush.horizontalGradient(listOf(StudioCyan, StudioCrimson))
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Inventory2,
                                        contentDescription = null,
                                        tint = StudioCyanBright,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = "Published Batches & 1-Tap Rollback",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = StudioTextPrimary
                                    )
                                }

                                Text(
                                    text = "List of recently uploaded MCQ batches. Tap Rollback to instantly delete batch, update cache & revert student view.",
                                    fontSize = 13.sp,
                                    color = Color(0xFFCBD5E1),
                                    lineHeight = 18.sp
                                )

                                publishedBatches.forEachIndexed { idx, batch ->
                                    HorizontalDivider(color = Color(0xFF1E293B))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = batch.title,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = StudioTextPrimary
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = batch.timestampLabel,
                                                fontSize = 13.sp,
                                                color = StudioTextMuted
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color(0xFF23131D),
                                            border = BorderStroke(1.2.dp, StudioCrimson.copy(alpha = 0.75f)),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { pendingRollbackBatch = batch }
                                                .testTag("rollback_batch_${batch.batchId}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.Undo,
                                                    contentDescription = "Rollback",
                                                    tint = Color(0xFFF87171),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Rollback",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFF87171)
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

            item { Spacer(Modifier.height(84.dp)) }
        }
    }

    // =========================================================================
    // MODAL 1: ON-DEMAND `✨ AI POLISH STUDIO` (Exact match to 1796040921847_87565b47.png)
    // =========================================================================
    if (showAiPolishModal) {
        LaunchedEffect(polishOptions) {
            onRequestAiPolishDiff(rawUploadedText, uploadSubject, uploadChapter, polishOptions)
        }
        Dialog(
            onDismissRequest = { showAiPolishModal = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .background(StudioBgTop),
                color = StudioBgTop
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Modal Top Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = "AI Polish Studio",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = StudioTextPrimary
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Optional Cleanup • Original PDF Preserved Until Applied",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF7DD3FC)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF1E293B),
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { showAiPolishModal = false }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Close",
                                    tint = StudioTextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Scrollable Polish Controls + Before vs After Diff Preview
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF101726)),
                        border = BorderStroke(1.dp, Color(0xFF26334D)),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "ON-DEMAND POLISH CONTROLS",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = StudioTextMuted,
                                letterSpacing = 0.7.sp
                            )

                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF141D30)),
                                border = BorderStroke(1.dp, Color(0xFF283652)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PolishSwitchRow(
                                        label = "1. Fix OCR Typos & LaTeX Math Symbols",
                                        checked = polishOptions.fixOcrAndLatex,
                                        onCheckedChange = {
                                            polishOptions = polishOptions.copy(fixOcrAndLatex = it)
                                        }
                                    )
                                    PolishSwitchRow(
                                        label = "2. Add Missing Short + Deep Hindi Explanations",
                                        checked = polishOptions.addShortAndDeepHindiExplanations,
                                        onCheckedChange = {
                                            polishOptions = polishOptions.copy(addShortAndDeepHindiExplanations = it)
                                        }
                                    )
                                    PolishSwitchRow(
                                        label = "3. Tag NCERT Chapter & Trap Alerts",
                                        checked = polishOptions.tagNcertAndHighlightTraps,
                                        onCheckedChange = {
                                            polishOptions = polishOptions.copy(tagNcertAndHighlightTraps = it)
                                        }
                                    )
                                    PolishSwitchRow(
                                        label = "4. Bilingual Hindi/English Format",
                                        checked = polishOptions.bilingualFormattingCleanup,
                                        onCheckedChange = {
                                            polishOptions = polishOptions.copy(bilingualFormattingCleanup = it)
                                        }
                                    )
                                }
                            }

                            Text(
                                text = "BEFORE VS AFTER DIFF PREVIEW",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = StudioTextMuted,
                                letterSpacing = 0.7.sp
                            )

                            // BEFORE BOX: Original PDF Text (Unedited)
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF141D2E)),
                                border = BorderStroke(1.dp, Color(0xFF2A3954)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Original PDF Text (Unedited)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = StudioTextMuted
                                    )
                                    Text(
                                        text = polishDiffPreview?.originalText
                                            ?: "Q1. परासरण दाब (π) और सांद्रता (C) के बीच सही संबंध, जो वांट हॉफ समीकरण द्वारा दिया जाता है, वह क्या है?\nA) \\pi = CRT, B) \\piV = nRT, C) \\pi = (n/V) RT, D) उपर्युक्त सभी",
                                        fontSize = 14.sp,
                                        color = StudioTextPrimary,
                                        lineHeight = 20.sp
                                    )
                                }
                            }

                            // AFTER BOX: Glowing Purple ✨ Polished Preview
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF111328)),
                                border = BorderStroke(1.8.dp, Color(0xFFA855F7)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color(0xFFC084FC),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Polished Preview",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFC084FC)
                                        )
                                        if (isPolishRunning) {
                                            Spacer(Modifier.width(6.dp))
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                                color = Color(0xFFC084FC)
                                            )
                                        }
                                    }
                                    Text(
                                        text = polishDiffPreview?.polishedText
                                            ?: "Q1. परासरण दाब (π) और सांद्रता (C) के बीच सही संबंध, जो वांट हॉफ समीकरण द्वारा दिया जाता है, वह क्या है?\nA) π = CRT\nB) πV = nRT\nC) π = (n / V) RT\nD) उपर्युक्त सभी\n[AI Explanations & NCERT tags auto-generated]",
                                        fontSize = 14.sp,
                                        color = StudioTextPrimary,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Footer Buttons: Discard (Keep Original) | ✨ Apply Polish
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF1A1625),
                            border = BorderStroke(1.3.dp, Color(0xFF993B4B)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    onDiscardAiPolish(rawUploadedText, uploadSubject, uploadChapter)
                                    showAiPolishModal = false
                                }
                                .testTag("discard_keep_original_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Discard (Keep Original)",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF87171)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onApplyAiPolish()
                                showAiPolishModal = false
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF8B2CF5),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("apply_ai_polish_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Apply Polish",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }

    // =========================================================================
    // MODAL 2: INLINE QUESTION EDITOR
    // =========================================================================
    if (editingQuestionIndex != null) {
        val idx = editingQuestionIndex!!
        val originalQ = previewQuestions.getOrNull(idx)
        if (originalQ != null) {
            AlertDialog(
                onDismissRequest = { editingQuestionIndex = null },
                title = { Text("Edit Q${idx + 1} Inline") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = editingStem,
                            onValueChange = { editingStem = it },
                            label = { Text("Question Stem (Hindi)") },
                            minLines = 2
                        )
                        OutlinedTextField(
                            value = editingOptA,
                            onValueChange = { editingOptA = it },
                            label = { Text("Option A") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = editingOptB,
                            onValueChange = { editingOptB = it },
                            label = { Text("Option B") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = editingOptC,
                            onValueChange = { editingOptC = it },
                            label = { Text("Option C") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = editingOptD,
                            onValueChange = { editingOptD = it },
                            label = { Text("Option D") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = editingExplanation,
                            onValueChange = { editingExplanation = it },
                            label = { Text("Explanation / NCERT Rule") },
                            minLines = 2
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onEditInspectedQuestion(
                                idx,
                                originalQ.copy(
                                    stem = editingStem,
                                    hindiStem = editingStem,
                                    options = listOf(editingOptA, editingOptB, editingOptC, editingOptD),
                                    correctIndex = editingCorrectIdx.coerceIn(0, 3),
                                    explanation = editingExplanation
                                )
                            )
                            editingQuestionIndex = null
                        }
                    ) {
                        Text("Save Changes")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingQuestionIndex = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }

    // =========================================================================
    // MODAL 3: 1-TAP BATCH ROLLBACK CONFIRMATION GUARD
    // =========================================================================
    if (pendingRollbackBatch != null) {
        val batch = pendingRollbackBatch!!
        AlertDialog(
            onDismissRequest = { pendingRollbackBatch = null },
            title = {
                Text("Rollback ${batch.title}?", fontWeight = FontWeight.ExtraBold)
            },
            text = {
                Text(
                    "This will immediately delete all ${batch.itemCount} items in Batch #${batch.batchId} from Cloudflare D1, Supabase & local cache, and revert the student live view."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRollbackBatch(batch.batchId)
                        pendingRollbackBatch = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioCrimson)
                ) {
                    Text("Confirm Rollback", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRollbackBatch = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DashedGoldDropzone(
    title: String,
    pillLabel: String,
    onPickPdfOrDoc: () -> Unit,
    onPickImageOrScan: () -> Unit,
    onToggleTextEditor: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF3E321D), Color(0xFF2C2316))
                )
            )
            .clickable { onPickPdfOrDoc() }
            .padding(2.dp)
            .testTag("dashed_gold_dropzone")
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = StudioGoldBright,
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                ),
                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Filled.UploadFile,
                contentDescription = "Upload PDF or Scan",
                tint = StudioGoldBright,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFDE68A),
                textAlign = TextAlign.Center
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF4B3B1F),
                    border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onPickPdfOrDoc() }
                ) {
                    Text(
                        text = pillLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFDE68A),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF352A17),
                    border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onPickImageOrScan() }
                ) {
                    Text(
                        text = "Scan / Photo",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFFDE68A),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF352A17),
                    border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onToggleTextEditor() }
                ) {
                    Text(
                        text = "Paste / Edit Text",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFFDE68A),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DocOnlyOutputToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (checked) StudioGoldBright else Color(0xFF1E293B))
                    .border(
                        1.dp,
                        if (checked) StudioGoldBright else Color(0xFF475569),
                        RoundedCornerShape(6.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (checked) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = Color(0xFF090D16),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = title,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = StudioTextPrimary
            )
        }
        Spacer(Modifier.width(8.dp))
        VerbatimPillSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            activeColor = StudioGold
        )
    }
}

@Composable
private fun PolishSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = StudioTextPrimary,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        VerbatimPillSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            activeColor = StudioEmerald
        )
    }
}

@Composable
private fun VerbatimPillSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    activeColor: Color
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (checked) activeColor.copy(alpha = 0.28f) else Color(0xFF1E293B),
        border = BorderStroke(
            1.2.dp,
            if (checked) activeColor else Color(0xFF475569)
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (checked) {
                Text(
                    text = "ON",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (activeColor == StudioGold) StudioGoldBright else StudioEmeraldBright
                )
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (activeColor == StudioGold) StudioGoldBright else StudioEmeraldBright)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF64748B))
                )
                Text(
                    text = "OFF",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = StudioTextMuted
                )
            }
        }
    }
}

@Composable
private fun StrictDocPackagePreviewCard(
    pkg: StrictDocGeneratedPackage,
    onOpenAiPolish: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1729)),
        border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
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
                    text = "📦 Strict Doc-Only 4-in-1 Package (${pkg.batchId})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = StudioGoldBright
                )
                TextButton(onClick = onOpenAiPolish) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color(0xFFC084FC), modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("✨ AI Polish", fontSize = 12.sp, color = Color(0xFFC084FC))
                }
            }
            if (pkg.detailedNotesHindi.isNotBlank()) {
                Text(
                    text = pkg.detailedNotesHindi,
                    fontSize = 12.sp,
                    color = StudioTextPrimary,
                    lineHeight = 17.sp
                )
            }
            if (pkg.onePageRevisionHindi.isNotBlank()) {
                Text(
                    text = pkg.onePageRevisionHindi,
                    fontSize = 12.sp,
                    color = StudioEmeraldBright,
                    lineHeight = 17.sp
                )
            }
            if (pkg.exceptionsAndTrapsHindi.isNotBlank()) {
                Text(
                    text = pkg.exceptionsAndTrapsHindi,
                    fontSize = 12.sp,
                    color = Color(0xFFFCA5A5),
                    lineHeight = 17.sp
                )
            }
        }
    }
}
