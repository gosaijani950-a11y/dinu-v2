package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdminCloudConfig
import com.example.data.model.AiRoutingConfig
import com.example.data.remote.WorkerHealthStatus
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private val SUPABASE_FULL_SQL_SCRIPT = """
-- DINU NEET 2027 V2 • Supabase Postgres + Strict RLS Setup
create table if not exists public.admins (
  uid text primary key,
  email text not null,
  role text default 'MASTER_ADMIN',
  created_at timestamptz default now()
);
alter table public.admins enable row level security;

create table if not exists public.app_config (
  id text primary key default 'global',
  lock_mode text default 'NONE',
  active_access_key text default 'DINU@2027',
  announcement text default '',
  gemini_model text default 'gemini-3.5-flash-lite',
  thinking_level text default 'LOW',
  updated_at timestamptz default now()
);
alter table public.app_config enable row level security;

create table if not exists public.questions (
  id text primary key,
  subject text not null,
  chapter text not null,
  topic text default '',
  stem text not null,
  options_json jsonb not null,
  correct_index int not null,
  explanation text default '',
  updated_at timestamptz default now()
);
create index if not exists idx_questions_subj_chap_topic
  on public.questions (subject, chapter, topic);
alter table public.questions enable row level security;

create policy "Anyone can read questions"
  on public.questions for select using (true);
create policy "Only verified admins mutate questions"
  on public.questions for all
  using (exists (select 1 from public.admins a where a.uid = auth.uid()::text));
""".trimIndent()

private val CLOUDFLARE_WORKER_FULL_SCRIPT = """
// DINU NEET 2027 V2 • Cloudflare Worker (R2 90s Ephemeral Media + D1 Edge Cache)
export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const cors = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "GET,POST,PUT,DELETE,OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type,Authorization,X-Admin-Secret"
    };
    if (request.method === "OPTIONS") return new Response(null, { headers: cors });

    if (url.pathname === "/health") {
      return Response.json({
        ok: true,
        r2Bound: !!env.DINU_MEDIA_BUCKET,
        d1Bound: !!env.DINU_D1,
        ephemeralTtlSec: 90
      }, { headers: cors });
    }
    return Response.json({ status: "DINU Worker Live", path: url.pathname }, { headers: cors });
  }
};
""".trimIndent()

