package com.example.ui.screens

import android.content.Context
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomChapterEntity
import com.example.data.local.UploadedModuleEntity
import com.example.data.model.NeetQuestion
import com.example.data.model.NeetQuestionJsonCodec
import com.example.data.model.NeetSubject
import com.example.data.seed.NeetQuestionBank
import com.example.ui.components.UniversalVaultButton
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.VioletAi

private data class DetectedFilesBundle(
    val displayFileName: String,
    val totalPages: Int,
    val totalScans: Int,
    val extractedText: String,
    val firstBitmap: Bitmap?,
    val firstBytes: ByteArray?,
    val firstMime: String?
)

private fun inspectPickedUris(context: Context, uris: List<Uri>): DetectedFilesBundle {
    var pages = 0
    var scans = 0
    val names = mutableListOf<String>()
    val textBuilder = StringBuilder()
    var firstBmp: Bitmap? = null
    var firstBytes: ByteArray? = null
    var firstMime: String? = null

    uris.forEach { uri ->
        val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
        var fileName = "Uploaded_Module.pdf"
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) fileName = c.getString(idx) ?: fileName
                }
            }
        }
        names.add(fileName)

        when {
            mime.contains("pdf", ignoreCase = true) || fileName.endsWith(".pdf", ignoreCase = true) -> {
                var pdfPages = 1
                var renderedFirstPage: Bitmap? = null
                runCatching {
                    context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            pdfPages = renderer.pageCount.coerceAtLeast(1)
                            if (renderer.pageCount > 0 && firstBmp == null) {
                                renderer.openPage(0).use { page ->
                                    val bmp = Bitmap.createBitmap(
                                        page.width.coerceIn(300, 1080),
                                        page.height.coerceIn(400, 1440),
                                        Bitmap.Config.ARGB_8888
                                    )
                                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    renderedFirstPage = bmp
                                }
                            }
                        }
                    }
                }
                pages += pdfPages
                scans += 1
                if (renderedFirstPage != null && firstBmp == null) {
                    firstBmp = renderedFirstPage
                }
                if (firstBytes == null) {
                    runCatching {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        if (bytes != null && bytes.size <= 10_000_000) {
                            firstBytes = bytes
                            firstMime = "application/pdf"
                        }
                    }
                }
                textBuilder.appendLine("PDF Document: $fileName ($pdfPages pages)")
            }

            mime.startsWith("image/", ignoreCase = true) -> {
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
                textBuilder.appendLine("Handwritten / Page Scan: $fileName")
            }

            mime.startsWith("video/", ignoreCase = true) -> {
                pages += 1
                scans += 1
                if (firstBytes == null) {
                    runCatching {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        if (bytes != null && bytes.size <= 12_000_000) {
                            firstBytes = bytes
                            firstMime = mime
                        }
                    }
                }
                textBuilder.appendLine("Video Lecture: $fileName")
            }

            else -> {
                pages += 1
                runCatching {
                    val txt = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                    if (txt.isNotBlank()) {
                        textBuilder.appendLine(txt.take(12000))
                    }
                }
            }
        }
    }

    val summaryName = when {
        names.isEmpty() -> "Module.pdf"
        names.size == 1 -> names.first()
        else -> "${names.first()} (+${names.size - 1} more)"
    }
    return DetectedFilesBundle(
        displayFileName = summaryName,
        totalPages = pages.coerceAtLeast(1),
        totalScans = scans.coerceAtLeast(1),
        extractedText = textBuilder.toString().trim(),
        firstBitmap = firstBmp,
        firstBytes = firstBytes,
        firstMime = firstMime
    )
}

