package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.data.local.PrivateVaultBlobStorage
import com.example.data.local.PrivateVaultItemEntity
import com.example.data.local.SavedAiAnswerEntity
import com.example.data.local.StudyFolderEntity
import com.example.data.local.VaultEntryEntity
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.VioletAi
import kotlinx.coroutines.delay
import org.json.JSONArray
import java.io.File

@Composable
fun PrivateVaultScreen(
    folders: List<StudyFolderEntity>,
    items: List<PrivateVaultItemEntity>,
    localBlobBytes: Long,
    legacyEntries: List<VaultEntryEntity>,
    savedAiAnswers: List<SavedAiAnswerEntity>,
    onCreateFolder: (name: String, parentFolderId: String?) -> Unit,
    onRenameFolder: (folderId: String, newName: String) -> Unit,
    onDeleteFolder: (folderId: String) -> Unit,
    onMoveItem: (PrivateVaultItemEntity) -> Unit,
    onDeleteItem: (PrivateVaultItemEntity) -> Unit,
    onUploadMediaUri: (folderId: String?, uri: Uri, mediaType: String, fallbackMime: String, prefix: String, title: String, tags: String) -> Unit,
    onSaveVoiceBytes: (folderId: String?, bytes: ByteArray, durationSec: Int, title: String, tags: String) -> Unit,
    onSaveCustomNoteOrLink: (folderId: String?, title: String, content: String, mediaType: String, url: String, tags: String) -> Unit,
    onReadTextPreview: (String) -> String?,
    onBuildExportJson: () -> String,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var currentFolderId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSourceFilter by remember { mutableStateOf("All") }

    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var renamingFolder by remember { mutableStateOf<StudyFolderEntity?>(null) }
    var deletingFolder by remember { mutableStateOf<StudyFolderEntity?>(null) }
    var showAddNoteOrLinkDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var previewingItem by remember { mutableStateOf<PrivateVaultItemEntity?>(null) }

    // Voice recorder state
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var voiceFile by remember { mutableStateOf<File?>(null) }
    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordStartMillis by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            recordingSeconds = 0
            while (isRecordingVoice) {
                delay(1000L)
                recordingSeconds += 1
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                mediaRecorder?.stop()
                mediaRecorder?.release()
            }
            mediaRecorder = null
        }
    }

    fun startVoiceRecording() {
        runCatching {
            val out = File(context.cacheDir, "pv_rec_${System.currentTimeMillis()}.m4a")
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setOutputFile(out.absolutePath)
            rec.prepare()
            rec.start()
            voiceFile = out
            mediaRecorder = rec
            recordStartMillis = System.currentTimeMillis()
            isRecordingVoice = true
        }.onFailure {
            onShowMessage("Mic start failed: ${it.localizedMessage}")
        }
    }

    fun stopAndSaveVoiceRecording() {
        runCatching {
            mediaRecorder?.stop()
            mediaRecorder?.release()
        }
        mediaRecorder = null
        isRecordingVoice = false
        val file = voiceFile
        voiceFile = null
        val dur = ((System.currentTimeMillis() - recordStartMillis) / 1000L).toInt().coerceAtLeast(1)
        if (file != null && file.exists()) {
            val bytes = runCatching { file.readBytes() }.getOrNull()
            file.delete()
            if (bytes != null && bytes.isNotEmpty()) {
                onSaveVoiceBytes(currentFolderId, bytes, dur, "Voice Note (${dur}s)", "Voice Note")
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceRecording()
        else onShowMessage("Microphone permission needed for local Voice Notes.")
    }

    // Play Policy compliant Photo/Video & Document pickers (Zero storage permission needed)
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadMediaUri(currentFolderId, uri, "PHOTO", "image/jpeg", "img", "", "Private Photo")
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadMediaUri(currentFolderId, uri, "VIDEO", "video/mp4", "vid", "", "Private Video")
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onUploadMediaUri(currentFolderId, uri, "PDF", "application/pdf", "doc", "", "Document / Notes")
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onUploadMediaUri(currentFolderId, uri, "AUDIO", "audio/mpeg", "aud", "", "Audio Clip")
        }
    }

    // Build folder map & breadcrumbs
    val folderById = remember(folders) { folders.associateBy { it.id } }
    val breadcrumbs = remember(currentFolderId, folderById) {
        val trail = mutableListOf<StudyFolderEntity>()
        var cursorId = currentFolderId
        val guard = mutableSetOf<String>()
        while (cursorId != null && guard.add(cursorId)) {
            val fld = folderById[cursorId] ?: break
            trail.add(fld)
            cursorId = fld.parentFolderId
        }
        trail.reversed()
    }

    // Step up 1 folder when user presses hardware back inside a nested folder
    BackHandler(enabled = currentFolderId != null) {
        currentFolderId = folderById[currentFolderId]?.parentFolderId
    }

    val childFolders = remember(folders, currentFolderId, searchQuery) {
        if (searchQuery.isNotBlank()) {
            folders.filter { it.name.contains(searchQuery, ignoreCase = true) }
        } else {
            folders.filter { it.parentFolderId == currentFolderId }
        }.sortedBy { it.name.lowercase() }
    }

    val isGlobalFiltered = searchQuery.isNotBlank() || selectedSourceFilter != "All"
    val visibleItems = remember(items, currentFolderId, searchQuery, selectedSourceFilter, isGlobalFiltered) {
        items.filter { item ->
            val matchFolder = isGlobalFiltered || item.folderId == (currentFolderId ?: "")
            val matchSource = selectedSourceFilter == "All" ||
                item.sourceType.equals(selectedSourceFilter, ignoreCase = true)
            val matchSearch = searchQuery.isBlank() ||
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.content.contains(searchQuery, ignoreCase = true) ||
                item.tags.contains(searchQuery, ignoreCase = true) ||
                item.sourceType.contains(searchQuery, ignoreCase = true)
            matchFolder && matchSource && matchSearch
        }
    }

    val sourceChips = listOf("All", "Quiz", "Community", "Note", "Module", "PYQ", "DINU AI", "Secret Chat", "Media")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        contentPadding = PaddingValues(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Header + Local Storage Meter
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, EmeraldRank.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = EmeraldRank)
                            Column {
                                Text("🔐 Private Study Vault", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    "100% Phone-Local • 0 KB Server Storage",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldRank
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { showExportDialog = true },
                            modifier = Modifier.heightIn(min = 40.dp).testTag("vault_export_json_btn")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export JSON", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VaultMeterPill("Items", "${items.size}", CyanSpark, Modifier.weight(1f))
                        VaultMeterPill("Folders", "${folders.size}", VioletAi, Modifier.weight(1f))
                        VaultMeterPill("Device Used", PrivateVaultBlobStorage.formatBytes(localBlobBytes), GoldShield, Modifier.weight(1f))
                    }
                }
            }
        }

        // 2. Search & Source Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    placeholder = { Text("Search across all Vault folders, tags, MCQs...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("vault_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sourceChips.forEach { src ->
                        FilterChip(
                            selected = selectedSourceFilter == src,
                            onClick = { selectedSourceFilter = src },
                            label = { Text(src, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        // 3. Breadcrumbs + Back Step-Up + New Sub-Folder
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (currentFolderId != null) {
                            OutlinedButton(
                                onClick = { currentFolderId = folderById[currentFolderId]?.parentFolderId },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp).testTag("vault_breadcrumb_back")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back up", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Back", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Surface(
                            color = if (currentFolderId == null) EmeraldRank.copy(alpha = 0.2f) else Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.clickable { currentFolderId = null }
                        ) {
                            Text(
                                "🏠 Vault",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        breadcrumbs.forEach { crumb ->
                            Text(">", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Surface(
                                color = if (crumb.id == currentFolderId) CyanSpark.copy(alpha = 0.2f) else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.clickable { currentFolderId = crumb.id }
                            ) {
                                Text(
                                    crumb.name,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showCreateFolderDialog = true },
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("vault_new_subfolder_btn")
                        ) {
                            Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (currentFolderId == null) "+ New Folder" else "+ Sub-Folder")
                        }
                        OutlinedButton(
                            onClick = { showAddNoteOrLinkDialog = true },
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("vault_add_note_link_btn")
                        ) {
                            Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("+ Note / Link")
                        }
                    }
                }
            }
        }

        // 4. Personal Private Media Upload Bar (100% Local Blob)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Upload Private Media (Stored 100% Offline in Current Folder)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = CyanSpark
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Photo")
                        }
                        OutlinedButton(
                            onClick = {
                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            },
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Filled.VideoFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Video")
                        }
                        OutlinedButton(
                            onClick = {
                                docPicker.launch(arrayOf("application/pdf", "text/plain", "text/markdown", "text/*"))
                            },
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF / Doc")
                        }
                        OutlinedButton(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Audio File")
                        }
                        Button(
                            onClick = {
                                if (isRecordingVoice) {
                                    stopAndSaveVoiceRecording()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) startVoiceRecording()
                                    else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRecordingVoice) DinuCrimson else CobaltAccent
                            ),
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Icon(if (isRecordingVoice) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isRecordingVoice) "Stop (${recordingSeconds}s)" else "Record Mic")
                        }
                    }
                }
            }
        }

        // 5. Sub-Folders
        if (childFolders.isNotEmpty()) {
            item {
                Text(
                    if (currentFolderId == null) "📁 Root Vault Folders (${childFolders.size})"
                    else "📂 Sub-Folders (${childFolders.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
            items(childFolders, key = { it.id }) { folder ->
                val directItemCount = items.count { it.folderId == folder.id }
                val subCount = folders.count { it.parentFolderId == folder.id }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { currentFolderId = folder.id }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Filled.Folder,
                                contentDescription = null,
                                tint = Color(folder.colorHex),
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    folder.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "$directItemCount item(s) • $subCount sub-folder(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { renamingFolder = folder }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Rename folder", tint = CyanSpark)
                        }
                        IconButton(onClick = { deletingFolder = folder }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete folder", tint = DinuCrimson)
                        }
                    }
                }
            }
        }

        // 6. Items inside current folder or global search/filter
        item {
            val heading = when {
                isGlobalFiltered -> "🔍 Matching Vault Items (${visibleItems.size})"
                currentFolderId == null -> "📌 Unfiled Root Snapshots (${visibleItems.size})"
                else -> "📑 Saved Items in '${folderById[currentFolderId]?.name ?: "Folder"}' (${visibleItems.size})"
            }
            Text(heading, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
        }

        if (visibleItems.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            if (currentFolderId == null && !isGlobalFiltered)
                                "Tap any folder above or tap the 🔐 Vault button on any MCQ, Note, Community post, or DINU AI answer!"
                            else
                                "No matching items in this view yet. Add Notes, Media, or move items here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(visibleItems, key = { it.id }) { item ->
                PrivateVaultItemCard(
                    item = item,
                    folderName = folderById[item.folderId]?.name,
                    showFolderBadge = isGlobalFiltered,
                    onOpen = { previewingItem = item },
                    onMove = { onMoveItem(item) },
                    onDelete = { onDeleteItem(item) }
                )
            }
        }

        // 7. Legacy Saved AI Answers & Classic Vault Entries (Preserved)
        if (currentFolderId == null && !isGlobalFiltered && (savedAiAnswers.isNotEmpty() || legacyEntries.isNotEmpty())) {
            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    "📚 Classic Study Vault (${legacyEntries.size} entries • ${savedAiAnswers.size} AI notes)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(savedAiAnswers.take(8), key = { "legacy_ai_${it.id}" }) { ans ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("AI: ${ans.prompt}", style = MaterialTheme.typography.labelMedium, color = VioletAi, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(ans.answer, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    // Create Folder / Sub-Folder Dialog
    if (showCreateFolderDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text(if (currentFolderId == null) "Create Root Vault Folder" else "Create Nested Sub-Folder") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Folder name (e.g. Organic Traps)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onCreateFolder(name.trim(), currentFolderId)
                        showCreateFolderDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Rename Folder Dialog
    val ren = renamingFolder
    if (ren != null) {
        var newName by remember(ren.id) { mutableStateOf(ren.name) }
        AlertDialog(
            onDismissRequest = { renamingFolder = null },
            title = { Text("Rename Folder") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("New folder name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank()) {
                        onRenameFolder(ren.id, newName.trim())
                        renamingFolder = null
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamingFolder = null }) { Text("Cancel") }
            }
        )
    }

    // Delete Folder Confirmation Dialog
    val del = deletingFolder
    if (del != null) {
        AlertDialog(
            onDismissRequest = { deletingFolder = null },
            title = { Text("Delete '${del.name}'?") },
            text = {
                Text("This permanently deletes this folder, all nested sub-folders, and all offline files inside it from your device.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (currentFolderId == del.id) currentFolderId = del.parentFolderId
                        onDeleteFolder(del.id)
                        deletingFolder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DinuCrimson)
                ) { Text("Delete Tree") }
            },
            dismissButton = {
                TextButton(onClick = { deletingFolder = null }) { Text("Cancel") }
            }
        )
    }

    // Add Custom Note / YouTube / Web Link Dialog
    if (showAddNoteOrLinkDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        var tags by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddNoteOrLinkDialog = false },
            title = { Text("🔗 Add Note or YouTube / Web Link") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("YouTube or Web URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Personal Notes / Summary") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (e.g. Genetics, PYQ)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveCustomNoteOrLink(currentFolderId, title, body, "NOTE", url, tags)
                    showAddNoteOrLinkDialog = false
                }) { Text("Save Offline") }
            },
            dismissButton = {
                TextButton(onClick = { showAddNoteOrLinkDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Export Metadata JSON Dialog
    if (showExportDialog) {
        val jsonText = remember(items, folders) { onBuildExportJson() }
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("📦 Private Vault JSON Export") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Includes all folder hierarchies, MCQ snapshots, notes, and tags (100% offline, 0 B server).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp)
                    ) {
                        Text(
                            jsonText.take(3000),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(8.dp).verticalScroll(rememberScrollState())
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, "DINU NEET 2027 Private Vault Backup")
                        putExtra(Intent.EXTRA_TEXT, jsonText)
                    }
                    runCatching { context.startActivity(Intent.createChooser(share, "Export Private Vault JSON")) }
                    showExportDialog = false
                }) { Text("Share JSON") }
            },
            dismissButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(jsonText))
                    onShowMessage("Vault JSON copied to clipboard!")
                    showExportDialog = false
                }) { Text("Copy") }
            }
        )
    }

    // Offline Built-In Preview Dialog (Photo, Video, PDF, Text, Audio, MCQ Snapshot, Link)
    val preview = previewingItem
    if (preview != null) {
        PrivateVaultOfflinePreviewDialog(
            item = preview,
            onReadTextPreview = onReadTextPreview,
            onMove = {
                previewingItem = null
                onMoveItem(preview)
            },
            onDismiss = { previewingItem = null }
        )
    }
}