@Composable
fun AdminCloudApiSettingsSheet(
    initialConfig: AdminCloudConfig,
    initialRouting: AiRoutingConfig = AiRoutingConfig(),
    keyUsageCounts: Triple<Int, Int, Int> = Triple(412, 0, 0),
    onClose: () -> Unit,
    onSaveAndSync: (AdminCloudConfig, (String) -> Unit) -> Unit,
    onSaveRoutingRules: (AiRoutingConfig, String, String, String) -> Unit = { _, _, _, _ -> },
    onTestGeminiKey: (String, String, String, (Result<String>) -> Unit) -> Unit,
    onTestSupabase: (String, String, (Result<String>) -> Unit) -> Unit,
    onPushLibraryToSupabase: ((String) -> Unit) -> Unit,
    onTestWorker: (String, (Result<WorkerHealthStatus>) -> Unit) -> Unit,
    onPurgeWorkerCache: ((String) -> Unit) -> Unit,
    onOpenAiQuotaRouting: (AdminCloudConfig) -> Unit,
    onShowToast: (String) -> Unit,
    initialTab: Int = 0
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(initialTab) }

    // Tab 1: Gemini API + 3-Key Pool states
    var primaryKey by remember(initialConfig.primaryGeminiKey) { mutableStateOf(initialConfig.primaryGeminiKey) }
    var showPrimaryKey by remember { mutableStateOf(false) }
    var backupKey by remember(initialConfig.backupGeminiKey) { mutableStateOf(initialConfig.backupGeminiKey) }
    var showBackupKey by remember { mutableStateOf(false) }
    var reserveKey by remember(initialConfig.reserveGeminiKey) { mutableStateOf(initialConfig.reserveGeminiKey) }
    var showReserveKey by remember { mutableStateOf(false) }
    var autoSwitch429 by remember(initialRouting.autoSwitchOn429) { mutableStateOf(initialRouting.autoSwitchOn429) }
    var globalInBuiltSync by remember(initialConfig.globalInBuiltApiSync) { mutableStateOf(initialConfig.globalInBuiltApiSync) }
    var activeModelId by remember(initialConfig.activeModelId) {
        mutableStateOf(initialConfig.activeModelId.ifBlank { "gemini-3.5-flash" })
    }
    var thinkingLevel by remember(initialConfig.thinkingLevel) {
        mutableStateOf(
            when (initialConfig.thinkingLevel.uppercase()) {
                "MEDIUM", "MED" -> "Medium"
                "HIGH" -> "High"
                "XHIGH", "ULTRA" -> "XHigh"
                else -> "Low"
            }
        )
    }
    var batchCooldownText by remember(initialConfig.batchCooldownSec) {
        mutableStateOf(initialConfig.batchCooldownSec.toString())
    }
    var presetMenuExpanded by remember { mutableStateOf(false) }

    // Per-Feature AI Engine States (All 6 AI Features in the App)
    var quizStudioModel by remember(initialRouting.mcqBulkStudioModel) {
        mutableStateOf(initialRouting.mcqBulkStudioModel.ifBlank { "gemini-4-hydrogen" })
    }
    var quizStudioThinking by remember(initialRouting.mcqBulkStudioThinking) {
        mutableStateOf(initialRouting.mcqBulkStudioThinking.ifBlank { "MEDIUM" }.uppercase())
    }
    var studyMatModel by remember(initialRouting.studyMaterialModel) {
        mutableStateOf(initialRouting.studyMaterialModel.ifBlank { "gemini-2.5-flash" })
    }
    var studyMatThinking by remember(initialRouting.studyMaterialThinking) {
        mutableStateOf(initialRouting.studyMaterialThinking.ifBlank { "HIGH" }.uppercase())
    }
    var communityModel by remember(initialRouting.communityDinuModel) {
        mutableStateOf(initialRouting.communityDinuModel.ifBlank { "gemini-3.5-flash" })
    }
    var communityThinking by remember(initialRouting.communityDinuThinking) {
        mutableStateOf(initialRouting.communityDinuThinking.ifBlank { "LOW" }.uppercase())
    }
    var floatingDoubtModel by remember(initialRouting.floatingAiDoubtModel) {
        mutableStateOf(initialRouting.floatingAiDoubtModel.ifBlank { "gemini-3.5-flash" })
    }
    var floatingDoubtThinking by remember(initialRouting.floatingAiDoubtThinking) {
        mutableStateOf(initialRouting.floatingAiDoubtThinking.ifBlank { "LOW" }.uppercase())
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
    var dailyHardStopCap by remember(initialRouting.dailyHardStopCap) {
        mutableIntStateOf(initialRouting.dailyHardStopCap.coerceIn(500, 20000))
    }

    // Tab 2: Supabase states
    var supabaseUrl by remember(initialConfig.supabaseProjectUrl) {
        mutableStateOf(initialConfig.supabaseProjectUrl.ifBlank { "https://twcpuqcowjwkruohqw.supabase.co" })
    }
    var supabaseAnonKey by remember(initialConfig.supabasePublicAnonKey) {
        mutableStateOf(initialConfig.supabasePublicAnonKey)
    }
    var showSupabaseKey by remember { mutableStateOf(false) }

    // Tab 3: Cloudflare states
    var workerUrl by remember(initialConfig.workerBaseUrl) {
        mutableStateOf(initialConfig.workerBaseUrl.ifBlank { "https://dinuv2.finu352.workers.dev" })
    }
    var workerToken by remember(initialConfig.workerAdminToken) {
        mutableStateOf(initialConfig.workerAdminToken)
    }
    var showWorkerToken by remember { mutableStateOf(false) }
    var r2BucketName by remember(initialConfig.r2MediaBucket) {
        mutableStateOf(initialConfig.r2MediaBucket.ifBlank { "dinu-neet-media" })
    }
    var ephemeral90sAutoPurge by remember(initialConfig.ephemeral90sAutoPurge) {
        mutableStateOf(initialConfig.ephemeral90sAutoPurge)
    }

    var liveStatusBanner by remember { mutableStateOf<String?>(null) }
    var isTestingOrSaving by remember { mutableStateOf(false) }
    val numberFmt = remember { NumberFormat.getNumberInstance(Locale.US) }

    fun buildCurrentConfig(): AdminCloudConfig = AdminCloudConfig(
        primaryGeminiKey = primaryKey.trim(),
        backupGeminiKey = backupKey.trim(),
        reserveGeminiKey = reserveKey.trim(),
        globalInBuiltApiSync = globalInBuiltSync,
        quickPickPreset = activeModelId.trim().ifBlank { "gemini-3.5-flash" },
        activeModelId = activeModelId.trim().ifBlank { "gemini-3.5-flash" },
        thinkingLevel = thinkingLevel,
        batchCooldownSec = batchCooldownText.toFloatOrNull()?.coerceIn(0.5f, 30f) ?: 2.5f,
        supabaseProjectUrl = supabaseUrl.trim().trimEnd('/'),
        supabasePublicAnonKey = supabaseAnonKey.trim(),
        workerBaseUrl = workerUrl.trim().trimEnd('/'),
        workerAdminToken = workerToken.trim(),
        r2MediaBucket = r2BucketName.trim().ifBlank { "dinu-neet-media" },
        ephemeral90sAutoPurge = ephemeral90sAutoPurge
    )

    fun buildCurrentRouting(): AiRoutingConfig = AiRoutingConfig(
        key1RpdUsed = keyUsageCounts.first,
        key2RpdUsed = keyUsageCounts.second,
        key3RpdUsed = keyUsageCounts.third,
        autoSwitchOn429 = autoSwitch429,
        floatingAiDoubtModel = floatingDoubtModel.trim().ifBlank { "gemini-3.5-flash" },
        floatingAiDoubtThinking = floatingDoubtThinking.uppercase(),
        mcqBulkStudioModel = quizStudioModel.trim().ifBlank { "gemini-4-hydrogen" },
        mcqBulkStudioThinking = quizStudioThinking.uppercase(),
        studyMaterialModel = studyMatModel.trim().ifBlank { "gemini-2.5-flash" },
        studyMaterialThinking = studyMatThinking.uppercase(),
        communityDinuModel = communityModel.trim().ifBlank { "gemini-3.5-flash" },
        communityDinuThinking = communityThinking.uppercase(),
        threeDSimLabModel = threeDLabModel.trim().ifBlank { "gemini-4-hydrogen" },
        threeDSimLabThinking = threeDLabThinking.uppercase(),
        omrVoiceTutorModel = omrTutorModel.trim().ifBlank { "gemini-2.5-flash" },
        omrVoiceTutorThinking = omrTutorThinking.uppercase(),
        dailyHardStopCap = dailyHardStopCap
    )

    fun saveAllMergedConfigs(customToast: String? = null) {
        val cfg = buildCurrentConfig()
        val rt = buildCurrentRouting()
        onSaveRoutingRules(rt, primaryKey.trim(), backupKey.trim(), reserveKey.trim())
        onSaveAndSync(cfg) { msg ->
            liveStatusBanner = customToast ?: "$msg • All 6 AI Feature Models Synced"
        }
    }

    val modelPresets = remember {
        listOf(
            "gemini-4-hydrogen" to "gemini-4-hydrogen (Bulk Studio & Pro Core)",
            "gemini-3.5-flash" to "gemini-3.5-flash (Default • Fast & High Quota)",
            "gemini-3-flash" to "gemini-3-flash (Quick Reliable Fallback)",
            "gemini-2.5-flash" to "gemini-2.5-flash (Balanced Multimodal)",
            "gemini-2.0-flash" to "gemini-2.0-flash (Stable Fast Core)",
            "gemini-2.5-pro" to "gemini-2.5-pro (Complex Physics & Deep Reasoning)"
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
            // Top Modal Title Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cloud & API Settings",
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
                            contentDescription = "Close Cloud & API Settings",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 3-Tab Segmented Bar: Gemini API | Supabase | Cloudflare
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF070B14),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tabs = listOf("Gemini API", "Supabase", "Cloudflare")
                    tabs.forEachIndexed { idx, title ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) Brush.horizontalGradient(
                                        listOf(Color(0xFF6D28D9), Color(0xFF7C3AED))
                                    ) else Brush.horizontalGradient(
                                        listOf(Color.Transparent, Color.Transparent)
                                    )
                                )
                                .clickable { selectedTab = idx }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                color = if (active) Color.White else Color(0xFF94A3B8),
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (liveStatusBanner != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF09221E),
                    border = BorderStroke(1.dp, Color(0xFF10B981)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = liveStatusBanner.orEmpty(),
                        color = Color(0xFF6EE7B7),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    // ================= TAB 1: GEMINI API =================
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF111827),
                        border = BorderStroke(1.dp, Color(0xFF1E293B)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Primary Gemini API Key Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Primary Gemini API Key",
                                    color = Color(0xFFF8FAFC),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF062E24),
                                    border = BorderStroke(1.dp, Color(0xFF10B981))
                                ) {
                                    Text(
                                        text = if (primaryKey.isNotBlank()) "Key Active" else "In-Built Active",
                                        color = Color(0xFF34D399),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = primaryKey,
                                onValueChange = { primaryKey = it },
                                placeholder = {
                                    Text("AIzaSy........................", color = Color(0xFF64748B), fontSize = 13.sp)
                                },
                                singleLine = true,
                                visualTransformation = if (showPrimaryKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showPrimaryKey = !showPrimaryKey }) {
                                        Icon(
                                            imageVector = if (showPrimaryKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = "Toggle Primary Key Visibility",
                                            tint = Color(0xFF94A3B8)
                                        )
                                    }
                                },
                                colors = textFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_gemini_key_input")
                            )

                            // 4 Action Buttons: Save Key | Replace | Delete | Test Connection
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val cfg = buildCurrentConfig()
                                        onSaveAndSync(cfg) { msg -> liveStatusBanner = msg }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Save Key", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val clip = getClipboardText(context)
                                        if (clip.isNotBlank()) {
                                            primaryKey = clip.trim()
                                            onShowToast("Replaced Primary Key from Clipboard • Tap Save Key")
                                        } else {
                                            showPrimaryKey = true
                                            onShowToast("Paste or type your new Primary Gemini API Key")
                                        }
                                    },
                                    border = BorderStroke(1.dp, Color(0xFF334155)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF1E293B),
                                        contentColor = Color(0xFFE2E8F0)
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Replace", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        primaryKey = ""
                                        val cfg = buildCurrentConfig()
                                        onSaveAndSync(cfg) {
                                            liveStatusBanner = "🗑️ Primary key cleared (Fallback/In-Built Sync active)"
                                        }
                                    },
                                    border = BorderStroke(1.dp, Color(0xFF991B1B)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF2A1215),
                                        contentColor = Color(0xFFF87171)
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Delete", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        isTestingOrSaving = true
                                        liveStatusBanner = "⏳ Testing Gemini API ($activeModelId • Sent: ${thinkingLevel.uppercase()})..."
                                        onTestGeminiKey(primaryKey, activeModelId, thinkingLevel.uppercase()) { res ->
                                            isTestingOrSaving = false
                                            res.onSuccess { msg ->
                                                liveStatusBanner = "✅ $msg"
                                                onShowToast(msg)
                                            }.onFailure { err ->
                                                liveStatusBanner = "⚠️ Test failed: ${err.localizedMessage}"
                                                onShowToast("Test failed: ${err.localizedMessage}")
                                            }
                                        }
                                    },
                                    border = BorderStroke(1.dp, Color(0xFF10B981)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF06281F),
                                        contentColor = Color(0xFF34D399)
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Test Connection", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Backup API Key (429 Fallback)
                            Text(
                                text = "Backup API Key (429 Fallback)",
                                color = Color(0xFF94A3B8),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedTextField(
                                value = backupKey,
                                onValueChange = { backupKey = it },
                                placeholder = {
                                    Text("AIzaSy........................", color = Color(0xFF64748B), fontSize = 13.sp)
                                },
                                singleLine = true,
                                visualTransformation = if (showBackupKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showBackupKey = !showBackupKey }) {
                                        Icon(
                                            imageVector = if (showBackupKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = "Toggle Backup Key Visibility",
                                            tint = Color(0xFF94A3B8)
                                        )
                                    }
                                },
                                colors = textFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val cfg = buildCurrentConfig()
                                        onSaveAndSync(cfg) {
                                            liveStatusBanner = "✅ Backup 429 Fallback Key Saved & Armed!"
                                        }
                                    },
                                    border = BorderStroke(1.dp, Color(0xFF334155)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF1E293B),
                                        contentColor = Color(0xFFE2E8F0)
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text("Save Backup", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val clip = getClipboardText(context)
                                        if (clip.isNotBlank()) {
                                            backupKey = clip.trim()
                                            onShowToast("Replaced Backup Key from Clipboard")
                                        } else {
                                            showBackupKey = true
                                            onShowToast("Enter new Backup Key in the field above")
                                        }
                                    },
                                    border = BorderStroke(1.dp, Color(0xFF334155)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF1E293B),
                                        contentColor = Color(0xFFE2E8F0)
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text("Replace Backup", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        backupKey = ""
                                        val cfg = buildCurrentConfig()
                                        onSaveAndSync(cfg) {
                                            liveStatusBanner = "🗑️ Backup 429 Key removed"
                                        }
                                    },
                                    border = BorderStroke(1.dp, Color(0xFF991B1B)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF2A1215),
                                        contentColor = Color(0xFFF87171)
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text("Delete Backup", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            // Reserve API Key #3 (Deep 429 Pool) + Auto-Switch on 429
                            Text(
                                text = "Reserve API Key #3 (Deep 429 Pool)",
                                color = Color(0xFF94A3B8),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedTextField(
                                value = reserveKey,
                                onValueChange = { reserveKey = it },
                                placeholder = {
                                    Text("AIzaSy........................", color = Color(0xFF64748B), fontSize = 13.sp)
                                },
                                singleLine = true,
                                visualTransformation = if (showReserveKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showReserveKey = !showReserveKey }) {
                                        Icon(
                                            imageVector = if (showReserveKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = "Toggle Reserve Key Visibility",
                                            tint = Color(0xFF94A3B8)
                                        )
                                    }
                                },
                                colors = textFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Live 3-Key RPD Telemetry Strip + Auto-Switch on 429 Toggle
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF0A0F1D),
                                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Auto-Switch Key Pool on HTTP 429 / 503",
                                                color = Color(0xFFF8FAFC),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Key #1 (${keyUsageCounts.first}/1500) → Key #2 (${keyUsageCounts.second}/1500) → Key #3 (${keyUsageCounts.third}/1500)",
                                                color = Color(0xFF34D399),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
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

                            // Global In-Built API Sync (No User Prompt)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF0A0F1D),
                                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Global In-Built API Sync (No User Prompt)",
                                        color = Color(0xFFF8FAFC),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = globalInBuiltSync,
                                        onCheckedChange = { globalInBuiltSync = it },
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

                    // MODEL & THINKING CONFIGURATION Card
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
                            Text(
                                text = "GLOBAL MODEL & THINKING CONFIGURATION",
                                color = Color(0xFFA78BFA),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            )

                            Text(
                                text = "Quick-Pick Preset",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )

                            Box(modifier = Modifier.fillMaxWidth()) {
                                val currentPresetLabel = modelPresets.firstOrNull { it.first == activeModelId }?.second
                                    ?: "$activeModelId (Custom Active Model)"
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF0A0F1D),
                                    border = BorderStroke(1.dp, Color(0xFF334155)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_model_picker_button")
                                        .clickable { presetMenuExpanded = true }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = currentPresetLabel,
                                            color = Color(0xFFF8FAFC),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = "Choose Model Preset",
                                            tint = Color(0xFF94A3B8)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = presetMenuExpanded,
                                    onDismissRequest = { presetMenuExpanded = false },
                                    modifier = Modifier.background(Color(0xFF0F172A))
                                ) {
                                    modelPresets.forEach { (id, label) ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = label,
                                                    color = if (id == activeModelId) Color(0xFF34D399) else Color(0xFFF8FAFC),
                                                    fontSize = 13.sp,
                                                    fontWeight = if (id == activeModelId) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                activeModelId = id
                                                presetMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            // High-traffic 1-tap safe lite preset tag (preserves testTag)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Active Model ID",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                    Text(
                                        text = "⚡ Apply High-Traffic Lite Preset",
                                        color = Color(0xFF34D399),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .testTag("admin_high_traffic_lite_preset")
                                            .clickable {
                                                activeModelId = "gemini-3.5-flash"
                                                thinkingLevel = "Low"
                                                floatingDoubtModel = "gemini-3.5-flash"
                                                floatingDoubtThinking = "LOW"
                                                communityModel = "gemini-3.5-flash"
                                                communityThinking = "LOW"
                                                quizStudioModel = "gemini-3.5-flash"
                                                quizStudioThinking = "LOW"
                                                studyMatModel = "gemini-3-flash"
                                                studyMatThinking = "LOW"
                                                threeDLabModel = "gemini-3-flash"
                                                threeDLabThinking = "LOW"
                                                omrTutorModel = "gemini-3.5-flash"
                                                omrTutorThinking = "LOW"
                                                onShowToast("⚡ Fast High-Traffic Preset applied across all 6 AI engines!")
                                            }
                                    )
                                }

                            OutlinedTextField(
                                value = activeModelId,
                                onValueChange = { activeModelId = it },
                                singleLine = true,
                                colors = textFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Thinking Level (thinkingLevel) + Sent: LOW
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Global Thinking / Capability Level",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Sent: ${thinkingLevel.uppercase()}",
                                    color = Color(0xFFA78BFA),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            val levels = listOf("Low", "Medium", "High", "XHigh")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_capability_picker_button"),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                levels.forEach { lvl ->
                                    val selected = thinkingLevel.equals(lvl, ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) Color(0xFF7C3AED) else Color(0xFF0A0F1D),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) Color(0xFFA78BFA) else Color(0xFF1E293B)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { thinkingLevel = lvl }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = lvl,
                                                color = if (selected) Color.White else Color(0xFF94A3B8),
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            // 1-Tap Macro Presets Row (Traffic & Sync All 6 AI Engines)
                            Text(
                                text = "1-Tap Traffic & Sync Macro Presets",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val globalM = activeModelId.trim().ifBlank { "gemini-3.5-flash" }
                                        val globalT = thinkingLevel.uppercase()
                                        quizStudioModel = globalM; quizStudioThinking = globalT
                                        studyMatModel = globalM; studyMatThinking = globalT
                                        communityModel = globalM; communityThinking = globalT
                                        floatingDoubtModel = globalM; floatingDoubtThinking = globalT
                                        threeDLabModel = globalM; threeDLabThinking = globalT
                                        omrTutorModel = globalM; omrTutorThinking = globalT
                                        liveStatusBanner = "🔄 Synced $globalM ($globalT) to all 6 AI features!"
                                        onShowToast("All 6 AI engines set to $globalM ($globalT)")
                                    },
                                    border = BorderStroke(1.dp, Color(0xFF7C3AED)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF1A1438),
                                        contentColor = Color(0xFFD8B4FE)
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text("🔄 Apply Global to All 6 AI", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        activeModelId = "gemini-3.5-flash"; thinkingLevel = "Low"
                                        floatingDoubtModel = "gemini-3.5-flash"; floatingDoubtThinking = "LOW"
                                        communityModel = "gemini-3.5-flash"; communityThinking = "LOW"
                                        quizStudioModel = "gemini-3.5-flash"; quizStudioThinking = "LOW"
                                        studyMatModel = "gemini-3-flash"; studyMatThinking = "LOW"
                                        threeDLabModel = "gemini-3-flash"; threeDLabThinking = "LOW"
                                        omrTutorModel = "gemini-3.5-flash"; omrTutorThinking = "LOW"
                                        liveStatusBanner = "⚡ Fast High-Traffic Mode active across all 6 AI engines!"
                                        onShowToast("⚡ Fast High-Traffic Mode armed!")
                                    },
                                    border = BorderStroke(1.dp, Color(0xFF10B981)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF06281F),
                                        contentColor = Color(0xFF34D399)
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text("⚡ High-Traffic Lite All", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        activeModelId = "gemini-3.5-flash"; thinkingLevel = "Medium"
                                        floatingDoubtModel = "gemini-3.5-flash"; floatingDoubtThinking = "LOW"
                                        communityModel = "gemini-3.5-flash"; communityThinking = "LOW"
                                        quizStudioModel = "gemini-4-hydrogen"; quizStudioThinking = "MEDIUM"
                                        studyMatModel = "gemini-2.5-flash"; studyMatThinking = "HIGH"
                                        threeDLabModel = "gemini-4-hydrogen"; threeDLabThinking = "HIGH"
                                        omrTutorModel = "gemini-2.5-flash"; omrTutorThinking = "MEDIUM"
                                        liveStatusBanner = "⚖️ Balanced NEET 2027 Smart Routing applied!"
                                        onShowToast("⚖️ Balanced NEET 2027 routing set!")
                                    },
                                    border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF0C2438),
                                        contentColor = Color(0xFF7DD3FC)
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text("⚖️ Balanced NEET Preset", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        activeModelId = "gemini-2.5-pro"; thinkingLevel = "XHigh"
                                        quizStudioModel = "gemini-2.5-pro"; quizStudioThinking = "XHIGH"
                                        studyMatModel = "gemini-2.5-pro"; studyMatThinking = "XHIGH"
                                        threeDLabModel = "gemini-2.5-pro"; threeDLabThinking = "XHIGH"
                                        omrTutorModel = "gemini-2.5-flash"; omrTutorThinking = "HIGH"
                                        floatingDoubtModel = "gemini-2.5-flash"; floatingDoubtThinking = "HIGH"
                                        communityModel = "gemini-2.5-flash"; communityThinking = "MEDIUM"
                                        liveStatusBanner = "🧠 Max Deep NCERT Power Mode armed across Studio & Labs!"
                                        onShowToast("🧠 Deep NCERT Power Preset armed!")
                                    },
                                    border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF2B1F0E),
                                        contentColor = Color(0xFFFCD34D)
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text("🧠 Deep NCERT Power", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // ================= MERGED PER-FEATURE AI MODEL & CAPABILITY MATRIX (ALL 6 AI ENGINES) =================
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF111827),
                        border = BorderStroke(1.5.dp, Color(0xFF6D28D9)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "PER-FEATURE AI MODEL & CAPABILITY MATRIX",
                                        color = Color(0xFFC4B5FD),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    )
                                    Text(
                                        text = "Har AI feature ke liye alag Gemini Model aur Capability (Low / Med / High / XHigh) choose karein",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 11.sp
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF062E24),
                                    border = BorderStroke(1.dp, Color(0xFF10B981))
                                ) {
                                    Text(
                                        text = "6 AI Engines",
                                        color = Color(0xFF34D399),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            // 1. Quiz & MCQ Bulk Studio Generator
                            PerFeatureAiControlCard(
                                badge = "1 • QUIZ & MCQ STUDIO",
                                title = "Quiz & MCQ Bulk Studio Generation",
                                subtitle = "AI Quiz Studio, Topic/Image/PDF → NEET MCQs & Question Regenerator",
                                accentColor = Color(0xFFA855F7),
                                selectedModel = quizStudioModel,
                                selectedThinking = quizStudioThinking,
                                modelPresets = modelPresets,
                                onModelChange = { quizStudioModel = it },
                                onThinkingChange = { quizStudioThinking = it },
                                onTestFeature = {
                                    liveStatusBanner = "⏳ Testing Quiz & MCQ Studio AI ($quizStudioModel • $quizStudioThinking)..."
                                    onTestGeminiKey(primaryKey, quizStudioModel, quizStudioThinking) { res ->
                                        res.onSuccess {
                                            liveStatusBanner = "✅ Quiz Studio AI Ready: $it"
                                            onShowToast("Quiz Studio AI Ready: $it")
                                        }.onFailure {
                                            liveStatusBanner = "⚠️ Quiz Studio Test: ${it.localizedMessage}"
                                        }
                                    }
                                }
                            )

                            // 2. Study Materials, NCERT Notes & Upload Polish
                            PerFeatureAiControlCard(
                                badge = "2 • STUDY MATERIALS & NOTES",
                                title = "Study Materials, Hindi Notes & AI Polish",
                                subtitle = "NCERT Deep Hindi Modules, Mind-Maps, Formula Sheets & Upload Studio Polish",
                                accentColor = Color(0xFF10B981),
                                selectedModel = studyMatModel,
                                selectedThinking = studyMatThinking,
                                modelPresets = modelPresets,
                                onModelChange = { studyMatModel = it },
                                onThinkingChange = { studyMatThinking = it },
                                onTestFeature = {
                                    liveStatusBanner = "⏳ Testing Study Materials AI ($studyMatModel • $studyMatThinking)..."
                                    onTestGeminiKey(primaryKey, studyMatModel, studyMatThinking) { res ->
                                        res.onSuccess {
                                            liveStatusBanner = "✅ Study Materials AI Ready: $it"
                                            onShowToast("Study Materials AI Ready: $it")
                                        }.onFailure {
                                            liveStatusBanner = "⚠️ Study Materials Test: ${it.localizedMessage}"
                                        }
                                    }
                                }
                            )

                            // 3. Community @dinu Chat Mentor
                            PerFeatureAiControlCard(
                                badge = "3 • COMMUNITY @DINU MENTOR",
                                title = "Community @dinu Live Chat Replies",
                                subtitle = "Student @dinu tags in Community & Squad Doubt Rooms (Fast Lite Recommended)",
                                accentColor = Color(0xFF06B6D4),
                                selectedModel = communityModel,
                                selectedThinking = communityThinking,
                                modelPresets = modelPresets,
                                onModelChange = { communityModel = it },
                                onThinkingChange = { communityThinking = it },
                                onTestFeature = {
                                    liveStatusBanner = "⏳ Testing Community @dinu AI ($communityModel • $communityThinking)..."
                                    onTestGeminiKey(primaryKey, communityModel, communityThinking) { res ->
                                        res.onSuccess {
                                            liveStatusBanner = "✅ Community @dinu AI Ready: $it"
                                            onShowToast("Community @dinu AI Ready: $it")
                                        }.onFailure {
                                            liveStatusBanner = "⚠️ Community @dinu Test: ${it.localizedMessage}"
                                        }
                                    }
                                }
                            )

                            // 4. Floating DINU AI Button (Doubt & Socratic Hint)
                            PerFeatureAiControlCard(
                                badge = "4 • FLOATING DINU BUTTON",
                                title = "Floating DINU AI Orb & Quiz Socratic Hints",
                                subtitle = "Always-visible Floating DINU Button, Image/PDF Doubt Solver & Live Quiz Hints",
                                accentColor = Color(0xFFEC4899),
                                selectedModel = floatingDoubtModel,
                                selectedThinking = floatingDoubtThinking,
                                modelPresets = modelPresets,
                                onModelChange = { floatingDoubtModel = it },
                                onThinkingChange = { floatingDoubtThinking = it },
                                onTestFeature = {
                                    liveStatusBanner = "⏳ Testing Floating DINU Orb AI ($floatingDoubtModel • $floatingDoubtThinking)..."
                                    onTestGeminiKey(primaryKey, floatingDoubtModel, floatingDoubtThinking) { res ->
                                        res.onSuccess {
                                            liveStatusBanner = "✅ Floating DINU AI Ready: $it"
                                            onShowToast("Floating DINU AI Ready: $it")
                                        }.onFailure {
                                            liveStatusBanner = "⚠️ Floating DINU Test: ${it.localizedMessage}"
                                        }
                                    }
                                }
                            )

                            // 5. 3D Molecular & Physics/Chem Simulator Lab AI
                            PerFeatureAiControlCard(
                                badge = "5 • 3D MOLECULAR & SIM LAB",
                                title = "3D Molecular & Physics/Chem Simulator AI",
                                subtitle = "Interactive 3D Chemistry Structures & HTML5 Canvas Code Simulator Generator",
                                accentColor = Color(0xFFF59E0B),
                                selectedModel = threeDLabModel,
                                selectedThinking = threeDLabThinking,
                                modelPresets = modelPresets,
                                onModelChange = { threeDLabModel = it },
                                onThinkingChange = { threeDLabThinking = it },
                                onTestFeature = {
                                    liveStatusBanner = "⏳ Testing 3D Lab & Simulator AI ($threeDLabModel • $threeDLabThinking)..."
                                    onTestGeminiKey(primaryKey, threeDLabModel, threeDLabThinking) { res ->
                                        res.onSuccess {
                                            liveStatusBanner = "✅ 3D Simulator AI Ready: $it"
                                            onShowToast("3D Simulator AI Ready: $it")
                                        }.onFailure {
                                            liveStatusBanner = "⚠️ 3D Simulator Test: ${it.localizedMessage}"
                                        }
                                    }
                                }
                            )

                            // 6. OMR Vision Scanner & Socratic Voice Tutor
                            PerFeatureAiControlCard(
                                badge = "6 • OMR SCANNER & VOICE TUTOR",
                                title = "Physical OMR Vision & Socratic Voice Tutor",
                                subtitle = "Camera OMR Bubble Sheet Grading & Error-DNA Voice Coaching Turns",
                                accentColor = Color(0xFF38BDF8),
                                selectedModel = omrTutorModel,
                                selectedThinking = omrTutorThinking,
                                modelPresets = modelPresets,
                                onModelChange = { omrTutorModel = it },
                                onThinkingChange = { omrTutorThinking = it },
                                onTestFeature = {
                                    liveStatusBanner = "⏳ Testing OMR & Voice Tutor AI ($omrTutorModel • $omrTutorThinking)..."
                                    onTestGeminiKey(primaryKey, omrTutorModel, omrTutorThinking) { res ->
                                        res.onSuccess {
                                            liveStatusBanner = "✅ OMR & Voice Tutor AI Ready: $it"
                                            onShowToast("OMR & Voice Tutor AI Ready: $it")
                                        }.onFailure {
                                            liveStatusBanner = "⚠️ OMR & Voice Tutor Test: ${it.localizedMessage}"
                                        }
                                    }
                                }
                            )
                        }
                    }

                    // ================= MERGED DAILY HARD-STOP CAP & COOLDOWN GUARD =================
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
                            Text(
                                text = "DAILY HARD-STOP QUOTA & BATCH COOLDOWN",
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
                                    text = "${numberFmt.format(dailyHardStopCap)} Req/Day",
                                    color = Color(0xFFA78BFA),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Slider(
                                value = dailyHardStopCap.toFloat(),
                                onValueChange = { raw ->
                                    dailyHardStopCap = ((raw / 250f).roundToInt() * 250).coerceIn(500, 20000)
                                },
                                valueRange = 500f..20000f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFFA78BFA),
                                    activeTrackColor = Color(0xFF7C3AED),
                                    inactiveTrackColor = Color(0xFF1E293B)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "Batch Cooldown Guard (sec)",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            OutlinedTextField(
                                value = batchCooldownText,
                                onValueChange = { batchCooldownText = it },
                                singleLine = true,
                                colors = textFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Dedicated Full-Screen AI Quota & Smart Routing View Launcher
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF1A1438),
                                border = BorderStroke(1.dp, Color(0xFF7C3AED)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        saveAllMergedConfigs()
                                        onOpenAiQuotaRouting(buildCurrentConfig())
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "⚡ Focused AI Quota & 3-Key Pool Monitor View",
                                        color = Color(0xFFD8B4FE),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Open →",
                                        color = Color(0xFF34D399),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // ================= TAB 2: SUPABASE =================
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF111827),
                        border = BorderStroke(1.dp, Color(0xFF1E293B)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Supabase Project Credentials",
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
                                        text = "Connected",
                                        color = Color(0xFF34D399),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Supabase Project URL",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            OutlinedTextField(
                                value = supabaseUrl,
                                onValueChange = { supabaseUrl = it },
                                singleLine = true,
                                colors = textFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "Supabase Public Anon Key",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            OutlinedTextField(
                                value = supabaseAnonKey,
                                onValueChange = { supabaseAnonKey = it },
                                placeholder = {
                                    Text("eyJhbGciOiJIUzI1NiIsInR5cCI6...", color = Color(0xFF64748B), fontSize = 13.sp)
                                },
                                singleLine = true,
                                visualTransformation = if (showSupabaseKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showSupabaseKey = !showSupabaseKey }) {
                                        Icon(
                                            imageVector = if (showSupabaseKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = "Toggle Supabase Anon Key Visibility",
                                            tint = Color(0xFF94A3B8)
                                        )
                                    }
                                },
                                colors = textFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Action Row: Save Cloud Config | Test Cloud | Push Library to Cloud
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val cfg = buildCurrentConfig()
                                        onSaveAndSync(cfg) { msg -> liveStatusBanner = msg }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Save Cloud Config", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = {
                                        liveStatusBanner = "⏳ Testing Supabase REST & Realtime..."
                                        onTestSupabase(supabaseUrl, supabaseAnonKey) { res ->
                                            res.onSuccess { msg ->
                                                liveStatusBanner = "✅ Supabase Connected: $msg"
                                                onShowToast("Supabase OK: $msg")
                                            }.onFailure { err ->
                                                liveStatusBanner = "⚠️ Supabase check: ${err.localizedMessage}"
                                                onShowToast("Supabase check: ${err.localizedMessage}")
                                            }
                                        }
                                    },
                                    border = BorderStroke(1.dp, Color(0xFF10B981)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF06281F),
                                        contentColor = Color(0xFF34D399)
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Test Cloud", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onPushLibraryToSupabase { msg ->
                                            liveStatusBanner = msg
                                        }
                                    },
                                    border = BorderStroke(1.dp, Color(0xFF0284C7)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF0C2438),
                                        contentColor = Color(0xFF38BDF8)
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Push Library to Cloud", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Database & Realtime Health Card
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
                            Text(
                                text = "Database & Realtime Health",
                                color = Color(0xFFF8FAFC),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HealthPillBadge(
                                    text = "● MCQs: 1.5L Ready",
                                    textColor = Color(0xFF34D399),
                                    bgColor = Color(0xFF071F1C),
                                    borderColor = Color(0xFF0F3F36),
                                    modifier = Modifier.weight(1f)
                                )
                                HealthPillBadge(
                                    text = "● Realtime: Active",
                                    textColor = Color(0xFF34D399),
                                    bgColor = Color(0xFF071F1C),
                                    borderColor = Color(0xFF0F3F36),
                                    modifier = Modifier.weight(1f)
                                )
                                HealthPillBadge(
                                    text = "🛡️ RLS: Strict",
                                    textColor = Color(0xFF60A5FA),
                                    bgColor = Color(0xFF0F1B33),
                                    borderColor = Color(0xFF1E3A8A),
                                    modifier = Modifier.weight(0.85f)
                                )
                            }
                        }
                    }

                    // Supabase SQL & RLS Setup Script Card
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
                                    text = "Supabase SQL & RLS Setup Script",
                                    color = Color(0xFFF8FAFC),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF2E1A5E),
                                    border = BorderStroke(1.dp, Color(0xFF7C3AED)),
                                    modifier = Modifier.clickable {
                                        copyToClipboard(context, "Supabase SQL & RLS Script", SUPABASE_FULL_SQL_SCRIPT)
                                        onShowToast("📋 Copied Full Supabase SQL & Strict RLS Setup Script!")
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy SQL",
                                            tint = Color(0xFFD8B4FE),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Copy SQL",
                                            color = Color(0xFFD8B4FE),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF070B14),
                                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "-- Tables: public.admins, public.app_config, public.questions ...\nALTER TABLE public.questions ENABLE ROW LEVEL SECURITY;",
                                    color = Color(0xFF94A3B8),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }

                2 -> {
                    // ================= TAB 3: CLOUDFLARE =================
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF111827),
                        border = BorderStroke(1.dp, Color(0xFF1E293B)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Cloudflare Worker Credentials",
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
                                        text = "Worker Live",
                                        color = Color(0xFF34D399),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Worker Base URL",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            OutlinedTextField(
                                value = workerUrl,
                                onValueChange = { workerUrl = it },
                                singleLine = true,
                                colors = textFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "Worker Admin Token",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            OutlinedTextField(
                                value = workerToken,
                                onValueChange = { workerToken = it },
                                placeholder = {
                                    Text("cf_admin_........................", color = Color(0xFF64748B), fontSize = 13.sp)
                                },
                                singleLine = true,
                                visualTransformation = if (showWorkerToken) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showWorkerToken = !showWorkerToken }) {
                                        Icon(
                                            imageVector = if (showWorkerToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = "Toggle Worker Admin Token Visibility",
                                            tint = Color(0xFF94A3B8)
                                        )
                                    }
                                },
                                colors = textFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "R2 Media Bucket",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            OutlinedTextField(
                                value = r2BucketName,
                                onValueChange = { r2BucketName = it },
                                singleLine = true,
                                colors = textFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            // 90s Ephemeral Media Auto-Purge Toggle
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF0A0F1D),
                                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "90s Ephemeral Media Auto-Purge",
                                        color = Color(0xFFF8FAFC),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = ephemeral90sAutoPurge,
                                        onCheckedChange = { ephemeral90sAutoPurge = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = Color(0xFF10B981),
                                            uncheckedThumbColor = Color(0xFF94A3B8),
                                            uncheckedTrackColor = Color(0xFF1E293B)
                                        )
                                    )
                                }
                            }

                            // Action Row: Save Worker Config | Test Worker | Purge Cache
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val cfg = buildCurrentConfig()
                                        onSaveAndSync(cfg) { msg -> liveStatusBanner = msg }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Save Worker Config", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val normalized = workerUrl.trim().trimEnd('/')
                                        workerUrl = normalized
                                        liveStatusBanner = "⏳ Pinging $normalized/health ..."
                                        onTestWorker(normalized) { res ->
                                            res.onSuccess { st ->
                                                val msg = "✅ /health OK • R2: ${st.r2Bound} • D1: ${st.d1Connected} ($normalized)"
                                                liveStatusBanner = msg
                                                onShowToast(msg)
                                            }.onFailure { err ->
                                                liveStatusBanner = "⚠️ Worker check: ${err.localizedMessage}"
                                                onShowToast("Worker check: ${err.localizedMessage}")
                                            }
                                        }
                                    },
                                    border = BorderStroke(1.dp, Color(0xFF10B981)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF06281F),
                                        contentColor = Color(0xFF34D399)
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Test Worker", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onPurgeWorkerCache { msg ->
                                            liveStatusBanner = msg
                                        }
                                    },
                                    border = BorderStroke(1.dp, Color(0xFF991B1B)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF2A1215),
                                        contentColor = Color(0xFFF87171)
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Purge Cache", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Worker Routes & Bindings Card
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
                                    text = "Worker Routes & Bindings",
                                    color = Color(0xFFF8FAFC),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF2E1A5E),
                                    border = BorderStroke(1.dp, Color(0xFF7C3AED)),
                                    modifier = Modifier.clickable {
                                        copyToClipboard(context, "Cloudflare Worker Script", CLOUDFLARE_WORKER_FULL_SCRIPT)
                                        onShowToast("📋 Copied Cloudflare Worker (R2 + D1 + 90s Auto-Purge) Script!")
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy Worker Script",
                                            tint = Color(0xFFD8B4FE),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Copy Worker Script",
                                            color = Color(0xFFD8B4FE),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF070B14),
                                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "-- /health OK • R2 Bound • D1 Bound",
                                    color = Color(0xFF34D399),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Footer Row: Close | Save & Sync Config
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
                        saveAllMergedConfigs()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.62f)
                        .height(48.dp)
                        .testTag("admin_save_ai_config_button")
                ) {
                    Text(
                        text = if (isTestingOrSaving) "Syncing..." else "Save & Sync All AI + Cloud",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun PerFeatureAiControlCard(
    badge: String,
    title: String,
    subtitle: String,
    accentColor: Color,
    selectedModel: String,
    selectedThinking: String,
    modelPresets: List<Pair<String, String>>,
    onModelChange: (String) -> Unit,
    onThinkingChange: (String) -> Unit,
    onTestFeature: () -> Unit
) {
    var modelDropdownExpanded by remember { mutableStateOf(false) }
    var showCustomInput by remember { mutableStateOf(false) }
    val capTiers = remember {
        listOf(
            "LOW" to "Low (Lite)",
            "MEDIUM" to "Med (Bal)",
            "HIGH" to "High (Deep)",
            "XHIGH" to "XHigh (Max)"
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0A0F1D),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accentColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = badge,
                        color = accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF172033),
                        border = BorderStroke(1.dp, Color(0xFF334155)),
                        modifier = Modifier.clickable { showCustomInput = !showCustomInput }
                    ) {
                        Text(
                            text = if (showCustomInput) "Preset List" else "Custom ID",
                            color = Color(0xFFCBD5E1),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF06281F),
                        border = BorderStroke(1.dp, Color(0xFF10B981)),
                        modifier = Modifier.clickable { onTestFeature() }
                    ) {
                        Text(
                            text = "⚡ Test AI",
                            color = Color(0xFF34D399),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = title,
                color = Color(0xFFF8FAFC),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = Color(0xFF94A3B8),
                fontSize = 11.sp
            )

            // Model Selector Dropdown or Custom Model ID TextField
            if (showCustomInput) {
                OutlinedTextField(
                    value = selectedModel,
                    onValueChange = onModelChange,
                    label = { Text("Custom Gemini Model ID", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = Color(0xFF1E293B),
                        focusedContainerColor = Color(0xFF070B14),
                        unfocusedContainerColor = Color(0xFF070B14),
                        focusedTextColor = Color(0xFFF8FAFC),
                        unfocusedTextColor = Color(0xFFE2E8F0)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Box(modifier = Modifier.fillMaxWidth()) {
                    val displayModel = modelPresets.firstOrNull { it.first == selectedModel }?.second
                        ?: "$selectedModel (Active Model)"
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF111827),
                        border = BorderStroke(1.dp, Color(0xFF334155)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { modelDropdownExpanded = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Assigned Gemini Model",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = displayModel,
                                    color = Color(0xFFF8FAFC),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Select Feature Model",
                                tint = accentColor
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = modelDropdownExpanded,
                        onDismissRequest = { modelDropdownExpanded = false },
                        modifier = Modifier.background(Color(0xFF0F172A))
                    ) {
                        modelPresets.forEach { (id, label) ->
                            val isSelected = id.equals(selectedModel, ignoreCase = true)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = label,
                                        color = if (isSelected) Color(0xFF34D399) else Color(0xFFF8FAFC),
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    onModelChange(id)
                                    modelDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // 4-Button Capability / Thinking Selector (Low | Med | High | XHigh)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Capability / Thinking Tier",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Active: ${selectedThinking.uppercase()} • ${selectedModel.take(24)}",
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                capTiers.forEach { (tierId, tierLabel) ->
                    val isSelected = selectedThinking.equals(tierId, ignoreCase = true) ||
                        (tierId == "MEDIUM" && selectedThinking.equals("MED", ignoreCase = true)) ||
                        (tierId == "XHIGH" && selectedThinking.equals("ULTRA", ignoreCase = true))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) accentColor.copy(alpha = 0.25f) else Color(0xFF111827),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) accentColor else Color(0xFF1E293B)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onThinkingChange(tierId) }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = tierLabel,
                                color = if (isSelected) Color.White else Color(0xFF94A3B8),
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthPillBadge(
    text: String,
    textColor: Color,
    bgColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Text(
                text = text,
                color = textColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun getClipboardText(context: Context): String {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    return cm?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
}
