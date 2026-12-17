package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppConfig
import com.example.data.model.FeatureFlagsConfig
import java.util.UUID

@Composable
fun AdminKillSwitchScreen(
    initialFlags: FeatureFlagsConfig,
    appConfig: AppConfig?,
    liveOnlineStudentsCount: Int,
    onBack: () -> Unit,
    onOpenCloudApiSettings: () -> Unit,
    onSaveFeatureFlags: (FeatureFlagsConfig) -> Unit,
    onPushLiveBanner: (String) -> Unit,
    onSaveAppLockConfig: (
        lockMode: String,
        accessKey: String,
        expiryHours: Int,
        announcement: String,
        keyType: String,
        usesRemaining: Long
    ) -> Unit
) {
    var floatingAi by remember(initialFlags.floatingDinuAiEnabled) {
        mutableStateOf(initialFlags.floatingDinuAiEnabled)
    }
    var communityChat by remember(initialFlags.communityChatEnabled) {
        mutableStateOf(initialFlags.communityChatEnabled)
    }
    var interactive3D by remember(initialFlags.interactive3DLabEnabled) {
        mutableStateOf(initialFlags.interactive3DLabEnabled)
    }
    var sundayMegaCbt by remember(initialFlags.sundayMegaCbtModeEnabled) {
        mutableStateOf(initialFlags.sundayMegaCbtModeEnabled)
    }
    var emergencyLock by remember(initialFlags.emergencyMaintenanceLockEnabled) {
        mutableStateOf(initialFlags.emergencyMaintenanceLockEnabled)
    }
    var bannerText by remember(initialFlags.liveBannerMessage, appConfig?.announcement) {
        mutableStateOf(
            appConfig?.announcement?.takeIf { it.isNotBlank() }
                ?: initialFlags.liveBannerMessage.ifBlank { "Sunday Mega CBT starts at 2:00 PM IST!" }
        )
    }

    var showAccessKeyDrawer by remember { mutableStateOf(false) }
    var lockMode by remember(appConfig?.lockMode) { mutableStateOf(appConfig?.lockMode ?: "NONE") }
    var accessKeyText by remember(appConfig?.activeAccessKey) {
        mutableStateOf(appConfig?.activeAccessKey?.ifBlank { "DINU@2027" } ?: "DINU@2027")
    }
    var expiryHoursText by remember { mutableStateOf("24") }

    fun pushCurrentFlags(
        nextFloating: Boolean = floatingAi,
        nextCommunity: Boolean = communityChat,
        next3D: Boolean = interactive3D,
        nextCbt: Boolean = sundayMegaCbt,
        nextEmergency: Boolean = emergencyLock
    ) {
        onSaveFeatureFlags(
            FeatureFlagsConfig(
                floatingDinuAiEnabled = nextFloating,
                communityChatEnabled = nextCommunity,
                interactive3DLabEnabled = next3D,
                sundayMegaCbtModeEnabled = nextCbt,
                emergencyMaintenanceLockEnabled = nextEmergency,
                liveBannerMessage = bannerText
            )
        )
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color(0xFF7C3AED),
        unfocusedBorderColor = Color(0xFF1E293B),
        focusedContainerColor = Color(0xFF0A0F1D),
        unfocusedContainerColor = Color(0xFF0A0F1D),
        focusedTextColor = Color(0xFFF8FAFC),
        unfocusedTextColor = Color(0xFFE2E8F0)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF070B14), Color(0xFF0B1120), Color(0xFF070B14))
                )
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Action Bar: Back + Settings • API & Cloud
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF131B2E),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                modifier = Modifier.clickable { onBack() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Admin Command Center",
                        tint = Color(0xFFCBD5E1),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Hub",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            GlowingSettingsApiCloudPill(onClick = onOpenCloudApiSettings)
        }

        // Screen Title & Subtitle
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Live Kill-Switch & Feature Flags",
                color = Color(0xFFF8FAFC),
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Instant Remote Control • Zero App Update",
                color = Color(0xFF94A3B8),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // Card 1: Global Feature Toggles
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF111827),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Global Feature Toggles",
                    color = Color(0xFFF8FAFC),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                FeatureFlagToggleRow(
                    label = "Floating DINU AI ✨",
                    checked = floatingAi,
                    onCheckedChange = {
                        floatingAi = it
                        pushCurrentFlags(nextFloating = it)
                    }
                )

                FeatureFlagToggleRow(
                    label = "Community Chat (35 Credits)",
                    checked = communityChat,
                    onCheckedChange = {
                        communityChat = it
                        pushCurrentFlags(nextCommunity = it)
                    }
                )

                FeatureFlagToggleRow(
                    label = "Interactive 3D Lab",
                    checked = interactive3D,
                    onCheckedChange = {
                        interactive3D = it
                        pushCurrentFlags(next3D = it)
                    }
                )

                FeatureFlagToggleRow(
                    label = "Sunday Mega CBT Mode",
                    checked = sundayMegaCbt,
                    onCheckedChange = {
                        sundayMegaCbt = it
                        pushCurrentFlags(nextCbt = it)
                    }
                )

                FeatureFlagToggleRow(
                    label = "Emergency Maintenance Lock",
                    checked = emergencyLock,
                    isDanger = true,
                    onCheckedChange = {
                        emergencyLock = it
                        pushCurrentFlags(nextEmergency = it)
                    }
                )
            }
        }

        // Card 2: Instant Live Banner Broadcast
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF111827),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Instant Live Banner Broadcast",
                    color = Color(0xFFF8FAFC),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = bannerText,
                    onValueChange = { bannerText = it },
                    singleLine = true,
                    colors = textFieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onPushLiveBanner(bannerText) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(
                        text = "Push to All Students",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Card 3: App Control & Live Stats (Exact match to screenshot 7)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF111827),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "App Control & Live Stats",
                        color = Color(0xFFF8FAFC),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF062E24),
                        border = BorderStroke(1.dp, Color(0xFF10B981))
                    ) {
                        Text(
                            text = "3 Active",
                            color = Color(0xFF34D399),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Left Sub-Card: Live Active Students: 348 Online
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0A0F1D),
                        border = BorderStroke(1.dp, Color(0xFF1E293B)),
                        modifier = Modifier
                            .weight(1f)
                            .height(104.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Live Active Students:",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "$liveOnlineStudentsCount Online",
                                    color = Color(0xFF34D399),
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(Color(0xFF10B981), CircleShape)
                                )
                            }
                        }
                    }

                    // Right Sub-Card: Cloud & API Keys Settings (Glowing Purple Border)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF171332),
                        border = BorderStroke(1.5.dp, Color(0xFF8B5CF6)),
                        modifier = Modifier
                            .weight(1f)
                            .height(104.dp)
                            .clickable { onOpenCloudApiSettings() }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF282054),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.CloudQueue,
                                        contentDescription = "Cloud & API Keys Settings",
                                        tint = Color(0xFF34D399),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Cloud & API Keys Settings",
                                color = Color(0xFFF8FAFC),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }

        // Card 4: Expandable Smart Access Key & Gate Lock Configurator
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF111827),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAccessKeyDrawer = !showAccessKeyDrawer },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = "Access Key Generator",
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Smart Access Key & Gate Lock (${accessKeyText.ifBlank { "DINU@2027" }})",
                            color = Color(0xFFF8FAFC),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (showAccessKeyDrawer) "Hide ▲" else "Configure ▼",
                        color = Color(0xFFA78BFA),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (showAccessKeyDrawer) {
                    val modes = listOf("NONE", "NEW_ONLY", "OLD_ONLY", "ALL")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        modes.forEach { mode ->
                            val selected = lockMode == mode
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) Color(0xFF7C3AED) else Color(0xFF0A0F1D),
                                border = BorderStroke(1.dp, if (selected) Color(0xFFA78BFA) else Color(0xFF1E293B)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { lockMode = mode }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = mode,
                                        color = if (selected) Color.White else Color(0xFF94A3B8),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = accessKeyText,
                            onValueChange = { accessKeyText = it },
                            label = { Text("Active Access Key", fontSize = 11.sp) },
                            singleLine = true,
                            colors = textFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                accessKeyText = "DINU-" + UUID.randomUUID().toString().uppercase().take(6)
                            },
                            border = BorderStroke(1.dp, Color(0xFF7C3AED)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Gen Key", color = Color(0xFFD8B4FE), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = {
                            onSaveAppLockConfig(
                                lockMode,
                                accessKeyText.trim().ifBlank { "DINU@2027" },
                                expiryHoursText.toIntOrNull() ?: 24,
                                bannerText,
                                "UNLIMITED",
                                500L
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Save Access Key & Gate Mode",
                            color = Color(0xFF042F2E),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(56.dp))
    }
}

@Composable
private fun FeatureFlagToggleRow(
    label: String,
    checked: Boolean,
    isDanger: Boolean = false,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isDanger) Color(0xFF191119) else Color(0xFF0A0F1D),
        border = BorderStroke(
            1.dp,
            if (isDanger) Color(0xFF7F1D1D) else Color(0xFF1E293B)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = if (isDanger) Color(0xFFF87171) else Color(0xFFF8FAFC),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = if (isDanger) Color(0xFFEF4444) else Color(0xFF10B981),
                    uncheckedThumbColor = Color(0xFF94A3B8),
                    uncheckedTrackColor = Color(0xFF1E293B)
                )
            )
        }
    }
}
