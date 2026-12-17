package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sync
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppConfig
import com.example.data.model.BannerPriority
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.LiveBannerConfig
import com.example.data.model.SmartAccessKey
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.VioletAi

@Composable
fun AdminLockKillSwitchScreen(
    appConfig: AppConfig?,
    smartAccessKeys: List<SmartAccessKey>,
    featureFlags: FeatureFlagsConfig,
    liveBanner: LiveBannerConfig,
    onDeployLiveLock: (
        lockMode: String,
        scheduledEnabled: Boolean,
        lockStartMillis: Long,
        lockEndMillis: Long,
        headline: String,
        message: String,
        whatsappAdmin: String,
        whatsappChannel: String
    ) -> Unit,
    onCreateSmartAccessKey: (rawKey: String, isLimitedUse: Boolean, maxUses: Int, expiryHours: Int) -> Unit,
    onRevokeSmartAccessKey: (String) -> Unit,
    onDeployFlagsAndBanner: (FeatureFlagsConfig, LiveBannerConfig) -> Unit,
    onForceClientSync: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current

    // Section 1: Real-Time App Lock + Schedule State
    var lockMode by remember(appConfig) { mutableStateOf(appConfig?.lockMode ?: "NONE") }
    var scheduledLockEnabled by remember(appConfig) { mutableStateOf(appConfig?.scheduledLockEnabled ?: false) }
    var scheduleDurationHours by remember { mutableIntStateOf(2) }
    var lockStartMillis by remember(appConfig) { mutableLongStateOf(appConfig?.lockStartEpochMillis ?: System.currentTimeMillis()) }
    var lockEndMillis by remember(appConfig) {
        mutableLongStateOf(appConfig?.lockEndEpochMillis?.takeIf { it > 0L } ?: (System.currentTimeMillis() + 7_200_000L))
    }
    var lockHeadline by remember(appConfig) { mutableStateOf(appConfig?.lockHeadline ?: "DINU NEET 2027 • Access Lock") }
    var lockMessage by remember(appConfig) {
        mutableStateOf(appConfig?.lockMessage ?: "Admin has activated Smart Access Key lock. Enter your 5–11 char key to unlock.")
    }
    var whatsappAdmin by remember(appConfig) { mutableStateOf(appConfig?.whatsappAdminNumber ?: "") }
    var whatsappChannel by remember(appConfig) { mutableStateOf(appConfig?.whatsappChannelUrl ?: "https://whatsapp.com/channel/") }

    // Section 2: Smart Access Key Factory State
    var keyDraft by remember { mutableStateOf("DINU27PRO") }
    var isLimitedUse by remember { mutableStateOf(true) }
    var maxUsesInput by remember { mutableStateOf("4") }
    var expiryHours by remember { mutableIntStateOf(24) }

    // Section 3: Feature Kill-Switches State
    var draftFlags by remember(featureFlags) { mutableStateOf(featureFlags) }

    // Section 4: Live Broadcast Banner State
    var draftBanner by remember(liveBanner) { mutableStateOf(liveBanner) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_lock_kill_switch_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // SECTION 1: Real-Time App Lock & Scheduled Lock Window
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, DinuCrimson.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = DinuCrimson)
                            Column {
                                Text("1. Real-Time App Lock & Scheduled Auto-Lock", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = DinuCrimson)
                                Text("Students stay locked until Smart Key or schedule expiry (API keys live in Cloud & API Hub)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("NONE", "ALL", "NEW_ONLY", "OLD_ONLY").forEach { mode ->
                                FilterChip(
                                    selected = lockMode == mode,
                                    onClick = { lockMode = mode },
                                    label = { Text(mode) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Schedule, contentDescription = null, tint = GoldShield, modifier = Modifier.size(18.dp))
                                Text("Scheduled Auto-Unlock Window", style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(checked = scheduledLockEnabled, onCheckedChange = { scheduledLockEnabled = it })
                        }

                        if (scheduledLockEnabled) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(1, 2, 6, 12, 24).forEach { hrs ->
                                    FilterChip(
                                        selected = scheduleDurationHours == hrs,
                                        onClick = {
                                            scheduleDurationHours = hrs
                                            val now = System.currentTimeMillis()
                                            lockStartMillis = now
                                            lockEndMillis = now + hrs * 3_600_000L
                                        },
                                        label = { Text("Now → +${hrs}h") }
                                    )
                                }
                            }
                            Text(
                                "Auto-unlocks after ${scheduleDurationHours}h window closes.",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldShield
                            )
                        }

                        OutlinedTextField(
                            value = lockHeadline,
                            onValueChange = { lockHeadline = it },
                            label = { Text("Lock Overlay Headline") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = lockMessage,
                            onValueChange = { lockMessage = it },
                            label = { Text("Student Lock Message") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = whatsappAdmin,
                                onValueChange = { whatsappAdmin = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15) },
                                label = { Text("Admin WhatsApp (+91...)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = whatsappChannel,
                                onValueChange = { whatsappChannel = it },
                                label = { Text("Channel URL") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Button(
                            onClick = {
                                onDeployLiveLock(
                                    lockMode,
                                    scheduledLockEnabled,
                                    lockStartMillis,
                                    lockEndMillis,
                                    lockHeadline,
                                    lockMessage,
                                    whatsappAdmin,
                                    whatsappChannel
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DinuCrimson),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("card3_deploy_lock_btn")
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Deploy Lock & Schedule Live", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // SECTION 2: Smart Access Key Factory
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GoldShield.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Key, contentDescription = null, tint = GoldShield)
                            Column {
                                Text("2. Smart Access Key Factory (5–11 Chars)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = GoldShield)
                                Text("Limited-use keys atomically burn & auto-delete on Supabase + D1 when uses hit 0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = keyDraft,
                                onValueChange = { if (it.length <= 11) keyDraft = it.uppercase() },
                                label = { Text("Smart Key (5–11 chars)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val pool = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
                                    keyDraft = "DN" + (1..6).map { pool.random() }.joinToString("")
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Casino, contentDescription = "Generate Random Key", tint = GoldShield)
                            }
                            IconButton(
                                onClick = {
                                    runCatching {
                                        clipboard.setText(AnnotatedString(keyDraft))
                                        onShowToast("📋 Copied key '$keyDraft'")
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Key", tint = CyanSpark)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !isLimitedUse,
                                onClick = { isLimitedUse = false },
                                label = { Text("Unlimited Uses") }
                            )
                            FilterChip(
                                selected = isLimitedUse,
                                onClick = { isLimitedUse = true },
                                label = { Text("Auto-Expiring Limited Uses") }
                            )
                        }

                        if (isLimitedUse) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(1, 2, 4, 6, 10).forEach { preset ->
                                    FilterChip(
                                        selected = maxUsesInput == preset.toString(),
                                        onClick = { maxUsesInput = preset.toString() },
                                        label = { Text("$preset uses") }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = maxUsesInput,
                                onValueChange = { maxUsesInput = it.filter { ch -> ch.isDigit() }.take(4) },
                                label = { Text("Custom Max Uses") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(6 to "6h", 24 to "24h", 72 to "72h", 168 to "7d", 0 to "Never").forEach { (hrs, lbl) ->
                                FilterChip(
                                    selected = expiryHours == hrs,
                                    onClick = { expiryHours = hrs },
                                    label = { Text("Exp: $lbl") }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val maxU = maxUsesInput.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                onCreateSmartAccessKey(keyDraft, isLimitedUse, maxU, expiryHours)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldShield, contentColor = Color.Black),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("card3_create_key_btn")
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate & Activate Key", fontWeight = FontWeight.Bold)
                        }

                        if (smartAccessKeys.isNotEmpty()) {
                            Text("Live Smart Keys Ledger (${smartAccessKeys.size})", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = CyanSpark)
                            smartAccessKeys.forEach { k ->
                                val expLabel = if (k.expiresAtMillis <= 0L) "No Expiry"
                                else {
                                    val hrsLeft = ((k.expiresAtMillis - System.currentTimeMillis()) / 3_600_000L).coerceAtLeast(0L)
                                    "${hrsLeft}h left"
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(k.accessKey, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = GoldShield)
                                            Text(
                                                "${if (k.keyType == "LIMITED_USE") "${k.usesRemaining}/${k.maxUses} uses" else "Unlimited"} • $expLabel",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = {
                                            runCatching {
                                                clipboard.setText(AnnotatedString(k.accessKey))
                                                onShowToast("Copied ${k.accessKey}")
                                            }
                                        }) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", tint = CyanSpark, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onRevokeSmartAccessKey(k.id) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Revoke", tint = DinuCrimson, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 3: 7 Granular Live Feature Kill-Switches
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, VioletAi.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = VioletAi)
                            Column {
                                Text("3. 7 Granular Live Feature Kill-Switches", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = VioletAi)
                                Text("Toggle any module globally in real time (v${draftFlags.configVersion})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        KillSwitchRow("1. Floating DINU AI Button", draftFlags.floatingDinuAiEnabled) {
                            draftFlags = draftFlags.copy(floatingDinuAiEnabled = it)
                        }
                        KillSwitchRow("2. Community Chat", draftFlags.communityChatEnabled) {
                            draftFlags = draftFlags.copy(communityChatEnabled = it)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Community Daily Credit Cap", style = MaterialTheme.typography.bodySmall, color = CyanSpark)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        draftFlags = draftFlags.copy(communityMinCreditsRequired = (draftFlags.communityMinCreditsRequired - 5).coerceAtLeast(0))
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.height(34.dp)
                                ) { Text("-5") }
                                Text("${draftFlags.communityMinCreditsRequired} Cr", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                OutlinedButton(
                                    onClick = {
                                        draftFlags = draftFlags.copy(communityMinCreditsRequired = (draftFlags.communityMinCreditsRequired + 5).coerceAtMost(35))
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.height(34.dp)
                                ) { Text("+5") }
                            }
                        }
                        KillSwitchRow("3. 1-on-1 Secret Chat & Pods", draftFlags.secretChatEnabled) {
                            draftFlags = draftFlags.copy(secretChatEnabled = it)
                        }
                        KillSwitchRow("4. Interactive 3D & Labs", draftFlags.threeDLabsEnabled) {
                            draftFlags = draftFlags.copy(threeDLabsEnabled = it)
                        }
                        KillSwitchRow("5. Arena Leaderboards & 1v1 Duels", draftFlags.arenaEnabled) {
                            draftFlags = draftFlags.copy(arenaEnabled = it)
                        }
                        KillSwitchRow("6. Strict Anti-Cheat Exam Lockdown", draftFlags.examLockdownEnabled) {
                            draftFlags = draftFlags.copy(examLockdownEnabled = it)
                        }
                        KillSwitchRow("7. Emergency Read-Only Vault Mode", draftFlags.emergencyReadOnlyVaultMode) {
                            draftFlags = draftFlags.copy(emergencyReadOnlyVaultMode = it)
                        }
                    }
                }
            }

            // SECTION 4: Live Broadcast Banner
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CyanSpark.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Campaign, contentDescription = null, tint = CyanSpark)
                                Text("4. Live Global Broadcast Banner", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = CyanSpark)
                            }
                            Switch(
                                checked = draftBanner.showBanner,
                                onCheckedChange = { draftBanner = draftBanner.copy(showBanner = it) }
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BannerPriority.entries.forEach { p ->
                                FilterChip(
                                    selected = draftBanner.priority == p,
                                    onClick = { draftBanner = draftBanner.copy(priority = p) },
                                    label = { Text(p.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = draftBanner.text,
                            onValueChange = { draftBanner = draftBanner.copy(text = it) },
                            label = { Text("Banner Text (Shown live under top command bar)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Sticky Bottom Action Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onForceClientSync,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("card3_force_sync_btn")
                ) {
                    Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Force Client Sync", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = { onDeployFlagsAndBanner(draftFlags, draftBanner) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("card3_deploy_flags_banner_btn")
                ) {
                    Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Deploy Live Config", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun KillSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
