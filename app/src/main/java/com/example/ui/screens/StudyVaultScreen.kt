package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.StudyVaultFolderEntity
import com.example.data.local.StudyVaultLinkEntity
import com.example.ui.components.UniversalVaultButton
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.VioletAi

@Composable
fun StudyVaultScreen(
    isAdmin: Boolean,
    folders: List<StudyVaultFolderEntity>,
    links: List<StudyVaultLinkEntity>,
    privateVaultRefs: Set<String>,
    onNavigateHome: () -> Unit,
    onCreateFolder: (name: String, description: String, parentFolderId: String?, subjectTag: String) -> Unit,
    onUpdateFolder: (folder: StudyVaultFolderEntity, newName: String, newDesc: String, newTag: String) -> Unit,
    onTogglePinFolder: (folder: StudyVaultFolderEntity) -> Unit,
    onDeleteFolder: (folderId: String) -> Unit,
    onAddLink: (folderId: String, title: String, url: String, subjectTag: String) -> Unit,
    onUpdateLink: (link: StudyVaultLinkEntity, newTitle: String, newUrl: String) -> Unit,
    onDeleteLink: (linkId: String) -> Unit,
    onSaveLinkToPersonalVault: (link: StudyVaultLinkEntity, folderName: String) -> Unit,
    onShowToast: (String) -> Unit,
    isEmbedded: Boolean = false
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf("All") }

    // Admin Folder Creation Inputs
    var newFolderName by remember { mutableStateOf("") }
    var newFolderDesc by remember { mutableStateOf("") }
    var newFolderTag by remember { mutableStateOf("Modules") }

    // Admin Link Creation Inputs
    var newLinkTitle by remember { mutableStateOf("") }
    var newLinkUrl by remember { mutableStateOf("") }
    var newLinkTag by remember { mutableStateOf("Physics") }

    // Edit Dialogs
    var editingFolder by remember { mutableStateOf<StudyVaultFolderEntity?>(null) }
    var editFolderName by remember { mutableStateOf("") }
    var editFolderDesc by remember { mutableStateOf("") }
    var editFolderTag by remember { mutableStateOf("Modules") }

    var editingLink by remember { mutableStateOf<StudyVaultLinkEntity?>(null) }
    var editLinkTitle by remember { mutableStateOf("") }
    var editLinkUrl by remember { mutableStateOf("") }

    val activeFolder = remember(folders, selectedFolderId) {
        folders.firstOrNull { it.id == selectedFolderId }
    }

    val filterTags = remember { listOf("All", "Physics", "Chemistry", "Biology", "Modules", "Notes") }

    val linksByFolder = remember(links) {
        links.groupBy { it.folderId }
    }

    val visibleFolders = remember(folders, linksByFolder, selectedFolderId, searchQuery, selectedTag) {
        folders
            .filter { it.parentFolderId == selectedFolderId }
            .filter { folder ->
                val folderLinks = linksByFolder[folder.id].orEmpty()
                val tagMatch = selectedTag == "All" ||
                    folder.subjectTag.equals(selectedTag, ignoreCase = true) ||
                    folder.name.contains(selectedTag, ignoreCase = true) ||
                    folderLinks.any { it.subjectTag.equals(selectedTag, ignoreCase = true) || it.title.contains(selectedTag, ignoreCase = true) }
                val q = searchQuery.trim()
                val queryMatch = q.isBlank() ||
                    folder.name.contains(q, ignoreCase = true) ||
                    folder.description.contains(q, ignoreCase = true) ||
                    folderLinks.any { it.title.contains(q, ignoreCase = true) }
                tagMatch && queryMatch
            }
            .sortedWith(compareByDescending<StudyVaultFolderEntity> { it.isPinned }.thenBy { it.createdAtMillis })
    }

    val activeFolderLinks = remember(links, selectedFolderId, searchQuery, selectedTag) {
        if (selectedFolderId == null) {
            if (searchQuery.isBlank()) emptyList()
            else links.filter { link ->
                val q = searchQuery.trim()
                val tagOk = selectedTag == "All" || link.subjectTag.equals(selectedTag, ignoreCase = true) || link.title.contains(selectedTag, ignoreCase = true)
                tagOk && (link.title.contains(q, ignoreCase = true) || link.url.contains(q, ignoreCase = true))
            }
        } else {
            links
                .filter { it.folderId == selectedFolderId }
                .filter { link ->
                    val q = searchQuery.trim()
                    val tagOk = selectedTag == "All" || link.subjectTag.equals(selectedTag, ignoreCase = true) || link.title.contains(selectedTag, ignoreCase = true)
                    val queryOk = q.isBlank() || link.title.contains(q, ignoreCase = true) || link.url.contains(q, ignoreCase = true)
                    tagOk && queryOk
                }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Top Breadcrumb / Back Navigation Bar
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CobaltAccent.copy(alpha = 0.12f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CobaltAccent.copy(alpha = 0.38f), RoundedCornerShape(18.dp))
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
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isEmbedded) {
                                OutlinedButton(
                                    onClick = onNavigateHome,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp).testTag("study_vault_back_home")
                                ) {
                                    Icon(Icons.Filled.Home, contentDescription = "Home", modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("← Home", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (selectedFolderId != null) {
                                OutlinedButton(
                                    onClick = {
                                        selectedFolderId = activeFolder?.parentFolderId
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp).testTag("study_vault_back_all_folders")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "All Folders", modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("← All Folders", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isAdmin) GoldShield.copy(alpha = 0.18f) else EmeraldRank.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (isAdmin) "👑 Admin Global Sync" else "📚 Global Study Vault",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isAdmin) GoldShield else EmeraldRank,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = if (activeFolder != null) "📁 ${activeFolder.name}" else "Study Vault — Folders & Links",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    Text(
                        text = if (activeFolder != null) {
                            activeFolder.description.ifBlank { "Global Admin-Curated Study Links • Tap any title to open directly" }
                        } else {
                            "Global Admin-Curated Resource Library (Allen Modules, PW Notes, NCERT Flowcharts & PDFs) • Cached Offline"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Fast Global Search Bar & Subject/Tag Filter Pills
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    label = { Text("Search folders or link titles (e.g., Allen, Physics, Formula)...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("study_vault_search_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    filterTags.forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = tag },
                            label = { Text(tag) }
                        )
                    }
                }
            }
        }

        // 3. Admin-Only Folder Creation Card (+ नया फ़ोल्डर जोड़ें (Admin))
        if (isAdmin) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = GoldShield.copy(alpha = 0.10f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GoldShield.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.CreateNewFolder, contentDescription = null, tint = GoldShield, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (activeFolder == null) "+ नया फ़ोल्डर जोड़ें (Admin)" else "+ '${activeFolder.name}' में सब-फ़ोल्डर जोड़ें (Admin)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = GoldShield
                            )
                        }
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            label = { Text("फ़ोल्डर का नाम (e.g., Allen Modules, PW Notes, Flow Chart)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_new_folder_name_input")
                        )
                        OutlinedTextField(
                            value = newFolderDesc,
                            onValueChange = { newFolderDesc = it },
                            label = { Text("संक्षिप्त विवरण (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Tag:", style = MaterialTheme.typography.labelSmall)
                            listOf("Modules", "Notes", "Physics", "Chemistry", "Biology", "All").forEach { tag ->
                                FilterChip(
                                    selected = newFolderTag == tag,
                                    onClick = { newFolderTag = tag },
                                    label = { Text(tag) }
                                )
                            }
                        }
                        Button(
                            onClick = {
                                onCreateFolder(newFolderName, newFolderDesc, selectedFolderId, newFolderTag)
                                if (newFolderName.isNotBlank()) {
                                    newFolderName = ""
                                    newFolderDesc = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldShield, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("admin_create_folder_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("+ फ़ोल्डर बनाएँ", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 4. Admin-Only Link Creation Inside Any Folder (+ इस फ़ोल्डर में नया लिंक जोड़ें (Admin))
        if (isAdmin && activeFolder != null) {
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Link, contentDescription = null, tint = VioletAi, modifier = Modifier.size(18.dp))
                            Text(
                                text = "+ इस फ़ोल्डर में नया लिंक जोड़ें (Admin)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = VioletAi
                            )
                        }
                        OutlinedTextField(
                            value = newLinkTitle,
                            onValueChange = { newLinkTitle = it },
                            label = { Text("URL का नाम (e.g., Physics, Chemistry, Biology, Formula Sheet PDF)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_new_link_title_input")
                        )
                        OutlinedTextField(
                            value = newLinkUrl,
                            onValueChange = { newLinkUrl = it },
                            label = { Text("https://... (Drive / NCERT / Telegram / PDF Link)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_new_link_url_input")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Subject Tag:", style = MaterialTheme.typography.labelSmall)
                            listOf("Physics", "Chemistry", "Biology", "Modules", "Notes", "All").forEach { tag ->
                                FilterChip(
                                    selected = newLinkTag == tag,
                                    onClick = { newLinkTag = tag },
                                    label = { Text(tag) }
                                )
                            }
                        }
                        Button(
                            onClick = {
                                onAddLink(activeFolder.id, newLinkTitle, newLinkUrl, newLinkTag)
                                if (newLinkTitle.isNotBlank() && newLinkUrl.isNotBlank()) {
                                    newLinkTitle = ""
                                    newLinkUrl = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("admin_add_link_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("+ लिंक जोड़ें", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 5. Folders List (Root or Sub-Folders)
        if (visibleFolders.isNotEmpty()) {
            item {
                Text(
                    text = if (activeFolder == null) "📂 Study Vault Folders (${visibleFolders.size})" else "📂 Sub-Folders (${visibleFolders.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            items(visibleFolders, key = { it.id }) { folder ->
                val folderLinksCount = linksByFolder[folder.id]?.size ?: 0
                val subFoldersCount = folders.count { it.parentFolderId == folder.id }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (folder.isPinned) GoldShield.copy(alpha = 0.6f) else CobaltAccent.copy(alpha = 0.35f),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable { selectedFolderId = folder.id }
                        .testTag("study_vault_folder_${folder.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(
                                            if (folder.isPinned) GoldShield.copy(alpha = 0.18f) else CobaltAccent.copy(alpha = 0.16f),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Folder,
                                        contentDescription = null,
                                        tint = if (folder.isPinned) GoldShield else CobaltAccent
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = folder.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (folder.isPinned) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = GoldShield.copy(alpha = 0.2f)
                                            ) {
                                                Text(
                                                    "📌 PINNED",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = GoldShield,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    val subMeta = if (subFoldersCount > 0) " • $subFoldersCount Sub-folders" else ""
                                    Text(
                                        text = "${folder.name} • $folderLinksCount Links$subMeta • ${folder.subjectTag}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldRank
                                    )
                                    if (folder.description.isNotBlank()) {
                                        Text(
                                            text = folder.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (isAdmin) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onTogglePinFolder(folder) }) {
                                        Icon(
                                            imageVector = Icons.Filled.PushPin,
                                            contentDescription = "Pin folder",
                                            tint = if (folder.isPinned) GoldShield else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = {
                                        editingFolder = folder
                                        editFolderName = folder.name
                                        editFolderDesc = folder.description
                                        editFolderTag = folder.subjectTag
                                    }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Rename folder", tint = CobaltAccent)
                                    }
                                    IconButton(onClick = { onDeleteFolder(folder.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete folder", tint = DinuCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Named Text Links Inside Folder (or Global Search Matches)
        if (activeFolder != null || activeFolderLinks.isNotEmpty()) {
            item {
                Text(
                    text = if (activeFolder != null) {
                        "🔗 ${activeFolder.name} — Clean Text Links (${activeFolderLinks.size})"
                    } else {
                        "🔗 Matching Links (${activeFolderLinks.size})"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            if (activeFolderLinks.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isAdmin) {
                                "इस फ़ोल्डर में अभी कोई लिंक नहीं है। ऊपर '+ इस फ़ोल्डर में नया लिंक जोड़ें (Admin)' से लिंक जोड़ें।"
                            } else {
                                "इस फ़ोल्डर में अभी कोई लिंक उपलब्ध नहीं है।"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(activeFolderLinks, key = { it.id }) { link ->
                    val parentFolderName = folders.firstOrNull { it.id == link.folderId }?.name ?: "Study Vault"
                    val vaultRefId = "study_vault_link_${link.id}"
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, EmeraldRank.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Sleek Clickable Text-Link Row (Shows ONLY clean link title + external link icon, hiding ugly raw URLs)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
                                        }.onFailure {
                                            onShowToast("Could not open link: ${link.url}")
                                        }
                                    }
                                    .testTag("study_vault_link_${link.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(EmeraldRank.copy(alpha = 0.16f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = "Open link",
                                            tint = EmeraldRank,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = link.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = CobaltAccent
                                        )
                                        Text(
                                            text = "$parentFolderName • ${link.subjectTag} • Tap to open",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open in Browser",
                                    tint = CobaltAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Quick Action Bar: Copy Link + Save to Personal Vault + Admin Edit/Delete
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(link.url))
                                        onShowToast("🔗 Copied '${link.title}' link to clipboard!")
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy Link", style = MaterialTheme.typography.labelSmall)
                                }

                                UniversalVaultButton(
                                    isInVault = privateVaultRefs.contains(vaultRefId),
                                    onClick = { onSaveLinkToPersonalVault(link, parentFolderName) }
                                )

                                if (isAdmin) {
                                    OutlinedButton(
                                        onClick = {
                                            editingLink = link
                                            editLinkTitle = link.title
                                            editLinkUrl = link.url
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = null, tint = CobaltAccent, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit", style = MaterialTheme.typography.labelSmall, color = CobaltAccent)
                                    }
                                    OutlinedButton(
                                        onClick = { onDeleteLink(link.id) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = null, tint = DinuCrimson, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("🗑️", style = MaterialTheme.typography.labelSmall, color = DinuCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Rename / Edit Folder Modal (Admin)
    if (editingFolder != null) {
        val target = editingFolder!!
        AlertDialog(
            onDismissRequest = { editingFolder = null },
            title = { Text("✏️ फ़ोल्डर संपादित करें") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editFolderName,
                        onValueChange = { editFolderName = it },
                        label = { Text("फ़ोल्डर का नाम") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editFolderDesc,
                        onValueChange = { editFolderDesc = it },
                        label = { Text("संक्षिप्त विवरण") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editFolderTag,
                        onValueChange = { editFolderTag = it },
                        label = { Text("Subject / Tag (Physics, Chemistry, Biology, Modules, Notes)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateFolder(target, editFolderName, editFolderDesc, editFolderTag)
                    editingFolder = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingFolder = null }) { Text("Cancel") }
            }
        )
    }

    // Edit Link Modal (Admin)
    if (editingLink != null) {
        val target = editingLink!!
        AlertDialog(
            onDismissRequest = { editingLink = null },
            title = { Text("✏️ लिंक संपादित करें") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editLinkTitle,
                        onValueChange = { editLinkTitle = it },
                        label = { Text("URL का नाम") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editLinkUrl,
                        onValueChange = { editLinkUrl = it },
                        label = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateLink(target, editLinkTitle, editLinkUrl)
                    editingLink = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingLink = null }) { Text("Cancel") }
            }
        )
    }
}
