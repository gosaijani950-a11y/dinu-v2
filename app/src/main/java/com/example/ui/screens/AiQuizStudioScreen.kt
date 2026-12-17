package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.StudioQuizEntity
import com.example.data.local.StudyFolderEntity
import com.example.data.local.VaultEntryEntity
import com.example.data.model.NeetQuestion
import com.example.data.model.NeetSubject
import com.example.data.model.PublishedQuizModule
import com.example.data.model.QuestionBasis
import com.example.data.model.StudioDifficultyTier
import com.example.data.model.StudioGenerationRequest
import com.example.data.seed.NeetQuestionBank
import com.example.ui.components.UniversalVaultButton
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.VioletAi

@Composable
fun AiQuizStudioScreen(
    isAdmin: Boolean,
    isGenerating: Boolean,
    isPublishing: Boolean,
    regeneratingIndex: Int?,
    draftQuestions: List<NeetQuestion>,
    liveQuizzes: List<StudioQuizEntity>,
    publishedModules: List<PublishedQuizModule>,
    folders: List<StudyFolderEntity>,
    vaultEntries: List<VaultEntryEntity>,
    savedQuestionIds: Set<String>,
    privateVaultRefs: Set<String> = emptySet(),
    onBack: () -> Unit,
    onGenerateMcqs: (StudioGenerationRequest, Bitmap?, ByteArray?, String?) -> Unit,
    onRegenerateQuestion: (Int, StudioGenerationRequest) -> Unit,
    onUpdateQuestionInline: (Int, NeetQuestion) -> Unit,
    onDeleteQuestionAt: (Int) -> Unit,
    onToggleSaveQuestion: (NeetQuestion) -> Unit,
    onSaveQuestionToPrivateVault: (NeetQuestion) -> Unit = {},
    onSaveModuleToPrivateVault: (PublishedQuizModule) -> Unit = {},
    onStartLiveAttempt: (List<NeetQuestion>, String, Int, NeetSubject?) -> Unit,
    onPublishToAllUsers: (String, NeetSubject?, String, List<NeetQuestion>) -> Unit,
    onSaveToVaultFolder: (String, List<NeetQuestion>) -> Unit,
    onResumeStudioQuiz: (StudioQuizEntity, Boolean) -> Unit,
    onEditStudioQuiz: (StudioQuizEntity) -> Unit,
    onDeleteStudioQuiz: (String) -> Unit,
    onOpenPublishedModule: (PublishedQuizModule) -> Unit,
    onDeletePublishedModule: (String) -> Unit,
    onPracticeVaultFolder: (StudyFolderEntity) -> Unit,
    onRenameVaultFolder: (String, String) -> Unit,
    onDeleteVaultFolder: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    isEmbedded: Boolean = false
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Generator, 1 = Live Quizzes, 2 = Vaults

    // Generator Configuration State
    var titleInput by remember { mutableStateOf("NEET 2027 AIR-1 Ranker") }
    var selectedSubject by remember { mutableStateOf<NeetSubject?>(null) }
    var selectedChapter by remember { mutableStateOf("All 102 Chapters") }
    var showChapterDialog by remember { mutableStateOf(false) }

    var questionCount by remember { mutableIntStateOf(15) }
    var useCustomCount by remember { mutableStateOf(false) }
    var customCountText by remember { mutableStateOf("25") }

    var timerMinutes by remember { mutableIntStateOf(20) }
    var useCustomTimer by remember { mutableStateOf(false) }
    var customTimerText by remember { mutableStateOf("45") }

    var difficultyTier by remember { mutableStateOf(StudioDifficultyTier.ULTRA) }
    var questionBasis by remember { mutableStateOf(QuestionBasis.ALL) }
    var specialFocus by remember { mutableStateOf("") }
    var voiceLocale by remember { mutableStateOf("hi-IN") }
    var youtubeLink by remember { mutableStateOf("") }
    var showYoutubeField by remember { mutableStateOf(false) }

    // Reference attachments state
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachmentBytes by remember { mutableStateOf<ByteArray?>(null) }
    var attachmentMime by remember { mutableStateOf<String?>(null) }
    var attachmentChipLabel by remember { mutableStateOf<String?>(null) }

    // Vault Save bar
    var vaultFolderInput by remember { mutableStateOf("") }

    // Preview expand & inline edit state
    var expandedExplanationIndices by remember { mutableStateOf(setOf<Int>()) }
    var editingQuestionPair by remember { mutableStateOf<Pair<Int, NeetQuestion>?>(null) }

    // Vault rename/open state
    var renamingFolder by remember { mutableStateOf<StudyFolderEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var expandedVaultFolderId by remember { mutableStateOf<String?>(null) }

    fun currentRequest(): StudioGenerationRequest = StudioGenerationRequest(
        title = titleInput,
        subject = selectedSubject,
        chapter = selectedChapter,
        questionCount = questionCount,
        timerMinutes = timerMinutes,
        difficultyTier = difficultyTier,
        basis = questionBasis,
        specialFocus = specialFocus,
        youtubeUrl = youtubeLink.trim()
    )

    // Launchers
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                specialFocus = if (specialFocus.isBlank()) spoken else "$specialFocus $spoken"
                onShowMessage("🎙️ Dictated ($voiceLocale): ${spoken.take(40)}")
            }
        }
    }

    val pdfDocPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
            attachedBitmap = null
            attachmentBytes = bytes.take(12_000_000).toByteArray()
            attachmentMime = context.contentResolver.getType(uri) ?: "application/pdf"
            attachmentChipLabel = "📄 PDF/Doc (${bytes.size / 1024} KB)"
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            attachmentBytes = null
            attachmentMime = null
            attachedBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
            attachmentChipLabel = "🖼️ Photo Reference"
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
            attachedBitmap = null
            attachmentBytes = bytes.take(12_000_000).toByteArray()
            attachmentMime = context.contentResolver.getType(uri) ?: "video/mp4"
            attachmentChipLabel = "🎬 Video (${bytes.size / 1024} KB)"
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Studio Bar
        if (!isEmbedded) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(40.dp).testTag("studio_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AI Quiz & Publishing Studio",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Easy → Ultra (AIR-1) • NCERT Line-by-Line & Concept Basis • Auto-Saved",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                        Surface(
                            color = (if (isAdmin) GoldShield else EmeraldRank).copy(alpha = 0.18f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (isAdmin) "Admin Cloud Sync" else "100% Local Vault Sync",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isAdmin) GoldShield else EmeraldRank,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(36.dp).testTag("studio_close_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Studio")
                        }
                    }
                }
            }
        }

        // 3 Studio Tabs
        val liveCount = liveQuizzes.size + publishedModules.size
        TabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text("Generator", maxLines = 1) },
                modifier = Modifier.testTag("studio_tab_generator")
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text("Live Quizzes ($liveCount)", maxLines = 1) },
                modifier = Modifier.testTag("studio_tab_live_quizzes")
            )
            Tab(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                text = { Text("Vaults (${folders.size})", maxLines = 1) },
                modifier = Modifier.testTag("studio_tab_vaults")
            )
        }

        when (activeTab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Configuration Grid Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, VioletAi.copy(alpha = 0.38f), RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = titleInput,
                                onValueChange = { titleInput = it },
                                label = { Text("Test / Quiz Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("studio_title_input")
                            )

                            // Subject Selector
                            Text("Subject", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedSubject == null,
                                    onClick = {
                                        selectedSubject = null
                                        selectedChapter = "All 102 Chapters"
                                    },
                                    label = { Text("All Subjects") }
                                )
                                NeetSubject.entries.forEach { subj ->
                                    FilterChip(
                                        selected = selectedSubject == subj,
                                        onClick = {
                                            selectedSubject = subj
                                            selectedChapter = "All 102 Chapters"
                                        },
                                        label = { Text(subj.label) }
                                    )
                                }
                            }

                            // Searchable 102-Chapter Picker
                            OutlinedButton(
                                onClick = { showChapterDialog = true },
                                modifier = Modifier.fillMaxWidth().testTag("studio_chapter_picker")
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Chapter: $selectedChapter", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            // Number of Questions
                            Text("Number of Questions", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(10, 15, 20, 30, 45, 60, 100, 180).forEach { cnt ->
                                    FilterChip(
                                        selected = !useCustomCount && questionCount == cnt,
                                        onClick = {
                                            useCustomCount = false
                                            questionCount = cnt
                                        },
                                        label = { Text("$cnt") }
                                    )
                                }
                                FilterChip(
                                    selected = useCustomCount,
                                    onClick = {
                                        useCustomCount = true
                                        questionCount = customCountText.toIntOrNull()?.coerceIn(1, 180) ?: 25
                                    },
                                    label = { Text("Custom") }
                                )
                            }
                            if (useCustomCount) {
                                OutlinedTextField(
                                    value = customCountText,
                                    onValueChange = { raw ->
                                        customCountText = raw.filter { it.isDigit() }.take(3)
                                        questionCount = customCountText.toIntOrNull()?.coerceIn(1, 180) ?: 15
                                    },
                                    label = { Text("Custom Questions (1–180)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Timer Duration
                            Text("Timer Duration", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(10 to "10m", 15 to "15m", 20 to "20m", 30 to "30m", 60 to "60m", 180 to "180m", 0 to "No Timer").forEach { (mins, label) ->
                                    FilterChip(
                                        selected = !useCustomTimer && timerMinutes == mins,
                                        onClick = {
                                            useCustomTimer = false
                                            timerMinutes = mins
                                        },
                                        label = { Text(label) }
                                    )
                                }
                                FilterChip(
                                    selected = useCustomTimer,
                                    onClick = {
                                        useCustomTimer = true
                                        timerMinutes = customTimerText.toIntOrNull()?.coerceIn(1, 240) ?: 45
                                    },
                                    label = { Text("Custom") }
                                )
                            }
                            if (useCustomTimer) {
                                OutlinedTextField(
                                    value = customTimerText,
                                    onValueChange = { raw ->
                                        customTimerText = raw.filter { it.isDigit() }.take(3)
                                        timerMinutes = customTimerText.toIntOrNull()?.coerceIn(1, 240) ?: 30
                                    },
                                    label = { Text("Custom Timer (minutes)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Difficulty Tier (Easy -> Ultra)
                            Text("Difficulty Tier (Easy → Ultra)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StudioDifficultyTier.entries.forEach { tier ->
                                    FilterChip(
                                        selected = difficultyTier == tier,
                                        onClick = { difficultyTier = tier },
                                        label = { Text(tier.label) }
                                    )
                                }
                            }

                            // Question Basis / Pattern
                            Text("Question Basis / Pattern", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                QuestionBasis.entries.forEach { basis ->
                                    val lbl = if (basis == QuestionBasis.ALL) "All Patterns Mix" else basis.label
                                    FilterChip(
                                        selected = questionBasis == basis,
                                        onClick = { questionBasis = basis },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Special Topic Focus + Voice Dictate
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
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
                                Text(
                                    "Special Topic Focus / NCERT Page / Trap Instructions",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = voiceLocale == "hi-IN",
                                    onClick = { voiceLocale = if (voiceLocale == "hi-IN") "en-IN" else "hi-IN" },
                                    label = { Text(if (voiceLocale == "hi-IN") "हिंदी Voice" else "EN Voice") }
                                )
                            }

                            OutlinedTextField(
                                value = specialFocus,
                                onValueChange = { specialFocus = it },
                                placeholder = {
                                    Text("उदा. केवल NCERT की छिपी हुई लाइनों, तालिकाओं और अपवादों पर आधारित बहु-कथन (Multi-Statement) प्रश्न बनाएं...")
                                },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth().testTag("studio_special_focus_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, voiceLocale)
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "बोलें: NCERT टॉपिक या प्रश्न निर्देश...")
                                        }
                                        runCatching { voiceLauncher.launch(intent) }
                                            .onFailure {
                                                onShowMessage("Voice Speech Recognizer unavailable on this device — please type instructions above.")
                                            }
                                    },
                                    modifier = Modifier.height(44.dp).testTag("studio_voice_dictate_button")
                                ) {
                                    Icon(Icons.Filled.Mic, contentDescription = "Voice Dictate", tint = DinuCrimson, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("🎙️ Voice Dictate")
                                }
                                if (specialFocus.isNotBlank()) {
                                    TextButton(onClick = { specialFocus = "" }) {
                                        Text("Clear")
                                    }
                                }
                            }
                        }
                    }
                }

                // Upload Reference Material Bar
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Upload Reference Material (Optional)", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { pdfDocPicker.launch(arrayOf("application/pdf", "text/plain", "text/*")) },
                                    modifier = Modifier.height(42.dp)
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("📄 PDF / Doc", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    modifier = Modifier.height(42.dp)
                                ) {
                                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("🖼️ Photo / Image", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                                    modifier = Modifier.height(42.dp)
                                ) {
                                    Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("🎬 Video", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { showYoutubeField = !showYoutubeField },
                                    modifier = Modifier.height(42.dp)
                                ) {
                                    Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("🔗 YouTube Link", style = MaterialTheme.typography.labelSmall)
                                }
                            }

                            if (showYoutubeField || youtubeLink.isNotBlank()) {
                                OutlinedTextField(
                                    value = youtubeLink,
                                    onValueChange = { youtubeLink = it },
                                    label = { Text("🔗 YouTube Lecture Link") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (attachmentChipLabel != null || youtubeLink.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (attachmentChipLabel != null) {
                                        Surface(color = CobaltAccent.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(attachmentChipLabel!!, style = MaterialTheme.typography.labelSmall, color = CobaltAccent)
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    "×",
                                                    fontWeight = FontWeight.Bold,
                                                    color = DinuCrimson,
                                                    modifier = Modifier.clickable {
                                                        attachedBitmap = null
                                                        attachmentBytes = null
                                                        attachmentMime = null
                                                        attachmentChipLabel = null
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    if (youtubeLink.isNotBlank()) {
                                        Surface(color = DinuCrimson.copy(alpha = 0.14f), shape = RoundedCornerShape(50)) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("🔗 YouTube Attached", style = MaterialTheme.typography.labelSmall, color = DinuCrimson)
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    "×",
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.clickable { youtubeLink = "" }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Primary Action Row
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onGenerateMcqs(currentRequest(), attachedBitmap, attachmentBytes, attachmentMime)
                            },
                            enabled = !isGenerating,
                            colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("studio_generate_button")
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Generating Pure Hindi NEET 2027 MCQs...")
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("✨ Generate $questionCount Advanced MCQs")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onStartLiveAttempt(draftQuestions, titleInput.ifBlank { "AI Studio Quiz" }, timerMinutes, selectedSubject)
                                },
                                enabled = draftQuestions.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("studio_start_attempt_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("▶ Start Live Attempt (${draftQuestions.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            if (isAdmin) {
                                Button(
                                    onClick = {
                                        onPublishToAllUsers(titleInput, selectedSubject, selectedChapter, draftQuestions)
                                    },
                                    enabled = draftQuestions.isNotEmpty() && !isPublishing,
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldShield, contentColor = Color.Black),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("studio_admin_publish_button")
                                ) {
                                    if (isPublishing) {
                                        CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(16.dp))
                                    } else {
                                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("☁️ Publish to All Users", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }

                // Permanent Local Vault Save Bar
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = vaultFolderInput,
                                onValueChange = { vaultFolderInput = it },
                                placeholder = { Text("Folder / Vault Name to save permanently...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("studio_vault_folder_input")
                            )
                            Button(
                                onClick = {
                                    onSaveToVaultFolder(vaultFolderInput, draftQuestions)
                                    if (vaultFolderInput.isNotBlank() && draftQuestions.isNotEmpty()) {
                                        vaultFolderInput = ""
                                    }
                                },
                                enabled = draftQuestions.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = CobaltAccent),
                                modifier = Modifier.height(50.dp).testTag("studio_save_vault_button")
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("💾 Save in Vault", maxLines = 1)
                            }
                        }
                    }
                }

                // Live Generated Question Preview List
                if (draftQuestions.isNotEmpty()) {
                    item {
                        Text(
                            "Live Preview (${draftQuestions.size} Pure Hindi NEET 2027 MCQs)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldRank
                        )
                    }
                    itemsIndexed(draftQuestions, key = { idx, q -> "${q.id}_$idx" }) { idx, q ->
                        val isSaved = savedQuestionIds.contains(q.id)
                        val isExpanded = expandedExplanationIndices.contains(idx)
                        val ansLetter = listOf("A", "B", "C", "D").getOrElse(q.correctIndex) { "A" }
                        val isRegening = regeneratingIndex == idx

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Q${idx + 1} • ${q.subject.label} • ${q.chapter}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = CobaltAccent,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(color = EmeraldRank.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = "Ans: $ansLetter",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = EmeraldRank,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    // Glowing Save icon
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .then(
                                                if (isSaved) Modifier
                                                    .shadow(10.dp, CircleShape, ambientColor = GoldShield, spotColor = GoldShield)
                                                    .background(GoldShield.copy(alpha = 0.24f), CircleShape)
                                                    .border(1.5.dp, GoldShield, CircleShape)
                                                else Modifier
                                                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                                            )
                                            .clip(CircleShape)
                                            .clickable { onToggleSaveQuestion(q) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                            contentDescription = if (isSaved) "Saved" else "Save",
                                            tint = if (isSaved) GoldShield else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    UniversalVaultButton(
                                        isInVault = privateVaultRefs.contains("q_${q.id}"),
                                        onClick = { onSaveQuestionToPrivateVault(q) },
                                        testTag = "vault_btn_studio_${q.id}"
                                    )
                                }

                                Text(q.stem, style = MaterialTheme.typography.bodyMedium)

                                q.options.forEachIndexed { optIdx, opt ->
                                    val letter = listOf("A", "B", "C", "D").getOrElse(optIdx) { "?" }
                                    val isRight = optIdx == q.correctIndex
                                    Text(
                                        text = "($letter) $opt",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isRight) EmeraldRank else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (isRight) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            expandedExplanationIndices = if (isExpanded) {
                                                expandedExplanationIndices - idx
                                            } else {
                                                expandedExplanationIndices + idx
                                            }
                                        },
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Icon(
                                            if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isExpanded) "Hide Explanation" else "Explanation", style = MaterialTheme.typography.labelSmall)
                                    }

                                    OutlinedButton(
                                        onClick = { onRegenerateQuestion(idx, currentRequest()) },
                                        enabled = regeneratingIndex == null,
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        if (isRegening) {
                                            CircularProgressIndicator(modifier = Modifier.size(14.dp))
                                        } else {
                                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                        }
                                        Spacer(Modifier.width(4.dp))
                                        Text("Regenerate", style = MaterialTheme.typography.labelSmall)
                                    }

                                    if (isAdmin) {
                                        OutlinedButton(
                                            onClick = { editingQuestionPair = idx to q },
                                            modifier = Modifier.height(36.dp)
                                        ) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit", modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Edit", style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = { onDeleteQuestionAt(idx) },
                                            modifier = Modifier.height(36.dp)
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = DinuCrimson, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }

                                if (isExpanded) {
                                    Surface(
                                        color = EmeraldRank.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("📖 ${q.ncertRef}", style = MaterialTheme.typography.labelSmall, color = GoldShield)
                                            Text(q.explanation, style = MaterialTheme.typography.bodySmall)
                                            if (q.shortcutTrick.isNotBlank()) {
                                                Text("⚡ शॉर्टकट: ${q.shortcutTrick}", style = MaterialTheme.typography.labelSmall, color = EmeraldRank)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Tab 1: Live Quizzes (Local Studio Auto-Saved + Admin Cloud Published)
            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (publishedModules.isNotEmpty()) {
                    item {
                        Text(
                            "☁️ Admin Cloud Published Modules (Delta Synced)",
                            style = MaterialTheme.typography.titleSmall,
                            color = GoldShield
                        )
                    }
                    items(publishedModules, key = { it.moduleId }) { mod ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, GoldShield.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(mod.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Surface(color = GoldShield.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                                        Text(
                                            "v${mod.versionNumber} • ${mod.questionCount} Qs",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldShield,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text("${mod.subject} • ${mod.chapter}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { onOpenPublishedModule(mod) },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank)
                                    ) {
                                        Text("Start Attempt")
                                    }
                                    UniversalVaultButton(
                                        isInVault = privateVaultRefs.contains("mod_${mod.moduleId}"),
                                        onClick = { onSaveModuleToPrivateVault(mod) },
                                        testTag = "vault_btn_mod_${mod.moduleId}"
                                    )
                                    if (isAdmin) {
                                        OutlinedButton(onClick = { onDeletePublishedModule(mod.moduleId) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = DinuCrimson, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        "📱 Auto-Saved Studio Quizzes (${liveQuizzes.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = CobaltAccent
                    )
                }

                if (liveQuizzes.isEmpty()) {
                    item {
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "No generated Studio quizzes yet. Switch to Generator tab to create your first NEET 2027 quiz!",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(liveQuizzes, key = { it.id }) { quiz ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(quiz.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    if (quiz.isAdminPublished) {
                                        Surface(color = GoldShield.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                                            Text("Published v${quiz.versionNumber}", style = MaterialTheme.typography.labelSmall, color = GoldShield, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                        }
                                    }
                                }
                                Text(
                                    "${quiz.subject} • ${quiz.chapter} • ${quiz.questionCount} Qs • ${quiz.difficulty}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onResumeStudioQuiz(quiz, true) },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank)
                                    ) {
                                        Text("Start Attempt")
                                    }
                                    if (quiz.lastAttemptIndex > 0) {
                                        OutlinedButton(onClick = { onResumeStudioQuiz(quiz, false) }) {
                                            Text("Resume (Q${quiz.lastAttemptIndex + 1})")
                                        }
                                    }
                                    if (isAdmin) {
                                        OutlinedButton(onClick = {
                                            onEditStudioQuiz(quiz)
                                            activeTab = 0
                                        }) {
                                            Text("Edit")
                                        }
                                    }
                                    OutlinedButton(onClick = { onDeleteStudioQuiz(quiz.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = DinuCrimson, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Tab 2: Vaults (Permanent Local Custom Folders)
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        "Permanent Offline Vault Folders (Room Local Storage • 0 KB Server)",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldRank
                    )
                }
                items(folders, key = { it.id }) { folder ->
                    val folderEntries = vaultEntries.filter { it.folderId == folder.id }
                    val isOpen = expandedVaultFolderId == folder.id
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(folder.colorHex).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .clickable {
                                expandedVaultFolderId = if (isOpen) null else folder.id
                            }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.Folder, contentDescription = null, tint = Color(folder.colorHex))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(folder.name, style = MaterialTheme.typography.titleSmall)
                                        Text("${folderEntries.size} saved items", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Icon(
                                    if (isOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = "Expand Folder"
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onPracticeVaultFolder(folder) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Practice Offline")
                                }
                                OutlinedButton(onClick = {
                                    renamingFolder = folder
                                    renameText = folder.name
                                }) {
                                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Rename")
                                }
                                if (folder.id != "folder_default") {
                                    OutlinedButton(onClick = { onDeleteVaultFolder(folder.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = null, tint = DinuCrimson, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Delete", color = DinuCrimson)
                                    }
                                }
                            }

                            if (isOpen && folderEntries.isNotEmpty()) {
                                folderEntries.filter { it.itemType != "STUDIO_PACK" }.take(10).forEach { entry ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(entry.title, style = MaterialTheme.typography.labelSmall, color = CobaltAccent)
                                            Text(entry.content, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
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

    // Searchable 102-Chapter Picker Dialog
    if (showChapterDialog) {
        var search by remember { mutableStateOf("") }
        val baseChapters = if (selectedSubject == null) {
            NeetQuestionBank.all102Chapters
        } else {
            NeetQuestionBank.chaptersBySubject[selectedSubject].orEmpty()
        }
        val filtered = baseChapters.filter { search.isBlank() || it.contains(search, ignoreCase = true) }
        AlertDialog(
            onDismissRequest = { showChapterDialog = false },
            title = { Text("Select Chapter (${baseChapters.size} NCERT Chapters)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        label = { Text("Search NCERT chapter...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        item {
                            TextButton(
                                onClick = {
                                    selectedChapter = "All 102 Chapters"
                                    showChapterDialog = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("All Chapters (${baseChapters.size})", fontWeight = FontWeight.Bold) }
                        }
                        items(filtered) { ch ->
                            TextButton(
                                onClick = {
                                    selectedChapter = ch
                                    showChapterDialog = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(ch, modifier = Modifier.fillMaxWidth()) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showChapterDialog = false }) { Text("Close") } }
        )
    }

    // Admin Inline Question Edit Dialog
    if (editingQuestionPair != null) {
        val (editIdx, origQ) = editingQuestionPair!!
        var stemText by remember(origQ) { mutableStateOf(origQ.stem) }
        var optA by remember(origQ) { mutableStateOf(origQ.options.getOrElse(0) { "" }) }
        var optB by remember(origQ) { mutableStateOf(origQ.options.getOrElse(1) { "" }) }
        var optC by remember(origQ) { mutableStateOf(origQ.options.getOrElse(2) { "" }) }
        var optD by remember(origQ) { mutableStateOf(origQ.options.getOrElse(3) { "" }) }
        var correctIdx by remember(origQ) { mutableIntStateOf(origQ.correctIndex) }
        var expText by remember(origQ) { mutableStateOf(origQ.explanation) }

        AlertDialog(
            onDismissRequest = { editingQuestionPair = null },
            title = { Text("Edit Q${editIdx + 1} (Admin Inline)") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(value = stemText, onValueChange = { stemText = it }, label = { Text("Question Stem (Hindi)") }, minLines = 2)
                    OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A") })
                    OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B") })
                    OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C") })
                    OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("A", "B", "C", "D").forEachIndexed { i, lbl ->
                            FilterChip(selected = correctIdx == i, onClick = { correctIdx = i }, label = { Text("Ans: $lbl") })
                        }
                    }
                    OutlinedTextField(value = expText, onValueChange = { expText = it }, label = { Text("Explanation") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateQuestionInline(
                        editIdx,
                        origQ.copy(
                            stem = stemText,
                            hindiStem = stemText,
                            options = listOf(optA, optB, optC, optD),
                            correctIndex = correctIdx,
                            explanation = expText
                        )
                    )
                    editingQuestionPair = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingQuestionPair = null }) { Text("Cancel") } }
        )
    }

    // Rename Vault Folder Dialog
    if (renamingFolder != null) {
        AlertDialog(
            onDismissRequest = { renamingFolder = null },
            title = { Text("Rename Vault Folder") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Folder Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameVaultFolder(renamingFolder!!.id, renameText)
                    renamingFolder = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renamingFolder = null }) { Text("Cancel") } }
        )
    }
}