@Composable
fun AiUploadModulesStudioScreen(
    isAdmin: Boolean,
    isWorking: Boolean,
    uploadedModules: List<UploadedModuleEntity>,
    customChapters: List<CustomChapterEntity>,
    privateVaultRefs: Set<String>,
    onBack: () -> Unit,
    onNavigateHome: () -> Unit,
    onSaveOrUpdateModule: (
        existingId: String?,
        fileName: String,
        subject: NeetSubject,
        chapter: String,
        customTopic: String,
        pageCount: Int,
        scanCount: Int,
        extractedText: String,
        onSaved: (UploadedModuleEntity) -> Unit
    ) -> Unit,
    onGenerateMcqs: (
        moduleId: String?,
        fileName: String,
        subject: NeetSubject,
        chapter: String,
        customTopic: String,
        pageCount: Int,
        scanCount: Int,
        extractedText: String,
        count: Int,
        deepNcertExpansion: Boolean,
        autoPublishToGlobalBank: Boolean,
        previewAndAttemptFirst: Boolean,
        attachedImage: Bitmap?,
        attachmentBytes: ByteArray?,
        attachmentMimeType: String?,
        onUpdated: (UploadedModuleEntity) -> Unit
    ) -> Unit,
    onGenerateHindiMaterial: (
        moduleId: String?,
        mode: String,
        fileName: String,
        subject: NeetSubject,
        chapter: String,
        customTopic: String,
        pageCount: Int,
        scanCount: Int,
        extractedText: String,
        deepNcertExpansion: Boolean,
        attachedImage: Bitmap?,
        attachmentBytes: ByteArray?,
        attachmentMimeType: String?,
        onGenerated: (UploadedModuleEntity, String) -> Unit
    ) -> Unit,
    onRunCustomAiPolish: (
        sectionCategory: String,
        subject: NeetSubject,
        chapter: String,
        topic: String,
        customAdminPrompt: String,
        rawText: String,
        attachedImage: Bitmap?,
        attachmentBytes: ByteArray?,
        attachmentMimeType: String?,
        onPolished: (Result<String>) -> Unit
    ) -> Unit = { _, _, _, _, customPrompt, rawText, _, _, _, cb ->
        cb(
            Result.success(
                "✨ AI Polished Output ($customPrompt):\n\n${rawText.ifBlank { "• NCERT मुख्य बिंदु एवं सूत्र शुद्ध हिंदी माध्यम में संकलित किए गए हैं।" }}"
            )
        )
    },
    onToggleStarModule: (UploadedModuleEntity) -> Unit,
    onDeleteModule: (String) -> Unit,
    onAttemptModuleQuestions: (title: String, subject: NeetSubject, chapter: String, questions: List<NeetQuestion>) -> Unit,
    onPublishModuleQuestionsToBank: (title: String, subject: NeetSubject, chapter: String, questions: List<NeetQuestion>) -> Unit,
    onSaveToPrivateVault: (sourceType: String, refId: String, title: String, content: String, expl: String, tags: String) -> Unit
) {
    if (!isAdmin) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("🔒 Admin Access Required", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "AI Upload & Modules Studio is strictly restricted to Admin Mode. Unlock Admin Mode using Master Key DINU@2027 first.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = onBack) { Text("← Back") }
                }
            }
        }
        return
    }

    val context = LocalContext.current

    // 1. Target Section + 3-Level Folder Hierarchy (Subject -> Chapter -> Topic Sub-Sub-Folder)
    val studySections = listOf("Notes", "Short Notes", "Modules", "PYQs", "Special")
    var selectedSection by remember { mutableStateOf("Short Notes") }
    var selectedSubject by remember { mutableStateOf(NeetSubject.PHYSICS) }

    val subjectChapters = remember(selectedSubject, customChapters) {
        val base = NeetQuestionBank.chaptersBySubject[selectedSubject].orEmpty()
        val extra = customChapters.filter { it.subject.equals(selectedSubject.name, ignoreCase = true) }.map { it.chapterName }
        (base + extra).distinct()
    }
    var selectedChapter by remember(selectedSubject) {
        mutableStateOf(subjectChapters.firstOrNull() ?: "Current Electricity")
    }
    var chapterDropdownOpen by remember { mutableStateOf(false) }

    // Level-3 Topic Sub-Sub-Folders per Chapter
    val topicSubFolders = remember {
        mutableStateListOf(
            "Core NCERT Formulas & Laws",
            "High-Yield Exceptions & Traps",
            "Solved Numericals & Diagrams"
        )
    }
    var customTopic by remember { mutableStateOf("Core NCERT Formulas & Laws") }
    var newTopicBoxInput by remember { mutableStateOf("") }
    var showNewTopicBoxDialog by remember { mutableStateOf(false) }

    // 2. Smart Multi-Format Dropzone (Text, PDF, Photo, Video, Files)
    var loadedModuleId by remember { mutableStateOf<String?>("umod_current_elec") }
    var activeFileName by remember { mutableStateOf("Current electricity (3).pdf") }
    var detectedPages by remember { mutableIntStateOf(20) }
    var detectedScans by remember { mutableIntStateOf(1) }
    var extractedText by remember { mutableStateOf("") }
    var directTextNoteInput by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachedBytes by remember { mutableStateOf<ByteArray?>(null) }
    var attachedMime by remember { mutableStateOf<String?>(null) }
    var hasReadyBanner by remember { mutableStateOf(true) }
    var deepNcertExpansion by remember { mutableStateOf(true) }

    // ✨ AI Polish Studio Drawer State
    var aiPolishExpanded by remember { mutableStateOf(false) }
    var aiPolishPrompt by remember { mutableStateOf("") }
    var aiPolishedPreview by remember { mutableStateOf("") }
    var isPolishing by remember { mutableStateOf(false) }

    // 3. Generator Card 1 (Real MCQs) Controls
    var mcqCountPreset by remember { mutableIntStateOf(20) }
    var customMcqCountInput by remember { mutableStateOf("") }
    var useCustomMcqCount by remember { mutableStateOf(false) }
    var autoPublishToGlobalBank by remember { mutableStateOf(true) }
    var previewAndAttemptFirst by remember { mutableStateOf(false) }

    val effectiveMcqCount = if (useCustomMcqCount) {
        customMcqCountInput.toIntOrNull()?.coerceIn(1, 180) ?: 35
    } else {
        mcqCountPreset
    }

    // 4. Saved Modules Library Filter & Reader Modal
    var moduleSearchQuery by remember { mutableStateOf("") }
    var moduleSubjectFilter by remember { mutableStateOf("All") }
    var readingModule by remember { mutableStateOf<UploadedModuleEntity?>(null) }
    var readerTabIndex by remember { mutableIntStateOf(0) }

    val multiFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val bundle = inspectPickedUris(context, uris)
            loadedModuleId = null
            activeFileName = bundle.displayFileName
            detectedPages = bundle.totalPages
            detectedScans = bundle.totalScans
            extractedText = bundle.extractedText
            attachedBitmap = bundle.firstBitmap
            attachedBytes = bundle.firstBytes
            attachedMime = bundle.firstMime
            hasReadyBanner = true

            onSaveOrUpdateModule(
                null,
                bundle.displayFileName,
                selectedSubject,
                selectedChapter,
                "[$selectedSection] $customTopic",
                bundle.totalPages,
                bundle.totalScans,
                bundle.extractedText
            ) { saved ->
                loadedModuleId = saved.id
            }
        }
    }

    val filteredModules = remember(uploadedModules, moduleSearchQuery, moduleSubjectFilter) {
        uploadedModules.filter { mod ->
            val subjOk = moduleSubjectFilter == "All" || mod.subject.equals(moduleSubjectFilter, ignoreCase = true)
            val q = moduleSearchQuery.trim()
            val queryOk = q.isBlank() ||
                mod.fileName.contains(q, ignoreCase = true) ||
                mod.chapter.contains(q, ignoreCase = true) ||
                mod.customTopic.contains(q, ignoreCase = true)
            subjOk && queryOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header Bar
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = VioletAi.copy(alpha = 0.14f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, VioletAi.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onBack,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp).testTag("upload_studio_back_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("← Back", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onNavigateHome,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp).testTag("upload_studio_home_btn")
                            ) {
                                Icon(Icons.Filled.Home, contentDescription = "Home", modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("← Home", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = GoldShield.copy(alpha = 0.2f)
                        ) {
                            Text(
                                "👑 ADMIN ONLY STUDIO",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = GoldShield,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "AI Upload, 3-Level Folders & ✨ AI Polish Studio",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    Text(
                        text = "Subject › Chapter › Topic Sub-Folders • Upload Text/PDF/Photo/Video • ✨ AI Polish with Custom Prompt",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Universal 3-Level Folder Hierarchy + Target Section Selector
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "1. Target Section & 3-Level Hierarchy (Subject › Chapter › Topic)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = CobaltAccent
                    )

                    // Target Public Study Section
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        studySections.forEach { sec ->
                            FilterChip(
                                selected = selectedSection == sec,
                                onClick = { selectedSection = sec },
                                label = { Text("📂 $sec") }
                            )
                        }
                    }

                    // Level 1: Subject Folder
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeetSubject.entries.forEach { subj ->
                            FilterChip(
                                selected = selectedSubject == subj,
                                onClick = {
                                    selectedSubject = subj
                                    val firstCh = NeetQuestionBank.chaptersBySubject[subj]?.firstOrNull() ?: "Units & Dimensions"
                                    selectedChapter = firstCh
                                },
                                label = { Text(subj.label) }
                            )
                        }
                    }

                    // Level 2: Chapter Sub-Folder
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { chapterDropdownOpen = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("upload_studio_chapter_selector")
                        ) {
                            Text(
                                text = "📘 Sub-Folder (Chapter): $selectedChapter (${subjectChapters.size}) ▾",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = chapterDropdownOpen,
                            onDismissRequest = { chapterDropdownOpen = false },
                            modifier = Modifier.heightIn(max = 340.dp)
                        ) {
                            subjectChapters.forEach { ch ->
                                DropdownMenuItem(
                                    text = { Text(ch) },
                                    onClick = {
                                        selectedChapter = ch
                                        chapterDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }

                    // Level 3: Topic Sub-Sub-Folders (Create Unlimited Topic Boxes per Chapter)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "📦 Level-3 Topic Box:",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldRank
                        )
                        TextButton(onClick = { showNewTopicBoxDialog = true }) {
                            Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("+ New Topic Box", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        topicSubFolders.forEach { topicBox ->
                            FilterChip(
                                selected = customTopic == topicBox,
                                onClick = { customTopic = topicBox },
                                leadingIcon = { Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                label = { Text(topicBox) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = customTopic,
                        onValueChange = { customTopic = it },
                        label = { Text("Active Topic Box Name (e.g., Ovary, Kirchhoff's Law Traps)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("upload_studio_custom_topic_input")
                    )
                }
            }
        }

        // 3. Multi-Format Uploader (Text, PDF, Photo, Video, Files) + ✨ AI Polish Studio
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CobaltAccent.copy(alpha = 0.08f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, CobaltAccent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Upload Text / PDF / Photo / Video / Files",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Target: $selectedSection › ${selectedSubject.label} › $selectedChapter › $customTopic",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanSpark
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.CloudUpload,
                            contentDescription = null,
                            tint = CobaltAccent,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    // Direct Text / Formula Input Box
                    OutlinedTextField(
                        value = directTextNoteInput,
                        onValueChange = { directTextNoteInput = it },
                        label = { Text("Write or paste raw Hindi Notes / PDF text / Formulas here...") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Multi-Format Picker + ✨ AI Polish Toggle Button Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                multiFileLauncher.launch(
                                    arrayOf("application/pdf", "image/*", "video/*", "text/plain", "*/*")
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CobaltAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(46.dp).testTag("upload_studio_choose_files_btn")
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("PDF / Photo / Video", fontWeight = FontWeight.Bold, maxLines = 1)
                        }

                        Button(
                            onClick = { aiPolishExpanded = !aiPolishExpanded },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (aiPolishExpanded) GoldShield else VioletAi,
                                contentColor = if (aiPolishExpanded) Color.Black else Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(46.dp).testTag("ai_polish_toggle_btn")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("✨ AI Polish", fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    // ✨ EXPANDABLE AI POLISH STUDIO DRAWER (Custom Prompt + 1-Tap Presets + Live Preview + Publish)
                    AnimatedVisibility(visible = aiPolishExpanded) {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = VioletAi.copy(alpha = 0.14f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, VioletAi, RoundedCornerShape(14.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "✨ AI Polish Studio — Transform Large PDFs / Raw Notes via Custom Prompt",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = GoldShield
                                )
                                Text(
                                    "उदाहरण: 'इस बड़े PDF को केवल 1 पेज के बुलेट-पॉइंट शॉर्ट नोट्स में बदलो और सभी NCERT अपवादों को हाईलाइट करो'",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                // 1-Tap Smart Polish Preset Chips
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "⚡ Ultra-Short Bullet Notes" to "इस पूरी सामग्री को केवल 1 पेज के अल्ट्रा-शॉर्ट बुलेट-पॉइंट शॉर्ट नोट्स में बदलो।",
                                        "📖 Detailed Hindi NCERT Notes" to "इसे NCERT लाइन-बाय-लाइन विस्तृत हिंदी नोट्स में व्यवस्थित करो।",
                                        "⚠️ Extract Exceptions & Traps" to "इसमें से सभी NCERT अपवाद (Exceptions) और NTA के संभावित जाल अलग निकालो।",
                                        "🧪 Formula & Reaction Sheet" to "सभी मुख्य सूत्र और अभिक्रियाएँ एक त्वरित रिवीज़न शीट में बनाओ।"
                                    ).forEach { (chipLabel, presetInstruction) ->
                                        FilterChip(
                                            selected = aiPolishPrompt == presetInstruction,
                                            onClick = { aiPolishPrompt = presetInstruction },
                                            label = { Text(chipLabel, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = aiPolishPrompt,
                                    onValueChange = { aiPolishPrompt = it },
                                    label = { Text("Enter your custom AI Polish prompt...") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth().testTag("ai_polish_prompt_input")
                                )

                                Button(
                                    onClick = {
                                        val combinedSource = buildString {
                                            if (directTextNoteInput.isNotBlank()) appendLine(directTextNoteInput)
                                            if (extractedText.isNotBlank()) appendLine(extractedText)
                                        }
                                        isPolishing = true
                                        onRunCustomAiPolish(
                                            selectedSection,
                                            selectedSubject,
                                            selectedChapter,
                                            customTopic,
                                            aiPolishPrompt,
                                            combinedSource,
                                            attachedBitmap,
                                            attachedBytes,
                                            attachedMime
                                        ) { res ->
                                            isPolishing = false
                                            res.onSuccess { polishedText ->
                                                aiPolishedPreview = polishedText
                                                directTextNoteInput = polishedText
                                            }
                                        }
                                    },
                                    enabled = !isPolishing,
                                    colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                                    modifier = Modifier.fillMaxWidth().height(44.dp)
                                ) {
                                    if (isPolishing) {
                                        CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Run ✨ AI Polish Now", fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (aiPolishedPreview.isNotBlank()) {
                                    OutlinedTextField(
                                        value = aiPolishedPreview,
                                        onValueChange = {
                                            aiPolishedPreview = it
                                            directTextNoteInput = it
                                        },
                                        label = { Text("Polished Output (Editable before Publishing)") },
                                        minLines = 4,
                                        maxLines = 10,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    // Direct Publish Text/Polished Content to Selected Section & Topic Box
                    if (directTextNoteInput.isNotBlank()) {
                        Button(
                            onClick = {
                                onSaveOrUpdateModule(
                                    loadedModuleId,
                                    "${selectedSection}_${customTopic.take(22)}.md",
                                    selectedSubject,
                                    selectedChapter,
                                    "[$selectedSection] $customTopic",
                                    detectedPages,
                                    detectedScans,
                                    directTextNoteInput
                                ) { saved ->
                                    loadedModuleId = saved.id
                                    readingModule = saved
                                    readerTabIndex = if (selectedSection == "Short Notes") 2 else 1
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank),
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Text("☁️ Publish to $selectedSection › $customTopic (All Users)", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Ready Status Banner
                    if (hasReadyBanner) {
                        val minSuggested = (detectedPages * 15).coerceAtLeast(30)
                        val maxSuggested = (detectedPages * 25).coerceAtLeast(100)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = EmeraldRank.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, EmeraldRank.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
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
                                        text = "✅ Ready • $detectedPages page(s) • $detectedScans scan(s) — ideal for ~$minSuggested–$maxSuggested unique source-locked MCQs",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = EmeraldRank,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            hasReadyBanner = false
                                            loadedModuleId = null
                                            activeFileName = ""
                                            extractedText = ""
                                            attachedBitmap = null
                                            attachedBytes = null
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear files", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(
                                    text = "Loaded Source: ${activeFileName.ifBlank { "$selectedChapter Module.pdf" }}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "🔬 Deep NCERT Expansion (Line-by-Line + Hidden Diagram/Table Traps)",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = deepNcertExpansion,
                                        onCheckedChange = { deepNcertExpansion = it }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isWorking) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = VioletAi.copy(alpha = 0.15f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = VioletAi)
                        Text(
                            "DINU AI 3.8 Pro is synthesizing 100% Pure Hindi Medium NEET 2027 material...",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // 4. Four One-Click Ultra-Advanced Hindi Medium Generator Cards
        item {
            Text(
                "2. Four 1-Click Ultra-Advanced Hindi Medium Generators",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        // Card 1 — Real MCQs
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VioletAi.copy(alpha = 0.11f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, VioletAi.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Quiz, contentDescription = null, tint = VioletAi)
                        Column {
                            Text(
                                "Card 1 — Real MCQs (Pure Hindi Medium • NTA Level)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = VioletAi
                            )
                            Text(
                                "Source-locked multi-statement, Assertion-Reason & Numerical Trap MCQs",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(10, 20, 50, 100).forEach { preset ->
                            FilterChip(
                                selected = !useCustomMcqCount && mcqCountPreset == preset,
                                onClick = {
                                    useCustomMcqCount = false
                                    mcqCountPreset = preset
                                },
                                label = { Text("$preset") }
                            )
                        }
                        FilterChip(
                            selected = useCustomMcqCount,
                            onClick = { useCustomMcqCount = true },
                            label = { Text("Custom MCQs") }
                        )
                    }

                    if (useCustomMcqCount) {
                        OutlinedTextField(
                            value = customMcqCountInput,
                            onValueChange = { customMcqCountInput = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Custom MCQ Count (1–180)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = autoPublishToGlobalBank,
                            onClick = { autoPublishToGlobalBank = !autoPublishToGlobalBank },
                            label = { Text("☁️ Auto-Publish to Global Bank") }
                        )
                        FilterChip(
                            selected = previewAndAttemptFirst,
                            onClick = { previewAndAttemptFirst = !previewAndAttemptFirst },
                            label = { Text("🎯 Preview & Attempt First") }
                        )
                    }

                    Button(
                        onClick = {
                            onGenerateMcqs(
                                loadedModuleId,
                                activeFileName.ifBlank { "$selectedChapter Module.pdf" },
                                selectedSubject,
                                selectedChapter,
                                customTopic,
                                detectedPages,
                                detectedScans,
                                extractedText.ifBlank { directTextNoteInput },
                                effectiveMcqCount,
                                deepNcertExpansion,
                                autoPublishToGlobalBank,
                                previewAndAttemptFirst,
                                attachedBitmap,
                                attachedBytes,
                                attachedMime
                            ) { updated ->
                                loadedModuleId = updated.id
                            }
                        },
                        enabled = !isWorking,
                        colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("upload_studio_gen_mcqs_btn")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Generate $effectiveMcqCount MCQs →", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Cards 2, 3, 4 — Detailed Hindi Notes, 1-Page Short Notes, Special Exceptions & Traps
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CobaltAccent.copy(alpha = 0.10f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CobaltAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Card 2 — Detailed Hindi Notes",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = CobaltAccent
                            )
                            Text(
                                "Pure, typo-free Hindi Medium conceptual notes with NCERT highlights",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onGenerateHindiMaterial(
                                    loadedModuleId,
                                    "DETAILED_NOTES",
                                    activeFileName.ifBlank { "$selectedChapter Module.pdf" },
                                    selectedSubject,
                                    selectedChapter,
                                    customTopic,
                                    detectedPages,
                                    detectedScans,
                                    extractedText.ifBlank { directTextNoteInput },
                                    deepNcertExpansion,
                                    attachedBitmap,
                                    attachedBytes,
                                    attachedMime
                                ) { updated, _ ->
                                    loadedModuleId = updated.id
                                    readingModule = updated
                                    readerTabIndex = 1
                                }
                            },
                            enabled = !isWorking,
                            colors = ButtonDefaults.buttonColors(containerColor = CobaltAccent),
                            modifier = Modifier.testTag("upload_studio_gen_notes_btn")
                        ) {
                            Text("Generate Notes", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldRank.copy(alpha = 0.10f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, EmeraldRank.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Card 3 — 1-Page Short Notes",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldRank
                            )
                            Text(
                                "Ultra-concise formula & high-yield rapid revision sheet in Hindi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onGenerateHindiMaterial(
                                    loadedModuleId,
                                    "SHORT_NOTES_1PAGE",
                                    activeFileName.ifBlank { "$selectedChapter Module.pdf" },
                                    selectedSubject,
                                    selectedChapter,
                                    customTopic,
                                    detectedPages,
                                    detectedScans,
                                    extractedText.ifBlank { directTextNoteInput },
                                    deepNcertExpansion,
                                    attachedBitmap,
                                    attachedBytes,
                                    attachedMime
                                ) { updated, _ ->
                                    loadedModuleId = updated.id
                                    readingModule = updated
                                    readerTabIndex = 2
                                }
                            },
                            enabled = !isWorking,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank),
                            modifier = Modifier.testTag("upload_studio_gen_short_notes_btn")
                        ) {
                            Text("Generate 1-Page Sheet", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = GoldShield.copy(alpha = 0.11f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GoldShield.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Card 4 — Special Exceptions & Traps",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = GoldShield
                            )
                            Text(
                                "Extracts all NEET traps, inorganic/organic exceptions & tricky NCERT lines",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onGenerateHindiMaterial(
                                    loadedModuleId,
                                    "EXCEPTIONS_TRAPS",
                                    activeFileName.ifBlank { "$selectedChapter Module.pdf" },
                                    selectedSubject,
                                    selectedChapter,
                                    customTopic,
                                    detectedPages,
                                    detectedScans,
                                    extractedText.ifBlank { directTextNoteInput },
                                    deepNcertExpansion,
                                    attachedBitmap,
                                    attachedBytes,
                                    attachedMime
                                ) { updated, _ ->
                                    loadedModuleId = updated.id
                                    readingModule = updated
                                    readerTabIndex = 3
                                }
                            },
                            enabled = !isWorking,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldShield, contentColor = Color.Black),
                            modifier = Modifier.testTag("upload_studio_gen_exceptions_btn")
                        ) {
                            Icon(Icons.Filled.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Extract Exceptions", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 5. Saved Modules (count) Library
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "3. Saved Modules (${uploadedModules.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                OutlinedTextField(
                    value = moduleSearchQuery,
                    onValueChange = { moduleSearchQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    label = { Text("Search modules by chapter or topic...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("All", "Physics", "Chemistry", "Botany", "Zoology").forEach { subjFilter ->
                        FilterChip(
                            selected = moduleSubjectFilter == subjFilter,
                            onClick = { moduleSubjectFilter = subjFilter },
                            label = { Text(subjFilter) }
                        )
                    }
                }
            }
        }

        val chunkedModules = filteredModules.chunked(2)
        items(chunkedModules, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { mod ->
                    val isCurrentlyLoaded = loadedModuleId == mod.id
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCurrentlyLoaded) {
                                EmeraldRank.copy(alpha = 0.12f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                1.dp,
                                if (isCurrentlyLoaded) EmeraldRank else VioletAi.copy(alpha = 0.35f),
                                RoundedCornerShape(16.dp)
                            )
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
                                    text = mod.fileName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onToggleStarModule(mod) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (mod.isStarred) Icons.Filled.Star else Icons.Filled.StarBorder,
                                            contentDescription = "Star module",
                                            tint = if (mod.isStarred) GoldShield else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteModule(mod.id) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Delete module",
                                            tint = DinuCrimson,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "${mod.subject} • ${mod.chapter} • ${mod.pageCount}p",
                                style = MaterialTheme.typography.labelSmall,
                                color = CobaltAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = VioletAi.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "${mod.questionCount} Q • ${mod.notesCount} N • ${mod.shortNotesCount} SN",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = VioletAi,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        readingModule = mod
                                        readerTabIndex = 0
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f).height(34.dp)
                                ) {
                                    Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Read", style = MaterialTheme.typography.labelSmall)
                                }
                                Button(
                                    onClick = {
                                        loadedModuleId = mod.id
                                        activeFileName = mod.fileName
                                        val subjEnum = NeetSubject.entries.firstOrNull {
                                            it.label.equals(mod.subject, ignoreCase = true)
                                        } ?: NeetSubject.PHYSICS
                                        selectedSubject = subjEnum
                                        selectedChapter = mod.chapter
                                        customTopic = mod.customTopic
                                        detectedPages = mod.pageCount
                                        detectedScans = mod.scanCount.coerceAtLeast(1)
                                        extractedText = mod.extractedText
                                        hasReadyBanner = true
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isCurrentlyLoaded) EmeraldRank else CobaltAccent
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f).height(34.dp)
                                ) {
                                    Text(
                                        text = if (isCurrentlyLoaded) "Loaded" else "Load",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    // Add New Level-3 Topic Box Dialog
    if (showNewTopicBoxDialog) {
        AlertDialog(
            onDismissRequest = { showNewTopicBoxDialog = false },
            title = { Text("📦 Create New Topic Box under $selectedChapter") },
            text = {
                OutlinedTextField(
                    value = newTopicBoxInput,
                    onValueChange = { newTopicBoxInput = it },
                    label = { Text("Topic Name (e.g., Ovary, Kirchhoff's Law, VSEPR)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val clean = newTopicBoxInput.trim()
                    if (clean.isNotBlank()) {
                        if (!topicSubFolders.contains(clean)) topicSubFolders.add(clean)
                        customTopic = clean
                        newTopicBoxInput = ""
                        showNewTopicBoxDialog = false
                    }
                }) { Text("Create Topic Box") }
            },
            dismissButton = { TextButton(onClick = { showNewTopicBoxDialog = false }) { Text("Cancel") } }
        )
    }

    // Reader Modal for Saved Module
    if (readingModule != null) {
        val mod = readingModule!!
        val decodedQuestions = remember(mod.questionsJson) {
            NeetQuestionJsonCodec.decode(mod.questionsJson)
        }
        val subjEnum = NeetSubject.entries.firstOrNull { it.label.equals(mod.subject, ignoreCase = true) } ?: NeetSubject.PHYSICS
        val vaultRefId = "umod_vault_${mod.id}"

        AlertDialog(
            onDismissRequest = { readingModule = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(mod.fileName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "${mod.subject} • ${mod.chapter} • ${mod.questionCount} Q • ${mod.notesCount} N • ${mod.shortNotesCount} SN",
                        style = MaterialTheme.typography.labelSmall,
                        color = CobaltAccent
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TabRow(selectedTabIndex = readerTabIndex) {
                        Tab(selected = readerTabIndex == 0, onClick = { readerTabIndex = 0 }, text = { Text("MCQs") })
                        Tab(selected = readerTabIndex == 1, onClick = { readerTabIndex = 1 }, text = { Text("Notes") })
                        Tab(selected = readerTabIndex == 2, onClick = { readerTabIndex = 2 }, text = { Text("1-Page") })
                        Tab(selected = readerTabIndex == 3, onClick = { readerTabIndex = 3 }, text = { Text("Traps") })
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (readerTabIndex) {
                            0 -> {
                                if (decodedQuestions.isEmpty()) {
                                    Text(
                                        "अभी इस मॉड्यूल में कोई प्रश्न नहीं है। 'Load' दबाकर Card 1 से MCQs जनरेट करें।",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                readingModule = null
                                                onAttemptModuleQuestions(mod.fileName, subjEnum, mod.chapter, decodedQuestions)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("⚡ Attempt (${decodedQuestions.size})")
                                        }
                                        Button(
                                            onClick = {
                                                onPublishModuleQuestionsToBank(mod.fileName, subjEnum, mod.chapter, decodedQuestions)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = GoldShield, contentColor = Color.Black),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("☁️ Publish Bank")
                                        }
                                    }
                                    decodedQuestions.forEachIndexed { idx, q ->
                                        Card(
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    "प्र.${idx + 1}: ${q.hindiStem.ifBlank { q.stem }}",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                                                )
                                                q.options.forEachIndexed { oIdx, opt ->
                                                    val prefix = listOf("(A)", "(B)", "(C)", "(D)").getOrElse(oIdx) { "•" }
                                                    Text(
                                                        text = "$prefix $opt",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = if (oIdx == q.correctIndex) EmeraldRank else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                Text(
                                                    "व्याख्या: ${q.explanation}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            1 -> {
                                Text(
                                    text = mod.detailedNotesHindi.ifBlank {
                                        mod.extractedText.ifBlank {
                                            "अभी विस्तृत हिंदी नोट्स जनरेट नहीं किए गए हैं। मॉड्यूल को Load करके 'Card 2 — Generate Notes' दबाएँ।"
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            2 -> {
                                Text(
                                    text = mod.shortNotesHindi.ifBlank {
                                        "अभी 1-Page Short Notes जनरेट नहीं किए गए हैं। मॉड्यूल को Load करके 'Card 3 — Generate 1-Page Sheet' दबाएँ।"
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            else -> {
                                Text(
                                    text = mod.exceptionsHindi.ifBlank {
                                        "अभी Special Exceptions & Traps जनरेट नहीं किए गए हैं। मॉड्यूल को Load करके 'Card 4 — Extract Exceptions' दबाएँ।"
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UniversalVaultButton(
                            isInVault = privateVaultRefs.contains(vaultRefId),
                            onClick = {
                                val combinedContent = buildString {
                                    if (mod.detailedNotesHindi.isNotBlank()) appendLine(mod.detailedNotesHindi)
                                    if (mod.shortNotesHindi.isNotBlank()) appendLine("\n${mod.shortNotesHindi}")
                                    if (mod.exceptionsHindi.isNotBlank()) appendLine("\n${mod.exceptionsHindi}")
                                    if (mod.extractedText.isNotBlank()) appendLine("\n${mod.extractedText}")
                                }.ifBlank { "${mod.subject} • ${mod.chapter} (${mod.questionCount} Qs)" }
                                onSaveToPrivateVault(
                                    "Module",
                                    vaultRefId,
                                    "${mod.fileName} (${mod.chapter})",
                                    combinedContent,
                                    mod.customTopic,
                                    "${mod.subject}, ${mod.chapter}, Saved Module"
                                )
                            }
                        )
                        TextButton(onClick = { readingModule = null }) {
                            Text("Close")
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }
}
