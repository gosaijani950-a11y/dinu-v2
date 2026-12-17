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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.AppPrefsState
import com.example.data.model.AiRuntimeConfig
import com.example.data.remote.CloudflareWorkerClient
import com.example.data.remote.WorkerHealthStatus
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.VioletAi

@Composable
fun AdminCloudApiHubSection(
    aiRuntimeConfig: AiRuntimeConfig,
    prefs: AppPrefsState,
    workerHealth: WorkerHealthStatus?,
    supabaseHealthText: String,
    onSaveAiRuntimeConfig: (AiRuntimeConfig) -> Unit,
    onSaveCloudCredentials: (workerUrl: String, supaUrl: String, supaAnonKey: String) -> Unit,
    onTestAiNow: ((String) -> Unit) -> Unit,
    onTestCloudHealth: () -> Unit
) {
    var apiKey by remember(aiRuntimeConfig) { mutableStateOf(aiRuntimeConfig.geminiApiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var primaryModel by remember(aiRuntimeConfig) { mutableStateOf(aiRuntimeConfig.primaryModel) }
    var fallbackModel by remember(aiRuntimeConfig) { mutableStateOf(aiRuntimeConfig.fallbackModel) }
    var relayViaWorker by remember(aiRuntimeConfig) { mutableStateOf(aiRuntimeConfig.relayViaWorker) }
    var aiTestStatus by remember { mutableStateOf<String?>(null) }

    var workerUrl by remember(prefs.workerUrlOverride) {
        mutableStateOf(
            prefs.workerUrlOverride.ifBlank {
                CloudflareWorkerClient.normalizeWorkerUrl(BuildConfig.CLOUDFLARE_WORKER_URL)
            }
        )
    }
    var supabaseUrl by remember(prefs.supabaseUrlOverride) {
        mutableStateOf(prefs.supabaseUrlOverride.ifBlank { BuildConfig.SUPABASE_URL })
    }
    var supabaseAnonKey by remember(prefs.supabaseAnonKeyOverride) {
        mutableStateOf(prefs.supabaseAnonKeyOverride.ifBlank { BuildConfig.SUPABASE_ANON_KEY })
    }
    var showSupaKey by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_cloud_api_hub"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Built-in Gemini AI Runtime Gateway (Admin-managed for all students)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, VioletAi.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = VioletAi)
                        Column {
                            Text("Built-in Gemini AI Gateway (Admin Only)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = VioletAi)
                            Text("Students NEVER enter an API key — your key powers @dinu, AI Studio, Upload Studio & Hints seamlessly", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it.trim() },
                        label = { Text("Gemini API Key (AIza...)") },
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showApiKey = !showApiKey }) {
                                Icon(if (showApiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Toggle Key Visibility")
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("cloud_hub_gemini_key")
                    )

                    Text("Primary Model", style = MaterialTheme.typography.labelSmall, color = CyanSpark)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash").forEach { m ->
                            FilterChip(
                                selected = primaryModel == m,
                                onClick = { primaryModel = m },
                                label = { Text(m, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Text("Fallback Model", style = MaterialTheme.typography.labelSmall, color = GoldShield)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("gemini-2.5-flash-lite", "gemini-2.0-flash", "gemini-2.5-flash").forEach { m ->
                            FilterChip(
                                selected = fallbackModel == m,
                                onClick = { fallbackModel = m },
                                label = { Text(m, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Relay via Cloudflare Worker First", style = MaterialTheme.typography.bodySmall)
                            Text("Falls back to direct Gemini multi-model chain automatically", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = relayViaWorker, onCheckedChange = { relayViaWorker = it })
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onSaveAiRuntimeConfig(
                                    aiRuntimeConfig.copy(
                                        geminiApiKey = apiKey,
                                        primaryModel = primaryModel,
                                        fallbackModel = fallbackModel,
                                        relayViaWorker = relayViaWorker
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                            modifier = Modifier.weight(1f).height(46.dp).testTag("cloud_hub_save_ai_btn")
                        ) {
                            Text("Save AI Config")
                        }
                        OutlinedButton(
                            onClick = {
                                aiTestStatus = "⏳ Testing AI connection..."
                                onTestAiNow { res -> aiTestStatus = res }
                            },
                            modifier = Modifier.weight(1f).height(46.dp).testTag("cloud_hub_test_ai_btn")
                        ) {
                            Text("Test AI Now")
                        }
                    }

                    if (aiTestStatus != null) {
                        Surface(
                            color = (if (aiTestStatus!!.startsWith("✅")) EmeraldRank else if (aiTestStatus!!.startsWith("❌")) DinuCrimson else CyanSpark).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = aiTestStatus!!,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Supabase URL + Anon Key
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, EmeraldRank.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Storage, contentDescription = null, tint = EmeraldRank)
                        Column {
                            Text("Supabase REST Backend", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldRank)
                            Text("Never paste service_role key in client app — use Public Anon Key + RLS only", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    OutlinedTextField(
                        value = supabaseUrl,
                        onValueChange = { supabaseUrl = it.trim() },
                        label = { Text("Supabase Project URL (https://xxx.supabase.co)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = supabaseAnonKey,
                        onValueChange = { supabaseAnonKey = it.trim() },
                        label = { Text("Supabase Public Anon Key") },
                        visualTransformation = if (showSupaKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showSupaKey = !showSupaKey }) {
                                Icon(if (showSupaKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Toggle Anon Key")
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Status: $supabaseHealthText", style = MaterialTheme.typography.labelSmall, color = CyanSpark)
                }
            }
        }

        // 3. Cloudflare Worker Edge (D1 + R2)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CobaltAccent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.CloudDone, contentDescription = null, tint = CobaltAccent)
                        Column {
                            Text("Cloudflare Worker Edge (D1 + R2)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = CobaltAccent)
                            Text("Auto-normalized (.trimEnd('/')) • Default: https://dinuv2.finu352.workers.dev", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    OutlinedTextField(
                        value = workerUrl,
                        onValueChange = { workerUrl = it.trim() },
                        label = { Text("Cloudflare Worker URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val normalized = CloudflareWorkerClient.normalizeWorkerUrl(workerUrl)
                                workerUrl = normalized
                                onSaveCloudCredentials(normalized, supabaseUrl, supabaseAnonKey)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CobaltAccent),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Text("Save Cloud URLs")
                        }
                        OutlinedButton(
                            onClick = {
                                val normalized = CloudflareWorkerClient.normalizeWorkerUrl(workerUrl)
                                workerUrl = normalized
                                onSaveCloudCredentials(normalized, supabaseUrl, supabaseAnonKey)
                                onTestCloudHealth()
                            },
                            modifier = Modifier.weight(1f).height(46.dp).testTag("cloud_hub_check_health_btn")
                        ) {
                            Icon(Icons.Filled.HealthAndSafety, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Check /health")
                        }
                    }

                    if (workerHealth != null) {
                        Surface(
                            color = (if (workerHealth.ok) EmeraldRank else DinuCrimson).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "${if (workerHealth.ok) "✅" else "❌"} Worker '${workerHealth.workerName}' • ${workerHealth.latencyMs}ms",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (workerHealth.ok) EmeraldRank else DinuCrimson
                                )
                                Text(
                                    "D1 SQL: ${if (workerHealth.d1Ok) "OK" else "Pending"} • R2 Bucket: ${if (workerHealth.r2Ok) "OK" else "Pending"} • Worker Gemini Secret: ${if (workerHealth.aiRelayConfigured) "SET" else "Using Admin Runtime Key"}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                if (workerHealth.message.isNotBlank()) {
                                    Text(workerHealth.message, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
