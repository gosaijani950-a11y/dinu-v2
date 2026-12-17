package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.AppPrefsState
import com.example.data.model.AdminAuditLogEntry
import com.example.data.model.AdminUserRow
import com.example.data.model.AiRuntimeConfig
import com.example.data.model.AppConfig
import com.example.data.model.EmergencyTicket
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.HeaderIconId
import com.example.data.model.HeaderTapAction
import com.example.data.model.HeaderTapConfig
import com.example.data.model.LiveBannerConfig
import com.example.data.model.ModerationMode
import com.example.data.model.NeetQuestion
import com.example.data.model.NeetSubject
import com.example.data.model.QuestionReport
import com.example.data.model.ReportReason
import com.example.data.model.ShieldTier
import com.example.data.model.SmartAccessKey
import com.example.data.model.StudentPreviewSnapshot
import com.example.data.model.SubAdminAccount
import com.example.data.model.UnifiedStudentCrmItem
import com.example.data.model.UserPrivateSecurity
import com.example.data.model.UserProfile
import com.example.data.remote.AiUiState
import com.example.data.remote.WorkerHealthStatus
import com.example.ui.components.UniversalVaultButton
import com.example.ui.components.shieldColor
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.VioletAi
import com.example.ui.viewmodel.SubAdminPermissions
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DinuAiBottomSheet(
    aiState: AiUiState,
    initialBitmap: Bitmap? = null,
    initialSummary: String? = null,
    privateVaultRefs: Set<String> = emptySet(),
    onSaveAiToPrivateVault: (prompt: String, answer: String, refId: String) -> Unit = { _, _, _ -> },
    onRequestScreenShare: () -> Unit = {},
    onClearInitialAttachment: () -> Unit = {},
    onAskAi: (String, Bitmap?, String, ByteArray?, String?, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var prompt by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(initialBitmap) }
    var attachmentBytes by remember { mutableStateOf<ByteArray?>(null) }
    var attachmentMime by remember { mutableStateOf<String?>(null) }
    var mediaLabel by remember { mutableStateOf(if (initialBitmap != null) "SCREEN_SHARE" else "TEXT") }
    var attachmentSummary by remember { mutableStateOf<String?>(if (initialBitmap != null) (initialSummary ?: "📺 Live Screen Share frame attached") else null) }
    var modeLabel by remember { mutableStateOf("Step-by-Step NCERT") }

    LaunchedEffect(initialBitmap, initialSummary) {
        if (initialBitmap != null) {
            attachedBitmap = initialBitmap
            attachmentBytes = null
            attachmentMime = null
            mediaLabel = "SCREEN_SHARE"
            attachmentSummary = initialSummary ?: "📺 Live Screen Share frame attached"
        }
    }

    var isRecording by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var voiceFile by remember { mutableStateOf<File?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                recorder?.stop()
                recorder?.release()
            }
        }
    }

    fun startVoice() {
        val out = File(context.cacheDir, "ai_voice_${System.currentTimeMillis()}.m4a")
        voiceFile = out
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context)
        else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        rec.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setMaxDuration(30_000)
            setOutputFile(out.absolutePath)
            prepare()
            start()
        }
        recorder = rec
        isRecording = true
    }

    fun stopVoice() {
        runCatching {
            recorder?.stop()
            recorder?.release()
        }
        recorder = null
        isRecording = false
        val f = voiceFile
        if (f != null && f.exists()) {
            attachedBitmap = null
            attachmentBytes = f.readBytes()
            attachmentMime = "audio/mp4"
            mediaLabel = "VOICE"
            attachmentSummary = "Voice clip ready (${(attachmentBytes?.size ?: 0) / 1024} KB)"
            f.delete()
        }
        voiceFile = null
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoice()
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            attachmentBytes = null
            attachmentMime = null
            mediaLabel = "PHOTO"
            attachmentSummary = "Photo attached"
            attachedBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        if (bmp != null) {
            attachmentBytes = null
            attachmentMime = null
            mediaLabel = "PHOTO"
            attachedBitmap = bmp
            attachmentSummary = "📸 Live Camera capture attached"
        } else {
            attachmentSummary = "Camera unavailable/cancelled — use Photo upload"
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
            attachedBitmap = null
            attachmentBytes = bytes.take(10_000_000).toByteArray()
            attachmentMime = context.contentResolver.getType(uri) ?: "video/mp4"
            mediaLabel = "VIDEO"
            attachmentSummary = "Video attached (${bytes.size / 1024} KB)"
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
            attachedBitmap = null
            attachmentBytes = bytes.take(10_000_000).toByteArray()
            attachmentMime = context.contentResolver.getType(uri) ?: "application/pdf"
            mediaLabel = "PDF"
            attachmentSummary = "Document attached (${bytes.size / 1024} KB)"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.img_dinu_ai_avatar),
                    contentDescription = "DINU AI",
                    modifier = Modifier.size(42.dp).clip(CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("DINU AI • Zero Word-Limit Mentor", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Text, Photo, Camera, Video & Screen Share • 100% Hindi Medium",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldRank
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Step-by-Step NCERT", "Formula & Trick", "Trap Check").forEach { m ->
                    FilterChip(selected = modeLabel == m, onClick = { modeLabel = m }, label = { Text(m) })
                }
            }

            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Ask any Physics, Chemistry, or Biology doubt...") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("dinu_ai_input")
            )

            // Multimodal Picker Row: Photo / Camera / Video / Screen Share / Voice / PDF
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.height(44.dp).testTag("ai_mode_photo")
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Photo Upload", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Photo", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = {
                        runCatching { cameraLauncher.launch(null) }
                            .onFailure {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                    },
                    modifier = Modifier.height(44.dp).testTag("ai_mode_camera")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = "Live Camera", tint = CobaltAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Camera", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                    modifier = Modifier.height(44.dp).testTag("ai_mode_video")
                ) {
                    Icon(Icons.Filled.Videocam, contentDescription = "Video Upload", tint = VioletAi, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Video", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onRequestScreenShare,
                    modifier = Modifier.height(44.dp).testTag("ai_mode_screen_share")
                ) {
                    Icon(Icons.Filled.ScreenShare, contentDescription = "Screen Share", tint = EmeraldRank, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Screen Share", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = {
                        if (isRecording) stopVoice()
                        else {
                            val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (ok) startVoice() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.height(44.dp).testTag("ai_mode_voice")
                ) {
                    Icon(
                        if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = "Voice Doubt",
                        tint = if (isRecording) DinuCrimson else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isRecording) "Stop Mic" else "Voice", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = { pdfPicker.launch(arrayOf("application/pdf", "text/plain", "text/*")) },
                    modifier = Modifier.height(44.dp).testTag("ai_mode_pdf")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = "PDF Upload", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF / Doc", style = MaterialTheme.typography.labelSmall)
                }
            }

            if (attachmentSummary != null) {
                Surface(color = CobaltAccent.copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📎 $attachmentSummary", style = MaterialTheme.typography.labelSmall, color = CobaltAccent)
                        TextButton(onClick = {
                            attachedBitmap = null
                            attachmentBytes = null
                            attachmentMime = null
                            attachmentSummary = null
                            mediaLabel = "TEXT"
                            onClearInitialAttachment()
                        }) { Text("Clear") }
                    }
                }
            }

            if (attachedBitmap != null) {
                Image(
                    bitmap = attachedBitmap!!.asImageBitmap(),
                    contentDescription = "Doubt attachment",
                    modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp))
                )
            }

            Button(
                onClick = {
                    onAskAi(prompt, attachedBitmap, modeLabel, attachmentBytes, attachmentMime, mediaLabel)
                },
                enabled = aiState !is AiUiState.Loading,
                colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ask_dinu_ai_submit")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Solve Full (Zero Word-Limit)")
            }

            when (aiState) {
                is AiUiState.Idle -> {}
                is AiUiState.Loading -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(Modifier.size(20.dp))
                        Text("DINU AI generating unrestricted NCERT answer...")
                    }
                }
                is AiUiState.Streaming -> {
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(aiState.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                    }
                }
                is AiUiState.Success -> {
                    val aiRefId = "ai_${aiState.text.hashCode()}"
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("✓ Archived to Offline Vault (0 KB Cloud AI)", style = MaterialTheme.typography.labelSmall, color = EmeraldRank, modifier = Modifier.weight(1f))
                                UniversalVaultButton(
                                    isInVault = privateVaultRefs.contains(aiRefId),
                                    onClick = {
                                        onSaveAiToPrivateVault(
                                            prompt.ifBlank { "$mediaLabel Doubt" },
                                            aiState.text,
                                            aiRefId
                                        )
                                    },
                                    testTag = "vault_btn_dinu_ai"
                                )
                            }
                            Text(aiState.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is AiUiState.Error -> {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = DinuCrimson.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(aiState.message, color = DinuCrimson, style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(
                                onClick = {
                                    onAskAi(prompt, attachedBitmap, modeLabel, attachmentBytes, attachmentMime, mediaLabel)
                                },
                                modifier = Modifier.fillMaxWidth().height(44.dp).testTag("dinu_ai_retry_button")
                            ) {
                                Text("Retry AI Query")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportQuestionSheet(
    question: NeetQuestion,
    onSubmitReport: (NeetQuestion, String, String) -> Unit,
    onSubmitSuggestion: (String, String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Report Q, 1 = Suggestion
    var selectedReason by remember { mutableStateOf(ReportReason.WRONG_ANSWER) }
    var suggestionTitle by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TabRow(selectedTabIndex = modeTab) {
                Tab(selected = modeTab == 0, onClick = { modeTab = 0 }, text = { Text("🚩 Report Q") })
                Tab(selected = modeTab == 1, onClick = { modeTab = 1 }, text = { Text("💡 Suggest") })
            }

            if (modeTab == 0) {
                Text("Smart Question Report & Bounty", style = MaterialTheme.typography.titleMedium)
                Text(question.stem, style = MaterialTheme.typography.bodySmall, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)

                ReportReason.entries.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedReason = reason }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selectedReason == reason, onClick = { selectedReason = reason })
                        Spacer(Modifier.width(6.dp))
                        Text(reason.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Optional Note / Your Better Shortcut Trick") },
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        onSubmitReport(question, selectedReason.label, note)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DinuCrimson),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Submit Report")
                }
            } else {
                Text("💡 Student Suggestion Box", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Request new NCERT chapters, feature ideas, or PYQ modules.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = suggestionTitle,
                    onValueChange = { suggestionTitle = it },
                    label = { Text("Suggestion Topic / Chapter") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Details") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onSubmitSuggestion(suggestionTitle, note)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltAccent),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Send Suggestion")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun AdminCommandScreen(
    adminRoleLabel: String,
    users: List<UserProfile>,
    userRows: List<AdminUserRow>,
    tickets: List<EmergencyTicket>,
    reports: List<QuestionReport>,
    appConfig: AppConfig?,
    headerTapConfig: HeaderTapConfig,
    subAdminPermissions: SubAdminPermissions,
    subAdmins: List<SubAdminAccount>,
    publishedModulesCount: Int,
    crmStudents: List<UnifiedStudentCrmItem> = emptyList(),
    adminAuditLogs: List<AdminAuditLogEntry> = emptyList(),
    smartAccessKeys: List<SmartAccessKey> = emptyList(),
    featureFlags: FeatureFlagsConfig = FeatureFlagsConfig(),
    liveBanner: LiveBannerConfig = LiveBannerConfig(),
    aiRuntimeConfig: AiRuntimeConfig = AiRuntimeConfig(),
    appPrefs: AppPrefsState = AppPrefsState(),
    workerHealth: WorkerHealthStatus? = null,
    supabaseHealthText: String = "Not Tested",
    onSyncCrmNow: () -> Unit = {},
    onSaveUnifiedStudent: (UnifiedStudentCrmItem, String, String) -> Unit = { _, _, _ -> },
    onBulkModeration: (Set<String>, ModerationMode) -> Unit = { _, _ -> },
    buildPreviewSnapshot: (UnifiedStudentCrmItem) -> StudentPreviewSnapshot = {
        StudentPreviewSnapshot(
            student = it,
            appLockActiveForStudent = false,
            appLockReason = "Unlocked",
            communityAllowed = true,
            floatingAiEnabled = true,
            vaultAccessAllowed = true,
            modulesAccessAllowed = true,
            activeFeatureFlagsSummary = emptyList()
        )
    },
    onDeployLiveLockConfig: (String, Boolean, Long, Long, String, String, String, String) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onCreateSmartAccessKey: (String, Boolean, Int, Int) -> Unit = { _, _, _, _ -> },
    onRevokeSmartAccessKey: (String) -> Unit = {},
    onDeployFeatureFlagsAndBanner: (FeatureFlagsConfig, LiveBannerConfig) -> Unit = { _, _ -> },
    onForceClientSync: () -> Unit = {},
    onSaveAiRuntimeConfig: (AiRuntimeConfig) -> Unit = {},
    onSaveCloudCredentials: (String, String, String) -> Unit = { _, _, _ -> },
    onTestAiNow: ((String) -> Unit) -> Unit = {},
    onTestCloudHealth: () -> Unit = {},
    onShowToast: (String) -> Unit = {},
    onUpdateSubAdminPermissions: (SubAdminPermissions) -> Unit,
    onEditUserCodes: (String, String, String) -> Unit,
    onResolveTicket: (String) -> Unit = {},
    onDeleteTicket: (String) -> Unit,
    onResolveReportWithBounty: (String, String?) -> Unit,
    onDeleteReport: (String) -> Unit,
    onSaveAppConfig: (String, String, Int, String, String, Long) -> Unit,
    onSaveHeaderTapConfig: (HeaderTapConfig) -> Unit,
    onResetHeaderTapConfig: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onOpenUploadStudio: () -> Unit = {},
    onOpenStudyVault: () -> Unit = {},
    onBulkUploadMcqsOrNotes: (String, NeetSubject, String, String, Boolean) -> Unit,
    onAddSubAdmin: (String, String, String, SubAdminPermissions) -> Unit,
    onToggleSubAdmin: (SubAdminAccount) -> Unit,
    onDeleteSubAdmin: (String) -> Unit,
    onLogoutAdmin: () -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    val clipboard = LocalClipboardManager.current

    // Bulk Uploader state
    var bulkTitle by remember { mutableStateOf("") }
    var bulkSubject by remember { mutableStateOf(NeetSubject.BOTANY) }
    var bulkChapter by remember { mutableStateOf("Cell Cycle and Cell Division") }
    var bulkIsMcq by remember { mutableStateOf(true) }
    var bulkPayload by remember { mutableStateOf("") }

    // Sub-Admin creation state
    var newSaName by remember { mutableStateOf("") }
    var newSaHandle by remember { mutableStateOf("") }
    var newSaKey by remember { mutableStateOf("") }
    var newSaPerms by remember { mutableStateOf(SubAdminPermissions()) }

    var draftTapConfig by remember(headerTapConfig) { mutableStateOf(headerTapConfig) }

    val displayRows = remember(users, userRows) {
        if (userRows.isNotEmpty()) userRows else users.map { AdminUserRow(profile = it) }
    }
    val isMasterAdmin = remember(adminRoleLabel) {
        adminRoleLabel.isBlank() || adminRoleLabel.contains("Master", ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Persistent Admin Mode Status Bar
        Surface(
            color = DinuCrimson.copy(alpha = 0.14f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, DinuCrimson.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = GoldShield, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Admin Mode • Synced (${adminRoleLabel.ifBlank { "Master Admin" }})",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                OutlinedButton(
                    onClick = onLogoutAdmin,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(36.dp).testTag("admin_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = DinuCrimson, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Logout", color = DinuCrimson, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Studio & Bulk") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Emergency (${tickets.size})") })
            Tab(
                selected = tab == 2,
                onClick = { tab = 2 },
                text = { Text("Users (${if (crmStudents.isNotEmpty()) crmStudents.size else displayRows.size})") },
                modifier = Modifier.testTag("admin_tab_users_crm")
            )
            Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Sub-Admins (${subAdmins.size})") })
            Tab(selected = tab == 4, onClick = { tab = 4 }, text = { Text("Reports (${reports.count { it.status == "OPEN" }})") })
            Tab(
                selected = tab == 5,
                onClick = { tab = 5 },
                text = { Text("Lock & Kill-Switch") },
                modifier = Modifier.testTag("admin_tab_lock_kill_switch")
            )
            Tab(selected = tab == 6, onClick = { tab = 6 }, text = { Text("Tap Actions") }, modifier = Modifier.testTag("admin_tab_tap_actions"))
            Tab(selected = tab == 7, onClick = { tab = 7 }, text = { Text("Health") })
            Tab(
                selected = tab == 8,
                onClick = { tab = 8 },
                text = { Text("Cloud & API Hub") },
                modifier = Modifier.testTag("admin_tab_cloud_hub")
            )
        }

        when (tab) {
            // 0: AI Upload & Modules Studio + AI Quiz & Publishing Studio + Study Vault Manager + Bulk MCQ / Notes Uploader
            0 -> if (!isMasterAdmin && !subAdminPermissions.publishContent) {
                SubAdminLockedNotice(
                    permissionName = "Publish Study Modules & MCQs",
                    roleLabel = adminRoleLabel
                )
            } else LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = GoldShield.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth().border(1.dp, GoldShield.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("👑 AI Upload & Modules Studio (Admin-Only Superpowers)", style = MaterialTheme.typography.titleMedium, color = GoldShield)
                            Text(
                                "Drop PDFs, coaching modules, or handwritten scans • 1-Click Real MCQs, Detailed Hindi Notes, 1-Page Short Notes, Special Exceptions & Saved Modules Library.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = onOpenUploadStudio,
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldShield, contentColor = Color.Black),
                                    modifier = Modifier.weight(1f).height(46.dp).testTag("admin_open_upload_studio_button")
                                ) {
                                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Upload & Modules Studio", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onOpenStudyVault,
                                    modifier = Modifier.height(46.dp).testTag("admin_open_study_vault_button")
                                ) {
                                    Text("Study Vault Links")
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = VioletAi.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth().border(1.dp, VioletAi.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("✨ AI Quiz & Publishing Studio (Admin Cloud Sync)", style = MaterialTheme.typography.titleMedium, color = VioletAi)
                            Text(
                                "Generate pure Hindi Medium NEET 2027 quizzes (up to 180 MCQs), inspect every question inline, and publish directly to Cloudflare D1 + Student Delta-Sync.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(
                                onClick = onOpenAiStudio,
                                colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_open_studio_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open AI Quiz & Publishing Studio")
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("☁️ Bulk MCQ & Notes Uploader (D1 Edge + Cloud)", style = MaterialTheme.typography.titleSmall, color = GoldShield)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = bulkIsMcq, onClick = { bulkIsMcq = true }, label = { Text("MCQ JSON / Text") })
                                FilterChip(selected = !bulkIsMcq, onClick = { bulkIsMcq = false }, label = { Text("High-Yield Notes") })
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                NeetSubject.entries.forEach { subj ->
                                    FilterChip(
                                        selected = bulkSubject == subj,
                                        onClick = { bulkSubject = subj },
                                        label = { Text(subj.label) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = bulkTitle,
                                onValueChange = { bulkTitle = it },
                                label = { Text("Module Title (e.g. Genetics Rank Pack)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = bulkChapter,
                                onValueChange = { bulkChapter = it },
                                label = { Text("Chapter (English Name)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = bulkPayload,
                                onValueChange = { bulkPayload = it },
                                label = {
                                    Text(
                                        if (bulkIsMcq) "Paste JSON array OR blocks (Q: ... A) ... B) ... C) ... D) ... ANS: A)"
                                        else "Paste pure Hindi Medium NCERT Notes / Formulas"
                                    )
                                },
                                minLines = 5,
                                maxLines = 10,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onBulkUploadMcqsOrNotes(bulkTitle, bulkSubject, bulkChapter, bulkPayload, bulkIsMcq)
                                    if (bulkPayload.isNotBlank()) bulkPayload = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldShield, contentColor = Color.Black),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_bulk_publish_button")
                            ) {
                                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("☁️ Publish Bulk to D1 + Cloud", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 1: Emergency Box (Forgot-Both Tickets)
            1 -> if (!isMasterAdmin && !subAdminPermissions.manageEmergencyBox) {
                SubAdminLockedNotice(
                    permissionName = "View & Purge Emergency Box",
                    roleLabel = adminRoleLabel
                )
            } else LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (tickets.isEmpty()) {
                    item { Text("Emergency Box is empty. Zero unresolved Forgot-Both requests!") }
                } else {
                    items(tickets, key = { it.id }) { t ->
                        val isResolved = t.status.equals("RESOLVED", ignoreCase = true)
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().border(
                                1.dp,
                                (if (isResolved) EmeraldRank else DinuCrimson).copy(alpha = 0.5f),
                                RoundedCornerShape(14.dp)
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "🚨 ${t.fullName} (@${t.username})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isResolved) EmeraldRank else DinuCrimson,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = (if (isResolved) EmeraldRank else DinuCrimson).copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = t.status.ifBlank { "OPEN" },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isResolved) EmeraldRank else DinuCrimson,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text("Mobile: ${t.mobileNumber} • Streak: ${t.streakDays}d • Shield: ${t.shieldTier}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "Security Code: ${t.securityCode.ifBlank { "—" }} • Secret Code: ${t.secretCode.ifBlank { "—" }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldShield
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(onClick = {
                                        runCatching {
                                            clipboard.setText(
                                                AnnotatedString(
                                                    "${t.fullName} (@${t.username}) | Mobile: ${t.mobileNumber} | Security: ${t.securityCode} | Secret: ${t.secretCode}"
                                                )
                                            )
                                        }
                                        onShowToast("Recovery codes copied!")
                                    }) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy")
                                    }
                                    OutlinedButton(onClick = {
                                        val msg = Uri.encode(
                                            "DINU NEET Recovery for @${t.username}: Security Code = ${t.securityCode}, Secret Code = ${t.secretCode}"
                                        )
                                        val cleanMob = t.mobileNumber.filter { it.isDigit() }
                                        val normalized = when {
                                            cleanMob.length == 10 -> "91$cleanMob"
                                            cleanMob.length >= 11 -> cleanMob
                                            else -> ""
                                        }
                                        val url = if (normalized.isNotBlank()) "https://wa.me/$normalized?text=$msg" else "https://wa.me/?text=$msg"
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                            .onFailure { onShowToast("WhatsApp not found — use Copy instead.") }
                                    }) {
                                        Text("WhatsApp", color = EmeraldRank)
                                    }
                                    if (!isResolved) {
                                        Button(
                                            onClick = { onResolveTicket(t.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank)
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Resolve")
                                        }
                                    }
                                    Button(
                                        onClick = { onDeleteTicket(t.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = DinuCrimson)
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Delete")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2: Card #2 — Ultra-Pro Users & Codes CRM + Audit Ledger
            2 -> if (!isMasterAdmin && !subAdminPermissions.editUserCodes) {
                SubAdminLockedNotice(
                    permissionName = "Edit Student Security & Secret Codes",
                    roleLabel = adminRoleLabel
                )
            } else AdminUsersCrmScreen(
                students = crmStudents,
                auditLogs = adminAuditLogs,
                onSyncNow = onSyncCrmNow,
                onSaveStudentAction = onSaveUnifiedStudent,
                onBulkModeration = onBulkModeration,
                buildPreviewSnapshot = buildPreviewSnapshot,
                onShowToast = onShowToast
            )

            // 3: Sub-Admins CRUD + 6 Permission Toggles
            3 -> if (!isMasterAdmin) {
                SubAdminLockedNotice(
                    permissionName = "Master Admin Sub-Admin Management",
                    roleLabel = adminRoleLabel
                )
            } else LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Create Sub-Admin + 6 Permission Toggles", style = MaterialTheme.typography.titleSmall, color = CobaltAccent)
                            OutlinedTextField(
                                value = newSaName,
                                onValueChange = { newSaName = it },
                                label = { Text("Sub-Admin Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newSaHandle,
                                onValueChange = { newSaHandle = it },
                                label = { Text("Username or Email") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newSaKey,
                                onValueChange = { newSaKey = it.take(14) },
                                label = { Text("Sub-Admin Access Key (4+ chars)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            PermissionRow("1. Resolve Reports & Bounties", newSaPerms.resolveReports) {
                                newSaPerms = newSaPerms.copy(resolveReports = it)
                            }
                            PermissionRow("2. Publish Study Modules & MCQs", newSaPerms.publishContent) {
                                newSaPerms = newSaPerms.copy(publishContent = it)
                            }
                            PermissionRow("3. Edit Student Security & Secret Codes", newSaPerms.editUserCodes) {
                                newSaPerms = newSaPerms.copy(editUserCodes = it)
                            }
                            PermissionRow("4. Control Real-Time App Lock & Keys", newSaPerms.manageAppLock) {
                                newSaPerms = newSaPerms.copy(manageAppLock = it)
                            }
                            PermissionRow("5. View & Purge Emergency Box", newSaPerms.manageEmergencyBox) {
                                newSaPerms = newSaPerms.copy(manageEmergencyBox = it)
                            }
                            PermissionRow("6. Moderate Squads & 1v1 Arena", newSaPerms.manageSquads) {
                                newSaPerms = newSaPerms.copy(manageSquads = it)
                            }
                            Button(
                                onClick = {
                                    onAddSubAdmin(newSaName, newSaHandle, newSaKey, newSaPerms)
                                    if (newSaName.isNotBlank() && newSaKey.trim().length >= 4) {
                                        newSaName = ""; newSaHandle = ""; newSaKey = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CobaltAccent),
                                modifier = Modifier.fillMaxWidth().height(46.dp).testTag("add_sub_admin_button")
                            ) {
                                Text("Add Sub-Admin")
                            }
                        }
                    }
                }

                item {
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Active Session Permissions ($adminRoleLabel)", style = MaterialTheme.typography.titleSmall, color = EmeraldRank)
                            PermissionRow("1. Resolve Reports & Bounties", subAdminPermissions.resolveReports) {
                                onUpdateSubAdminPermissions(subAdminPermissions.copy(resolveReports = it))
                            }
                            PermissionRow("2. Publish Study Modules & MCQs", subAdminPermissions.publishContent) {
                                onUpdateSubAdminPermissions(subAdminPermissions.copy(publishContent = it))
                            }
                            PermissionRow("3. Edit Student Security & Secret Codes", subAdminPermissions.editUserCodes) {
                                onUpdateSubAdminPermissions(subAdminPermissions.copy(editUserCodes = it))
                            }
                            PermissionRow("4. Control Real-Time App Lock & Keys", subAdminPermissions.manageAppLock) {
                                onUpdateSubAdminPermissions(subAdminPermissions.copy(manageAppLock = it))
                            }
                            PermissionRow("5. View & Purge Emergency Box", subAdminPermissions.manageEmergencyBox) {
                                onUpdateSubAdminPermissions(subAdminPermissions.copy(manageEmergencyBox = it))
                            }
                            PermissionRow("6. Moderate Squads & 1v1 Arena", subAdminPermissions.manageSquads) {
                                onUpdateSubAdminPermissions(subAdminPermissions.copy(manageSquads = it))
                            }
                        }
                    }
                }

                if (subAdmins.isEmpty()) {
                    item { Text("No Sub-Admins registered yet. Add one above to delegate access securely.", style = MaterialTheme.typography.bodySmall) }
                } else {
                    items(subAdmins, key = { it.subAdminId.ifBlank { it.id } }) { sa ->
                        val saId = sa.subAdminId.ifBlank { sa.id }
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${sa.name} (${sa.handleOrEmail})", style = MaterialTheme.typography.titleSmall)
                                        Text("Access Key: ${sa.accessKey}", style = MaterialTheme.typography.labelSmall, color = GoldShield)
                                    }
                                    OutlinedButton(onClick = { onDeleteSubAdmin(saId) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = null, tint = DinuCrimson, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Delete", color = DinuCrimson)
                                    }
                                }
                                PermissionRow("Resolve Reports", sa.resolveReports) {
                                    onToggleSubAdmin(sa.copy(resolveReports = it))
                                }
                                PermissionRow("Publish Modules", sa.publishContent) {
                                    onToggleSubAdmin(sa.copy(publishContent = it))
                                }
                                PermissionRow("Edit Student Codes", sa.editUserCodes) {
                                    onToggleSubAdmin(sa.copy(editUserCodes = it))
                                }
                                PermissionRow("Manage App Lock", sa.manageAppLock) {
                                    onToggleSubAdmin(sa.copy(manageAppLock = it))
                                }
                                PermissionRow("Emergency Box", sa.manageEmergencyBox) {
                                    onToggleSubAdmin(sa.copy(manageEmergencyBox = it))
                                }
                                PermissionRow("Moderate Squads", sa.manageSquads) {
                                    onToggleSubAdmin(sa.copy(manageSquads = it))
                                }
                            }
                        }
                    }
                }
            }

            // 4: Deduplicated Reports & Suggestions Inbox
            4 -> if (!isMasterAdmin && !subAdminPermissions.resolveReports) {
                SubAdminLockedNotice(
                    permissionName = "Resolve Reports & Bounties",
                    roleLabel = adminRoleLabel
                )
            } else {
                val grouped = reports.groupBy { it.questionId }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (grouped.isEmpty()) {
                        item { Text("No question reports or suggestions right now.") }
                    } else {
                        items(grouped.entries.toList(), key = { it.key }) { (qId, list) ->
                            val first = list.first()
                            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("🚩 ${list.size}x • $qId (${first.status})", style = MaterialTheme.typography.titleSmall, color = GoldShield)
                                    Text(first.questionPreview, style = MaterialTheme.typography.bodySmall)
                                    Text("Reason: ${first.reason} • By @${first.username}", style = MaterialTheme.typography.labelMedium)
                                    if (first.note.isNotBlank()) Text("Note: ${first.note}", style = MaterialTheme.typography.bodySmall)
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (first.status == "OPEN") {
                                            Button(
                                                onClick = { list.forEach { onResolveReportWithBounty(it.id, it.userId) } },
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank)
                                            ) {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Resolve + Bounty (+50 XP)")
                                            }
                                            OutlinedButton(
                                                onClick = { list.forEach { onResolveReportWithBounty(it.id, null) } }
                                            ) {
                                                Text("Resolve")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { list.forEach { onDeleteReport(it.id) } }
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = null, tint = DinuCrimson, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Delete", color = DinuCrimson)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5: Card #3 — Real-Time App Lock, Smart Keys Factory, Feature Kill-Switches & Live Banner
            5 -> if (!isMasterAdmin && !subAdminPermissions.manageAppLock) {
                SubAdminLockedNotice(
                    permissionName = "Control Real-Time App Lock & Keys",
                    roleLabel = adminRoleLabel
                )
            } else AdminLockKillSwitchScreen(
                appConfig = appConfig,
                smartAccessKeys = smartAccessKeys,
                featureFlags = featureFlags,
                liveBanner = liveBanner,
                onDeployLiveLock = onDeployLiveLockConfig,
                onCreateSmartAccessKey = onCreateSmartAccessKey,
                onRevokeSmartAccessKey = onRevokeSmartAccessKey,
                onDeployFlagsAndBanner = onDeployFeatureFlagsAndBanner,
                onForceClientSync = onForceClientSync,
                onShowToast = onShowToast
            )

            // 6: Admin Header 1/2/3-Tap Action Configurator
            6 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = CobaltAccent.copy(alpha = 0.12f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Admin Header 1/2/3-Tap Action Engine",
                                style = MaterialTheme.typography.titleMedium,
                                color = CobaltAccent
                            )
                            Text(
                                "Customize 1-Tap (260ms), 2-Tap (260ms), and 3-Tap (450ms) triggers for every single top header icon (including AL Logo & DINU Brand). Saves live to Cloud & Local Vault.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val reset = HeaderTapConfig()
                                        draftTapConfig = reset
                                        onResetHeaderTapConfig()
                                    },
                                    modifier = Modifier.weight(1f).height(46.dp)
                                ) {
                                    Text("Reset Defaults")
                                }
                                Button(
                                    onClick = { onSaveHeaderTapConfig(draftTapConfig) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank),
                                    modifier = Modifier.weight(1f).height(46.dp).testTag("save_tap_config_button")
                                ) {
                                    Text("Save & Apply Live")
                                }
                            }
                        }
                    }
                }

                items(HeaderIconId.entries, key = { it.name }) { iconId ->
                    val binding = draftTapConfig.bindingFor(iconId)
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${iconId.badge}  ${iconId.label}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                if (iconId == HeaderIconId.BRAND_DINU) {
                                    Text(
                                        "Long-Press 500ms = ⌘K Search",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VioletAi
                                    )
                                }
                            }
                            TapActionDropdownRow(
                                tapLabel = "1-Tap",
                                selected = binding.tap1,
                                onSelect = { newAction ->
                                    draftTapConfig = draftTapConfig.withBinding(iconId, binding.copy(tap1 = newAction))
                                }
                            )
                            TapActionDropdownRow(
                                tapLabel = "2-Tap",
                                selected = binding.tap2,
                                onSelect = { newAction ->
                                    draftTapConfig = draftTapConfig.withBinding(iconId, binding.copy(tap2 = newAction))
                                }
                            )
                            TapActionDropdownRow(
                                tapLabel = "3-Tap",
                                selected = binding.tap3,
                                onSelect = { newAction ->
                                    draftTapConfig = draftTapConfig.withBinding(iconId, binding.copy(tap3 = newAction))
                                }
                            )
                        }
                    }
                }
            }

            // 7: AI Content Health Monitor & Hybrid Storage Telemetry
            7 -> {
                val highErrorQuestions = remember(reports) {
                    reports.groupBy { it.questionId }
                        .entries
                        .sortedByDescending { it.value.size }
                        .take(15)
                }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = EmeraldRank.copy(alpha = 0.12f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("📊 Hybrid Split-Storage Telemetry", style = MaterialTheme.typography.titleSmall, color = EmeraldRank)
                                Text("• Identity, Auth & Capped Logs (500 MB Budget): ${if (crmStudents.isNotEmpty()) crmStudents.size else displayRows.size} Students • ${tickets.size} Emergency Tickets • ${subAdmins.size} Sub-Admins", style = MaterialTheme.typography.bodySmall)
                                Text("• Cloudflare D1 Edge SQL (5 GB Budget): $publishedModulesCount Published Modules (Delta-Sync Enabled)", style = MaterialTheme.typography.bodySmall)
                                Text("• Cloudflare R2 Assets (10 GB Budget): 90-Second Auto-Purge Ephemeral Media Active", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        Text("🚨 High-Error Question Monitor (${highErrorQuestions.size})", style = MaterialTheme.typography.titleSmall, color = DinuCrimson)
                    }
                    if (highErrorQuestions.isEmpty()) {
                        item {
                            Text("Zero flagged high-error questions right now — content accuracy is optimal!", style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        items(highErrorQuestions, key = { it.key }) { (qId, list) ->
                            val first = list.first()
                            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("$qId • ${list.size} Reports (${list.count { it.status == "OPEN" }} Open)", style = MaterialTheme.typography.titleSmall, color = GoldShield)
                                    Text(first.questionPreview, style = MaterialTheme.typography.bodySmall)
                                    Text("Primary Reason: ${first.reason}", style = MaterialTheme.typography.labelSmall, color = DinuCrimson)
                                }
                            }
                        }
                    }
                }
            }

            // 8: Admin-Only Cloud & API Hub (Gemini Gateway, Supabase & Cloudflare Worker)
            else -> AdminCloudApiHubSection(
                aiRuntimeConfig = aiRuntimeConfig,
                prefs = appPrefs,
                workerHealth = workerHealth,
                supabaseHealthText = supabaseHealthText,
                onSaveAiRuntimeConfig = onSaveAiRuntimeConfig,
                onSaveCloudCredentials = onSaveCloudCredentials,
                onTestAiNow = onTestAiNow,
                onTestCloudHealth = onTestCloudHealth
            )
        }
    }
}

@Composable
private fun PermissionRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SubAdminLockedNotice(permissionName: String, roleLabel: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DinuCrimson.copy(alpha = 0.12f)),
            modifier = Modifier.fillMaxWidth().border(1.dp, DinuCrimson.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("🔒 Sub-Admin Permission Restricted", style = MaterialTheme.typography.titleMedium, color = DinuCrimson)
                Text(
                    "Active session ($roleLabel) does not have '$permissionName' enabled. Ask Master Admin to grant this toggle.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun ProfileAndSecurityDialog(
    profile: UserProfile?,
    security: UserPrivateSecurity?,
    prefs: AppPrefsState,
    whatsappAdminNumber: String = "",
    onToggleWatermark: (Boolean) -> Unit,
    onUpdateCodes: (String, String, String, String, Boolean?) -> Unit,
    onSendEmergencyTicket: (String) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var mobile by remember(security) { mutableStateOf(security?.mobileNumber ?: "") }
    var secCode by remember(security) { mutableStateOf(security?.securityCode ?: "4829") }
    var secretCode by remember(security) { mutableStateOf(security?.secretCode ?: "NEET27") }
    var verifyCode by remember { mutableStateOf("") }
    var resetTarget by remember { mutableStateOf<Boolean?>(null) } // true=Security, false=Secret
    var showForgotBoth by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Profile & Dual-Code Security") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("${profile?.fullName ?: "Aspirant"} (@${profile?.username ?: "neet"})", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Anti-Piracy Watermark", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = prefs.watermarkEnabled, onCheckedChange = onToggleWatermark)
                }

                OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("Mobile Number") }, singleLine = true)
                OutlinedTextField(value = secCode, onValueChange = { secCode = it }, label = { Text("Security Code") }, singleLine = true)
                OutlinedTextField(value = secretCode, onValueChange = { secretCode = it }, label = { Text("Secret Code") }, singleLine = true)

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = resetTarget == true, onClick = { resetTarget = true }, label = { Text("Reset Security") })
                    FilterChip(selected = resetTarget == false, onClick = { resetTarget = false }, label = { Text("Reset Secret") })
                }
                if (resetTarget != null) {
                    OutlinedTextField(
                        value = verifyCode,
                        onValueChange = { verifyCode = it },
                        label = { Text(if (resetTarget == true) "Enter current Secret Code" else "Enter current Security Code") },
                        singleLine = true
                    )
                }
                Button(
                    onClick = { onUpdateCodes(mobile, secCode, secretCode, verifyCode, resetTarget) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Codes") }

                TextButton(onClick = { showForgotBoth = !showForgotBoth }) {
                    Text("Forgot Both Codes — Find Help", color = DinuCrimson)
                }

                if (showForgotBoth) {
                    OutlinedButton(
                        onClick = {
                            val msg = Uri.encode("Hello Admin, I forgot both my Security & Secret codes. Please help reset my DINU NEET account (${profile?.username}).")
                            val digits = whatsappAdminNumber.filter { it.isDigit() }
                            val phone = when {
                                digits.length == 10 -> "91$digits"
                                digits.length >= 11 -> digits
                                else -> ""
                            }
                            val url = if (phone.isNotBlank()) "https://wa.me/$phone?text=$msg" else "https://wa.me/?text=$msg"
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("📲 WhatsApp Admin Direct") }

                    Button(
                        onClick = { onSendEmergencyTicket(mobile) },
                        colors = ButtonDefaults.buttonColors(containerColor = DinuCrimson),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("🚨 Send to Emergency Box") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSignOut) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = DinuCrimson, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Sign Out", color = DinuCrimson)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun ShieldRulesDialog(currentTier: ShieldTier, protectorsLeft: Long, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🛡️ 6-Tier Shield & Monthly Protectors") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Active: ${currentTier.title} • $protectorsLeft Protectors Left this month (Auto-refills on 1st of month).",
                    style = MaterialTheme.typography.bodySmall,
                    color = shieldColor(currentTier)
                )
                ShieldTier.entries.forEach { t ->
                    val c = shieldColor(t)
                    Surface(
                        color = c.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(t.title, style = MaterialTheme.typography.labelLarge, color = c)
                            Text(t.ruleSummary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Got It") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreakCalendarBottomSheet(
    streakDays: Long,
    dailyMinutes: Int,
    dailyTarget: Int,
    protectorsLeft: Long,
    freezesLeft: Int,
    tier: ShieldTier,
    onUseFreeze: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("🔥 $streakDays-Day NEET Streak Calendar", style = MaterialTheme.typography.titleLarge)
            Text(
                "Daily Target: $dailyMinutes/$dailyTarget min • Shield Protectors: $protectorsLeft (${tier.badgeLabel}) • Streak Freezes: $freezesLeft",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                val activeDays = streakDays.coerceIn(1L, 7L).toInt()
                days.forEachIndexed { idx, d ->
                    val lit = idx < activeDays
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (lit) Color(0xFFF97316).copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, if (lit) Color(0xFFFB923C) else Color.Transparent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (lit) "🔥" else "·")
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(d, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        onUseFreeze()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Use ❄️ Streak Freeze ($freezesLeft)") }
                Button(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Keep Grinding") }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
fun HiddenXyzVaultDialog(
    onOpenProVault: () -> Unit,
    onOpenStealthNcert: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🔐 Hidden Study Vault Unlocked") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Discrete quick-access vault triggered by secret gesture. Your offline notes, saved solutions, and stealth reader stay 100% private on device.",
                    style = MaterialTheme.typography.bodySmall
                )
                Button(onClick = { onDismiss(); onOpenProVault() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Open Offline Pro Vault & Folders")
                }
                OutlinedButton(onClick = { onDismiss(); onOpenStealthNcert() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Launch Stealth NCERT Reader Mode")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun DndFocusDialog(
    remainingSeconds: Int,
    onStartTimer: (Int) -> Unit,
    onStopTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    var customMin by remember { mutableStateOf("90") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🧘 DND Focus Timer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (remainingSeconds > 0) "Active Session: ${remainingSeconds / 60}m ${(remainingSeconds % 60)}s left"
                    else "Lock distractions and complete a focused NEET study sprint:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(25, 45, 60).forEach { min ->
                        Button(onClick = { onStartTimer(min); onDismiss() }, modifier = Modifier.weight(1f)) {
                            Text("${min}m")
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = customMin,
                        onValueChange = { customMin = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Custom min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = {
                        val m = customMin.toIntOrNull()?.coerceIn(1, 240) ?: 30
                        onStartTimer(m)
                        onDismiss()
                    }) { Text("Start") }
                }
                if (remainingSeconds > 0) {
                    OutlinedButton(onClick = { onStopTimer(); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Stop Active Timer", color = DinuCrimson)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun AdminPinDialog(
    onVerifyPin: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🛡️ Secret Admin Command Login") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enter Master Admin or Sub-Admin Access Key:", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it; err = null },
                    label = { Text("Admin Access Key") },
                    singleLine = true
                )
                if (err != null) Text(err!!, color = DinuCrimson, style = MaterialTheme.typography.labelSmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (onVerifyPin(pin)) onDismiss()
                else err = "Invalid Access Key"
            }) { Text("Unlock") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun TabbedNotificationsDialog(
    announcement: String,
    mistakeCount: Int,
    fsrsCount: Int,
    outboxCount: Int,
    onOpenFsrs: () -> Unit,
    onOpenMistakes: () -> Unit,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🔔 Notifications Center") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TabRow(selectedTabIndex = tab) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Chat/AI") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Keys/Sync") })
                    Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Revision") })
                }
                when (tab) {
                    0 -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("• $announcement", style = MaterialTheme.typography.bodySmall)
                        Text("• Tag @dinu in Community Chat for step-by-step NCERT AI replies.", style = MaterialTheme.typography.bodySmall)
                        Text("• Sunday All-India Live CBT starts Sunday 2:00 PM IST.", style = MaterialTheme.typography.bodySmall)
                    }
                    1 -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("• Offline Sync Outbox: $outboxCount pending items", style = MaterialTheme.typography.bodySmall)
                        Text("• Dual-Code Security & Monthly Shield Protectors active", style = MaterialTheme.typography.bodySmall)
                    }
                    else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("• $mistakeCount mistakes in 3/7/21-day revision cycle", style = MaterialTheme.typography.bodySmall)
                        Text("• $fsrsCount FSRS flashcards scheduled", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { onDismiss(); onOpenMistakes() }, modifier = Modifier.weight(1f)) {
                                Text("Mistakes")
                            }
                            Button(onClick = { onDismiss(); onOpenFsrs() }, modifier = Modifier.weight(1f)) {
                                Text("FSRS Deck")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun AppLockGateOverlay(
    lockMode: String,
    announcement: String,
    lockHeadline: String = "DINU NEET 2027 • Access Lock",
    lockEndEpochMillis: Long = 0L,
    whatsappAdminNumber: String = "",
    whatsappChannelUrl: String = "https://whatsapp.com/channel/",
    onVerifyKey: (String) -> Boolean
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var accessKeyInput by remember { mutableStateOf("") }
    var verifyError by remember { mutableStateOf<String?>(null) }
    var remainingSec by remember(lockEndEpochMillis) {
        mutableIntStateOf(((lockEndEpochMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0))
    }

    LaunchedEffect(lockEndEpochMillis) {
        if (lockEndEpochMillis > System.currentTimeMillis()) {
            while (true) {
                val left = ((lockEndEpochMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
                remainingSec = left
                if (left <= 0) break
                delay(1_000L)
            }
        } else {
            remainingSec = 0
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize().testTag("app_lock_gate_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Filled.Shield, contentDescription = "Locked", tint = DinuCrimson, modifier = Modifier.size(56.dp))
            Spacer(Modifier.height(12.dp))
            Text(
                text = lockHeadline.ifBlank { "DINU NEET 2027 • Access Lock ($lockMode)" },
                style = MaterialTheme.typography.headlineSmall
            )
            if (remainingSec > 0) {
                Spacer(Modifier.height(6.dp))
                val hrs = remainingSec / 3600
                val mins = (remainingSec % 3600) / 60
                val secs = remainingSec % 60
                Text(
                    text = String.format(Locale.US, "⏳ Auto-unlocks in %02d:%02d:%02d", hrs, mins, secs),
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldShield
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                announcement.ifBlank { "Admin has activated Smart Access Key lock. Enter your 5–11 char access key to unlock." },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = accessKeyInput,
                onValueChange = {
                    if (it.length <= 11) {
                        accessKeyInput = it
                        verifyError = null
                    }
                },
                label = { Text("Enter Access Key (5–11 chars)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("app_lock_key_input")
            )
            if (verifyError != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = verifyError!!,
                    color = DinuCrimson,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    val unlocked = onVerifyKey(accessKeyInput)
                    if (!unlocked) {
                        verifyError = "Invalid or expired Access Key. Please contact Admin on WhatsApp."
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("app_lock_unlock_button")
            ) {
                Text("Unlock DINU NEET")
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val msg = "Access key 🔑 ?"
                        val encoded = Uri.encode(msg)
                        val cleanDigits = whatsappAdminNumber.filter { it.isDigit() }
                        val normalizedPhone = when {
                            cleanDigits.length == 10 -> "91$cleanDigits"
                            cleanDigits.length >= 11 -> cleanDigits
                            else -> ""
                        }
                        val url = if (normalizedPhone.isNotBlank()) "https://wa.me/$normalizedPhone?text=$encoded"
                        else "https://wa.me/?text=$encoded"
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }.onFailure {
                            runCatching { clipboard.setText(AnnotatedString(msg)) }
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Access key 🔑 ?") }
                OutlinedButton(
                    onClick = {
                        val targetUrl = whatsappChannelUrl.ifBlank { "https://whatsapp.com/channel/" }
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                        }.onFailure {
                            runCatching { clipboard.setText(AnnotatedString(targetUrl)) }
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("WhatsApp Channel") }
            }
        }
    }
}

@Composable
private fun TapActionDropdownRow(
    tapLabel: String,
    selected: HeaderTapAction,
    onSelect: (HeaderTapAction) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = tapLabel,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(54.dp)
        )
        Box(modifier = Modifier.weight(1f)) {
            OutlinedButton(
                onClick = { expanded = true },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(40.dp)
            ) {
                Text(
                    text = selected.label,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.height(320.dp)
            ) {
                HeaderTapAction.entries.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option.label,
                                fontWeight = if (option == selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (option == selected) EmeraldRank else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        onClick = {
                            onSelect(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun DiagnosticInspectorDialog(
    userId: String,
    vaultCount: Int,
    fsrsCount: Int,
    mistakeCount: Int,
    outboxCount: Int,
    savedAiCount: Int,
    tapConfigSource: String,
    onTriggerSync: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🛠️ Diagnostic & Local Cache Inspector") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("UID: ${userId.take(14)}...", style = MaterialTheme.typography.labelMedium)
                Text("Offline Room Vault Entries: $vaultCount", style = MaterialTheme.typography.bodySmall)
                Text("FSRS Active Recall Cards: $fsrsCount", style = MaterialTheme.typography.bodySmall)
                Text("Mistake Notebook Items: $mistakeCount", style = MaterialTheme.typography.bodySmall)
                Text("Archived DINU AI Answers: $savedAiCount", style = MaterialTheme.typography.bodySmall)
                Text("Pending Cloud Sync Outbox: $outboxCount", style = MaterialTheme.typography.bodySmall)
                Text(
                    "Header Tap Config Source: $tapConfigSource",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldRank
                )
            }
        },
        confirmButton = {
            Button(onClick = { onTriggerSync(); onDismiss() }) { Text("Sync & Flush") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun Booster45MinDialog(
    boosterDone: Boolean,
    dailyMinutes: Int,
    dailyTarget: Int,
    onToggleBooster: () -> Unit,
    onStartSprintQuiz: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🔥 Today's 45-Min NEET Booster") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Daily Progress: $dailyMinutes / $dailyTarget min",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GoldShield
                )
                Text(
                    if (boosterDone) "✅ Today's 45-Minute NCERT + PYQ Booster is COMPLETED!"
                    else "Complete 15 Physics/Chem numericals + 30 Biology NCERT traps to seal today's streak.",
                    style = MaterialTheme.typography.bodySmall
                )
                Button(
                    onClick = { onToggleBooster() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (boosterDone) DinuCrimson else EmeraldRank
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (boosterDone) "Unmark Today's Booster" else "Mark 45-Min Booster Done (+15m)")
                }
                OutlinedButton(
                    onClick = { onDismiss(); onStartSprintQuiz() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Launch 20-Q Rapid Booster Drill")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