@Composable
private fun VaultMeterPill(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PrivateVaultItemCard(
    item: PrivateVaultItemEntity,
    folderName: String?,
    showFolderBadge: Boolean,
    onOpen: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .clickable { onOpen() }
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = VioletAi.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            item.sourceType,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = VioletAi,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (item.mediaType.isNotBlank()) {
                        Surface(color = CyanSpark.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                            Text(
                                item.mediaType,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanSpark,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (showFolderBadge && !folderName.isNullOrBlank()) {
                        Surface(color = EmeraldRank.copy(alpha = 0.15f), shape = RoundedCornerShape(6.dp)) {
                            Text(
                                "📁 $folderName",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldRank,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (item.byteSize > 0L) {
                    Text(
                        PrivateVaultBlobStorage.formatBytes(item.byteSize),
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldShield
                    )
                }
            }

            Text(
                item.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (item.content.isNotBlank()) {
                Text(
                    item.content,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (item.tags.isNotBlank()) {
                Text("🏷️ ${item.tags}", style = MaterialTheme.typography.labelSmall, color = CyanSpark)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onOpen) {
                    Text("Open / Preview", style = MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = onMove) {
                    Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = "Move to folder", tint = EmeraldRank)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete item", tint = DinuCrimson)
                }
            }
        }
    }
}

@Composable
private fun PrivateVaultOfflinePreviewDialog(
    item: PrivateVaultItemEntity,
    onReadTextPreview: (String) -> String?,
    onMove: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    item.mediaType == "PHOTO" && item.localBlobPath.isNotBlank() -> {
                        val bmp = remember(item.localBlobPath) {
                            runCatching { BitmapFactory.decodeFile(item.localBlobPath) }.getOrNull()
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = item.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 320.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Text("Could not decode local image.", color = DinuCrimson)
                        }
                    }

                    item.mediaType == "VIDEO" && item.localBlobPath.isNotBlank() -> {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setVideoPath(item.localBlobPath)
                                    val ctrl = MediaController(ctx)
                                    ctrl.setAnchorView(this)
                                    setMediaController(ctrl)
                                    start()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }

                    item.mediaType == "AUDIO" && item.localBlobPath.isNotBlank() -> {
                        OfflineAudioPlayerCard(filePath = item.localBlobPath)
                    }

                    item.mediaType == "PDF" && item.localBlobPath.isNotBlank() -> {
                        val isTextDoc = item.mimeType.startsWith("text/") ||
                            item.localBlobPath.endsWith(".txt", true) ||
                            item.localBlobPath.endsWith(".md", true)
                        if (isTextDoc) {
                            val textBody = remember(item.localBlobPath) {
                                onReadTextPreview(item.localBlobPath) ?: "Empty text file"
                            }
                            Text(textBody, style = MaterialTheme.typography.bodySmall)
                        } else {
                            OfflinePdfPageViewer(filePath = item.localBlobPath)
                        }
                    }
                }

                if (item.content.isNotBlank()) {
                    Text(item.content, style = MaterialTheme.typography.bodyMedium)
                }

                // Render MCQ options if saved from a Quiz / PYQ / AI Studio
                if (item.optionsJson.isNotBlank()) {
                    val options = remember(item.optionsJson) {
                        runCatching {
                            val arr = JSONArray(item.optionsJson)
                            (0 until arr.length()).map { arr.optString(it) }
                        }.getOrDefault(emptyList())
                    }
                    if (options.isNotEmpty()) {
                        HorizontalDivider()
                        options.forEachIndexed { idx, opt ->
                            val isCorrect = idx == item.correctIndex
                            Surface(
                                color = if (isCorrect) EmeraldRank.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${('A' + idx)}. $opt${if (isCorrect) " ✓" else ""}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (isCorrect) EmeraldRank else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }
                }

                if (item.explanation.isNotBlank()) {
                    Surface(
                        color = CyanSpark.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Explanation:\n${item.explanation}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (item.externalUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.externalUrl)))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Link: ${item.externalUrl.take(36)}")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onMove) { Text("Move Folder") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun OfflineAudioPlayerCard(filePath: String) {
    var isPlaying by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(filePath) {
        onDispose {
            runCatching { player?.release() }
            player = null
        }
    }

    Surface(
        color = VioletAi.copy(alpha = 0.15f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                if (isPlaying) "🔊 Playing local audio..." else "🎧 Local Offline Audio Ready",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
            )
            Button(onClick = {
                if (isPlaying) {
                    runCatching { player?.stop(); player?.release() }
                    player = null
                    isPlaying = false
                } else {
                    runCatching {
                        val mp = MediaPlayer().apply {
                            setDataSource(filePath)
                            prepare()
                            setOnCompletionListener {
                                isPlaying = false
                                runCatching { release() }
                                player = null
                            }
                            start()
                        }
                        player = mp
                        isPlaying = true
                    }
                }
            }) {
                Icon(if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(if (isPlaying) "Stop" else "Play")
            }
        }
    }
}

@Composable
private fun OfflinePdfPageViewer(filePath: String) {
    var pageIndex by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(filePath, pageIndex) {
        val file = File(filePath)
        if (!file.exists()) return@LaunchedEffect
        runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageCount = renderer.pageCount
                    if (renderer.pageCount > 0) {
                        val safeIdx = pageIndex.coerceIn(0, renderer.pageCount - 1)
                        renderer.openPage(safeIdx).use { page ->
                            val scale = 2
                            val bmp = Bitmap.createBitmap(
                                (page.width * scale).coerceAtLeast(1),
                                (page.height * scale).coerceAtLeast(1),
                                Bitmap.Config.ARGB_8888
                            )
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            pageBitmap = bmp
                        }
                    }
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val bmp = pageBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "PDF Page ${pageIndex + 1}",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
            )
        } else {
            Text("Unable to render PDF preview on this device.", style = MaterialTheme.typography.bodySmall)
        }
        if (pageCount > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0) {
                    Text("Prev")
                }
                Text("Page ${pageIndex + 1} / $pageCount", style = MaterialTheme.typography.labelMedium)
                OutlinedButton(onClick = { if (pageIndex < pageCount - 1) pageIndex++ }, enabled = pageIndex < pageCount - 1) {
                    Text("Next")
                }
            }
        }
    }
}
