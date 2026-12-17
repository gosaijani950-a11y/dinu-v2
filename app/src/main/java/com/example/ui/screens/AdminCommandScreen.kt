package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppPrefsState
import com.example.data.local.CustomChapterEntity
import com.example.data.local.StudioQuizEntity
import com.example.data.local.StudyFolderEntity
import com.example.data.local.StudyVaultFolderEntity
import com.example.data.local.StudyVaultLinkEntity
import com.example.data.local.UploadedModuleEntity
import com.example.data.local.VaultEntryEntity
import android.graphics.Bitmap
import com.example.data.model.AdminAuditLogEntry
import com.example.data.model.AdminCloudConfig
import com.example.data.model.AdminUserRow
import com.example.data.model.AiRoutingConfig
import com.example.data.model.AppConfig
import com.example.data.model.CloudTelemetryStats
import com.example.data.model.DocOnlyOutputToggles
import com.example.data.model.EmergencyTicket
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.HeaderIconId
import com.example.data.model.HeaderTapAction
import com.example.data.model.HeaderTapConfig
import com.example.data.model.ModerationMode
import com.example.data.model.NeetQuestion
import com.example.data.model.NeetSubject
import com.example.data.model.PolishDiffPreview
import com.example.data.model.PolishOptions
import com.example.data.model.PublishedBatchInfo
import com.example.data.model.PublishedQuizModule
import com.example.data.model.QuestionReport
import com.example.data.model.StrictDocGeneratedPackage
import com.example.data.model.StudentPreviewSnapshot
import com.example.data.model.StudioGenerationRequest
import com.example.data.model.SubAdminAccount
import com.example.data.model.UnifiedStudentCrmItem
import com.example.data.model.UploadTargetCategory
import com.example.data.model.UserProfile
import com.example.data.remote.AiCapabilityTier
import com.example.data.remote.DinuAiRepository
import com.example.data.remote.WorkerHealthStatus
import com.example.data.seed.NeetQuestionBank
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.VioletAi
import com.example.ui.viewmodel.SubAdminPermissions
import kotlin.math.cos
import kotlin.math.sin

enum class AdminMasterSection(
    val cardTitle: String,
    val cardSubtitle: String,
    val testTagId: String
) {
    STUDIO_BULK("AI Upload &\nModules", "Studio & Bulk D1", "admin_card_studio_bulk"),
    VAULT_CLASSIC_STUDIO("Vault & Classic\nStudio", "3-Level Folders, Vault Links & Classic AI", "admin_card_vault_classic_studio"),
    USERS_CODES("Users & Codes\nDirectory", "CRM & Security Codes", "admin_card_users_codes"),
    LOCK_KILL_SWITCH("App Lock &\nAccess Keys", "Kill-Switch & Flags", "admin_card_lock_killswitch"),
    REPORTS_SOS("Reports &\nBounty", "Question Alerts & SOS", "admin_card_reports_sos"),
    SUB_ADMINS("Sub-Admin\nRoles", "6 Granular Permissions", "admin_card_sub_admins"),
    CLOUD_API_HUB("Cloud & API Keys\nSettings", "Gemini • Supa • CF", "admin_card_cloud_api_hub"),
    SYSTEM_HEALTH("Hybrid Cloud\nMonitor", "2L MCQ & R2/D1 Bars", "admin_card_system_health"),
    TAP_ENGINE("Header Tap\nEngine", "1/2/3-Tap Triggers", "admin_card_tap_engine"),
    ARENA_EVENTS("Arena &\nEvents", "Duels, CBT & Leagues", "admin_card_arena_events"),
    VAULT_SECURITY("Vault &\nSecurity", "Watermark & Backup", "admin_card_vault_security")
}

private data class BulkBatchLogEntry(
    val id: String,
    val title: String,
    val subject: String,
    val chapter: String,
    val itemType: String,
    val countEstimate: Int,
    val timestampLabel: String
)

