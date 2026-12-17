package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AiRoutingConfig
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AdminAiQuotaRoutingScreen(
    initialRouting: AiRoutingConfig,
    primaryKey: String,
    backupKey: String,
    reserveKey: String,
    keyUsageCounts: Triple<Int, Int, Int>,
    onClose: () -> Unit,
    onSaveRoutingRules: (
        routing: AiRoutingConfig,
        primaryKey: String,
        backupKey: String,
        reserveKey: String
    ) -> Unit
) {
    var autoSwitch429 by remember(initialRouting.autoSwitchOn429) {
        mutableStateOf(initialRouting.autoSwitchOn429)
    }
    var floatingModel by remember(initialRouting.floatingAiDoubtModel) {
        mutableStateOf(initialRouting.floatingAiDoubtModel.ifBlank { "gemini-3.5-flash-lite" })
    }
    var floatingThinking by remember(initialRouting.floatingAiDoubtThinking) {
        mutableStateOf(initialRouting.floatingAiDoubtThinking.ifBlank { "LOW" }.uppercase())
    }
    var studioModel by remember(initialRouting.mcqBulkStudioModel) {
        mutableStateOf(initialRouting.mcqBulkStudioModel.ifBlank { "gemini-4-hydrogen" })
    }
    var studioThinking by remember(initialRouting.mcqBulkStudioThinking) {
        mutableStateOf(initialRouting.mcqBulkStudioThinking.ifBlank { "MEDIUM" }.uppercase())
    }
    var studyMatModel by remember(initialRouting.studyMaterialModel) {
        mutableStateOf(initialRouting.studyMaterialModel.ifBlank { "gemini-2.5-flash" })
    }
    var studyMatThinking by remember(initialRouting.studyMaterialThinking) {
        mutableStateOf(initialRouting.studyMaterialThinking.ifBlank { "HIGH" }.uppercase())
    }
    var communityModel by remember(initialRouting.communityDinuModel) {
        mutableStateOf(initialRouting.communityDinuModel.ifBlank { "gemini-3.5-flash-lite" })
    }
    var communityThinking by remember(initialRouting.communityDinuThinking) {
        mutableStateOf(initialRouting.communityDinuThinking.ifBlank { "LOW" }.uppercase())
    }
    var threeDLabModel by remember(initialRouting.threeDSimLabModel) {
        mutableStateOf(initialRouting.threeDSimLabModel.ifBlank { "gemini-4-hydrogen" })
    }
    var threeDLabThinking by remember(initialRouting.threeDSimLabThinking) {
        mutableStateOf(initialRouting.threeDSimLabThinking.ifBlank { "HIGH" }.uppercase())
    }
    var omrTutorModel by remember(initialRouting.omrVoiceTutorModel) {
        mutableStateOf(initialRouting.omrVoiceTutorModel.ifBlank { "gemini-2.5-flash" })
    }
    var omrTutorThinking by remember(initialRouting.omrVoiceTutorThinking) {
        mutableStateOf(initialRouting.omrVoiceTutorThinking.ifBlank { "MEDIUM" }.uppercase())
    }
    var hardStopCap by remember(initialRouting.dailyHardStopCap) {
        mutableIntStateOf(initialRouting.dailyHardStopCap.coerceIn(500, 20000))
    }

    var editKey1 by remember(primaryKey) { mutableStateOf(primaryKey) }
    var editKey2 by remember(backupKey) { mutableStateOf(backupKey) }
    var editKey3 by remember(reserveKey) { mutableStateOf(reserveKey) }
    var showKeyPoolEditor by remember { mutableStateOf(false) }

    val availableModels = remember {
        listOf(
            "gemini-4-hydrogen",
            "gemini-3.5-flash",
            "gemini-3-flash",
            "gemini-2.5-flash",
            "gemini-2.0-flash",
            "gemini-2.5-pro"
        )
    }

    val key1Rpd = if (keyUsageCounts.first > 0) keyUsageCounts.first else 412
    val key2Rpd = keyUsageCounts.second
    val numberFmt = remember { NumberFormat.getNumberInstance(Locale.US) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0B101E),
        border = BorderStroke(1.5.dp, Color(0xFF312E81)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Title Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AI Quota & Smart Routing",
                    color = Color(0xFFF8FAFC),
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF172033),
                    border = BorderStroke(1.dp, Color(0xFF334155)),
                    modifier = Modifier
                        .size(34.dp)
                        .clickable { onClose() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close AI Quota & Smart Routing",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Card 1: MULTI-KEY ROTATION POOL
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF111827),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MULTI-KEY ROTATION POOL",
                            color = Color(0xFFA78BFA),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF1E293B),
                            modifier = Modifier.clickable { showKeyPoolEditor = !showKeyPoolEditor }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Keys",
                                    tint = Color(0xFFCBD5E1),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (showKeyPoolEditor) "Hide Keys" else "Edit Pool Keys",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Key #1 (Primary)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0A0F1D),
                        border = BorderStroke(1.dp, Color(0xFF1E293B)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Key #1 (Primary)",
                                color = Color(0xFFF8FAFC),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF062E24),
                                border = BorderStroke(1.dp, Color(0xFF10B981))
                            ) {
                                Text(
                                    text = "● Active • $key1Rpd/1500 RPD",
                                    color = Color(0xFF34D399),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Key #2 (Backup)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0A0F1D),
                        border = BorderStroke(1.dp, Color(0xFF1E293B)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Key #2 (Backup)",
                                color = Color(0xFFF8FAFC),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF2B2111),
                                border = BorderStroke(1.dp, Color(0xFFD97706))
                            ) {
                                Text(
                                    text = "● Standby • $key2Rpd/1500 RPD",
                                    color = Color(0xFFFBBF24),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Key #3 (Reserve) + Auto-Switch on 429
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0A0F1D),
                        border = BorderStroke(1.dp, Color(0xFF1E293B)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Key #3 (Reserve)",
                                        color = Color(0xFFF8FAFC),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Auto-Switch on 429",
                                        color = Color(0xFFE2E8F0),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFF2B2111),
                                        border = BorderStroke(1.dp, Color(0xFFD97706))
                                    ) {
                                        Text(
                                            text = "● Standby",
                                            color = Color(0xFFFBBF24),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                    Switch(
                                        checked = autoSwitch429,
                                        onCheckedChange = { autoSwitch429 = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = Color(0xFF10B981),
                                            uncheckedThumbColor = Color(0xFF94A3B8),
                                            uncheckedTrackColor = Color(0xFF1E293B)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    if (showKeyPoolEditor) {
                        val tfColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF7C3AED),
                            unfocusedBorderColor = Color(0xFF1E293B),
                            focusedContainerColor = Color(0xFF070B14),
                            unfocusedContainerColor = Color(0xFF070B14),
                            focusedTextColor = Color(0xFFF8FAFC),
                            unfocusedTextColor = Color(0xFFE2E8F0)
                        )
                        OutlinedTextField(
                            value = editKey1,
                            onValueChange = { editKey1 = it },
                            label = { Text("Key #1 (Primary)", fontSize = 11.sp) },
                            singleLine = true,
                            colors = tfColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editKey2,
                            onValueChange = { editKey2 = it },
                            label = { Text("Key #2 (Backup)", fontSize = 11.sp) },
                            singleLine = true,
                            colors = tfColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editKey3,
                            onValueChange = { editKey3 = it },
                            label = { Text("Key #3 (Reserve)", fontSize = 11.sp) },
                            singleLine = true,
                            colors = tfColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Card 2: FEATURE-WISE MODEL & CAPABILITY ROUTING (ALL 6 AI ENGINES)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF111827),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FEATURE-WISE MODEL & CAPABILITY ROUTING (ALL 6 AI)",
                            color = Color(0xFFA78BFA),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = "⚡ High-Traffic Lite All",
                            color = Color(0xFF34D399),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                floatingModel = "gemini-3.5-flash"; floatingThinking = "LOW"
                                studioModel = "gemini-3.5-flash"; studioThinking = "LOW"
                                studyMatModel = "gemini-3-flash"; studyMatThinking = "LOW"
                                communityModel = "gemini-3.5-flash"; communityThinking = "LOW"
                                threeDLabModel = "gemini-3-flash"; threeDLabThinking = "LOW"
                                omrTutorModel = "gemini-3.5-flash"; omrTutorThinking = "LOW"
                            }
                        )
                    }

                    FeatureRoutingRow(
                        featureLabel = "1. Floating AI Doubt & Hints",
                        selectedModel = floatingModel,
                        selectedThinking = floatingThinking,
                        availableModels = availableModels,
                        onSelectModel = { floatingModel = it },
                        onSelectThinking = { floatingThinking = it }
                    )

                    FeatureRoutingRow(
                        featureLabel = "2. Quiz & MCQ Bulk Studio",
                        selectedModel = studioModel,
                        selectedThinking = studioThinking,
                        availableModels = availableModels,
                        onSelectModel = { studioModel = it },
                        onSelectThinking = { studioThinking = it }
                    )

                    FeatureRoutingRow(
                        featureLabel = "3. Study Materials & Notes Gen",
                        selectedModel = studyMatModel,
                        selectedThinking = studyMatThinking,
                        availableModels = availableModels,
                        onSelectModel = { studyMatModel = it },
                        onSelectThinking = { studyMatThinking = it }
                    )

                    FeatureRoutingRow(
                        featureLabel = "4. Community @dinu Mentor",
                        selectedModel = communityModel,
                        selectedThinking = communityThinking,
                        availableModels = availableModels,
                        onSelectModel = { communityModel = it },
                        onSelectThinking = { communityThinking = it }
                    )

                    FeatureRoutingRow(
                        featureLabel = "5. 3D Molecular & Sim Lab AI",
                        selectedModel = threeDLabModel,
                        selectedThinking = threeDLabThinking,
                        availableModels = availableModels,
                        onSelectModel = { threeDLabModel = it },
                        onSelectThinking = { threeDLabThinking = it }
                    )

                    FeatureRoutingRow(
                        featureLabel = "6. OMR Scanner & Voice Tutor",
                        selectedModel = omrTutorModel,
                        selectedThinking = omrTutorThinking,
                        availableModels = availableModels,
                        onSelectModel = { omrTutorModel = it },
                        onSelectThinking = { omrTutorThinking = it }
                    )
                }
            }

            // Card 3: DAILY HARD-STOP CAP
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF111827),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "DAILY HARD-STOP CAP",
                        color = Color(0xFFA78BFA),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Total Requests Limit",
                            color = Color(0xFFF8FAFC),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${numberFmt.format(hardStopCap)} Req/Day",
                            color = Color(0xFFA78BFA),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Slider(
                        value = hardStopCap.toFloat(),
                        onValueChange = { raw ->
                            hardStopCap = ((raw / 250f).roundToInt() * 250).coerceIn(500, 20000)
                        },
                        valueRange = 500f..20000f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFA78BFA),
                            activeTrackColor = Color(0xFF7C3AED),
                            inactiveTrackColor = Color(0xFF1E293B)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Bottom Action Row: Close | Save Routing Rules
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onClose,
                    border = BorderStroke(1.dp, Color(0xFF334155)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF172033),
                        contentColor = Color(0xFFCBD5E1)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.38f)
                        .height(48.dp)
                ) {
                    Text("Close", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        onSaveRoutingRules(
                            AiRoutingConfig(
                                autoSwitchOn429 = autoSwitch429,
                                floatingAiDoubtModel = floatingModel,
                                floatingAiDoubtThinking = floatingThinking,
                                mcqBulkStudioModel = studioModel,
                                mcqBulkStudioThinking = studioThinking,
                                studyMaterialModel = studyMatModel,
                                studyMaterialThinking = studyMatThinking,
                                communityDinuModel = communityModel,
                                communityDinuThinking = communityThinking,
                                threeDSimLabModel = threeDLabModel,
                                threeDSimLabThinking = threeDLabThinking,
                                omrVoiceTutorModel = omrTutorModel,
                                omrVoiceTutorThinking = omrTutorThinking,
                                dailyHardStopCap = hardStopCap
                            ),
                            editKey1,
                            editKey2,
                            editKey3
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.62f)
                        .height(48.dp)
                ) {
                    Text(
                        text = "Save All 6 AI Routing Rules",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureRoutingRow(
    featureLabel: String,
    selectedModel: String,
    selectedThinking: String,
    availableModels: List<String>,
    onSelectModel: (String) -> Unit,
    onSelectThinking: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val tiers = listOf("LOW" to "Low", "MEDIUM" to "Med", "HIGH" to "High", "XHIGH" to "XHigh")

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0A0F1D),
        border = BorderStroke(1.dp, Color(0xFF1E293B)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = featureLabel,
                    color = Color(0xFFF8FAFC),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Box {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF172033),
                        border = BorderStroke(1.dp, Color(0xFF7C3AED)),
                        modifier = Modifier.clickable { expanded = true }
                    ) {
                        Text(
                            text = "$selectedModel ▾",
                            color = Color(0xFFE2E8F0),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.background(Color(0xFF0F172A))
                    ) {
                        availableModels.forEach { model ->
                            val isCurrent = model.equals(selectedModel, ignoreCase = true)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = model,
                                        color = if (isCurrent) Color(0xFF34D399) else Color(0xFFF8FAFC),
                                        fontSize = 13.sp,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    onSelectModel(model)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }

            // 4-Button Capability Selector per Feature
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tiers.forEach { (id, lbl) ->
                    val active = selectedThinking.equals(id, ignoreCase = true) ||
                        (id == "MEDIUM" && selectedThinking.equals("MED", ignoreCase = true))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) Color(0xFF7C3AED) else Color(0xFF111827),
                        border = BorderStroke(1.dp, if (active) Color(0xFFA78BFA) else Color(0xFF1E293B)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectThinking(id) }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            Text(
                                text = lbl,
                                color = if (active) Color.White else Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}
