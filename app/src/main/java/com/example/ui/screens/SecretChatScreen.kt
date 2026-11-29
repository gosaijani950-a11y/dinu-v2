package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.CommunityMessage
import com.example.data.model.SecretMessage
import com.example.data.model.SecretRoom
import com.example.data.model.ShieldTier
import com.example.ui.components.UniversalVaultButton
import com.example.ui.components.shieldColor
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.VioletAi
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun SecretChatScreen(
    currentUserId: String,
    blockedUsers: Set<String>,
    communityMessages: List<CommunityMessage>,
    mySecretRooms: List<SecretRoom>,
    pomodoroPods: List<SecretRoom>,
    privateVaultRefs: Set<String> = emptySet(),
    onSaveToPrivateVault: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onSendCommunityMessage: (String) -> Unit,
    onCreateSecretRoom: (String, String) -> Unit,
    onJoinSecretRoom: (String) -> Unit,
    onStartByUsernameAndCode: (String, String) -> Unit,
    onUnblockUser: (String) -> Unit,
    onOpenSecretRoom: (SecretRoom) -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0=Community, 1=1-on-1 Secret, 2=Study Pods
    var communityInput by remember { mutableStateOf("") }
    var showRoomDialog by remember { mutableStateOf(false) }
    var roomInput by remember { mutableStateOf("") }
    var friendUsernameInput by remember { mutableStateOf("") }
    var friendSecretCodeInput by remember { mutableStateOf("") }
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
                // Global NEET 2027 Community Chat (100-msg cap) with @dinu AI
                Column(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = VioletAi.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = VioletAi, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Latest 100 Messages • Tag @dinu for instant step-by-step AI doubt solving!",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val visible = communityMessages.filterNot { blockedUsers.contains(it.userId) }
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
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (msg.aiGenerated) VioletAi.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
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
                                            Text(
                                                text = if (msg.aiGenerated) "🤖 DINU AI Mentor" else "@${msg.username} • ${tier.badgeLabel}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = accent,
                                                modifier = Modifier.weight(1f)
                                            )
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
                                        Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 92.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = communityInput,
                            onValueChange = { communityInput = it },
                            placeholder = { Text("Ask community or @dinu...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                onSendCommunityMessage(communityInput)
                                communityInput = ""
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

            1 -> {
                // 1-on-1 Secret Chat Rooms + Direct Username & Secret Code Connect + Unblock Controls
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

                    val chatRooms = mySecretRooms.filter { it.roomMode == "SECRET_CHAT" }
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
                        items(chatRooms, key = { it.id }) { room ->
                            RoomListCard(room, onClick = { onOpenSecretRoom(room) })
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
        // Room Header with Presence + Typing + Code + Whiteboard toggle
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

                // Self-Destruct Timer Chips & Slash Commands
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
            // Figma-Style Co-Solving Whiteboard Canvas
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
                                Text(
                                    text = "${msg.senderName} • ⏳ ${secsLeft}s",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CyanSpark
                                )
                                Text(
                                    text = if (msg.seenByUids.size > 1) "🔵✓✓" else "✓✓",
                                    style = MaterialTheme.typography.labelSmall
                                )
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

        // Strict Media Bar: Photo (<1MB, max 10), Voice (<=15s), Video (<=5s, <5MB) -> 90s server auto-purge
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
