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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAuditLogEntry
import com.example.data.model.CrmFilterType
import com.example.data.model.ModerationMode
import com.example.data.model.StudentPreviewSnapshot
import com.example.data.model.UnifiedStudentCrmItem
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.VioletAi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminUsersCrmScreen(
    students: List<UnifiedStudentCrmItem>,
    auditLogs: List<AdminAuditLogEntry>,
    onSyncNow: () -> Unit,
    onSaveStudentAction: (UnifiedStudentCrmItem, String, String) -> Unit,
    onBulkModeration: (Set<String>, ModerationMode) -> Unit,
    buildPreviewSnapshot: (UnifiedStudentCrmItem) -> StudentPreviewSnapshot,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(CrmFilterType.ALL) }
    var bulkSelectMode by remember { mutableStateOf(false) }
    var selectedUserIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var expandedUserId by remember { mutableStateOf<String?>(null) }
    var auditExpanded by remember { mutableStateOf(false) }
    var previewSnapshot by remember { mutableStateOf<StudentPreviewSnapshot?>(null) }

    val onlineCount = remember(students) { students.count { it.presenceOnline } }
    val mutedCount = remember(students) {
        students.count {
            it.moderationMode == ModerationMode.MUTE_24H ||
                it.moderationMode == ModerationMode.PERM_MUTE ||
                it.moderationMode == ModerationMode.SHADOW_BAN
        }
    }
    val bannedCount = remember(students) { students.count { it.moderationMode == ModerationMode.BANNED } }
    val multiDeviceCount = remember(students) { students.count { it.activeDeviceCount > 1 } }

    val filteredStudents = remember(students, searchQuery, activeFilter) {
        val now = System.currentTimeMillis()
        val sevenDaysMs = 7L * 86_400_000L
        students.filter { s ->
            val matchesQuery = searchQuery.isBlank() ||
                s.fullName.contains(searchQuery, ignoreCase = true) ||
                s.username.contains(searchQuery, ignoreCase = true) ||
                s.mobileNumber.contains(searchQuery, ignoreCase = true) ||
                s.email.contains(searchQuery, ignoreCase = true) ||
                s.userId.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (activeFilter) {
                CrmFilterType.ALL -> true
                CrmFilterType.ONLINE_NOW -> s.presenceOnline
                CrmFilterType.MULTI_DEVICE -> s.activeDeviceCount > 1
                CrmFilterType.INACTIVE_7D -> (now - s.lastSeenAtMillis) >= sevenDaysMs
                CrmFilterType.TOP_RANKERS -> s.totalPoints >= 650L
                CrmFilterType.MUTED_SHADOW -> s.moderationMode == ModerationMode.MUTE_24H ||
                    s.moderationMode == ModerationMode.PERM_MUTE ||
                    s.moderationMode == ModerationMode.SHADOW_BAN
                CrmFilterType.LOCKED_BANNED -> s.moderationMode == ModerationMode.BANNED
            }
            matchesQuery && matchesFilter
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_users_crm_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Live Telemetry Strip + Sync Now
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CobaltAccent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Users & Codes CRM • Security Command",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyanSpark
                            )
                            Text(
                                "3-Table Deduplicated Directory (Supabase + D1)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onSyncNow,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CobaltAccent),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("crm_sync_now_btn")
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = "Sync CRM", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sync Now", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CrmKpiPill("Total", "${students.size}", CobaltAccent, Modifier.weight(1f))
                        CrmKpiPill("Online", "$onlineCount", EmeraldRank, Modifier.weight(1f))
                        CrmKpiPill("Muted", "$mutedCount", GoldShield, Modifier.weight(1f))
                        CrmKpiPill("Banned", "$bannedCount", DinuCrimson, Modifier.weight(1f))
                        CrmKpiPill("Multi-Dev", "$multiDeviceCount", VioletAi, Modifier.weight(1f))
                    }
                }
            }
        }

        // 2. Search + 7 Filter Chips + Bulk Multi-Select Switch
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    label = { Text("Search Name, @username, Mobile, Email, UID") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crm_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CrmFilterType.entries.forEach { filter ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(filter.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Bulk Multi-Select", style = MaterialTheme.typography.labelMedium)
                        Switch(
                            checked = bulkSelectMode,
                            onCheckedChange = {
                                bulkSelectMode = it
                                if (!it) selectedUserIds = emptySet()
                            }
                        )
                    }
                    if (bulkSelectMode) {
                        TextButton(onClick = {
                            selectedUserIds = if (selectedUserIds.size == filteredStudents.size) emptySet()
                            else filteredStudents.map { it.userId }.toSet()
                        }) {
                            Text(if (selectedUserIds.size == filteredStudents.size) "Deselect All" else "Select All (${filteredStudents.size})")
                        }
                    }
                }

                if (bulkSelectMode && selectedUserIds.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = VioletAi.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, VioletAi.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "${selectedUserIds.size} Students Selected • Bulk Action:",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = VioletAi
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ModerationMode.entries.forEach { mode ->
                                    Button(
                                        onClick = {
                                            onBulkModeration(selectedUserIds, mode)
                                            selectedUserIds = emptySet()
                                            bulkSelectMode = false
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = when (mode) {
                                                ModerationMode.ACTIVE -> EmeraldRank
                                                ModerationMode.BANNED -> DinuCrimson
                                                else -> GoldShield
                                            }
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Text(mode.label, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Student Directory Cards
        if (filteredStudents.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No students match your current filter. Tap Sync Now to pull latest Supabase & D1 student records.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filteredStudents, key = { it.userId }) { student ->
                val isExpanded = expandedUserId == student.userId
                val isChecked = selectedUserIds.contains(student.userId)
                StudentCrmCard(
                    student = student,
                    bulkSelectMode = bulkSelectMode,
                    isChecked = isChecked,
                    isExpanded = isExpanded,
                    onToggleCheck = {
                        selectedUserIds = if (isChecked) selectedUserIds - student.userId else selectedUserIds + student.userId
                    },
                    onToggleExpand = {
                        expandedUserId = if (isExpanded) null else student.userId
                    },
                    onSaveAction = onSaveStudentAction,
                    onOpenPreview = { previewSnapshot = buildPreviewSnapshot(student) },
                    onShareWhatsApp = { s, sec, secret ->
                        val credText = buildString {
                            append("🔐 DINU NEET 2027 Credentials\n")
                            append("Name: ${s.fullName}\n")
                            append("Username: @${s.username}\n")
                            append("Mobile: ${s.mobileNumber.ifBlank { "Not Set" }}\n")
                            append("Security Code: $sec\n")
                            append("Secret Code: $secret\n")
                            append("Keep private! App Lock & Study Vault ready.")
                        }
                        runCatching { clipboard.setText(AnnotatedString(credText)) }
                        val digits = s.mobileNumber.filter { it.isDigit() }
                        val normalizedMob = when {
                            digits.length == 10 -> "91$digits"
                            digits.length >= 11 -> digits
                            else -> ""
                        }
                        val url = if (normalizedMob.isNotBlank()) {
                            "https://wa.me/$normalizedMob?text=${Uri.encode(credText)}"
                        } else {
                            "https://wa.me/?text=${Uri.encode(credText)}"
                        }
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            onShowToast("📲 Opening WhatsApp for @${s.username} (also copied to Clipboard!)")
                        }.onFailure {
                            onShowToast("📋 WhatsApp not installed — Credentials copied cleanly to Clipboard!")
                        }
                    },
                    onCopyCredentials = { s, sec, secret ->
                        val payload = "${s.fullName} (@${s.username}) | Mob: ${s.mobileNumber} | Security: $sec | Secret: $secret"
                        runCatching {
                            clipboard.setText(AnnotatedString(payload))
                            onShowToast("📋 Copied credentials for @${s.username}")
                        }.onFailure {
                            onShowToast("Clipboard copy failed safely.")
                        }
                    }
                )
            }
        }

        // 4. Collapsible Admin Audit Ledger
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GoldShield.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { auditExpanded = !auditExpanded }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.History, contentDescription = "Audit Ledger", tint = GoldShield, modifier = Modifier.size(18.dp))
                            Text(
                                "Admin Audit Ledger (${auditLogs.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = GoldShield
                            )
                        }
                        Icon(
                            if (auditExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle Audit Ledger",
                            tint = GoldShield
                        )
                    }

                    if (auditExpanded) {
                        if (auditLogs.isEmpty()) {
                            Text(
                                "No admin CRM audit actions recorded yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val fmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.US) }
                            auditLogs.take(25).forEach { log ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "${log.action} • ${log.targetLabel}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = CyanSpark
                                            )
                                            Text(
                                                runCatching { fmt.format(Date(log.createdAtMillis)) }.getOrDefault(""),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            "${log.adminLabel}: ${log.details}",
                                            style = MaterialTheme.typography.bodySmall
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

    // Student Preview Modal
    previewSnapshot?.let { snap ->
        AlertDialog(
            onDismissRequest = { previewSnapshot = null },
            title = { Text("👁️ Student State Preview: @${snap.student.username}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = (if (snap.appLockActiveForStudent) DinuCrimson else EmeraldRank).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = if (snap.appLockActiveForStudent) "🔒 LOCKED FOR STUDENT" else "🔓 UNLOCKED FOR STUDENT",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (snap.appLockActiveForStudent) DinuCrimson else EmeraldRank
                            )
                            Text(snap.appLockReason, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text("Moderation: ${snap.student.moderationMode.label}", style = MaterialTheme.typography.labelMedium)
                    Text("Community Access: ${if (snap.communityAllowed) "Allowed" else "Restricted"}", style = MaterialTheme.typography.bodySmall)
                    Text("Floating AI: ${if (snap.floatingAiEnabled) "Enabled" else "Hidden"}", style = MaterialTheme.typography.bodySmall)
                    Text("Personal Vault: ${if (snap.vaultAccessAllowed) "Offline Ready" else "Blocked"}", style = MaterialTheme.typography.bodySmall)
                    Text("Global Modules: ${if (snap.modulesAccessAllowed) "Accessible" else "Gated"}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text("Live Feature Flags Seen By Student:", style = MaterialTheme.typography.labelSmall, color = GoldShield)
                    snap.activeFeatureFlagsSummary.forEach { line ->
                        Text("• $line", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { previewSnapshot = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun CrmKpiPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.13f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun StudentCrmCard(
    student: UnifiedStudentCrmItem,
    bulkSelectMode: Boolean,
    isChecked: Boolean,
    isExpanded: Boolean,
    onToggleCheck: () -> Unit,
    onToggleExpand: () -> Unit,
    onSaveAction: (UnifiedStudentCrmItem, String, String) -> Unit,
    onOpenPreview: () -> Unit,
    onShareWhatsApp: (UnifiedStudentCrmItem, String, String) -> Unit,
    onCopyCredentials: (UnifiedStudentCrmItem, String, String) -> Unit
) {
    var secCodeDraft by remember(student.userId, student.securityCode) { mutableStateOf(student.securityCode) }
    var secretCodeDraft by remember(student.userId, student.secretCode) { mutableStateOf(student.secretCode) }
    var customXpDraft by remember { mutableStateOf("250") }

    val modColor = when (student.moderationMode) {
        ModerationMode.ACTIVE -> EmeraldRank
        ModerationMode.BANNED -> DinuCrimson
        else -> GoldShield
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (student.moderationMode == ModerationMode.BANNED) DinuCrimson.copy(alpha = 0.55f)
                else if (student.activeDeviceCount > 1) VioletAi.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (bulkSelectMode) {
                    Checkbox(checked = isChecked, onCheckedChange = { onToggleCheck() })
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (student.presenceOnline) EmeraldRank else Color.Gray.copy(alpha = 0.5f))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${student.fullName} (@${student.username})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Mob: ${student.mobileNumber.ifBlank { "—" }} • ${student.streakDays}d 🔥 • ${student.accuracyPct}% • ${student.totalPoints} pts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onToggleExpand, modifier = Modifier.size(40.dp)) {
                    Icon(
                        if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = "Expand Student Dossier"
                    )
                }
            }

            // Status Badges Row
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(color = modColor.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                    Text(
                        student.moderationMode.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = modColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(color = GoldShield.copy(alpha = 0.14f), shape = RoundedCornerShape(50)) {
                    Text(
                        student.shieldTier,
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldShield,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (student.activeDeviceCount > 1) {
                    Surface(color = DinuCrimson.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                        Text(
                            "⚠️ ${student.activeDeviceCount} Devices",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DinuCrimson,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                student.dormantBadge?.let { badge ->
                    Surface(color = VioletAi.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                        Text(
                            badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = VioletAi,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Surface(color = CyanSpark.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
                    Text(
                        "src: ${student.registeredSource}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanSpark,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Quick Actions Row (WhatsApp + Copy + Preview)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { onShareWhatsApp(student, secCodeDraft, secretCodeDraft) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(Icons.Filled.Send, contentDescription = null, tint = EmeraldRank, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("WhatsApp Creds", style = MaterialTheme.typography.labelSmall, color = EmeraldRank)
                }
                OutlinedButton(
                    onClick = { onCopyCredentials(student, secCodeDraft, secretCodeDraft) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onOpenPreview,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = CyanSpark, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Preview State", style = MaterialTheme.typography.labelSmall, color = CyanSpark)
                }
            }

            // Expanded 360° Student Dossier
            if (isExpanded) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("📋 Student 360° Dossier", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = CyanSpark)
                        Text(
                            "MCQs Solved: ${student.totalMcqsSolved} • Avg Speed: ${student.avgSpeedSec}s/Q • Weakest: ${student.topWeakChapter}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Primary Device: ${student.primaryDeviceLabel} • Session v${student.sessionVersion} • Freezes Left: ${student.streakFreezesLeft}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Dual-Code Inspector / Editor
                        Text("🔑 Dual-Code Security Inspector", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = GoldShield)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = secCodeDraft,
                                onValueChange = { if (it.length <= 12) secCodeDraft = it },
                                label = { Text("Security Code") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = secretCodeDraft,
                                onValueChange = { if (it.length <= 12) secretCodeDraft = it },
                                label = { Text("Secret Code") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    secCodeDraft = (1000..9999).random().toString()
                                    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
                                    secretCodeDraft = (1..6).map { chars.random() }.joinToString("")
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Casino, contentDescription = "Randomize Codes", tint = GoldShield)
                            }
                        }
                        Button(
                            onClick = {
                                onSaveAction(
                                    student.copy(securityCode = secCodeDraft.trim(), secretCode = secretCodeDraft.trim()),
                                    "EDIT_DUAL_CODES",
                                    "Updated Security=$secCodeDraft, Secret=$secretCodeDraft"
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldShield, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth().height(42.dp)
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Dual Codes to Supabase + D1", fontWeight = FontWeight.Bold)
                        }

                        // Anti-Sharing Multi-Device Guard
                        Text("📱 Multi-Device Anti-Sharing Guard", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = VioletAi)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    onSaveAction(
                                        student.copy(activeDeviceCount = 1),
                                        "LOCK_PRIMARY_DEVICE",
                                        "Locked account strictly to ${student.primaryDeviceLabel}"
                                    )
                                },
                                modifier = Modifier.weight(1f).height(42.dp)
                            ) {
                                Icon(Icons.Filled.PhoneAndroid, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Lock Primary", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    onSaveAction(
                                        student.copy(activeDeviceCount = 1, sessionVersion = student.sessionVersion + 1),
                                        "KICK_OTHER_SESSIONS",
                                        "Incremented sessionVersion to v${student.sessionVersion + 1} to force-logout shared devices"
                                    )
                                },
                                modifier = Modifier.weight(1f).height(42.dp)
                            ) {
                                Icon(Icons.Filled.Devices, contentDescription = null, tint = DinuCrimson, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Kick Sessions", style = MaterialTheme.typography.labelSmall, color = DinuCrimson)
                            }
                        }

                        // Granular Moderation Chips
                        Text("🛡️ Account Moderation Control", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = DinuCrimson)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ModerationMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = student.moderationMode == mode,
                                    onClick = {
                                        val muteUntil = if (mode == ModerationMode.MUTE_24H) System.currentTimeMillis() + 86_400_000L else 0L
                                        onSaveAction(
                                            student.copy(moderationMode = mode, muteUntilMillis = muteUntil),
                                            "SET_MODERATION_${mode.name}",
                                            "Changed moderation to ${mode.label}"
                                        )
                                    },
                                    leadingIcon = if (mode == ModerationMode.BANNED) {
                                        { Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                    } else if (mode == ModerationMode.ACTIVE) {
                                        { Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                    } else null,
                                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        // Credits & Streak Freeze Booster
                        Text("⚡ Credits & Streak Freeze Booster", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = EmeraldRank)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onSaveAction(
                                        student.copy(totalPoints = student.totalPoints + 50L),
                                        "ADD_XP_50",
                                        "Awarded +50 XP Bonus"
                                    )
                                },
                                modifier = Modifier.height(38.dp)
                            ) { Text("+50 XP", style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(
                                onClick = {
                                    onSaveAction(
                                        student.copy(totalPoints = student.totalPoints + 100L),
                                        "ADD_XP_100",
                                        "Awarded +100 XP Bonus"
                                    )
                                },
                                modifier = Modifier.height(38.dp)
                            ) { Text("+100 XP", style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(
                                onClick = {
                                    onSaveAction(
                                        student.copy(streakFreezesLeft = student.streakFreezesLeft + 1),
                                        "GRANT_STREAK_FREEZE",
                                        "Granted +1 Streak Freeze Card"
                                    )
                                },
                                modifier = Modifier.height(38.dp)
                            ) {
                                Icon(Icons.Filled.AcUnit, contentDescription = null, tint = CyanSpark, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+1 Freeze", style = MaterialTheme.typography.labelSmall, color = CyanSpark)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = customXpDraft,
                                onValueChange = { customXpDraft = it.filter { ch -> ch.isDigit() }.take(5) },
                                label = { Text("Custom XP") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val delta = customXpDraft.toLongOrNull()?.coerceIn(1L, 10_000L) ?: 100L
                                    onSaveAction(
                                        student.copy(totalPoints = student.totalPoints + delta),
                                        "GRANT_CUSTOM_XP",
                                        "Awarded +$delta XP"
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Grant XP")
                            }
                        }
                    }
                }
            }
        }
    }
}
