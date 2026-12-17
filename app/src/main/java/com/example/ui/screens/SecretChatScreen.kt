package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.CommunityMessage
import com.example.data.model.CommunitySettings
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.SecretChatInboxThread
import com.example.data.model.SecretMessage
import com.example.data.model.SecretRoom
import com.example.data.model.ShieldTier
import com.example.ui.components.UniversalVaultButton
import com.example.ui.components.shieldColor
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.VioletAi
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

@Composable
fun SecretChatScreen(
    currentUserId: String,
    isAdmin: Boolean = false,
    onlineCount: Int = 1,
    blockedUsers: Set<String>,
    hiddenMessageIds: Set<String> = emptySet(),
    dailyCreditsRemaining: Int = 35,
    communitySettings: CommunitySettings = CommunitySettings(),
    communityMessages: List<CommunityMessage>,
    mySecretRooms: List<SecretRoom>,
    secretInboxThreads: List<SecretChatInboxThread> = emptyList(),
    pomodoroPods: List<SecretRoom>,
    privateVaultRefs: Set<String> = emptySet(),
    onSaveToPrivateVault: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onSendCommunityMessage: (String) -> Unit,
    onSendCommunityAdvanced: (
        text: String,
        replyTo: CommunityMessage?,
        mediaType: String,
        mimeType: String,
        bytes: ByteArray?,
        personalSelfDestructSeconds: Long
    ) -> Unit = { text, _, _, _, _, _ -> onSendCommunityMessage(text) },
    onRetryCommunityMessage: (CommunityMessage) -> Unit = {},
    onToggleCommunityLike: (CommunityMessage) -> Unit = {},
    onReportCommunityMessage: (CommunityMessage) -> Unit = {},
    onHideCommunityForMe: (String) -> Unit = {},
    onDeleteCommunityForEveryone: (String) -> Unit = {},
    onAdminPinCommunityMessage: (String, Boolean) -> Unit = { _, _ -> },
    onAdminBlockCommunityUser: (String, Boolean) -> Unit = { _, _ -> },
    onAdminUpdateCommunitySettings: (CommunitySettings) -> Unit = {},
    onCreateSecretRoom: (String, String) -> Unit,
    onJoinSecretRoom: (String) -> Unit,
    onStartByUsernameAndCode: (String, String) -> Unit,
    onUnblockUser: (String) -> Unit,
    onOpenSecretRoom: (SecretRoom) -> Unit,
    onShowToast: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var selectedSection by remember { mutableIntStateOf(0) } // 0=Community, 1=1-on-1 Secret, 2=Study Pods
    var communityInput by remember { mutableStateOf("") }
    var replyTargetMsg by remember { mutableStateOf<CommunityMessage?>(null) }

    // User Personal Self-Destruct State (Disabled/Locked when Admin Global Self-Destruct is ON)
    var personalSelfDestructEnabled by remember { mutableStateOf(false) }
    var personalSelfDestructSeconds by remember { mutableLongStateOf(30L) }
    var showPersonalTimerDialog by remember { mutableStateOf(false) }
    var customPersonalVal by remember { mutableStateOf("45") }
    var customPersonalIsMinutes by remember { mutableStateOf(false) }

    // Admin Moderation Dialog State
    var showAdminModDialog by remember { mutableStateOf(false) }
    var adminGlobalDestructSec by remember(communitySettings) {
        mutableStateOf(communitySettings.globalSelfDestructSeconds.toString())
    }
    var adminSlowModeSec by remember(communitySettings) {
        mutableStateOf(communitySettings.slowModeSeconds.toString())
    }

    // Slow Mode Cooldown Tracker (Admin exempt)
    var lastSentTimestamp by remember { mutableLongStateOf(0L) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val slowModeRemainingSec = if (!isAdmin && communitySettings.slowModeSeconds > 0 && lastSentTimestamp > 0L) {
        val elapsed = ((nowMillis - lastSentTimestamp) / 1000L).toInt()
        (communitySettings.slowModeSeconds - elapsed).coerceAtLeast(0)
    } else {
        0
    }

    val isUserCommunityBlocked = !isAdmin && communitySettings.blockedCommunityUids.contains(currentUserId)
    val isCommunityLockedForUser = !isAdmin && communitySettings.isLocked

    // Community Voice Recorder (<= 15 seconds)
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(0) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var voiceFile by remember { mutableStateOf<File?>(null) }

    fun finishAndSendCommunityVoice() {
        runCatching {
            recorder?.stop()
            recorder?.release()
        }
        recorder = null
        val duration = recordSeconds.coerceIn(1, 15)
        isRecordingVoice = false
        recordSeconds = 0
        val file = voiceFile
        voiceFile = null
        if (file != null && file.exists()) {
            val bytes = file.readBytes()
            file.delete()
            val creditsNeeded = ceil(bytes.size / (1024.0 * 1024.0)).toInt().coerceAtLeast(1)
            if (creditsNeeded > dailyCreditsRemaining) {
                onShowToast("⚠️ Insufficient daily media credits ($dailyCreditsRemaining/35 Cr left)")
                return
            }
            onSendCommunityAdvanced(
                "🎙️ Voice Note (${duration}s • 90s Server Auto-Purge)",
                replyTargetMsg,
                "VOICE",
                "audio/mp4",
                bytes,
                0L
            )
            replyTargetMsg = null
            lastSentTimestamp = System.currentTimeMillis()
        }
    }

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            recordSeconds = 0
            while (isRecordingVoice && recordSeconds < 15) {
                delay(1000L)
                recordSeconds++
            }
            if (isRecordingVoice) finishAndSendCommunityVoice()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                recorder?.stop()
                recorder?.release()
            }
        }
    }

    fun startCommunityVoice() {
        if (dailyCreditsRemaining < 1) {
            onShowToast("⚠️ 0/35 daily media credits remaining! Resets tomorrow.")
            return
        }
        val out = File(context.cacheDir, "comm_voice_${System.currentTimeMillis()}.m4a")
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
            setMaxDuration(15_000)
            setOutputFile(out.absolutePath)
            prepare()
            start()
        }
        recorder = rec
        isRecordingVoice = true
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startCommunityVoice()
    }

    // Photo Picker (Strict <= 1 MB)
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
            if (bytes.size > 1_048_576) {
                onShowToast("⚠️ Photo must be <= 1 MB (Selected: ${"%.2f".format(bytes.size / 1_048_576.0)} MB)")
                return@rememberLauncherForActivityResult
            }
            val credits = ceil(bytes.size / 1_048_576.0).toInt().coerceAtLeast(1)
            if (credits > dailyCreditsRemaining) {
                onShowToast("⚠️ Needed $credits Cr, only $dailyCreditsRemaining/35 Cr left today!")
                return@rememberLauncherForActivityResult
            }
            onSendCommunityAdvanced(
                "🖼️ Photo Shared (90s Server Auto-Purge)",
                replyTargetMsg,
                "PHOTO",
                "image/jpeg",
                bytes,
                0L
            )
            replyTargetMsg = null
            lastSentTimestamp = System.currentTimeMillis()
        }
    }

    // Video Picker (Strict <= 5 MB AND <= 5 seconds)
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
            if (bytes.size > 5 * 1_048_576) {
                onShowToast("⚠️ Video must be <= 5 MB!")
                return@rememberLauncherForActivityResult
            }
            val durationMs = runCatching {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(context, uri)
                val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                retriever.release()
                dur
            }.getOrDefault(0L)
            if (durationMs > 5_600L) {
                onShowToast("⚠️ Video must be <= 5 seconds! (Selected: ${durationMs / 1000}s)")
                return@rememberLauncherForActivityResult
            }
            val credits = ceil(bytes.size / 1_048_576.0).toInt().coerceAtLeast(1)
            if (credits > dailyCreditsRemaining) {
                onShowToast("⚠️ Needed $credits Cr, only $dailyCreditsRemaining/35 Cr left today!")
                return@rememberLauncherForActivityResult
            }
            onSendCommunityAdvanced(
                "🎬 Short Video (${(durationMs / 1000L).coerceAtLeast(1)}s • 90s Server Auto-Purge)",
                replyTargetMsg,
                "VIDEO",
                "video/mp4",
                bytes,
                0L
            )
            replyTargetMsg = null
            lastSentTimestamp = System.currentTimeMillis()
        }
    }

    // PDF Picker (Strict <= 5 MB)
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
            if (bytes.size > 5 * 1_048_576) {
                onShowToast("⚠️ PDF must be <= 5 MB!")
                return@rememberLauncherForActivityResult
            }
            val fileName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull() ?: "StudyNotes.pdf"
            val credits = ceil(bytes.size / 1_048_576.0).toInt().coerceAtLeast(1)
            if (credits > dailyCreditsRemaining) {
                onShowToast("⚠️ Needed $credits Cr, only $dailyCreditsRemaining/35 Cr left today!")
                return@rememberLauncherForActivityResult
            }
            onSendCommunityAdvanced(
                "📄 PDF: $fileName (90s Server Auto-Purge)",
                replyTargetMsg,
                "PDF",
                "application/pdf",
                bytes,
                0L
            )
            replyTargetMsg = null
            lastSentTimestamp = System.currentTimeMillis()
        }
    }

    var showRoomDialog by remember { mutableStateOf(false) }
    var roomInput by remember { mutableStateOf("") }
    var friendUsernameInput by remember { mutableStateOf("") }
    var friendSecretCodeInput by remember { mutableStateOf("") }
    var roomSearchQuery by remember { mutableStateOf("") }
    var createMode by remember { mutableStateOf("SECRET_CHAT") }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedSection) {
            Tab(
                selected = selectedSection == 0,
                onClick = { selectedSection = 0 },
                text = { Text("Community") },
                icon = { Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedSection == 1,
                onClick = { selectedSection = 1 },
                text = { Text("Secret Chat") },
                icon = { Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedSection == 2,
                onClick = { selectedSection = 2 },
                text = { Text("Study Pods") },
                icon = { Icon(Icons.Filled.Headphones, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
        }

        when (selectedSection) {
            0 -> {
                val visible = remember(communityMessages, blockedUsers, hiddenMessageIds, nowMillis) {
                    communityMessages.filter { msg ->
                        !blockedUsers.contains(msg.userId) &&
                            !hiddenMessageIds.contains(msg.id) &&
                            (msg.expiresAtMillis == 0L || msg.expiresAtMillis > nowMillis)
                    }
                }
                val pinnedList = remember(visible) { visible.filter { it.isPinned } }

                Column(modifier = Modifier.fillMaxSize()) {
                    // Header Info + Admin Quick Moderation Strip
                    Surface(
                        color = VioletAi.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = VioletAi, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "🟢 $onlineCount Online • Tag @dinu for AI Quote-Reply",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (isAdmin) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            color = (if (communitySettings.isLocked) DinuCrimson else EmeraldRank).copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.clickable {
                                                onAdminUpdateCommunitySettings(
                                                    communitySettings.copy(isLocked = !communitySettings.isLocked)
                                                )
                                            }
                                        ) {
                                            Text(
                                                if (communitySettings.isLocked) "🔒 Locked" else "🔓 Lock",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (communitySettings.isLocked) DinuCrimson else EmeraldRank,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Surface(
                                            color = GoldShield.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.clickable { showAdminModDialog = true }
                                        ) {
                                            Text(
                                                "⚙️ Admin Rules",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = GoldShield,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (communitySettings.isLocked || communitySettings.globalSelfDestructEnabled || communitySettings.slowModeSeconds > 0) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (communitySettings.isLocked) {
                                        Text("🔒 Community Locked by Admin", style = MaterialTheme.typography.labelSmall, color = DinuCrimson)
                                    }
                                    if (communitySettings.globalSelfDestructEnabled) {
                                        Text(
                                            "🔥 Global Self-Destruct: ${communitySettings.globalSelfDestructSeconds}s (All Users)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldShield
                                        )
                                    }
                                    if (communitySettings.slowModeSeconds > 0) {
                                        Text(
                                            "🐢 Slow Mode: ${communitySettings.slowModeSeconds}s delay",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyanSpark
                                        )
                                    }
                                }
                            }

                            if (pinnedList.isNotEmpty()) {
                                val latestPin = pinnedList.last()
                                Surface(
                                    color = GoldShield.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.PushPin, contentDescription = null, tint = GoldShield, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Pinned (@${latestPin.username}): ${latestPin.text}",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Community Messages List
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (visible.isEmpty()) {
                            item {
                                Text(
                                    "No doubts posted yet. Ask @dinu anything from Physics, Chemistry, or Biology!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(visible, key = { it.id }) { msg ->
                                val tier = ShieldTier.fromString(msg.shieldTier)
                                val accent = if (msg.aiGenerated) VioletAi else shieldColor(tier)
                                val isMine = msg.userId == currentUserId
                                val mediaPurged = msg.mediaPurgeAtMillis in 1..nowMillis
                                val mediaSecLeft = if (msg.mediaPurgeAtMillis > nowMillis) {
                                    ((msg.mediaPurgeAtMillis - nowMillis) / 1000L).toInt()
                                } else 0
                                val msgSecLeft = if (msg.expiresAtMillis > nowMillis) {
                                    ((msg.expiresAtMillis - nowMillis) / 1000L).toInt()
                                } else 0

                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = when {
                                            msg.aiGenerated -> VioletAi.copy(alpha = 0.15f)
                                            msg.isPinned -> GoldShield.copy(alpha = 0.12f)
                                            else -> MaterialTheme.colorScheme.surface
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = if (msg.aiGenerated) "🤖 DINU AI Mentor" else "@${msg.username} • ${tier.badgeLabel}",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = accent
                                                )
                                                if (msgSecLeft > 0) {
                                                    Text("⏱ ${msgSecLeft}s", style = MaterialTheme.typography.labelSmall, color = DinuCrimson)
                                                }
                                                if (isMine && !msg.aiGenerated) {
                                                    val st = MessageDeliveryStatus.fromString(msg.deliveryStatus)
                                                    val stColor = when (st) {
                                                        MessageDeliveryStatus.FAILED -> DinuCrimson
                                                        MessageDeliveryStatus.SENDING -> GoldShield
                                                        MessageDeliveryStatus.SEEN -> CyanSpark
                                                        else -> EmeraldRank
                                                    }
                                                    Text(
                                                        text = "${st.symbol} ${st.label}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = stColor
                                                    )
                                                }
                                            }
                                            UniversalVaultButton(
                                                isInVault = privateVaultRefs.contains("comm_${msg.id}"),
                                                onClick = {
                                                    val senderLabel = if (msg.aiGenerated) "DINU AI Mentor (@dinu)" else "@${msg.username}"
                                                    onSaveToPrivateVault(
                                                        "Community",
                                                        "comm_${msg.id}",
                                                        senderLabel,
                                                        msg.text,
                                                        "",
                                                        if (msg.aiGenerated) "Community, @dinu AI" else "Community, General"
                                                    )
                                                },
                                                testTag = "vault_btn_comm_${msg.id}"
                                            )
                                        }

                                        if (isMine && msg.deliveryStatus.equals("FAILED", ignoreCase = true)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                OutlinedButton(
                                                    onClick = { onRetryCommunityMessage(msg) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                    modifier = Modifier.height(32.dp)
                                                ) {
                                                    Text("⚠️ Tap to Retry", style = MaterialTheme.typography.labelSmall, color = DinuCrimson)
                                                }
                                            }
                                        }

                                        // WhatsApp-Style Quoted Reply Preview
                                        if (msg.replyToId.isNotBlank() && msg.replyToPreview.isNotBlank()) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .border(1.dp, CobaltAccent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                            ) {
                                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                                    Text(
                                                        text = "↩️ @${msg.replyToUsername.ifBlank { "Aspirant" }}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = CobaltAccent
                                                    )
                                                    Text(
                                                        text = msg.replyToPreview,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        // Media / PDF / Voice Status Chip (Un-bypassable 90s Server Purge)
                                        if (msg.mediaType.isNotBlank()) {
                                            Surface(
                                                color = (if (mediaPurged) DinuCrimson else CyanSpark).copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = if (mediaPurged) {
                                                        "🗑️ ${msg.mediaType} deleted from server after 90s (Kept in local phone cache)"
                                                    } else {
                                                        "📎 ${msg.mediaType} • Server auto-deletes in ${mediaSecLeft}s"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (mediaPurged) DinuCrimson else CyanSpark,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }

                                        Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)

                                        // Action Bar: Quote Reply, Helpful Like, 3-Report Auto-Delete, Delete, Admin Pin/Block
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            TextButton(
                                                onClick = { replyTargetMsg = msg },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                modifier = Modifier.height(30.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text("Reply", style = MaterialTheme.typography.labelSmall)
                                            }

                                            val iLiked = msg.likedByUids.contains(currentUserId)
                                            TextButton(
                                                onClick = { onToggleCommunityLike(msg) },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                modifier = Modifier.height(30.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.ThumbUp,
                                                    contentDescription = "Helpful",
                                                    tint = if (iLiked) EmeraldRank else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    "Helpful (${msg.likedByUids.size})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (iLiked) EmeraldRank else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            if (!isMine && !msg.aiGenerated) {
                                                val iReported = msg.reportedByUids.contains(currentUserId)
                                                TextButton(
                                                    onClick = { onReportCommunityMessage(msg) },
                                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(30.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.Flag,
                                                        contentDescription = "Report",
                                                        tint = if (iReported) DinuCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(Modifier.width(3.dp))
                                                    Text(
                                                        "Report (${msg.reportedByUids.size}/3)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (iReported) DinuCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            if (isMine || isAdmin) {
                                                TextButton(
                                                    onClick = { onHideCommunityForMe(msg.id) },
                                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(30.dp)
                                                ) {
                                                    Text("Del Me", style = MaterialTheme.typography.labelSmall)
                                                }
                                                TextButton(
                                                    onClick = { onDeleteCommunityForEveryone(msg.id) },
                                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(30.dp)
                                                ) {
                                                    Icon(Icons.Filled.Delete, contentDescription = null, tint = DinuCrimson, modifier = Modifier.size(14.dp))
                                                    Text("Del All", style = MaterialTheme.typography.labelSmall, color = DinuCrimson)
                                                }
                                            }

                                            if (isAdmin) {
                                                TextButton(
                                                    onClick = { onAdminPinCommunityMessage(msg.id, !msg.isPinned) },
                                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(30.dp)
                                                ) {
                                                    Text(if (msg.isPinned) "Unpin" else "📌 Pin", style = MaterialTheme.typography.labelSmall, color = GoldShield)
                                                }
                                                if (!isMine && !msg.aiGenerated) {
                                                    val isBlocked = communitySettings.blockedCommunityUids.contains(msg.userId)
                                                    TextButton(
                                                        onClick = { onAdminBlockCommunityUser(msg.userId, !isBlocked) },
                                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                        modifier = Modifier.height(30.dp)
                                                    ) {
                                                        Icon(Icons.Filled.Block, contentDescription = null, tint = DinuCrimson, modifier = Modifier.size(14.dp))
                                                        Text(if (isBlocked) "Unblock" else "Block", style = MaterialTheme.typography.labelSmall, color = DinuCrimson)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Composer Area (35-Credit Media Bar + Personal Self-Destruct + @dinu Quick Chip)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isUserCommunityBlocked || isCommunityLockedForUser) {
                            Surface(
                                color = DinuCrimson.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isUserCommunityBlocked) "🚫 You are blocked from posting in Community by Admin."
                                    else "🔒 Community is currently locked by Admin.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DinuCrimson,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        } else {
                            if (replyTargetMsg != null) {
                                Surface(
                                    color = CobaltAccent.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "↩️ Replying to @${replyTargetMsg!!.username}: ${replyTargetMsg!!.text}",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { replyTargetMsg = null }, modifier = Modifier.size(24.dp)) {
                                            Icon(Icons.Filled.Close, contentDescription = "Cancel Reply", modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }

                            // 35-Credit Counter + Self-Destruct Pill + @dinu Chip + Photo/Video/PDF/Voice Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(color = GoldShield.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                                    Text(
                                        "⚡ $dailyCreditsRemaining/35 Cr (1Cr=1MB)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = GoldShield,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                val adminForced = communitySettings.globalSelfDestructEnabled
                                FilterChip(
                                    selected = adminForced || personalSelfDestructEnabled,
                                    enabled = !adminForced,
                                    onClick = { showPersonalTimerDialog = true },
                                    label = {
                                        Text(
                                            if (adminForced) "🔥 Admin ${communitySettings.globalSelfDestructSeconds}s"
                                            else if (personalSelfDestructEnabled) "⏱️ ${personalSelfDestructSeconds}s"
                                            else "⏱️ Self-Destruct",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )

                                FilterChip(
                                    selected = communityInput.contains("@dinu", ignoreCase = true),
                                    onClick = {
                                        if (!communityInput.contains("@dinu", ignoreCase = true)) {
                                            communityInput = "@dinu $communityInput".trimStart()
                                        }
                                    },
                                    label = { Text("@dinu AI", style = MaterialTheme.typography.labelSmall, color = VioletAi) }
                                )

                                IconButton(
                                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Filled.PhotoLibrary, contentDescription = "Photo <=1MB", tint = CyanSpark, modifier = Modifier.size(18.dp))
                                }

                                IconButton(
                                    onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Filled.Videocam, contentDescription = "Video <=5MB/5s", tint = VioletAi, modifier = Modifier.size(18.dp))
                                }

                                IconButton(
                                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = "PDF <=5MB", tint = GoldShield, modifier = Modifier.size(18.dp))
                                }

                                IconButton(
                                    onClick = {
                                        if (isRecordingVoice) finishAndSendCommunityVoice()
                                        else {
                                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                            if (granted) startCommunityVoice()
                                            else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        if (isRecordingVoice) Icons.Filled.Stop else Icons.Filled.Mic,
                                        contentDescription = "Voice <=15s",
                                        tint = if (isRecordingVoice) DinuCrimson else EmeraldRank,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = communityInput,
                                    onValueChange = { communityInput = it },
                                    placeholder = {
                                        Text(
                                            if (isRecordingVoice) "Recording voice (${recordSeconds}/15s)..."
                                            else "Ask community or @dinu..."
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                if (slowModeRemainingSec > 0) {
                                    Surface(
                                        color = DinuCrimson.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                            Text("${slowModeRemainingSec}s", color = DinuCrimson, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else {
                                    IconButton(
                                        onClick = {
                                            if (communityInput.isNotBlank()) {
                                                val destructSec = when {
                                                    communitySettings.globalSelfDestructEnabled && !isAdmin ->
                                                        communitySettings.globalSelfDestructSeconds
                                                    personalSelfDestructEnabled -> personalSelfDestructSeconds
                                                    else -> 0L
                                                }
                                                onSendCommunityAdvanced(
                                                    communityInput,
                                                    replyTargetMsg,
                                                    "",
                                                    "",
                                                    null,
                                                    destructSec
                                                )
                                                communityInput = ""
                                                replyTargetMsg = null
                                                lastSentTimestamp = System.currentTimeMillis()
                                            }
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                            .testTag("send_community_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // 1-on-1 Secret Chat Rooms + Direct Username & Secret Code Connect + Search + Unblock Controls
                val chatRooms = remember(mySecretRooms, roomSearchQuery) {
                    val base = mySecretRooms.filter { it.roomMode == "SECRET_CHAT" }
                    if (roomSearchQuery.isBlank()) base
                    else base.filter {
                        it.title.contains(roomSearchQuery, ignoreCase = true) ||
                            it.roomCode.contains(roomSearchQuery, ignoreCase = true) ||
                            it.id.contains(roomSearchQuery, ignoreCase = true)
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("1-on-1 Secret Chat Vault", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "90s server auto-purge • Local copy kept • /q & /formula • Co-Solve Canvas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(onClick = { createMode = "SECRET_CHAT"; showRoomDialog = true }) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Room")
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = roomSearchQuery,
                            onValueChange = { roomSearchQuery = it },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            label = { Text("Search existing rooms by @username or room code") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth().border(1.dp, CyanSpark.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Connect 1-on-1 via Username + Secret Code", style = MaterialTheme.typography.labelLarge, color = CyanSpark)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = friendUsernameInput,
                                        onValueChange = { friendUsernameInput = it },
                                        label = { Text("@username") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = friendSecretCodeInput,
                                        onValueChange = { friendSecretCodeInput = it },
                                        label = { Text("Secret Code") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Button(
                                    onClick = {
                                        onStartByUsernameAndCode(friendUsernameInput, friendSecretCodeInput)
                                        friendUsernameInput = ""
                                        friendSecretCodeInput = ""
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Open Encrypted 1-on-1 Room")
                                }
                            }
                        }
                    }

                    if (blockedUsers.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                blockedUsers.forEach { bUid ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { onUnblockUser(bUid) },
                                        label = { Text("Unblock ${bUid.take(6)} ✕") }
                                    )
                                }
                            }
                        }
                    }

                    if (chatRooms.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "No secret rooms yet. Tap + Room or enter a friend's Username + Secret Code above!",
                                    modifier = Modifier.padding(16.dp),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    } else {
                        val threadsById = secretInboxThreads.associateBy { it.room.id }
                        items(chatRooms, key = { it.id }) { room ->
                            val thread = threadsById[room.id]
                            if (thread != null) {
                                InboxThreadCard(thread = thread, onClick = { onOpenSecretRoom(room) })
                            } else {
                                RoomListCard(room, onClick = { onOpenSecretRoom(room) })
                            }
                        }
                    }
                }
            }

            else -> {
                // Silent Pomodoro Study Pods
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Silent Pomodoro Study Pods", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Study silently with 4–5 aspirants on a synced 25m focus clock",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(onClick = { createMode = "POMODORO_POD"; showRoomDialog = true }) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Host Pod")
                            }
                        }
                    }

                    if (pomodoroPods.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "No active Pomodoro pods right now. Tap Host Pod to start a 25-min silent co-study room!",
                                    modifier = Modifier.padding(16.dp),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    } else {
                        items(pomodoroPods, key = { it.id }) { pod ->
                            RoomListCard(pod, onClick = {
                                if (pod.memberUids.contains(currentUserId)) onOpenSecretRoom(pod)
                                else onJoinSecretRoom(pod.id)
                            })
                        }
                    }
                }
            }
        }
    }

    // User Personal Self-Destruct Timer Dialog
    if (showPersonalTimerDialog) {
        AlertDialog(
            onDismissRequest = { showPersonalTimerDialog = false },
            title = { Text("⏱️ Personal Message Self-Destruct") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable Auto-Delete on My Messages")
                        Switch(checked = personalSelfDestructEnabled, onCheckedChange = { personalSelfDestructEnabled = it })
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(5L, 10L, 15L, 30L, 60L).forEach { sec ->
                            FilterChip(
                                selected = personalSelfDestructEnabled && personalSelfDestructSeconds == sec,
                                onClick = {
                                    personalSelfDestructEnabled = true
                                    personalSelfDestructSeconds = sec
                                },
                                label = { Text("${sec}s") }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = customPersonalVal,
                            onValueChange = { customPersonalVal = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text("Custom") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = !customPersonalIsMinutes,
                            onClick = { customPersonalIsMinutes = false },
                            label = { Text("Sec") }
                        )
                        FilterChip(
                            selected = customPersonalIsMinutes,
                            onClick = { customPersonalIsMinutes = true },
                            label = { Text("Min") }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val raw = customPersonalVal.toLongOrNull()?.coerceAtLeast(1L) ?: 30L
                    if (personalSelfDestructEnabled) {
                        personalSelfDestructSeconds = if (customPersonalIsMinutes) raw * 60L else raw
                    }
                    showPersonalTimerDialog = false
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showPersonalTimerDialog = false }) { Text("Close") } }
        )
    }

    // Admin Community Rules Dialog (Compulsory Global Self-Destruct + Slow Mode + Lock)
    if (showAdminModDialog && isAdmin) {
        var draftLocked by remember(communitySettings) { mutableStateOf(communitySettings.isLocked) }
        var draftGlobalDestruct by remember(communitySettings) { mutableStateOf(communitySettings.globalSelfDestructEnabled) }
        var draftIsMinutes by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAdminModDialog = false },
            title = { Text("🛡️ Admin Community Controls") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🔒 Lock Community (Students Can't Post)")
                        Switch(checked = draftLocked, onCheckedChange = { draftLocked = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🔥 Compulsory Self-Destruct (All Non-Admin)")
                        Switch(checked = draftGlobalDestruct, onCheckedChange = { draftGlobalDestruct = it })
                    }
                    if (draftGlobalDestruct) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("5", "10", "15", "30", "60").forEach { preset ->
                                FilterChip(
                                    selected = !draftIsMinutes && adminGlobalDestructSec == preset,
                                    onClick = { draftIsMinutes = false; adminGlobalDestructSec = preset },
                                    label = { Text("${preset}s") }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = adminGlobalDestructSec,
                                onValueChange = { adminGlobalDestructSec = it.filter { c -> c.isDigit() }.take(4) },
                                label = { Text("Custom Timer") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(selected = !draftIsMinutes, onClick = { draftIsMinutes = false }, label = { Text("Sec") })
                            FilterChip(selected = draftIsMinutes, onClick = { draftIsMinutes = true }, label = { Text("Min") })
                        }
                    }
                    OutlinedTextField(
                        value = adminSlowModeSec,
                        onValueChange = { adminSlowModeSec = it.filter { c -> c.isDigit() }.take(4) },
                        leadingIcon = { Icon(Icons.Filled.Speed, contentDescription = null) },
                        label = { Text("🐢 Slow Mode Cooldown (Seconds, 0 = Off)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val rawDestruct = adminGlobalDestructSec.toLongOrNull()?.coerceAtLeast(5L) ?: 30L
                    val totalDestructSec = if (draftIsMinutes) rawDestruct * 60L else rawDestruct
                    val slowSec = adminSlowModeSec.toIntOrNull()?.coerceAtLeast(0) ?: 0
                    onAdminUpdateCommunitySettings(
                        communitySettings.copy(
                            isLocked = draftLocked,
                            globalSelfDestructEnabled = draftGlobalDestruct,
                            globalSelfDestructSeconds = totalDestructSec,
                            slowModeSeconds = slowSec
                        )
                    )
                    showAdminModDialog = false
                }) { Text("Save & Enforce Live") }
            },
            dismissButton = { TextButton(onClick = { showAdminModDialog = false }) { Text("Cancel") } }
        )
    }

    if (showRoomDialog) {
        AlertDialog(
            onDismissRequest = { showRoomDialog = false },
            title = { Text(if (createMode == "POMODORO_POD") "Silent Pomodoro Pod" else "Secret Chat Room") },
            text = {
                OutlinedTextField(
                    value = roomInput,
                    onValueChange = { roomInput = it },
                    label = { Text("Room Title (to Create) OR Room ID / Code (to Join)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onCreateSecretRoom(roomInput, createMode)
                    roomInput = ""
                    showRoomDialog = false
                }) { Text("Create New") }
            },
            dismissButton = {
                OutlinedButton(onClick = {
                    onJoinSecretRoom(roomInput)
                    roomInput = ""
                    showRoomDialog = false
                }) { Text("Join Existing") }
            }
        )
    }
}

@Composable
private fun InboxThreadCard(thread: SecretChatInboxThread, onClick: () -> Unit) {
    val room = thread.room
    val fmt = remember { SimpleDateFormat("HH:mm", Locale.US) }
    val timeLabel = remember(thread.lastMessageAtMillis) {
        runCatching { fmt.format(Date(thread.lastMessageAtMillis)) }.getOrDefault("")
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (thread.unreadCount > 0) EmeraldRank.copy(alpha = 0.6f) else CyanSpark.copy(alpha = 0.4f),
                RoundedCornerShape(16.dp)
            )
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (thread.partnerOnline) EmeraldRank else Color.Gray.copy(alpha = 0.5f))
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = if (thread.partnerTyping) "✍️ Partner is typing..." else thread.lastMessagePreview,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (thread.partnerTyping) GoldShield else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Code: ${room.roomCode} • ${if (thread.partnerOnline) "🟢 Online" else "Last seen $timeLabel"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (thread.partnerOnline) EmeraldRank else CyanSpark
                )
            }
            if (thread.unreadCount > 0) {
                Surface(color = EmeraldRank, shape = RoundedCornerShape(50)) {
                    Text(
                        text = "${thread.unreadCount}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.Black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomListCard(room: SecretRoom, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CyanSpark.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(room.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    "Code: ${room.roomCode} • ID: ${room.id} • ${room.memberUids.size}/10 members",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(color = EmeraldRank.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                Text(
                    text = if (room.roomMode == "POMODORO_POD") "25m POD" else "OPEN",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldRank,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun SecretRoomDetailScreen(
    room: SecretRoom,
    currentUserId: String,
    hiddenMessageIds: Set<String>,
    blockedUsers: Set<String>,
    messages: List<SecretMessage>,
    privateVaultRefs: Set<String> = emptySet(),
    onSaveToPrivateVault: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onTypingChanged: (Boolean) -> Unit,
    onSendMessage: (String, Long, String) -> Unit,
    onSendMedia: (String, String, ByteArray, Int, String, Long) -> Unit,
    onDeleteForEveryone: (String) -> Unit,
    onHideForMe: (String) -> Unit,
    onSaveLocally: (SecretMessage) -> Unit,
    onBlockUser: (String) -> Unit
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var ttlSeconds by remember { mutableLongStateOf(90L) }
    var replyPreview by remember { mutableStateOf("") }
    var showWhiteboard by remember { mutableStateOf(false) }

    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }

    // Voice Recording state (<= 15 seconds)
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordSec by remember { mutableIntStateOf(0) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var voiceFile by remember { mutableStateOf<File?>(null) }

    fun stopAndSendVoice() {
        runCatching {
            recorder?.stop()
            recorder?.release()
        }
        recorder = null
        val duration = recordSec.coerceIn(1, 15)
        isRecordingVoice = false
        recordSec = 0
        val file = voiceFile
        if (file != null && file.exists()) {
            val bytes = file.readBytes()
            file.delete()
            onSendMedia("VOICE", "audio/mp4", bytes, duration, "", ttlSeconds)
        }
        voiceFile = null
    }

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            recordSec = 0
            while (isRecordingVoice && recordSec < 15) {
                delay(1000L)
                recordSec++
            }
            if (isRecordingVoice) stopAndSendVoice()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                recorder?.stop()
                recorder?.release()
            }
        }
    }

    fun startVoiceCapture() {
        val out = File(context.cacheDir, "dinu_voice_${System.currentTimeMillis()}.m4a")
        voiceFile = out
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        rec.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setMaxDuration(15_000)
            setOutputFile(out.absolutePath)
            prepare()
            start()
        }
        recorder = rec
        isRecordingVoice = true
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoiceCapture()
    }

    // Zero-Permission Photo Picker (up to 10 photos, <1 MB each)
    val multiPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris: List<Uri> ->
        uris.take(10).forEach { uri ->
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@forEach
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            onSendMedia("PHOTO", mime, bytes, 0, "", ttlSeconds)
        }
    }

    // Zero-Permission Video Picker (<=5s, <5 MB)
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
            val mime = context.contentResolver.getType(uri) ?: "video/mp4"
            onSendMedia("VIDEO", mime, bytes, 5, "", ttlSeconds)
        }
    }

    val otherTyping = room.typingUid.isNotBlank() && room.typingUid != currentUserId
    val visibleMsgs = messages.filterNot { hiddenMessageIds.contains(it.id) || blockedUsers.contains(it.senderId) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(room.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (otherTyping) "✍️ Partner is typing..." else "🟢 Online (${room.memberUids.size}) • ID: ${room.id} • 90s Auto-Purge",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (otherTyping) GoldShield else EmeraldRank
                        )
                    }
                    OutlinedButton(onClick = { showWhiteboard = !showWhiteboard }) {
                        Icon(Icons.Filled.Brush, contentDescription = "Co-Solve Canvas", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (showWhiteboard) "Chat" else "Canvas")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(10L to "10s", 90L to "90s Purge", 3600L to "1h").forEach { (sec, label) ->
                        FilterChip(
                            selected = ttlSeconds == sec,
                            onClick = { ttlSeconds = sec },
                            leadingIcon = { Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            label = { Text(label) }
                        )
                    }
                    listOf("/q physics", "/q chem", "/q bio", "/formula").forEach { cmd ->
                        FilterChip(
                            selected = false,
                            onClick = { inputText = cmd },
                            label = { Text(cmd) }
                        )
                    }
                }
            }
        }

        if (showWhiteboard) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Live Co-Solving Physics / Chem Canvas", style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = { strokes.clear() }) { Text("Clear Pad") }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0B1120))
                        .border(1.dp, CyanSpark.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset -> currentStroke = listOf(offset) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentStroke = currentStroke + change.position
                                },
                                onDragEnd = {
                                    if (currentStroke.isNotEmpty()) {
                                        strokes.add(currentStroke)
                                        currentStroke = emptyList()
                                    }
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        (strokes + listOf(currentStroke)).forEach { pts ->
                            if (pts.size > 1) {
                                val path = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                                drawPath(path, color = CyanSpark, style = Stroke(width = 5f, cap = StrokeCap.Round))
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val now = System.currentTimeMillis()
                items(visibleMsgs, key = { it.id }) { msg ->
                    val isMine = msg.senderId == currentUserId
                    val secsLeft = ((msg.expiresAtMillis - now) / 1000L).coerceAtLeast(0L)
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isMine) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val statusEnum = remember(msg.deliveryStatus, msg.seenByUids, msg.deliveredToUids) {
                                    val derived = when {
                                        msg.seenByUids.size > 1 -> MessageDeliveryStatus.SEEN.name
                                        msg.deliveredToUids.size > 1 -> MessageDeliveryStatus.DELIVERED.name
                                        else -> msg.deliveryStatus
                                    }
                                    MessageDeliveryStatus.maxStatus(msg.deliveryStatus, derived)
                                }
                                Text(
                                    text = "${msg.senderName} • ⏳ ${secsLeft}s",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CyanSpark
                                )
                                if (isMine) {
                                    Text(
                                        text = statusEnum.symbol,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (statusEnum == MessageDeliveryStatus.SEEN) CyanSpark else EmeraldRank
                                    )
                                }
                            }
                            if (msg.replyPreview.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        "↪ ${msg.replyPreview}",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(6.dp)
                                    )
                                }
                            }
                            if (msg.mediaType.isNotBlank()) {
                                Surface(color = GoldShield.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                                    val mLeft = if (msg.mediaExpiresAtMillis > 0L) ((msg.mediaExpiresAtMillis - now) / 1000L).coerceAtLeast(0L) else 90L
                                    Text(
                                        "${msg.mediaType} • 90s Server Purge: ${mLeft}s left (Local Copy Preserved)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldShield,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                TextButton(onClick = { replyPreview = msg.text.take(60) }) {
                                    Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = "Reply", modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("Reply")
                                }
                                TextButton(onClick = { onSaveLocally(msg) }) {
                                    Icon(Icons.Filled.BookmarkAdd, contentDescription = "Save Offline", modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("Save")
                                }
                                UniversalVaultButton(
                                    isInVault = privateVaultRefs.contains("sec_${msg.id}"),
                                    onClick = {
                                        onSaveToPrivateVault(
                                            "Secret Chat",
                                            "sec_${msg.id}",
                                            "${room.title} • ${msg.senderName}",
                                            msg.text,
                                            if (msg.replyPreview.isNotBlank()) "Reply to: ${msg.replyPreview}" else "",
                                            "Secret Chat, ${msg.mediaType.ifBlank { "Text" }}"
                                        )
                                    },
                                    testTag = "vault_btn_sec_${msg.id}"
                                )
                                TextButton(onClick = { onHideForMe(msg.id) }) {
                                    Icon(Icons.Filled.VisibilityOff, contentDescription = "Delete for Me", modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("Del Me")
                                }
                                TextButton(onClick = { onDeleteForEveryone(msg.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete for Everyone", tint = DinuCrimson, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("Del All", color = DinuCrimson)
                                }
                                if (!isMine) {
                                    TextButton(onClick = { onBlockUser(msg.senderId) }) {
                                        Icon(Icons.Filled.Block, contentDescription = "Block", modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (replyPreview.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Replying to: $replyPreview", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                TextButton(onClick = { replyPreview = "" }) { Text("✕") }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.height(34.dp)
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Photo <1MB", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                onClick = {
                    if (isRecordingVoice) {
                        stopAndSendVoice()
                    } else {
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (granted) startVoiceCapture()
                        else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier.height(34.dp)
            ) {
                Icon(
                    if (isRecordingVoice) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = null,
                    tint = if (isRecordingVoice) DinuCrimson else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (isRecordingVoice) "Stop ${recordSec}s/15s" else "Voice ≤15s", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                onClick = {
                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                modifier = Modifier.height(34.dp)
            ) {
                Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Vid ≤5s", style = MaterialTheme.typography.labelSmall)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = {
                    inputText = it
                    onTypingChanged(it.isNotEmpty())
                },
                placeholder = { Text("Secret message or /formula...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = {
                    onSendMessage(inputText, ttlSeconds, replyPreview)
                    inputText = ""
                    replyPreview = ""
                    onTypingChanged(false)
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Secret", tint = Color.White)
            }
        }
    }
}