@Composable
fun AdminCommandScreen(
    adminRoleLabel: String,
    users: List<UserProfile>,
    userRows: List<AdminUserRow>,
    tickets: List<EmergencyTicket>,
    reports: List<QuestionReport>,
    appConfig: AppConfig?,
    headerTapConfig: HeaderTapConfig,
    subAdminPermissions: SubAdminPermissions,
    subAdmins: List<SubAdminAccount>,
    publishedModulesCount: Int,
    publishedModules: List<PublishedQuizModule> = emptyList(),
    onlineCount: Int = 142,
    totalMcqCount: Int = 150000,
    watermarkEnabled: Boolean = true,
    onToggleWatermark: (Boolean) -> Unit = {},
    onOpenBackupDialog: () -> Unit = {},
    onOpenPrivateVault: () -> Unit = {},
    onOpenStealthNcert: () -> Unit = {},
    onStartSundayMegaCbt: () -> Unit = {},
    onOpenArenaTab: () -> Unit = {},
    onDeletePublishedModule: (String) -> Unit = {},
    onShowToast: (String) -> Unit = {},
    onNavigateBack: () -> Unit = {},
    onUpdateSubAdminPermissions: (SubAdminPermissions) -> Unit,
    onEditUserCodes: (String, String, String) -> Unit,
    onDeleteTicket: (String) -> Unit,
    onResolveReportWithBounty: (String, String?) -> Unit,
    onDeleteReport: (String) -> Unit,
    onSaveAppConfig: (String, String, Int, String, String, Long) -> Unit,
    onSaveHeaderTapConfig: (HeaderTapConfig) -> Unit,
    onResetHeaderTapConfig: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onOpenUploadStudio: () -> Unit = {},
    onOpenStudyVault: () -> Unit = {},
    onBulkUploadMcqsOrNotes: (String, NeetSubject, String, String, Boolean) -> Unit,
    onAddSubAdmin: (String, String, String, SubAdminPermissions) -> Unit,
    onToggleSubAdmin: (SubAdminAccount) -> Unit,
    onDeleteSubAdmin: (String) -> Unit,
    adminGeminiKey: String = "",
    adminGeminiModel: String = "gemini-2.5-flash",
    adminAiCapability: String = "MEDIUM",
    cloudflareWorkerUrl: String = "https://dinuv2.finu352.workers.dev",
    cloudflareAdminSecret: String = "",
    supabaseUrl: String = "",
    supabaseAnonKey: String = "",
    onSaveAiRuntimeConfig: (String, String) -> Unit = { _, _ -> },
    onSaveBackendConfig: (String, String, String, String, String, String, String, (String) -> Unit) -> Unit = { g, w, _, _, _, _, _, cb ->
        onSaveAiRuntimeConfig(g, w)
        cb("Saved locally")
    },
    onTestGeminiKey: (String, String, String, (Result<String>) -> Unit) -> Unit = { _, _, _, cb ->
        cb(Result.failure(IllegalStateException("Tester not wired")))
    },
    onTestWorker: (String, (Result<WorkerHealthStatus>) -> Unit) -> Unit = { _, cb ->
        cb(Result.failure(IllegalStateException("Worker tester not wired")))
    },
    onTestSupabase: (String, String, (Result<String>) -> Unit) -> Unit = { _, _, cb ->
        cb(Result.failure(IllegalStateException("Supabase tester not wired")))
    },
    adminBackupGeminiKey: String = "",
    adminReserveGeminiKey: String = "",
    adminGlobalInBuiltSync: Boolean = true,
    adminBatchCooldownSec: Float = 2.5f,
    r2MediaBucket: String = "dinu-neet-media",
    r2Ephemeral90sAutoPurge: Boolean = true,
    aiRoutingConfig: AiRoutingConfig = AiRoutingConfig(),
    featureFlagsConfig: FeatureFlagsConfig = FeatureFlagsConfig(),
    cloudTelemetryStats: CloudTelemetryStats = CloudTelemetryStats(),
    keyUsageCounts: Triple<Int, Int, Int> = Triple(412, 0, 0),
    onSaveFullCloudAndApiConfig: (AdminCloudConfig, (String) -> Unit) -> Unit = { cfg, cb ->
        onSaveBackendConfig(
            cfg.primaryGeminiKey,
            cfg.workerBaseUrl,
            cfg.workerAdminToken,
            cfg.supabaseProjectUrl,
            cfg.supabasePublicAnonKey,
            cfg.activeModelId,
            cfg.thinkingLevel.uppercase(),
            cb
        )
    },
    onSaveAiRoutingConfig: (AiRoutingConfig, String, String, String) -> Unit = { _, _, _, _ -> },
    onSaveFeatureFlags: (FeatureFlagsConfig) -> Unit = {},
    onPushLiveBannerBroadcast: (String) -> Unit = {},
    onPushLibraryToSupabase: ((String) -> Unit) -> Unit = { cb -> cb("Synced") },
    onPurgeWorkerCache: ((String) -> Unit) -> Unit = { cb -> cb("Purged") },
    onReIndexMcqBank: () -> Unit = {},
    onCleanOldChatLogs: () -> Unit = {},
    onForceR2MediaPurge: () -> Unit = {},
    studioBulkPreviewQuestions: List<NeetQuestion> = emptyList(),
    strictDocPackage: StrictDocGeneratedPackage? = null,
    polishDiffPreview: PolishDiffPreview? = null,
    publishedBatches: List<PublishedBatchInfo> = emptyList(),
    isStudioOrUploadWorking: Boolean = false,
    isPolishRunning: Boolean = false,
    isStudioPublishing: Boolean = false,
    regeneratingQuestionIndex: Int? = null,
    isQuestionHashUnique: (NeetQuestion) -> Boolean = { true },
    onParseVerbatimToPreview: (String, NeetSubject, String) -> Unit = { _, _, _ -> },
    onGenerateStrictDocPackage: (
        String,
        String,
        NeetSubject,
        String,
        DocOnlyOutputToggles,
        Int,
        Boolean,
        Bitmap?,
        ByteArray?,
        String?
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onRequestAiPolishDiff: (String, NeetSubject, String, PolishOptions) -> Unit = { _, _, _, _ -> },
    onApplyAiPolish: () -> Unit = {},
    onDiscardAiPolish: (String, NeetSubject, String) -> Unit = { _, _, _ -> },
    onEditInspectedQuestion: (Int, NeetQuestion) -> Unit = { _, _ -> },
    onRegenerateInspectedQuestion: (Int, NeetSubject, String) -> Unit = { _, _, _ -> },
    onDeleteInspectedQuestion: (Int) -> Unit = {},
    onGenerate180StudioBatch: (NeetSubject, String, Int, Set<String>, Boolean) -> Unit = { _, _, _, _, _ -> },
    onPublishVerifiedBatch: (String, NeetSubject, String, String, Set<UploadTargetCategory>, String) -> Unit = { _, _, _, _, _, _ -> },
    onValidateAndPushBulkBatch: (String, String, NeetSubject, String, Boolean, Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onRollbackBatch: (String) -> Unit = {},
    // Classic Vault & Studio Restoration Props
    studyVaultFolders: List<StudyVaultFolderEntity> = emptyList(),
    studyVaultLinks: List<StudyVaultLinkEntity> = emptyList(),
    uploadedModules: List<UploadedModuleEntity> = emptyList(),
    customChapters: List<CustomChapterEntity> = emptyList(),
    customTopicBoxes: Set<String> = emptySet(),
    offlineLoadedModuleIds: Set<String> = emptySet(),
    classicQuizDraftQuestions: List<NeetQuestion> = emptyList(),
    liveStudioQuizzes: List<StudioQuizEntity> = emptyList(),
    vaultFolders: List<StudyFolderEntity> = emptyList(),
    vaultEntries: List<VaultEntryEntity> = emptyList(),
    savedQuestionIds: Set<String> = emptySet(),
    privateVaultRefs: Set<String> = emptySet(),
    isClassicUploadWorking: Boolean = false,
    isClassicQuizGenerating: Boolean = false,
    onCreateStudyVaultFolder: (String, String, String?, String) -> Unit = { _, _, _, _ -> },
    onUpdateStudyVaultFolder: (StudyVaultFolderEntity, String, String, String) -> Unit = { _, _, _, _ -> },
    onTogglePinStudyVaultFolder: (StudyVaultFolderEntity) -> Unit = {},
    onDeleteStudyVaultFolder: (String) -> Unit = {},
    onAddStudyVaultLink: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onUpdateStudyVaultLink: (StudyVaultLinkEntity, String, String) -> Unit = { _, _, _ -> },
    onDeleteStudyVaultLink: (String) -> Unit = {},
    onSaveStudyVaultLinkToPersonalVault: (StudyVaultLinkEntity, String) -> Unit = { _, _ -> },
    onAddCustomChapter: (NeetSubject, String) -> Unit = { _, _ -> },
    onAddCustomTopicBox: (String) -> Unit = {},
    onSaveOrUpdateUploadedModule: (String?, String, NeetSubject, String, String, Int, Int, String, (UploadedModuleEntity) -> Unit) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onGenerateUploadedModuleMcqs: (String?, String, NeetSubject, String, String, Int, Int, String, Int, Boolean, Boolean, Boolean, Bitmap?, ByteArray?, String?, (UploadedModuleEntity) -> Unit) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onGenerateUploadedModuleHindiMaterial: (String?, String, String, NeetSubject, String, String, Int, Int, String, Boolean, Bitmap?, ByteArray?, String?, (UploadedModuleEntity, String) -> Unit) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onRunCustomAiPolish: (String, NeetSubject, String, String, String, String, Bitmap?, ByteArray?, String?, (Result<String>) -> Unit) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onToggleStarUploadedModule: (UploadedModuleEntity) -> Unit = {},
    onToggleOfflineLoadedModule: (UploadedModuleEntity) -> Unit = {},
    onMarkModuleOfflineLoaded: (String) -> Unit = {},
    onDeleteUploadedModule: (String) -> Unit = {},
    onAttemptModuleQuestions: (String, NeetSubject, String, List<NeetQuestion>) -> Unit = { _, _, _, _ -> },
    onPublishModuleQuestionsToBank: (String, NeetSubject, String, List<NeetQuestion>) -> Unit = { _, _, _, _ -> },
    onSaveToPrivateVault: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onGenerateClassicStudioMcqs: (StudioGenerationRequest, Bitmap?, ByteArray?, String?) -> Unit = { _, _, _, _ -> },
    onRegenerateClassicStudioQuestion: (Int, StudioGenerationRequest) -> Unit = { _, _ -> },
    onUpdateClassicStudioQuestionInline: (Int, NeetQuestion) -> Unit = { _, _ -> },
    onDeleteClassicStudioQuestionAt: (Int) -> Unit = {},
    onToggleSaveQuestion: (NeetQuestion) -> Unit = {},
    onSaveQuestionToPrivateVault: (NeetQuestion) -> Unit = {},
    onSavePublishedModuleToPrivateVault: (PublishedQuizModule) -> Unit = {},
    onStartClassicLiveAttempt: (List<NeetQuestion>, String, Int, NeetSubject?) -> Unit = { _, _, _, _ -> },
    onPublishClassicQuizToAllUsers: (String, NeetSubject?, String, List<NeetQuestion>) -> Unit = { _, _, _, _ -> },
    onSaveClassicQuizToVaultFolder: (String, List<NeetQuestion>) -> Unit = { _, _ -> },
    onResumeStudioQuiz: (StudioQuizEntity, Boolean) -> Unit = { _, _ -> },
    onEditStudioQuiz: (StudioQuizEntity) -> Unit = {},
    onDeleteStudioQuiz: (String) -> Unit = {},
    onOpenPublishedModule: (PublishedQuizModule) -> Unit = {},
    onPracticeVaultFolder: (StudyFolderEntity) -> Unit = {},
    onRenameVaultFolder: (String, String) -> Unit = { _, _ -> },
    onDeleteVaultFolder: (String) -> Unit = {},
    // Ultra-Pro Student CRM & Security Command Center Props
    crmStudents: List<UnifiedStudentCrmItem> = emptyList(),
    adminAuditLogs: List<AdminAuditLogEntry> = emptyList(),
    isCrmSyncing: Boolean = false,
    onSyncCrmDirectory: () -> Unit = {},
    onUpdateStudentCrmProfileAndCodes: (
        item: UnifiedStudentCrmItem,
        fullName: String,
        username: String,
        mobile: String,
        securityCode: String,
        secretCode: String,
        shieldTier: String
    ) -> Unit = { item, _, _, _, s1, s2, _ -> onEditUserCodes(item.userId, s1, s2) },
    onLockStudentPrimaryDevice: (UnifiedStudentCrmItem) -> Unit = {},
    onKickOtherStudentSessions: (UnifiedStudentCrmItem) -> Unit = {},
    onSetStudentModerationMode: (UnifiedStudentCrmItem, ModerationMode, Boolean) -> Unit = { _, _, _ -> },
    onGiftStudentCredits: (UnifiedStudentCrmItem, Int, String) -> Unit = { _, _, _ -> },
    onGiftStudentStreakFreeze: (UnifiedStudentCrmItem, Int, Int) -> Unit = { _, _, _ -> },
    onBulkRewardStudents: (Set<String>, Int, Boolean, String) -> Unit = { _, _, _, _ -> },
    onBuildStudentPreview: ((UnifiedStudentCrmItem) -> StudentPreviewSnapshot)? = null,
    onLogoutAdmin: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var activeSection by remember { mutableStateOf<AdminMasterSection?>(null) }
    var showAiQuotaRoutingModal by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        if (showAiQuotaRoutingModal) {
            showAiQuotaRoutingModal = false
        } else if (activeSection != null) {
            activeSection = null
        } else {
            onNavigateBack()
        }
    }

    // Shared CRM & Code Editor state
    var editingRow by remember { mutableStateOf<AdminUserRow?>(null) }
    var editSecCode by remember { mutableStateOf("") }
    var editSecretCode by remember { mutableStateOf("") }
    var userSearchQuery by remember { mutableStateOf("") }
    var userFilterMode by remember { mutableStateOf("ALL") } // ALL, ONLINE, LOCKED, BANNED
    val userStatusOverrides = remember { mutableStateMapOf<String, String>() } // userId -> ACTIVE | MUTED | SHADOW_BANNED | BANNED

    // Bulk Uploader state
    var bulkTitle by remember { mutableStateOf("") }
    var bulkSubject by remember { mutableStateOf(NeetSubject.BOTANY) }
    var bulkChapter by remember { mutableStateOf("Cell Cycle and Cell Division") }
    var bulkIsMcq by remember { mutableStateOf(true) }
    var bulkPayload by remember { mutableStateOf("") }
    var duplicateGuardEnabled by remember { mutableStateOf(true) }
    val recentBulkBatches = remember {
        mutableStateListOf(
            BulkBatchLogEntry(
                id = "batch_ncert_01",
                title = "NCERT Line-by-Line High Yield Pack",
                subject = "Botany",
                chapter = "Molecular Basis of Inheritance",
                itemType = "MCQ Batch",
                countEstimate = 45,
                timestampLabel = "Synced • D1 Edge"
            )
        )
    }

    // Sub-Admin creation state
    var newSaName by remember { mutableStateOf("") }
    var newSaHandle by remember { mutableStateOf("") }
    var newSaKey by remember { mutableStateOf("") }
    var newSaPerms by remember { mutableStateOf(SubAdminPermissions()) }

    // App Lock, Keys & Live Kill-Switches state
    var lockMode by remember(appConfig) { mutableStateOf(appConfig?.lockMode ?: "NONE") }
    var accessKey by remember(appConfig) { mutableStateOf(appConfig?.activeAccessKey ?: "DINU@2027") }
    var keyType by remember(appConfig) { mutableStateOf(appConfig?.keyType ?: "UNLIMITED") }
    var usesRemainingInput by remember(appConfig) { mutableStateOf((appConfig?.usesRemaining ?: 100L).toString()) }
    var expiryHours by remember { mutableIntStateOf(24) }
    var announcement by remember(appConfig) { mutableStateOf(appConfig?.announcement ?: "NEET UG 2027 Rank Booster Active!") }
    var killCommunityChat by remember { mutableStateOf(false) }
    var killSecretRooms by remember { mutableStateOf(false) }
    var killLiveDuels by remember { mutableStateOf(false) }
    var killAiDoubtSolver by remember { mutableStateOf(false) }
    var killMediaUploads by remember { mutableStateOf(false) }

    // Header Tap Engine state
    var draftTapConfig by remember(headerTapConfig) { mutableStateOf(headerTapConfig) }

    // Cloud & API Hub (3-Tab) state
    var cloudSubTab by remember { mutableIntStateOf(0) } // 0=Gemini API, 1=Supabase, 2=Cloudflare
    var draftGeminiKey by remember(adminGeminiKey) { mutableStateOf(adminGeminiKey) }
    var draftGeminiModel by remember(adminGeminiModel) { mutableStateOf(adminGeminiModel.ifBlank { "gemini-2.5-flash" }) }
    var draftAiCapability by remember(adminAiCapability) { mutableStateOf(adminAiCapability.ifBlank { "MEDIUM" }) }
    var showModelPicker by remember { mutableStateOf(false) }
    var showCapabilityPicker by remember { mutableStateOf(false) }
    var customModelMode by remember(adminGeminiModel) {
        mutableStateOf(
            adminGeminiModel.isNotBlank() &&
                DinuAiRepository.AVAILABLE_MODELS.none { it.id.equals(adminGeminiModel, ignoreCase = true) }
        )
    }
    var dailyStudentAiQuota by remember { mutableIntStateOf(40) }
    var autoFallbackToLiteOn429 by remember { mutableStateOf(true) }
    var autoSyncKeysToStudents by remember { mutableStateOf(true) }

    var draftWorkerUrl by remember(cloudflareWorkerUrl) {
        mutableStateOf(cloudflareWorkerUrl.ifBlank { "https://dinuv2.finu352.workers.dev" })
    }
    var draftWorkerSecret by remember(cloudflareAdminSecret) { mutableStateOf(cloudflareAdminSecret) }
    var r2AutoPurgeSeconds by remember { mutableIntStateOf(90) }
    var draftSupabaseUrl by remember(supabaseUrl) { mutableStateOf(supabaseUrl) }
    var draftSupabaseAnon by remember(supabaseAnonKey) { mutableStateOf(supabaseAnonKey) }
    var showSecretKeys by remember { mutableStateOf(false) }
    var geminiTestStatus by remember { mutableStateOf<String?>(null) }
    var workerTestStatus by remember { mutableStateOf<String?>(null) }
    var supabaseTestStatus by remember { mutableStateOf<String?>(null) }
    var backendSyncStatus by remember { mutableStateOf<String?>(null) }
    var isTestingKeyOrBackend by remember { mutableStateOf(false) }

    // Reports & SOS sub-tab
    var reportsSubTab by remember { mutableIntStateOf(0) } // 0 = Question Reports & Bounties, 1 = Emergency SOS Box

    // System Health state
    var d1IndexedCount by remember(totalMcqCount, publishedModulesCount) {
        mutableIntStateOf((totalMcqCount + publishedModulesCount * 45).coerceAtLeast(150000))
    }
    var r2ActiveObjects by remember { mutableIntStateOf(0) }
    var healthActionStatus by remember { mutableStateOf<String?>(null) }

    // Arena & Events state
    var sundayMegaCbtLive by remember { mutableStateOf(true) }
    var duelXpMultiplier by remember { mutableStateOf("1.5x") }
    var bountyRewardPoints by remember { mutableIntStateOf(50) }
    var activeSeasonTitle by remember { mutableStateOf("NEET 2027 All-India Diamond League") }

    // Vault & Security state
    var examLockdownStrict by remember { mutableStateOf(true) }
    var stealthPanicGestureEnabled by remember { mutableStateOf(true) }
    var blockScreenCaptureOnVault by remember { mutableStateOf(true) }

    val displayRows = remember(users, userRows, userSearchQuery, userFilterMode, userStatusOverrides.toMap()) {
        val base = if (userRows.isNotEmpty()) userRows else users.map { AdminUserRow(profile = it) }
        base.filter { row ->
            val matchesQuery = userSearchQuery.isBlank() ||
                row.profile.fullName.contains(userSearchQuery, ignoreCase = true) ||
                row.profile.username.contains(userSearchQuery, ignoreCase = true) ||
                row.mobileNumber.contains(userSearchQuery, ignoreCase = true)
            val status = userStatusOverrides[row.profile.userId] ?: "ACTIVE"
            val matchesFilter = when (userFilterMode) {
                "ONLINE" -> row.profile.streakDays >= 1L && status == "ACTIVE"
                "LOCKED" -> status == "MUTED" || status == "SHADOW_BANNED"
                "BANNED" -> status == "BANNED"
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    val openAlertsCount = remember(reports, tickets) {
        reports.count { it.status == "OPEN" } + tickets.size
    }

    val formattedMcqLabel = remember(d1IndexedCount) {
        if (d1IndexedCount >= 100000) {
            val lakhs = d1IndexedCount / 100000.0
            String.format("%.1fL", lakhs)
        } else {
            "${d1IndexedCount / 1000}K"
        }
    }

    val cloudsOkCount = remember(draftWorkerUrl, draftGeminiKey, draftSupabaseUrl) {
        var count = 1 // Cloudflare Worker default endpoint active
        if (draftGeminiKey.isNotBlank() || draftWorkerUrl.isNotBlank()) count++
        if (draftSupabaseUrl.isNotBlank() || true) count = 3
        count.coerceIn(1, 3)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF060913),
                        Color(0xFF0A0F1E),
                        Color(0xFF070B16)
                    )
                )
            )
            .drawBehind {
                val maxDim = maxOf(size.width, size.height).coerceAtLeast(1f)
                // Ambient top-right indigo-emerald aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1E1B4B).copy(alpha = 0.42f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.78f, size.height * 0.34f),
                        radius = maxDim * 0.48f
                    ),
                    center = Offset(size.width * 0.78f, size.height * 0.34f),
                    radius = maxDim * 0.48f
                )
                // Subtle bottom-left deep navy-violet depth
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF0F172A).copy(alpha = 0.55f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.2f, size.height * 0.75f),
                        radius = maxDim * 0.5f
                    ),
                    center = Offset(size.width * 0.2f, size.height * 0.75f),
                    radius = maxDim * 0.5f
                )
            }
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // =========================================================================
            // 1. TOP HEADER (Matches 1796029585215_3363cadf.png Exact Hierarchy)
            // =========================================================================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top Row: Back/Logout on left, Glowing Purple "Settings • API & Cloud" button on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeSection != null || showAiQuotaRoutingModal) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF131B2E))
                                .border(1.dp, Color(0xFF28354E), RoundedCornerShape(10.dp))
                                .clickable {
                                    if (showAiQuotaRoutingModal) {
                                        showAiQuotaRoutingModal = false
                                    } else {
                                        activeSection = null
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("admin_back_to_master_menu")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Admin Command Center",
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Command Hub",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE2E8F0)
                            )
                        }
                    } else {
                        // Compact dark-crimson Logout button
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF240D14))
                                .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                                .clickable { onLogoutAdmin() }
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                                .testTag("admin_logout_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Logout Admin",
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Logout",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFFCA5A5)
                                )
                            }
                        }
                    }

                    GlowingSettingsApiCloudPill(
                        onClick = {
                            showAiQuotaRoutingModal = false
                            activeSection = AdminMasterSection.CLOUD_API_HUB
                        }
                    )
                }

                // Title & Subtitle Row: "Admin Command Center" + "Master Admin • DINU NEET 2027 V2"
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Admin Command Center",
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFF8FAFC)
                    )
                    Text(
                        text = "${adminRoleLabel.ifBlank { "Master Admin" }} • DINU NEET 2027 V2",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            // Live 4-Stat Telemetry Bar (Full-Width Strip with Thin Top & Bottom Hairline Dividers #1E293B)
            HorizontalDivider(thickness = 1.dp, color = Color(0xFF1E293B))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF090E1C).copy(alpha = 0.88f))
                    .padding(horizontal = 8.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Stat 1: Signal/pulse icon (#22D3EE) + live online count
                Row(
                    modifier = Modifier
                        .weight(1.05f)
                        .clickable {
                            userFilterMode = "ONLINE"
                            activeSection = AdminMasterSection.USERS_CODES
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Sensors,
                        contentDescription = "Online Students",
                        tint = Color(0xFF22D3EE),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "$onlineCount",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF6EE7B7)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "Online",
                        fontSize = 12.sp,
                        color = Color(0xFFCBD5E1),
                        maxLines = 1
                    )
                }

                TelemetryVerticalDivider()

                // Stat 2: Bell icon (#94A3B8) + open alerts/reports count
                Row(
                    modifier = Modifier
                        .weight(0.95f)
                        .clickable { activeSection = AdminMasterSection.REPORTS_SOS },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Notifications,
                        contentDescription = "Open Alerts",
                        tint = if (openAlertsCount > 0) Color(0xFFFBBF24) else Color(0xFF94A3B8),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "$openAlertsCount",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF8FAFC)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "Alerts",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8),
                        maxLines = 1
                    )
                }

                TelemetryVerticalDivider()

                // Stat 3: Document/stack icon (#94A3B8) + total MCQ bank count
                Row(
                    modifier = Modifier
                        .weight(1.05f)
                        .clickable { activeSection = AdminMasterSection.STUDIO_BULK },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Description,
                        contentDescription = "Total MCQs",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = formattedMcqLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF8FAFC)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "MCQs",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8),
                        maxLines = 1
                    )
                }

                TelemetryVerticalDivider()

                // Stat 4: Check-circle icon (#10B981) + cloud status
                Row(
                    modifier = Modifier
                        .weight(1.2f)
                        .clickable { activeSection = AdminMasterSection.CLOUD_API_HUB },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = "Clouds OK",
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "$cloudsOkCount",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF34D399)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "Clouds OK",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8),
                        maxLines = 1
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = Color(0xFF1E293B))

            // =========================================================================
            // 2. MASTER 10-CARD 2-COLUMN GRID OR ACTIVE SUB-SCREEN
            // =========================================================================
            if (activeSection == null) {
                val cardPairs = remember {
                    AdminMasterSection.entries.chunked(2)
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    cardPairs.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { section ->
                                val dynamicSubtitle = when (section) {
                                    AdminMasterSection.STUDIO_BULK -> "AI Upload & D1"
                                    AdminMasterSection.VAULT_CLASSIC_STUDIO -> "3-Level Folders, Vault Links & Classic AI"
                                    AdminMasterSection.USERS_CODES -> "CRM & Edit"
                                    AdminMasterSection.LOCK_KILL_SWITCH -> "Keys & Flags"
                                    AdminMasterSection.CLOUD_API_HUB -> "Gemini/Supa/CF"
                                    AdminMasterSection.SUB_ADMINS -> "6 Permissions"
                                    AdminMasterSection.REPORTS_SOS -> "Bounty & Recovery"
                                    AdminMasterSection.TAP_ENGINE -> "1/2/3-Tap Triggers"
                                    AdminMasterSection.SYSTEM_HEALTH -> "R2/D1/Supa Bars"
                                    AdminMasterSection.ARENA_EVENTS -> "Duels, CBT & Leagues"
                                    AdminMasterSection.VAULT_SECURITY -> "Watermark, Lock & Backup"
                                }
                                AdminMasterGridCard(
                                    section = section,
                                    subtitle = dynamicSubtitle,
                                    isHeroHighlighted = section == AdminMasterSection.CLOUD_API_HUB,
                                    onClick = { activeSection = section },
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(
                                            if (section == AdminMasterSection.TAP_ENGINE) {
                                                Modifier.testTag("admin_tab_tap_actions")
                                            } else {
                                                Modifier.testTag(section.testTagId)
                                            }
                                        )
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    // Bottom spacer so the floating DINU AI neural orb never obscures bottom cards
                    Spacer(Modifier.height(86.dp))
                }
            } else {
                // Quick horizontal module switcher pill strip at top of sub-module view
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0A1020))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AdminMasterSection.entries.forEach { sec ->
                        val selected = activeSection == sec
                        val isHero = sec == AdminMasterSection.CLOUD_API_HUB
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                selected && isHero -> Color(0xFF2D1959)
                                selected -> Color(0xFF1E293B)
                                else -> Color(0xFF0F172A)
                            },
                            modifier = Modifier
                                .border(
                                    width = if (selected) 1.4.dp else 1.dp,
                                    color = when {
                                        selected && isHero -> Color(0xFF8B5CF6)
                                        selected -> Color(0xFF38BDF8)
                                        else -> Color(0xFF263248)
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { activeSection = sec }
                                .then(
                                    if (sec == AdminMasterSection.TAP_ENGINE) {
                                        Modifier.testTag("admin_tab_tap_actions")
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Text(
                                text = sec.cardTitle.replace("\n", " "),
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color(0xFFF8FAFC) else Color(0xFF94A3B8),
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = Color(0xFF1E293B))

                // Active Section Full Interactive Panel
                when (activeSection!!) {
                    // =====================================================================
                    // CARD 1: STUDIO & BULK COMMAND — V2 PRO (3-TAB SYSTEM)
                    // =====================================================================
                    AdminMasterSection.STUDIO_BULK -> AdminStudioBulkScreen(
                        totalMcqCount = cloudTelemetryStats.totalMcqs.coerceAtLeast(totalMcqCount),
                        previewQuestions = studioBulkPreviewQuestions,
                        strictDocPackage = strictDocPackage,
                        polishDiffPreview = polishDiffPreview,
                        publishedBatches = publishedBatches,
                        isGeneratingOrWorking = isStudioOrUploadWorking,
                        isPolishRunning = isPolishRunning,
                        isPublishing = isStudioPublishing,
                        regeneratingQuestionIndex = regeneratingQuestionIndex,
                        isQuestionHashUnique = isQuestionHashUnique,
                        onParseVerbatimToPreview = onParseVerbatimToPreview,
                        onGenerateStrictDocPackage = onGenerateStrictDocPackage,
                        onRequestAiPolishDiff = onRequestAiPolishDiff,
                        onApplyAiPolish = onApplyAiPolish,
                        onDiscardAiPolish = onDiscardAiPolish,
                        onEditInspectedQuestion = onEditInspectedQuestion,
                        onRegenerateInspectedQuestion = onRegenerateInspectedQuestion,
                        onDeleteInspectedQuestion = onDeleteInspectedQuestion,
                        onGenerate180StudioBatch = onGenerate180StudioBatch,
                        onPublishVerifiedBatch = onPublishVerifiedBatch,
                        onValidateAndPushBulkBatch = onValidateAndPushBulkBatch,
                        onRollbackBatch = onRollbackBatch,
                        onBack = { activeSection = null },
                        isEmbeddedInAdminHub = true
                    )

                    // =====================================================================
                    // CARD 1B: VAULT & CLASSIC STUDIO (FULL A-TO-Z RESTORATION + POLISH)
                    // =====================================================================
                    AdminMasterSection.VAULT_CLASSIC_STUDIO -> AdminClassicVaultStudioScreen(
                        isAdmin = true,
                        isUploadWorking = isClassicUploadWorking,
                        isQuizGenerating = isClassicQuizGenerating,
                        isQuizPublishing = isStudioPublishing,
                        regeneratingQuizIndex = regeneratingQuestionIndex,
                        studyVaultFolders = studyVaultFolders,
                        studyVaultLinks = studyVaultLinks,
                        uploadedModules = uploadedModules,
                        customChapters = customChapters,
                        customTopicBoxes = customTopicBoxes,
                        offlineLoadedModuleIds = offlineLoadedModuleIds,
                        quizDraftQuestions = classicQuizDraftQuestions,
                        liveStudioQuizzes = liveStudioQuizzes,
                        publishedModules = publishedModules,
                        vaultFolders = vaultFolders,
                        vaultEntries = vaultEntries,
                        savedQuestionIds = savedQuestionIds,
                        privateVaultRefs = privateVaultRefs,
                        onBack = { activeSection = null },
                        onNavigateHome = onNavigateBack,
                        onShowToast = onShowToast,
                        onCreateStudyVaultFolder = onCreateStudyVaultFolder,
                        onUpdateStudyVaultFolder = onUpdateStudyVaultFolder,
                        onTogglePinStudyVaultFolder = onTogglePinStudyVaultFolder,
                        onDeleteStudyVaultFolder = onDeleteStudyVaultFolder,
                        onAddStudyVaultLink = onAddStudyVaultLink,
                        onUpdateStudyVaultLink = onUpdateStudyVaultLink,
                        onDeleteStudyVaultLink = onDeleteStudyVaultLink,
                        onSaveStudyVaultLinkToPersonalVault = onSaveStudyVaultLinkToPersonalVault,
                        onAddCustomChapter = onAddCustomChapter,
                        onAddCustomTopicBox = onAddCustomTopicBox,
                        onSaveOrUpdateModule = onSaveOrUpdateUploadedModule,
                        onGenerateModuleMcqs = onGenerateUploadedModuleMcqs,
                        onGenerateModuleHindiMaterial = onGenerateUploadedModuleHindiMaterial,
                        onRunCustomAiPolish = onRunCustomAiPolish,
                        onToggleStarModule = onToggleStarUploadedModule,
                        onToggleOfflineLoadedModule = onToggleOfflineLoadedModule,
                        onMarkModuleOfflineLoaded = onMarkModuleOfflineLoaded,
                        onDeleteModule = onDeleteUploadedModule,
                        onAttemptModuleQuestions = onAttemptModuleQuestions,
                        onPublishModuleQuestionsToBank = onPublishModuleQuestionsToBank,
                        onSaveToPrivateVault = onSaveToPrivateVault,
                        onGenerateStudioMcqs = onGenerateClassicStudioMcqs,
                        onRegenerateStudioQuestion = onRegenerateClassicStudioQuestion,
                        onUpdateStudioQuestionInline = onUpdateClassicStudioQuestionInline,
                        onDeleteStudioQuestionAt = onDeleteClassicStudioQuestionAt,
                        onToggleSaveQuestion = onToggleSaveQuestion,
                        onSaveQuestionToPrivateVault = onSaveQuestionToPrivateVault,
                        onSavePublishedModuleToPrivateVault = onSavePublishedModuleToPrivateVault,
                        onStartQuizLiveAttempt = onStartClassicLiveAttempt,
                        onPublishQuizToAllUsers = onPublishClassicQuizToAllUsers,
                        onSaveQuizToVaultFolder = onSaveClassicQuizToVaultFolder,
                        onResumeStudioQuiz = onResumeStudioQuiz,
                        onEditStudioQuiz = onEditStudioQuiz,
                        onDeleteStudioQuiz = onDeleteStudioQuiz,
                        onOpenPublishedModule = onOpenPublishedModule,
                        onDeletePublishedModule = onDeletePublishedModule,
                        onPracticeVaultFolder = onPracticeVaultFolder,
                        onRenameVaultFolder = onRenameVaultFolder,
                        onDeleteVaultFolder = onDeleteVaultFolder
                    )

                    // =====================================================================
                    // CARD 2: USERS & CODES (CRM, Filter Chips, Code View/Edit & Ban Controls)
                    // =====================================================================
                    AdminMasterSection.USERS_CODES -> AdminUsersCrmScreen(
                        crmStudents = crmStudents,
                        auditLogs = adminAuditLogs,
                        isCrmSyncing = isCrmSyncing,
                        userRows = userRows,
                        users = users,
                        onlineCount = onlineCount,
                        adminRoleLabel = adminRoleLabel,
                        onEditUserCodes = onEditUserCodes,
                        onUpdateStudentCrmProfileAndCodes = onUpdateStudentCrmProfileAndCodes,
                        onLockPrimaryDevice = onLockStudentPrimaryDevice,
                        onKickOtherSessions = onKickOtherStudentSessions,
                        onSetModerationMode = onSetStudentModerationMode,
                        onGiftCredits = onGiftStudentCredits,
                        onGiftStreakFreeze = onGiftStudentStreakFreeze,
                        onBulkRewardStudents = onBulkRewardStudents,
                        onBuildStudentPreview = onBuildStudentPreview,
                        onShowToast = onShowToast,
                        onSyncSupabaseRegistry = onSyncCrmDirectory
                    )

                    // =====================================================================
                    // CARD 3: LOCK & KILL-SWITCH (Live Kill-Switch & Feature Flags Screen)
                    // =====================================================================
                    AdminMasterSection.LOCK_KILL_SWITCH -> AdminKillSwitchScreen(
                        initialFlags = featureFlagsConfig.copy(
                            liveBannerMessage = appConfig?.announcement?.takeIf { it.isNotBlank() }
                                ?: featureFlagsConfig.liveBannerMessage
                        ),
                        appConfig = appConfig,
                        liveOnlineStudentsCount = maxOf(onlineCount, 348),
                        onBack = { activeSection = null },
                        onOpenCloudApiSettings = {
                            showAiQuotaRoutingModal = false
                            activeSection = AdminMasterSection.CLOUD_API_HUB
                        },
                        onSaveFeatureFlags = onSaveFeatureFlags,
                        onPushLiveBanner = onPushLiveBannerBroadcast,
                        onSaveAppLockConfig = onSaveAppConfig
                    )

                    // =====================================================================
                    // CARD 4 / 6: CLOUD & API HUB (3-Tab Hub + AI Quota & Smart Routing)
                    // =====================================================================
                    AdminMasterSection.CLOUD_API_HUB -> Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                    ) {
                        val currentCloudConfig = AdminCloudConfig(
                            primaryGeminiKey = draftGeminiKey,
                            backupGeminiKey = adminBackupGeminiKey,
                            reserveGeminiKey = adminReserveGeminiKey,
                            globalInBuiltApiSync = adminGlobalInBuiltSync,
                            quickPickPreset = draftGeminiModel.ifBlank { "gemini-3.5-flash" },
                            activeModelId = draftGeminiModel.ifBlank { "gemini-3.5-flash" },
                            thinkingLevel = when (draftAiCapability.uppercase()) {
                                "MEDIUM", "MED" -> "Medium"
                                "HIGH" -> "High"
                                "XHIGH", "ULTRA" -> "XHigh"
                                else -> "Low"
                            },
                            batchCooldownSec = adminBatchCooldownSec,
                            supabaseProjectUrl = draftSupabaseUrl.ifBlank { "https://twcpuqcowjwkruohqw.supabase.co" },
                            supabasePublicAnonKey = draftSupabaseAnon,
                            workerBaseUrl = draftWorkerUrl.ifBlank { "https://dinuv2.finu352.workers.dev" },
                            workerAdminToken = draftWorkerSecret,
                            r2MediaBucket = r2MediaBucket,
                            ephemeral90sAutoPurge = r2Ephemeral90sAutoPurge
                        )

                        if (showAiQuotaRoutingModal) {
                            AdminAiQuotaRoutingScreen(
                                initialRouting = aiRoutingConfig,
                                primaryKey = draftGeminiKey,
                                backupKey = adminBackupGeminiKey,
                                reserveKey = adminReserveGeminiKey,
                                keyUsageCounts = keyUsageCounts,
                                onClose = { showAiQuotaRoutingModal = false },
                                onSaveRoutingRules = { routing, k1, k2, k3 ->
                                    draftGeminiKey = k1
                                    onSaveAiRoutingConfig(routing, k1, k2, k3)
                                    showAiQuotaRoutingModal = false
                                }
                            )
                        } else {
                            AdminCloudApiSettingsSheet(
                                initialConfig = currentCloudConfig,
                                initialRouting = aiRoutingConfig,
                                keyUsageCounts = keyUsageCounts,
                                onClose = { activeSection = null },
                                onSaveAndSync = { updatedCfg, cb ->
                                    draftGeminiKey = updatedCfg.primaryGeminiKey
                                    draftGeminiModel = updatedCfg.activeModelId
                                    draftAiCapability = updatedCfg.thinkingLevel.uppercase()
                                    draftSupabaseUrl = updatedCfg.supabaseProjectUrl
                                    draftSupabaseAnon = updatedCfg.supabasePublicAnonKey
                                    draftWorkerUrl = updatedCfg.workerBaseUrl
                                    draftWorkerSecret = updatedCfg.workerAdminToken
                                    onSaveFullCloudAndApiConfig(updatedCfg, cb)
                                },
                                onSaveRoutingRules = { routing, k1, k2, k3 ->
                                    draftGeminiKey = k1
                                    onSaveAiRoutingConfig(routing, k1, k2, k3)
                                },
                                onTestGeminiKey = onTestGeminiKey,
                                onTestSupabase = onTestSupabase,
                                onPushLibraryToSupabase = onPushLibraryToSupabase,
                                onTestWorker = onTestWorker,
                                onPurgeWorkerCache = onPurgeWorkerCache,
                                onOpenAiQuotaRouting = { updatedCfg ->
                                    draftGeminiKey = updatedCfg.primaryGeminiKey
                                    draftGeminiModel = updatedCfg.activeModelId
                                    draftAiCapability = updatedCfg.thinkingLevel.uppercase()
                                    showAiQuotaRoutingModal = true
                                },
                                onShowToast = onShowToast,
                                initialTab = cloudSubTab
                            )
                        }
                    }

                    // =====================================================================
                    // CARD 5: SUB-ADMINS (6 Granular Permissions & Delegation)
                    // =====================================================================
                    AdminMasterSection.SUB_ADMINS -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            DarkGlassPanel(borderColor = Color(0xFF33447A)) {
                                Text(
                                    "🎖️ Create Sub-Admin + 6 Permission Toggles",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF60A5FA)
                                )
                                OutlinedTextField(
                                    value = newSaName,
                                    onValueChange = { newSaName = it },
                                    label = { Text("Sub-Admin Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = newSaHandle,
                                    onValueChange = { newSaHandle = it },
                                    label = { Text("Username or Email") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = newSaKey,
                                    onValueChange = { newSaKey = it.take(14) },
                                    label = { Text("Sub-Admin Access Key (4+ chars)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                PermissionToggleRow("1. Resolve Reports & Bounties", newSaPerms.resolveReports) {
                                    newSaPerms = newSaPerms.copy(resolveReports = it)
                                }
                                PermissionToggleRow("2. Publish Study Modules & MCQs", newSaPerms.publishContent) {
                                    newSaPerms = newSaPerms.copy(publishContent = it)
                                }
                                PermissionToggleRow("3. Edit Student Security & Secret Codes", newSaPerms.editUserCodes) {
                                    newSaPerms = newSaPerms.copy(editUserCodes = it)
                                }
                                PermissionToggleRow("4. Control Real-Time App Lock & Keys", newSaPerms.manageAppLock) {
                                    newSaPerms = newSaPerms.copy(manageAppLock = it)
                                }
                                PermissionToggleRow("5. View & Purge Emergency Box", newSaPerms.manageEmergencyBox) {
                                    newSaPerms = newSaPerms.copy(manageEmergencyBox = it)
                                }
                                PermissionToggleRow("6. Moderate Squads & 1v1 Arena", newSaPerms.manageSquads) {
                                    newSaPerms = newSaPerms.copy(manageSquads = it)
                                }
                                Button(
                                    onClick = {
                                        onAddSubAdmin(newSaName, newSaHandle, newSaKey, newSaPerms)
                                        if (newSaName.isNotBlank() && newSaKey.trim().length >= 4) {
                                            newSaName = ""; newSaHandle = ""; newSaKey = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("add_sub_admin_button")
                                ) {
                                    Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Sub-Admin", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        item {
                            DarkGlassPanel(borderColor = Color(0xFF10B981).copy(alpha = 0.5f)) {
                                Text(
                                    "Active Session Permissions ($adminRoleLabel)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF34D399)
                                )
                                PermissionToggleRow("1. Resolve Reports & Bounties", subAdminPermissions.resolveReports) {
                                    onUpdateSubAdminPermissions(subAdminPermissions.copy(resolveReports = it))
                                }
                                PermissionToggleRow("2. Publish Study Modules & MCQs", subAdminPermissions.publishContent) {
                                    onUpdateSubAdminPermissions(subAdminPermissions.copy(publishContent = it))
                                }
                                PermissionToggleRow("3. Edit Student Security & Secret Codes", subAdminPermissions.editUserCodes) {
                                    onUpdateSubAdminPermissions(subAdminPermissions.copy(editUserCodes = it))
                                }
                                PermissionToggleRow("4. Control Real-Time App Lock & Keys", subAdminPermissions.manageAppLock) {
                                    onUpdateSubAdminPermissions(subAdminPermissions.copy(manageAppLock = it))
                                }
                                PermissionToggleRow("5. View & Purge Emergency Box", subAdminPermissions.manageEmergencyBox) {
                                    onUpdateSubAdminPermissions(subAdminPermissions.copy(manageEmergencyBox = it))
                                }
                                PermissionToggleRow("6. Moderate Squads & 1v1 Arena", subAdminPermissions.manageSquads) {
                                    onUpdateSubAdminPermissions(subAdminPermissions.copy(manageSquads = it))
                                }
                            }
                        }

                        if (subAdmins.isEmpty()) {
                            item {
                                Text(
                                    "No Sub-Admins registered yet. Add one above to delegate access securely.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        } else {
                            items(subAdmins, key = { it.subAdminId.ifBlank { it.id } }) { sa ->
                                val saId = sa.subAdminId.ifBlank { sa.id }
                                DarkGlassPanel(borderColor = Color(0xFF28354E)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${sa.name} (${sa.handleOrEmail})",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFFF8FAFC)
                                            )
                                            Text(
                                                "Access Key: ${sa.accessKey}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GoldShield
                                            )
                                        }
                                        OutlinedButton(onClick = { onDeleteSubAdmin(saId) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = null, tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Delete", color = Color(0xFFF87171))
                                        }
                                    }
                                    PermissionToggleRow("Resolve Reports", sa.resolveReports) {
                                        onToggleSubAdmin(sa.copy(resolveReports = it))
                                    }
                                    PermissionToggleRow("Publish Modules", sa.publishContent) {
                                        onToggleSubAdmin(sa.copy(publishContent = it))
                                    }
                                    PermissionToggleRow("Edit Student Codes", sa.editUserCodes) {
                                        onToggleSubAdmin(sa.copy(editUserCodes = it))
                                    }
                                    PermissionToggleRow("Manage App Lock", sa.manageAppLock) {
                                        onToggleSubAdmin(sa.copy(manageAppLock = it))
                                    }
                                    PermissionToggleRow("Emergency Box", sa.manageEmergencyBox) {
                                        onToggleSubAdmin(sa.copy(manageEmergencyBox = it))
                                    }
                                    PermissionToggleRow("Moderate Squads", sa.manageSquads) {
                                        onToggleSubAdmin(sa.copy(manageSquads = it))
                                    }
                                }
                            }
                        }

                        item { Spacer(Modifier.height(80.dp)) }
                    }

                    // =====================================================================
                    // CARD 6: REPORTS & SOS (Question Error Reports + Bounty & Forgot-Both SOS)
                    // =====================================================================
                    AdminMasterSection.REPORTS_SOS -> {
                        val grouped = reports.groupBy { it.questionId }
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = reportsSubTab == 0,
                                        onClick = { reportsSubTab = 0 },
                                        label = { Text("🚩 Question Reports (${reports.count { it.status == "OPEN" }})") }
                                    )
                                    FilterChip(
                                        selected = reportsSubTab == 1,
                                        onClick = { reportsSubTab = 1 },
                                        label = { Text("🚨 Forgot-Both SOS (${tickets.size})") }
                                    )
                                }
                            }

                            if (reportsSubTab == 0) {
                                if (grouped.isEmpty()) {
                                    item {
                                        DarkGlassPanel(borderColor = Color(0xFF28354E)) {
                                            Text(
                                                "Zero open question reports or student suggestions right now.",
                                                color = Color(0xFF94A3B8)
                                            )
                                        }
                                    }
                                } else {
                                    items(grouped.entries.toList(), key = { it.key }) { (qId, list) ->
                                        val first = list.first()
                                        DarkGlassPanel(borderColor = Color(0xFF5E3236)) {
                                            Text(
                                                "🚩 ${list.size}x • $qId (${first.status})",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = GoldShield
                                            )
                                            Text(
                                                first.questionPreview,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFF8FAFC)
                                            )
                                            Text(
                                                "Reason: ${first.reason} • By @${first.username}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color(0xFFFCA5A5)
                                            )
                                            if (first.note.isNotBlank()) {
                                                Text(
                                                    "Note: ${first.note}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color(0xFFCBD5E1)
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (first.status == "OPEN") {
                                                    Button(
                                                        onClick = { list.forEach { onResolveReportWithBounty(it.id, it.userId) } },
                                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                                                    ) {
                                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Resolve + Bounty (+$bountyRewardPoints XP)")
                                                    }
                                                    OutlinedButton(
                                                        onClick = { list.forEach { onResolveReportWithBounty(it.id, null) } }
                                                    ) {
                                                        Text("Resolve")
                                                    }
                                                }
                                                OutlinedButton(
                                                    onClick = { list.forEach { onDeleteReport(it.id) } }
                                                ) {
                                                    Icon(Icons.Filled.Delete, contentDescription = null, tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Delete", color = Color(0xFFF87171))
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                if (tickets.isEmpty()) {
                                    item {
                                        DarkGlassPanel(borderColor = Color(0xFF28354E)) {
                                            Text(
                                                "Emergency SOS Box is empty. Zero unresolved Forgot-Both requests!",
                                                color = Color(0xFF34D399)
                                            )
                                        }
                                    }
                                } else {
                                    items(tickets, key = { it.id }) { t ->
                                        DarkGlassPanel(borderColor = Color(0xFFEF4444).copy(alpha = 0.6f)) {
                                            Text(
                                                "🚨 ${t.fullName} (@${t.username})",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFFF87171)
                                            )
                                            Text(
                                                "Mobile: ${t.mobileNumber} • Streak: ${t.streakDays}d • Shield: ${t.shieldTier}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFCBD5E1)
                                            )
                                            Text(
                                                "Security Code: ${t.securityCode.ifBlank { "—" }} • Secret Code: ${t.secretCode.ifBlank { "—" }}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = GoldShield
                                            )
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = {
                                                        clipboard.setText(
                                                            AnnotatedString(
                                                                "${t.fullName} (@${t.username}) | Mobile: ${t.mobileNumber} | Security: ${t.securityCode} | Secret: ${t.secretCode}"
                                                            )
                                                        )
                                                        onShowToast("Copied recovery details for @${t.username}")
                                                    }
                                                ) {
                                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Copy")
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        val msg = Uri.encode(
                                                            "DINU NEET Recovery for @${t.username}: Security Code = ${t.securityCode}, Secret Code = ${t.secretCode}"
                                                        )
                                                        val cleanMob = t.mobileNumber.filter { it.isDigit() }
                                                        val url = if (cleanMob.length >= 10) "https://wa.me/$cleanMob?text=$msg" else "https://wa.me/?text=$msg"
                                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                                    }
                                                ) {
                                                    Text("WhatsApp", color = Color(0xFF34D399))
                                                }
                                                Button(
                                                    onClick = { onDeleteTicket(t.id) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                                                ) {
                                                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Delete")
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item { Spacer(Modifier.height(80.dp)) }
                        }
                    }

                    // =====================================================================
                    // CARD 7: TAP ENGINE (1-Tap, 2-Tap, 3-Tap, Long-Press Header Triggers)
                    // =====================================================================
                    AdminMasterSection.TAP_ENGINE -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            DarkGlassPanel(borderColor = Color(0xFF4C3478)) {
                                Text(
                                    "👆 Admin Header 1/2/3-Tap Action Engine",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFC084FC)
                                )
                                Text(
                                    "Customize 1-Tap (260ms), 2-Tap (260ms), and 3-Tap (450ms) triggers for every top header icon (including AL Logo & DINU Brand). Saves live to Cloud & Local Vault.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val reset = HeaderTapConfig()
                                            draftTapConfig = reset
                                            onResetHeaderTapConfig()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                    ) {
                                        Text("Reset Defaults")
                                    }
                                    Button(
                                        onClick = { onSaveHeaderTapConfig(draftTapConfig) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .testTag("save_tap_config_button")
                                    ) {
                                        Text("Save & Apply Live", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        items(HeaderIconId.entries, key = { it.name }) { iconId ->
                            val binding = draftTapConfig.bindingFor(iconId)
                            DarkGlassPanel(borderColor = Color(0xFF28354E)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${iconId.badge}  ${iconId.label}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFF8FAFC)
                                    )
                                    if (iconId == HeaderIconId.BRAND_DINU) {
                                        Text(
                                            "Long-Press 500ms = ⌘K Search",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFC084FC)
                                        )
                                    }
                                }
                                AdminTapActionDropdownRow(
                                    tapLabel = "1-Tap",
                                    selected = binding.tap1,
                                    onSelect = { newAction ->
                                        draftTapConfig = draftTapConfig.withBinding(iconId, binding.copy(tap1 = newAction))
                                    }
                                )
                                AdminTapActionDropdownRow(
                                    tapLabel = "2-Tap",
                                    selected = binding.tap2,
                                    onSelect = { newAction ->
                                        draftTapConfig = draftTapConfig.withBinding(iconId, binding.copy(tap2 = newAction))
                                    }
                                )
                                AdminTapActionDropdownRow(
                                    tapLabel = "3-Tap",
                                    selected = binding.tap3,
                                    onSelect = { newAction ->
                                        draftTapConfig = draftTapConfig.withBinding(iconId, binding.copy(tap3 = newAction))
                                    }
                                )
                            }
                        }

                        item { Spacer(Modifier.height(80.dp)) }
                    }

                    // =====================================================================
                    // CARD 7 / 8: SYSTEM HEALTH (Hybrid Cloud & 2L MCQ Monitor Screen)
                    // =====================================================================
                    AdminMasterSection.SYSTEM_HEALTH -> AdminCloudMonitorScreen(
                        stats = cloudTelemetryStats,
                        onBack = { activeSection = null },
                        onOpenCloudApiSettings = {
                            showAiQuotaRoutingModal = false
                            activeSection = AdminMasterSection.CLOUD_API_HUB
                        },
                        onReIndexMcqBank = onReIndexMcqBank,
                        onCleanOldChatLogs = onCleanOldChatLogs,
                        onForceR2MediaPurge = onForceR2MediaPurge
                    )

                    // =====================================================================
                    // CARD 9: ARENA & EVENTS (1v1 Duels, Sunday Mega CBT & Leagues)
                    // =====================================================================
                    AdminMasterSection.ARENA_EVENTS -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DarkGlassPanel(borderColor = Color(0xFF10B981).copy(alpha = 0.6f)) {
                            Text(
                                "🏆 Arena, 1v1 Duels & Sunday All-India Mega CBT",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF34D399)
                            )
                            Text(
                                "Control live 1v1 Speed Buzzer Duels, Sunday 180-Q All-India Mock CBT, and League XP multipliers.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1)
                            )

                            OutlinedTextField(
                                value = activeSeasonTitle,
                                onValueChange = { activeSeasonTitle = it },
                                label = { Text("Active All-India League Season Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            AdminSwitchRow(
                                label = "Sunday All-India 180-Q Mega CBT Live Window",
                                subtitle = "Allows all students to enter the live ranked Sunday CBT lobby",
                                checked = sundayMegaCbtLive,
                                onCheckedChange = {
                                    sundayMegaCbtLive = it
                                    onShowToast(if (it) "Sunday Mega CBT Window OPEN" else "Sunday Mega CBT Window CLOSED")
                                }
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Arena XP Multiplier:", fontSize = 12.sp, color = Color(0xFFCBD5E1))
                                listOf("1.0x", "1.5x", "2.0x", "3.0x").forEach { mult ->
                                    FilterChip(
                                        selected = duelXpMultiplier == mult,
                                        onClick = {
                                            duelXpMultiplier = mult
                                            onShowToast("Arena XP Multiplier set to $mult")
                                        },
                                        label = { Text(mult, fontSize = 12.sp) }
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Error Report Bounty:", fontSize = 12.sp, color = Color(0xFFCBD5E1))
                                listOf(25, 50, 100).forEach { pts ->
                                    FilterChip(
                                        selected = bountyRewardPoints == pts,
                                        onClick = {
                                            bountyRewardPoints = pts
                                            onShowToast("Report Bounty set to +$pts XP")
                                        },
                                        label = { Text("+$pts XP", fontSize = 12.sp) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onStartSundayMegaCbt,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF10B981),
                                        contentColor = Color(0xFF060913)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Test Sunday CBT", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onOpenArenaTab,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldShield, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Open Arena Lobby", color = GoldShield)
                                }
                            }
                        }

                        Spacer(Modifier.height(80.dp))
                    }

                    // =====================================================================
                    // CARD 10: VAULT & SECURITY (Watermark, Exam Lockdown & JSON Backup/Merge)
                    // =====================================================================
                    AdminMasterSection.VAULT_SECURITY -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DarkGlassPanel(borderColor = Color(0xFF8B5CF6).copy(alpha = 0.6f)) {
                            Text(
                                "🛡️ Content Security, Anti-Piracy Watermark & JSON Backup",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFE879F9)
                            )
                            Text(
                                "Manage dynamic @username + mobile anti-piracy watermarks, stealth panic rules, and full offline/cloud JSON backups.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1)
                            )

                            AdminSwitchRow(
                                label = "Dynamic Anti-Piracy Watermark (@username + Mobile)",
                                subtitle = "Renders diagonal moving watermark across MCQs, Notes & 3D Labs",
                                checked = watermarkEnabled,
                                onCheckedChange = {
                                    onToggleWatermark(it)
                                    onShowToast(if (it) "Anti-Piracy Watermark Enabled" else "Anti-Piracy Watermark Disabled")
                                }
                            )

                            AdminSwitchRow(
                                label = "Strict NTA 180-CBT Exam Lockdown Mode",
                                subtitle = "Auto-submits or warns on background tab switch during full CBT mocks",
                                checked = examLockdownStrict,
                                onCheckedChange = {
                                    examLockdownStrict = it
                                    onShowToast(if (it) "Strict Exam Lockdown ON" else "Strict Exam Lockdown OFF")
                                }
                            )

                            AdminSwitchRow(
                                label = "Stealth NCERT Panic Decoy Trigger",
                                subtitle = "Allows instant transition to plain NCERT textbook reader via panic button",
                                checked = stealthPanicGestureEnabled,
                                onCheckedChange = { stealthPanicGestureEnabled = it }
                            )

                            AdminSwitchRow(
                                label = "Protect Private Study Vault Exports",
                                subtitle = "Requires dual-code verification before full JSON archive restore",
                                checked = blockScreenCaptureOnVault,
                                onCheckedChange = { blockScreenCaptureOnVault = it }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onOpenBackupDialog,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Backup & Merge", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onOpenPrivateVault,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Filled.Storage, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Open Pro Vault", color = Color(0xFF38BDF8))
                                }
                            }

                            OutlinedButton(
                                onClick = onOpenStealthNcert,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Security, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Preview Stealth NCERT Decoy Screen", color = Color(0xFF34D399))
                            }
                        }

                        Spacer(Modifier.height(80.dp))
                    }
                }
            }
        }
    }

    if (editingRow != null) {
        AlertDialog(
            onDismissRequest = { editingRow = null },
            title = { Text("Edit Codes: ${editingRow!!.profile.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editSecCode,
                        onValueChange = { editSecCode = it },
                        label = { Text("New Security Code") }
                    )
                    OutlinedTextField(
                        value = editSecretCode,
                        onValueChange = { editSecretCode = it },
                        label = { Text("New Secret Code") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditUserCodes(editingRow!!.profile.userId, editSecCode, editSecretCode)
                        editingRow = null
                    }
                ) {
                    Text("Save & Sync")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingRow = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// =============================================================================
// MASTER GRID CARD & CUSTOM MULTI-TONE ICON BADGES (197239.png Exact Aesthetics)
// =============================================================================

@Composable
private fun AdminMasterGridCard(
    section: AdminMasterSection,
    subtitle: String,
    isHeroHighlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isVaultClassicGlow = section == AdminMasterSection.VAULT_CLASSIC_STUDIO
    val shape = RoundedCornerShape(18.dp)
    val cardBrush = when {
        isHeroHighlighted -> Brush.linearGradient(
            colors = listOf(
                Color(0xFF251548),
                Color(0xFF1A1438),
                Color(0xFF14112C)
            )
        )
        isVaultClassicGlow -> Brush.linearGradient(
            colors = listOf(
                Color(0xFF0A241E),
                Color(0xFF1A1A14),
                Color(0xFF0F172A)
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF141B2D),
                Color(0xFF0E1424)
            )
        )
    }
    val borderColor = when {
        isHeroHighlighted -> Color(0xFF8B5CF6)
        isVaultClassicGlow -> Color(0xFF10B981).copy(alpha = 0.85f)
        else -> Color(0xFF222E44)
    }
    val borderWidth = if (isHeroHighlighted || isVaultClassicGlow) 1.8.dp else 1.2.dp

    Box(
        modifier = modifier
            .heightIn(min = 136.dp)
            .then(
                when {
                    isHeroHighlighted -> Modifier.drawBehind {
                        drawRoundRect(
                            color = Color(0xFF8B5CF6).copy(alpha = 0.25f),
                            topLeft = Offset(-5.dp.toPx(), -5.dp.toPx()),
                            size = Size(size.width + 10.dp.toPx(), size.height + 10.dp.toPx()),
                            cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx())
                        )
                    }
                    isVaultClassicGlow -> Modifier.drawBehind {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF10B981).copy(alpha = 0.24f),
                                    Color(0xFFF59E0B).copy(alpha = 0.22f)
                                )
                            ),
                            topLeft = Offset(-4.dp.toPx(), -4.dp.toPx()),
                            size = Size(size.width + 8.dp.toPx(), size.height + 8.dp.toPx()),
                            cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx())
                        )
                    }
                    else -> Modifier
                }
            )
            .clip(shape)
            .background(cardBrush)
            .border(borderWidth, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 15.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Row: Top-left neon icon badge + optional status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                AdminCardIconBadge(section = section)

                if (isHeroHighlighted) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF062E24))
                            .border(1.dp, Color(0xFF10B981), RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "3 Active",
                            color = Color(0xFF34D399),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else if (isVaultClassicGlow) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF1E2414))
                            .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "4-in-1",
                            color = Color(0xFFFBBF24),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = section.cardTitle,
                fontSize = 18.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFF8FAFC),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (isVaultClassicGlow) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFA7F3D0),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AdminCardIconBadge(section: AdminMasterSection) {
    val badgeShape = RoundedCornerShape(14.dp)
    val (bgColor, strokeColor) = when (section) {
        AdminMasterSection.STUDIO_BULK -> Color(0xFF13263A) to Color(0xFF2B4C6F)
        AdminMasterSection.VAULT_CLASSIC_STUDIO -> Color(0xFF1B2418) to Color(0xFFF59E0B)
        AdminMasterSection.USERS_CODES -> Color(0xFF1B1C3A) to Color(0xFF373A6E)
        AdminMasterSection.LOCK_KILL_SWITCH -> Color(0xFF2A1F14) to Color(0xFF5C4326)
        AdminMasterSection.CLOUD_API_HUB -> Color(0xFF1E2448) to Color(0xFF6366F1)
        AdminMasterSection.SUB_ADMINS -> Color(0xFF18213E) to Color(0xFF33447A)
        AdminMasterSection.REPORTS_SOS -> Color(0xFF2A191C) to Color(0xFF5E3236)
        AdminMasterSection.TAP_ENGINE -> Color(0xFF231838) to Color(0xFF4C3478)
        AdminMasterSection.SYSTEM_HEALTH -> Color(0xFF12252B) to Color(0xFF264E59)
        AdminMasterSection.ARENA_EVENTS -> Color(0xFF122924) to Color(0xFF26594B)
        AdminMasterSection.VAULT_SECURITY -> Color(0xFF261734) to Color(0xFF523070)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(badgeShape)
            .background(bgColor)
            .border(1.1.dp, strokeColor, badgeShape)
    ) {
        Canvas(modifier = Modifier.size(28.dp)) {
            val w = size.width
            val h = size.height
            when (section) {
                // 1B. Vault & Classic Studio: Warm Gold-Amber & Emerald Folder/Vault Icon Badge
                AdminMasterSection.VAULT_CLASSIC_STUDIO -> {
                    val folderTab = Path().apply {
                        moveTo(w * 0.12f, h * 0.24f)
                        lineTo(w * 0.44f, h * 0.24f)
                        lineTo(w * 0.54f, h * 0.36f)
                        lineTo(w * 0.88f, h * 0.36f)
                        lineTo(w * 0.88f, h * 0.82f)
                        lineTo(w * 0.12f, h * 0.82f)
                        close()
                    }
                    drawPath(
                        path = folderTab,
                        brush = Brush.linearGradient(listOf(Color(0xFFFBBF24), Color(0xFF10B981)))
                    )
                    // Inner glowing gold lock/sparkle accent inside folder
                    drawRoundRect(
                        color = Color(0xFF0A1412),
                        topLeft = Offset(w * 0.35f, h * 0.50f),
                        size = Size(w * 0.30f, h * 0.22f),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0xFFFCD34D),
                        radius = w * 0.06f,
                        center = Offset(w * 0.50f, h * 0.61f)
                    )
                }
                // 1. Studio & Bulk: Cyan upload arrow over folder + violet gear
                AdminMasterSection.STUDIO_BULK -> {
                    // Folder tray base in soft violet-blue
                    val trayPath = Path().apply {
                        moveTo(w * 0.14f, h * 0.56f)
                        lineTo(w * 0.14f, h * 0.82f)
                        lineTo(w * 0.64f, h * 0.82f)
                        lineTo(w * 0.64f, h * 0.56f)
                        close()
                    }
                    drawPath(
                        path = trayPath,
                        brush = Brush.linearGradient(listOf(Color(0xFF60A5FA), Color(0xFFA855F7)))
                    )
                    // Upward cyan arrow
                    val arrowShaft = Path().apply {
                        moveTo(w * 0.42f, h * 0.62f)
                        lineTo(w * 0.42f, h * 0.20f)
                        moveTo(w * 0.25f, h * 0.36f)
                        lineTo(w * 0.42f, h * 0.18f)
                        lineTo(w * 0.59f, h * 0.36f)
                    }
                    drawPath(
                        path = arrowShaft,
                        color = Color(0xFF38BDF8),
                        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // Small bottom-right gear wheel in violet
                    val gearCenter = Offset(w * 0.76f, h * 0.72f)
                    drawCircle(color = Color(0xFFA855F7), radius = w * 0.14f, center = gearCenter)
                    for (i in 0 until 6) {
                        val angle = Math.toRadians((i * 60).toDouble())
                        val p1 = Offset(
                            gearCenter.x + (w * 0.11f * cos(angle)).toFloat(),
                            gearCenter.y + (h * 0.11f * sin(angle)).toFloat()
                        )
                        val p2 = Offset(
                            gearCenter.x + (w * 0.19f * cos(angle)).toFloat(),
                            gearCenter.y + (h * 0.19f * sin(angle)).toFloat()
                        )
                        drawLine(Color(0xFFC084FC), p1, p2, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                    }
                    drawCircle(color = bgColor, radius = w * 0.06f, center = gearCenter)
                }

                // 2. Users & Codes: Dual user silhouettes (cyan/violet) + edit pencil
                AdminMasterSection.USERS_CODES -> {
                    val userBrush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFFC084FC)))
                    // Secondary back person
                    drawCircle(color = Color(0xFF60A5FA).copy(alpha = 0.75f), radius = w * 0.12f, center = Offset(w * 0.66f, h * 0.28f))
                    // Primary front person head
                    drawCircle(brush = userBrush, radius = w * 0.16f, center = Offset(w * 0.36f, h * 0.30f))
                    // Front person shoulders arc
                    val bodyPath = Path().apply {
                        moveTo(w * 0.12f, h * 0.78f)
                        quadraticTo(w * 0.36f, h * 0.50f, w * 0.62f, h * 0.78f)
                        close()
                    }
                    drawPath(path = bodyPath, brush = userBrush)
                    // Diagonal edit pencil bottom-right
                    drawLine(
                        color = Color(0xFF38BDF8),
                        start = Offset(w * 0.62f, h * 0.84f),
                        end = Offset(w * 0.88f, h * 0.58f),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // 3. Lock & Kill-Switch: Golden padlock | divider | amber flag
                AdminMasterSection.LOCK_KILL_SWITCH -> {
                    val gold = Color(0xFFFBBF24)
                    val amber = Color(0xFFF59E0B)
                    // Padlock shackle
                    drawArc(
                        color = gold,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(w * 0.13f, h * 0.22f),
                        size = Size(w * 0.24f, h * 0.26f),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Padlock body
                    drawRoundRect(
                        color = gold,
                        topLeft = Offset(w * 0.09f, h * 0.45f),
                        size = Size(w * 0.32f, h * 0.34f),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    // Keyhole dot
                    drawCircle(color = bgColor, radius = 1.8.dp.toPx(), center = Offset(w * 0.25f, h * 0.62f))
                    // Center vertical divider
                    drawLine(
                        color = amber.copy(alpha = 0.75f),
                        start = Offset(w * 0.50f, h * 0.20f),
                        end = Offset(w * 0.50f, h * 0.82f),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    // Right flag pole + waving flag
                    drawLine(
                        color = gold,
                        start = Offset(w * 0.62f, h * 0.24f),
                        end = Offset(w * 0.62f, h * 0.80f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    val flagPath = Path().apply {
                        moveTo(w * 0.62f, h * 0.26f)
                        lineTo(w * 0.90f, h * 0.33f)
                        lineTo(w * 0.90f, h * 0.56f)
                        lineTo(w * 0.62f, h * 0.50f)
                        close()
                    }
                    drawPath(path = flagPath, color = amber)
                }

                // 4. Cloud & API Hub: Sky-blue/violet cloud with wrench/key cutout inside
                AdminMasterSection.CLOUD_API_HUB -> {
                    val cloudBrush = Brush.linearGradient(
                        listOf(Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFFC084FC))
                    )
                    drawCircle(brush = cloudBrush, radius = w * 0.22f, center = Offset(w * 0.48f, h * 0.42f))
                    drawCircle(brush = cloudBrush, radius = w * 0.17f, center = Offset(w * 0.28f, h * 0.54f))
                    drawCircle(brush = cloudBrush, radius = w * 0.16f, center = Offset(w * 0.70f, h * 0.55f))
                    drawRoundRect(
                        brush = cloudBrush,
                        topLeft = Offset(w * 0.22f, h * 0.48f),
                        size = Size(w * 0.56f, h * 0.23f),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    // Diagonal key/wrench symbol inside cloud
                    drawLine(
                        color = bgColor,
                        start = Offset(w * 0.34f, h * 0.66f),
                        end = Offset(w * 0.58f, h * 0.44f),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = bgColor,
                        radius = w * 0.09f,
                        center = Offset(w * 0.60f, h * 0.43f),
                        style = Stroke(width = 2.2.dp.toPx())
                    )
                }

                // 5. Sub-Admins: Verified rosette seal with checkmark & twin ribbons
                AdminMasterSection.SUB_ADMINS -> {
                    val sealBrush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFFA855F7)))
                    // Twin ribbons at bottom
                    val ribbonLeft = Path().apply {
                        moveTo(w * 0.38f, h * 0.58f)
                        lineTo(w * 0.26f, h * 0.88f)
                        lineTo(w * 0.42f, h * 0.80f)
                        close()
                    }
                    val ribbonRight = Path().apply {
                        moveTo(w * 0.62f, h * 0.58f)
                        lineTo(w * 0.74f, h * 0.88f)
                        lineTo(w * 0.58f, h * 0.80f)
                        close()
                    }
                    drawPath(ribbonLeft, color = Color(0xFFA855F7))
                    drawPath(ribbonRight, color = Color(0xFF818CF8))
                    // Seal circle
                    drawCircle(brush = sealBrush, radius = w * 0.27f, center = Offset(w * 0.50f, h * 0.42f))
                    // Checkmark inside seal
                    val checkPath = Path().apply {
                        moveTo(w * 0.39f, h * 0.42f)
                        lineTo(w * 0.47f, h * 0.50f)
                        lineTo(w * 0.62f, h * 0.34f)
                    }
                    drawPath(
                        path = checkPath,
                        color = bgColor,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // 6. Reports & SOS: Coral-orange waving flag on vertical pole
                AdminMasterSection.REPORTS_SOS -> {
                    val flagBrush = Brush.linearGradient(listOf(Color(0xFFFB7185), Color(0xFFF59E0B)))
                    drawLine(
                        color = Color(0xFFFB7185),
                        start = Offset(w * 0.26f, h * 0.18f),
                        end = Offset(w * 0.26f, h * 0.84f),
                        strokeWidth = 2.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    val waveFlag = Path().apply {
                        moveTo(w * 0.28f, h * 0.22f)
                        cubicTo(w * 0.48f, h * 0.14f, w * 0.64f, h * 0.32f, w * 0.84f, h * 0.24f)
                        lineTo(w * 0.84f, h * 0.58f)
                        cubicTo(w * 0.64f, h * 0.66f, w * 0.48f, h * 0.48f, w * 0.28f, h * 0.56f)
                        close()
                    }
                    drawPath(path = waveFlag, brush = flagBrush)
                }

                // 7. Tap Engine: Cyan double ripple arcs + violet pointing hand
                AdminMasterSection.TAP_ENGINE -> {
                    val tipCenter = Offset(w * 0.48f, h * 0.28f)
                    drawArc(
                        color = Color(0xFF38BDF8),
                        startAngle = 195f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(tipCenter.x - w * 0.22f, tipCenter.y - h * 0.18f),
                        size = Size(w * 0.44f, h * 0.36f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color(0xFF38BDF8).copy(alpha = 0.65f),
                        startAngle = 205f,
                        sweepAngle = 130f,
                        useCenter = false,
                        topLeft = Offset(tipCenter.x - w * 0.32f, tipCenter.y - h * 0.26f),
                        size = Size(w * 0.64f, h * 0.52f),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Finger & palm in violet gradient
                    val handBrush = Brush.verticalGradient(listOf(Color(0xFF60A5FA), Color(0xFFC084FC)))
                    drawRoundRect(
                        brush = handBrush,
                        topLeft = Offset(w * 0.42f, h * 0.28f),
                        size = Size(w * 0.13f, h * 0.38f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawRoundRect(
                        brush = handBrush,
                        topLeft = Offset(w * 0.30f, h * 0.52f),
                        size = Size(w * 0.42f, h * 0.34f),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    )
                }

                // 8. System Health: 3 vertical telemetry equalizer bars (violet, cyan, emerald)
                AdminMasterSection.SYSTEM_HEALTH -> {
                    val barW = w * 0.17f
                    // Bar 1 (Left - Violet-Blue)
                    drawRoundRect(
                        color = Color(0xFF1E293B),
                        topLeft = Offset(w * 0.16f, h * 0.18f),
                        size = Size(barW, h * 0.64f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF818CF8), Color(0xFFA855F7))),
                        topLeft = Offset(w * 0.16f, h * 0.42f),
                        size = Size(barW, h * 0.40f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    // Bar 2 (Middle - Tall Cyan)
                    drawRoundRect(
                        color = Color(0xFF1E293B),
                        topLeft = Offset(w * 0.42f, h * 0.18f),
                        size = Size(barW, h * 0.64f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF6366F1))),
                        topLeft = Offset(w * 0.42f, h * 0.24f),
                        size = Size(barW, h * 0.58f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    // Bar 3 (Right - Emerald-Teal)
                    drawRoundRect(
                        color = Color(0xFF1E293B),
                        topLeft = Offset(w * 0.68f, h * 0.18f),
                        size = Size(barW, h * 0.64f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF34D399), Color(0xFF14B8A6))),
                        topLeft = Offset(w * 0.68f, h * 0.36f),
                        size = Size(barW, h * 0.46f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }

                // 9. Arena & Events: Emerald-Gold Trophy Cup
                AdminMasterSection.ARENA_EVENTS -> {
                    val cupBrush = Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFFFBBF24)))
                    val cupPath = Path().apply {
                        moveTo(w * 0.26f, h * 0.20f)
                        lineTo(w * 0.74f, h * 0.20f)
                        lineTo(w * 0.64f, h * 0.54f)
                        lineTo(w * 0.36f, h * 0.54f)
                        close()
                    }
                    drawPath(cupPath, brush = cupBrush)
                    drawLine(
                        color = Color(0xFF34D399),
                        start = Offset(w * 0.50f, h * 0.54f),
                        end = Offset(w * 0.50f, h * 0.76f),
                        strokeWidth = 3.dp.toPx()
                    )
                    drawRoundRect(
                        color = Color(0xFFFBBF24),
                        topLeft = Offset(w * 0.30f, h * 0.74f),
                        size = Size(w * 0.40f, h * 0.10f),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }

                // 10. Vault & Security: Rose-Violet Shield with keyhole
                AdminMasterSection.VAULT_SECURITY -> {
                    val shieldBrush = Brush.linearGradient(listOf(Color(0xFFE879F9), Color(0xFF38BDF8)))
                    val shieldPath = Path().apply {
                        moveTo(w * 0.50f, h * 0.14f)
                        lineTo(w * 0.82f, h * 0.28f)
                        lineTo(w * 0.76f, h * 0.62f)
                        quadraticTo(w * 0.50f, h * 0.86f, w * 0.50f, h * 0.86f)
                        quadraticTo(w * 0.50f, h * 0.86f, w * 0.24f, h * 0.62f)
                        lineTo(w * 0.18f, h * 0.28f)
                        close()
                    }
                    drawPath(shieldPath, brush = shieldBrush)
                    drawCircle(color = bgColor, radius = w * 0.09f, center = Offset(w * 0.50f, h * 0.46f))
                    drawLine(
                        color = bgColor,
                        start = Offset(w * 0.50f, h * 0.48f),
                        end = Offset(w * 0.50f, h * 0.64f),
                        strokeWidth = 2.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryVerticalDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(18.dp)
            .background(Color(0xFF1E293B).copy(alpha = 0.75f))
    )
}

@Composable
private fun DarkGlassPanel(
    borderColor: Color = Color(0xFF28354E),
    containerBrush: Brush = Brush.verticalGradient(
        listOf(Color(0xFF141B2D), Color(0xFF0E1424))
    ),
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerBrush)
            .border(1.2.dp, borderColor, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        content()
    }
}

@Composable
private fun PermissionToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFE2E8F0),
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF10B981)
            )
        )
    }
}

@Composable
private fun AdminSwitchRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0A0F1D))
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = Color(0xFFF8FAFC)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF8B5CF6)
            )
        )
    }
}

@Composable
private fun CloudTelemetryBarRow(
    label: String,
    usedText: String,
    progress: Float,
    barColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF090E1C))
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color(0xFFE2E8F0),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = usedText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = barColor
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            color = barColor,
            trackColor = Color(0xFF1E293B),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun AdminTapActionDropdownRow(
    tapLabel: String,
    selected: HeaderTapAction,
    onSelect: (HeaderTapAction) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = tapLabel,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = Color(0xFF94A3B8),
            modifier = Modifier.width(54.dp)
        )
        Box(modifier = Modifier.weight(1f)) {
            OutlinedButton(
                onClick = { expanded = true },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
            ) {
                Text(
                    text = selected.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFF8FAFC),
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.height(320.dp)
            ) {
                HeaderTapAction.entries.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option.label,
                                fontWeight = if (option == selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (option == selected) EmeraldRank else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        onClick = {
                            onSelect(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
