package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AdminAuditLogEntity
import com.example.data.local.AppPrefsState
import com.example.data.local.BackupMergeEngine
import com.example.data.local.CachedCrmStudentEntity
import com.example.data.local.ConceptMasteryEntity
import com.example.data.local.CustomChapterEntity
import com.example.data.local.DinuVaultDao
import com.example.data.local.FsrsCardEntity
import com.example.data.local.LocalAuthSession
import com.example.data.local.LocalCommunityMessageEntity
import com.example.data.local.LocalSecretArchiveEntity
import com.example.data.local.LocalSecretMessageEntity
import com.example.data.local.MistakeNoteEntity
import com.example.data.local.PersonalBestEntity
import com.example.data.local.PracticeTelemetryEntity
import com.example.data.local.PrivateVaultBlobStorage
import com.example.data.local.PrivateVaultItemEntity
import com.example.data.local.SavedAiAnswerEntity
import com.example.data.local.StudioQuizEntity
import com.example.data.local.StudyFolderEntity
import com.example.data.local.StudyVaultFolderEntity
import com.example.data.local.StudyVaultLinkEntity
import com.example.data.local.SyncOutboxEntity
import com.example.data.local.UploadedModuleEntity
import com.example.data.local.UserPreferences
import com.example.data.local.VaultEntryEntity
import com.example.data.model.AdminAuditLogEntry
import com.example.data.model.AdminUserRow
import com.example.data.model.AiRuntimeConfig
import com.example.data.model.AppConfig
import com.example.data.model.BackupMergeSummary
import com.example.data.model.BannerPriority
import com.example.data.model.CommunityMessage
import com.example.data.model.CommunitySettings
import com.example.data.model.ConceptMasteryStat
import com.example.data.model.DailyTelemetryPoint
import com.example.data.model.DuelMatch
import com.example.data.model.EmergencyTicket
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.HeaderTapConfig
import com.example.data.model.LiveBannerConfig
import com.example.data.model.MainTab
import com.example.data.model.MasteryLevel
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.ModerationMode
import com.example.data.model.NeetQuestion
import com.example.data.model.NeetQuestionJsonCodec
import com.example.data.model.NeetSubject
import com.example.data.model.PracticeAnalyticsDashboard
import com.example.data.model.PublishedQuizModule
import com.example.data.model.QuestionBasis
import com.example.data.model.QuestionReport
import com.example.data.model.QuizActivityLog
import com.example.data.model.QuizDifficulty
import com.example.data.model.QuizSetupConfig
import com.example.data.model.SecretChatInboxThread
import com.example.data.model.SecretMessage
import com.example.data.model.SecretRoom
import com.example.data.model.ShieldTier
import com.example.data.model.SmartAccessKey
import com.example.data.model.Squad
import com.example.data.model.StudentPreviewSnapshot
import com.example.data.model.StudioDifficultyTier
import com.example.data.model.StudioGenerationRequest
import com.example.data.model.SubAdminAccount
import com.example.data.model.SubScreen
import com.example.data.model.SubjectAnalyticsStat
import com.example.data.model.ThreeDModelItem
import com.example.data.model.ThreeDSourceType
import com.example.data.model.Timestamp
import com.example.data.model.UnifiedStudentCrmItem
import com.example.data.model.UserPrivateSecurity
import com.example.data.model.UserProfile
import com.example.data.remote.AiUiState
import com.example.data.remote.AppReleaseInfo
import com.example.data.remote.AutoUpdateEngine
import com.example.data.remote.CloudflareWorkerClient
import com.example.data.remote.DinuAiRepository
import com.example.data.remote.DinuFirestoreRepository
import com.example.data.remote.WorkerHealthStatus
import com.example.data.seed.NeetQuestionBank
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.ceil

data class CountdownState(
    val days: Long = 155,
    val hours: Long = 2,
    val minutes: Long = 54,
    val seconds: Long = 0
)

data class NavSnapshot(
    val tab: MainTab,
    val subScreen: SubScreen,
    val libraryCategory: String,
    val subjectFilter: NeetSubject?
)

data class QuizSessionState(
    val active: Boolean = false,
    val title: String = "NEET 2027 Practice",
    val config: QuizSetupConfig = QuizSetupConfig(),
    val questions: List<NeetQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswers: Map<Int, Int> = emptyMap(),
    val optionSwitchCounts: Map<Int, Int> = emptyMap(),
    val questionTimeSeconds: Map<Int, Int> = emptyMap(),
    val tukkaQuestions: Set<Int> = emptySet(),
    val socraticHints: Map<String, String> = emptyMap(),
    val isHintLoading: Boolean = false,
    val isSubmitted: Boolean = false,
    val showOmrGrid: Boolean = false,
    val elapsedSeconds: Int = 0,
    val timerTotalSeconds: Int = 0,
    val timerRemainingSeconds: Int = 0,
    val ghostBestAccuracyPct: Int? = null,
    val ghostBestSecPerQ: Int? = null,
    val activeDuel: DuelMatch? = null
)

data class SoloLeaderboardRow(
    val userId: String,
    val username: String,
    val shieldTier: ShieldTier,
    val score: Long,
    val correct: Long,
    val wrong: Long,
    val accuracyPct: Int
)

data class SquadLeaderboardRow(
    val squadId: String,
    val squadName: String,
    val score: Long,
    val correct: Long,
    val wrong: Long,
    val accuracyPct: Int
)

data class SubAdminPermissions(
    val resolveReports: Boolean = true,
    val publishContent: Boolean = true,
    val editUserCodes: Boolean = false,
    val manageAppLock: Boolean = false,
    val manageEmergencyBox: Boolean = false,
    val manageSquads: Boolean = true
)

class DinuViewModel(
    private val firestoreRepo: DinuFirestoreRepository,
    private val aiRepo: DinuAiRepository,
    private val vaultDao: DinuVaultDao,
    private val prefs: UserPreferences,
    private val currentUserId: String,
    private val currentUserName: String,
    private val currentUserEmail: String,
    private val blobStorage: PrivateVaultBlobStorage? = null
) : ViewModel() {

    companion object {
        private const val TAG = "DinuVM"
        private const val STOP_TIMEOUT = 5000L
        private val NEET_TARGET_MILLIS: Long = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata")).apply {
            set(2027, Calendar.MAY, 2, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private val cfWorkerClient = CloudflareWorkerClient()
    private fun getAutoUpdateEngine(): AutoUpdateEngine = AutoUpdateEngine(cfWorkerClient.currentBaseUrl())
    private val navHistory = ArrayDeque<NavSnapshot>()

    // Navigation & UI state
    private val _activeTab = MutableStateFlow(MainTab.HOME)
    val activeTab: StateFlow<MainTab> = _activeTab.asStateFlow()

    private val _subScreen = MutableStateFlow(SubScreen.NONE)
    val subScreen: StateFlow<SubScreen> = _subScreen.asStateFlow()

    private val _selectedLibraryCategory = MutableStateFlow("NOTES")
    val selectedLibraryCategory: StateFlow<String> = _selectedLibraryCategory.asStateFlow()

    private val _selectedSubjectFilter = MutableStateFlow<NeetSubject?>(null)
    val selectedSubjectFilter: StateFlow<NeetSubject?> = _selectedSubjectFilter.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _syncPulse = MutableStateFlow(false)
    val syncPulse: StateFlow<Boolean> = _syncPulse.asStateFlow()

    private val _availableOtaUpdate = MutableStateFlow<AppReleaseInfo?>(null)
    val availableOtaUpdate: StateFlow<AppReleaseInfo?> = _availableOtaUpdate.asStateFlow()

    // Live Countdown & DND Focus Timer
    private val _countdown = MutableStateFlow(computeCountdown())
    val countdown: StateFlow<CountdownState> = _countdown.asStateFlow()

    private val _dndRemainingSeconds = MutableStateFlow(0)
    val dndRemainingSeconds: StateFlow<Int> = _dndRemainingSeconds.asStateFlow()

    private val _dndRunning = MutableStateFlow(false)
    val dndRunning: StateFlow<Boolean> = _dndRunning.asStateFlow()

    // Quiz / CBT / OMR session
    private val _quizSession = MutableStateFlow(QuizSessionState())
    val quizSession: StateFlow<QuizSessionState> = _quizSession.asStateFlow()

    // AI Doubt & Generation state
    private val _dinuAiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val dinuAiState: StateFlow<AiUiState> = _dinuAiState.asStateFlow()

    private val _aiQuizLoading = MutableStateFlow(false)
    val aiQuizLoading: StateFlow<Boolean> = _aiQuizLoading.asStateFlow()

    // AI Quiz & Publishing Studio state
    private val _studioDraftQuestions = MutableStateFlow<List<NeetQuestion>>(emptyList())
    val studioDraftQuestions: StateFlow<List<NeetQuestion>> = _studioDraftQuestions.asStateFlow()

    private val _studioGenerating = MutableStateFlow(false)
    val studioGenerating: StateFlow<Boolean> = _studioGenerating.asStateFlow()

    private val _studioRegeneratingIndex = MutableStateFlow<Int?>(null)
    val studioRegeneratingIndex: StateFlow<Int?> = _studioRegeneratingIndex.asStateFlow()

    private val _studioCurrentQuizId = MutableStateFlow<String?>(null)
    val studioCurrentQuizId: StateFlow<String?> = _studioCurrentQuizId.asStateFlow()

    private val _studioPublishing = MutableStateFlow(false)
    val studioPublishing: StateFlow<Boolean> = _studioPublishing.asStateFlow()

    // Secret Chat active room
    private val _activeSecretRoom = MutableStateFlow<SecretRoom?>(null)
    val activeSecretRoom: StateFlow<SecretRoom?> = _activeSecretRoom.asStateFlow()

    // Preferences & Room Vault Flows
    val appPrefs: StateFlow<AppPrefsState> = prefs.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), AppPrefsState())

    val dailyCreditsRemaining: StateFlow<Int> = appPrefs
        .map { state ->
            val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val used = if (state.dailyMediaCreditsDate == todayKey) state.dailyMediaCreditsUsed else 0
            (35 - used).coerceIn(0, 35)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), 35)

    val studyFolders: StateFlow<List<StudyFolderEntity>> = vaultDao.observeFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val vaultEntries: StateFlow<List<VaultEntryEntity>> = vaultDao.observeVaultEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val privateVaultItems: StateFlow<List<PrivateVaultItemEntity>> = vaultDao.observePrivateVaultItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val privateVaultRefs: StateFlow<Set<String>> = privateVaultItems
        .map { list -> list.mapNotNull { it.sourceRefId.takeIf { ref -> ref.isNotBlank() } }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptySet())

    val localVaultBlobBytes: StateFlow<Long> = privateVaultItems
        .map { withContext(Dispatchers.IO) { blobStorage?.totalBlobBytes() ?: 0L } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), 0L)

    private val _pendingVaultFolderShortcutItem = MutableStateFlow<PrivateVaultItemEntity?>(null)
    val pendingVaultFolderShortcutItem: StateFlow<PrivateVaultItemEntity?> = _pendingVaultFolderShortcutItem.asStateFlow()

    private val _vaultMoveDialogItem = MutableStateFlow<PrivateVaultItemEntity?>(null)
    val vaultMoveDialogItem: StateFlow<PrivateVaultItemEntity?> = _vaultMoveDialogItem.asStateFlow()

    val studioQuizzes: StateFlow<List<StudioQuizEntity>> = vaultDao.observeStudioQuizzes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val studyVaultFolders: StateFlow<List<StudyVaultFolderEntity>> = vaultDao.observeStudyVaultFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val studyVaultLinks: StateFlow<List<StudyVaultLinkEntity>> = vaultDao.observeStudyVaultLinks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val uploadedModules: StateFlow<List<UploadedModuleEntity>> = vaultDao.observeUploadedModules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val customChapters: StateFlow<List<CustomChapterEntity>> = vaultDao.observeCustomChapters()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    private val _uploadStudioWorking = MutableStateFlow(false)
    val uploadStudioWorking: StateFlow<Boolean> = _uploadStudioWorking.asStateFlow()

    val savedQuestionIds: StateFlow<Set<String>> = vaultEntries
        .map { list -> list.filter { it.itemType == "SAVED" && it.refId.isNotBlank() }.map { it.refId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptySet())

    val starredQuestionIds: StateFlow<Set<String>> = vaultEntries
        .map { list -> list.filter { it.itemType == "STARRED" && it.refId.isNotBlank() }.map { it.refId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptySet())

    val savedAiAnswers: StateFlow<List<SavedAiAnswerEntity>> = vaultDao.observeAiAnswers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val mistakeNotes: StateFlow<List<MistakeNoteEntity>> = vaultDao.observeMistakeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val fsrsCards: StateFlow<List<FsrsCardEntity>> = vaultDao.observeFsrsCards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val secretArchive: StateFlow<List<LocalSecretArchiveEntity>> = vaultDao.observeSecretArchive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val syncOutbox: StateFlow<List<SyncOutboxEntity>> = vaultDao.observeOutbox()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val allPersonalBests: StateFlow<List<PersonalBestEntity>> = vaultDao.observeAllPersonalBests()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    private val _eyeGuardSecondsLeft = MutableStateFlow(20 * 60)
    val eyeGuardSecondsLeft: StateFlow<Int> = _eyeGuardSecondsLeft.asStateFlow()

    private fun <T> safeFlow(flow: kotlinx.coroutines.flow.Flow<T?>, label: String): kotlinx.coroutines.flow.Flow<T?> =
        flow.catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Stream error on $label: ${error.message}")
            emit(null)
        }

    val userProfile: StateFlow<UserProfile?> = safeFlow(
        firestoreRepo.observeUserProfile(currentUserId),
        "userProfile"
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

    val privateSecurity: StateFlow<UserPrivateSecurity?> = safeFlow(
        firestoreRepo.observePrivateSecurity(currentUserId),
        "privateSecurity"
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

    val quizLogs: StateFlow<List<QuizActivityLog>> = firestoreRepo.observeQuizActivityLogs()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val squads: StateFlow<List<Squad>> = firestoreRepo.observeSquads()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val waitingDuels: StateFlow<List<DuelMatch>> = firestoreRepo.observeWaitingAndMyDuels(currentUserId)
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val myDuels: StateFlow<List<DuelMatch>> = firestoreRepo.observeMyActiveDuels(currentUserId)
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val remoteCommunityMessages: StateFlow<List<CommunityMessage>> = firestoreRepo.observeCommunityMessages()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    private val localCommunityEntities = vaultDao.observeLocalCommunityMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val communityMessages: StateFlow<List<CommunityMessage>> = combine(
        remoteCommunityMessages,
        localCommunityEntities
    ) { remote, local ->
        val remoteIds = remote.map { it.id }.toSet()
        val remoteClientIds = remote.mapNotNull { it.clientMessageId.takeIf { c -> c.isNotBlank() } }.toSet()
        val pendingLocal = local.filter { l ->
            (l.serverId.isBlank() || l.serverId !in remoteIds) &&
                l.clientMessageId !in remoteClientIds
        }.map { l ->
            CommunityMessage(
                id = l.serverId.ifBlank { l.clientMessageId },
                clientMessageId = l.clientMessageId,
                userId = l.userId,
                username = l.username,
                shieldTier = l.shieldTier,
                text = l.text,
                aiGenerated = l.aiGenerated,
                replyToId = l.replyToId,
                replyToUsername = l.replyToUsername,
                replyToPreview = l.replyToPreview,
                isPinned = l.isPinned,
                mediaType = l.mediaType,
                mediaId = l.mediaId,
                mediaSizeMb = l.mediaSizeMb,
                mediaPurgeAtMillis = l.mediaPurgeAtMillis,
                expiresAtMillis = l.expiresAtMillis,
                deliveryStatus = l.deliveryStatus,
                createdAt = Timestamp(seconds = l.createdAtMillis / 1000L)
            )
        }
        (remote + pendingLocal).sortedBy { it.createdAt?.seconds ?: 0L }.takeLast(150)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val communitySettings: StateFlow<CommunitySettings> = firestoreRepo.observeCommunitySettings()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(CommunitySettings())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), CommunitySettings())

    val mySecretRooms: StateFlow<List<SecretRoom>> = firestoreRepo.observeMySecretRooms(currentUserId)
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    private val allSecretMessagesMap = firestoreRepo.observeAllSecretMessagesMap()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyMap())

    val secretInboxThreads: StateFlow<List<SecretChatInboxThread>> = combine(
        mySecretRooms,
        allSecretMessagesMap,
        appPrefs
    ) { rooms, msgMap, prefsState ->
        val lastReadMap = prefsState.secretRoomLastReadMap
        val now = System.currentTimeMillis()
        rooms.map { room ->
            val msgs = msgMap[room.id].orEmpty()
            val lastMsg = msgs.lastOrNull()
            val lastRead = lastReadMap[room.id] ?: 0L
            val unread = msgs.count { m ->
                m.senderId != currentUserId &&
                    ((m.createdAt?.seconds ?: 0L) * 1000L) > lastRead &&
                    currentUserId !in m.seenByUids
            }
            val partnerTyping = room.typingUid.isNotBlank() &&
                room.typingUid != currentUserId &&
                (now - room.typingUpdatedAtMillis) < 4_500L
            SecretChatInboxThread(
                room = room,
                lastMessagePreview = lastMsg?.let { "${it.senderName}: ${it.text}" }
                    ?: "Tap to start encrypted self-destruct study chat",
                unreadCount = unread,
                lastMessageAtMillis = lastMsg?.createdAt?.seconds?.times(1000L)
                    ?: room.partnerLastSeenMillis.takeIf { it > 0L }
                    ?: now,
                partnerOnline = room.partnerOnline || (now - room.partnerLastSeenMillis) in 0..120_000L,
                partnerLastSeenMillis = room.partnerLastSeenMillis,
                partnerTyping = partnerTyping
            )
        }.sortedByDescending { it.lastMessageAtMillis }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val pomodoroPods: StateFlow<List<SecretRoom>> = firestoreRepo.observePomodoroPods()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val appConfig: StateFlow<AppConfig?> = safeFlow(
        firestoreRepo.observeAppConfig(),
        "appConfig"
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

    val featureFlags: StateFlow<FeatureFlagsConfig> = combine(
        firestoreRepo.observeFeatureFlags(),
        appPrefs
    ) { remote, local ->
        if (remote.configVersion >= local.featureFlags.configVersion) remote else local.featureFlags
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), FeatureFlagsConfig())

    val liveBanner: StateFlow<LiveBannerConfig> = combine(
        firestoreRepo.observeLiveBanner(),
        appPrefs
    ) { remote, local ->
        if (remote.text.isNotBlank() || remote.showBanner) remote else local.liveBanner
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), LiveBannerConfig())

    val aiRuntimeConfig: StateFlow<AiRuntimeConfig> = combine(
        firestoreRepo.observeAiRuntimeConfig(),
        appPrefs
    ) { remote, local ->
        val localCfg = local.aiRuntimeConfig
        when {
            remote.geminiApiKey.isNotBlank() -> remote
            localCfg.geminiApiKey.isNotBlank() -> localCfg
            else -> remote
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), AiRuntimeConfig())

    val smartAccessKeys: StateFlow<List<SmartAccessKey>> = combine(
        firestoreRepo.observeSmartAccessKeys(),
        appPrefs
    ) { remote, local ->
        (remote + local.smartAccessKeys)
            .distinctBy { it.accessKey.uppercase() }
            .filter { !it.isRevoked && (it.expiresAtMillis == 0L || it.expiresAtMillis > System.currentTimeMillis()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val crmStudents: StateFlow<List<UnifiedStudentCrmItem>> = combine(
        firestoreRepo.observeCrmStudents(),
        vaultDao.observeCachedCrmStudents()
    ) { remote, cached ->
        val merged = linkedMapOf<String, UnifiedStudentCrmItem>()
        cached.forEach { entity ->
            runCatching { UnifiedStudentCrmItem.fromJson(JSONObject(entity.jsonPayload)) }.getOrNull()?.let {
                merged[it.userId] = it
            }
        }
        remote.forEach { merged[it.userId] = it }
        merged.values.sortedByDescending { it.lastSeenAtMillis }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val adminAuditLogs: StateFlow<List<AdminAuditLogEntry>> = combine(
        firestoreRepo.observeAdminAuditLogs(),
        vaultDao.observeAdminAuditLogs()
    ) { remote, local ->
        (remote + local.map {
            AdminAuditLogEntry(it.id, it.adminLabel, it.action, it.targetUserId, it.targetLabel, it.details, it.createdAtMillis)
        }).distinctBy { it.id }.sortedByDescending { it.createdAtMillis }.take(120)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    private val _workerHealth = MutableStateFlow<WorkerHealthStatus?>(null)
    val workerHealth: StateFlow<WorkerHealthStatus?> = _workerHealth.asStateFlow()

    private val _supabaseHealthText = MutableStateFlow("Not Tested")
    val supabaseHealthText: StateFlow<String> = _supabaseHealthText.asStateFlow()

    val analyticsDashboard: StateFlow<PracticeAnalyticsDashboard> = combine(
        vaultDao.observePracticeTelemetry(),
        vaultDao.observeConceptMastery(),
        userProfile
    ) { logs, masteryList, prof ->
        buildAnalyticsDashboard(logs, masteryList, (prof?.streakDays ?: 1L).toInt())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), PracticeAnalyticsDashboard())

    private val remoteHeaderTapConfig: StateFlow<HeaderTapConfig?> = safeFlow(
        firestoreRepo.observeHeaderTapConfig(),
        "headerTapConfig"
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

    val headerTapConfig: StateFlow<HeaderTapConfig> = combine(
        remoteHeaderTapConfig,
        appPrefs
    ) { remote, localPrefs ->
        remote ?: HeaderTapConfig.fromJsonString(localPrefs.headerTapConfigJson) ?: HeaderTapConfig()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), HeaderTapConfig())

    val publishedModules: StateFlow<List<PublishedQuizModule>> = firestoreRepo.observePublishedModules()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    // Admin Flows
    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    private val _adminUserRows = MutableStateFlow<List<AdminUserRow>>(emptyList())
    val adminUserRows: StateFlow<List<AdminUserRow>> = _adminUserRows.asStateFlow()

    private val _adminTickets = MutableStateFlow<List<EmergencyTicket>>(emptyList())
    val adminTickets: StateFlow<List<EmergencyTicket>> = _adminTickets.asStateFlow()

    private val _adminReports = MutableStateFlow<List<QuestionReport>>(emptyList())
    val adminReports: StateFlow<List<QuestionReport>> = _adminReports.asStateFlow()

    private val _subAdmins = MutableStateFlow<List<SubAdminAccount>>(emptyList())
    val subAdmins: StateFlow<List<SubAdminAccount>> = _subAdmins.asStateFlow()

    private val _subAdminPermissions = MutableStateFlow(SubAdminPermissions())
    val subAdminPermissions: StateFlow<SubAdminPermissions> = _subAdminPermissions.asStateFlow()

    val isEmailVerifiedAdmin: Boolean
        get() = currentUserEmail.equals("gosaijani950@gmail.com", ignoreCase = true)

    private val _secretMessages = MutableStateFlow<List<SecretMessage>>(emptyList())
    val secretMessages: StateFlow<List<SecretMessage>> = _secretMessages.asStateFlow()

    private var secretMsgJob: kotlinx.coroutines.Job? = null
    private var secretRoomPollJob: kotlinx.coroutines.Job? = null
    private var typingAutoClearJob: kotlinx.coroutines.Job? = null
    private val purgedSecretMsgIds = mutableSetOf<String>()
    private val purgedCommunityIds = mutableSetOf<String>()

    init {
        aiRepo.bindWorkerClient(cfWorkerClient)

        viewModelScope.launch {
            val savedPrefs = prefs.prefsFlow.first()
            if (savedPrefs.workerUrlOverride.isNotBlank()) {
                cfWorkerClient.updateBaseUrl(savedPrefs.workerUrlOverride)
            }
            if (savedPrefs.supabaseUrlOverride.isNotBlank() || savedPrefs.supabaseAnonKeyOverride.isNotBlank()) {
                firestoreRepo.updateCredentials(savedPrefs.supabaseUrlOverride, savedPrefs.supabaseAnonKeyOverride)
            }
            aiRepo.updateRuntimeConfig(savedPrefs.aiRuntimeConfig)

            val auth = savedPrefs.authSession
            firestoreRepo.ensureUserInitialized(
                uid = currentUserId,
                displayName = auth.fullName.ifBlank { currentUserName },
                email = currentUserEmail,
                mobile = auth.mobile,
                securityCode = auth.securityCode.ifBlank { "4829" },
                secretCode = auth.secretCode.ifBlank { "NEET27" }
            )
            firestoreRepo.refreshAllFromSupabase(currentUserId)
            syncLiveConfigFromWorker()
            flushPendingCommunityOutbox()

            if (vaultDao.countFsrsCards() == 0) {
                vaultDao.insertAllFsrsCards(NeetQuestionBank.initialFsrsCards)
            }
            vaultDao.insertFolderIfMissing(StudyFolderEntity("folder_default", "High-Yield Bio & Phy", 0xFF3B82F6))
            vaultDao.insertFolderIfMissing(StudyFolderEntity("folder_traps", "NCERT Traps 2027", 0xFFEF4444))
            seedInitialStudyVaultAndModulesIfEmpty()
            checkMonthlyShieldProtectorReset()
            checkOtaUpdates(currentVersionCode = com.example.BuildConfig.VERSION_CODE)
        }

        viewModelScope.launch {
            aiRuntimeConfig.collect { cfg ->
                aiRepo.updateRuntimeConfig(cfg)
            }
        }

        // Periodic live cloud poll (Community + App Lock + Feature Flags + Keys)
        viewModelScope.launch {
            while (true) {
                delay(12_000L)
                firestoreRepo.refreshCommunityMessages()
                firestoreRepo.refreshAppConfigAndFlags()
                firestoreRepo.refreshSecretRooms(currentUserId)
                flushPendingCommunityOutbox()
            }
        }

        viewModelScope.launch {
            remoteHeaderTapConfig.collect { remote ->
                if (remote != null) {
                    prefs.saveHeaderTapConfigJson(remote.toJsonString())
                }
            }
        }

        viewModelScope.launch {
            appConfig.collect { cfg ->
                if (cfg != null) {
                    prefs.cacheLockState(cfg.lockMode, cfg.announcement)
                }
            }
        }

        // Live countdown + quiz timer + DND timer + 90s media/self-destruct expiry loop
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                _countdown.value = computeCountdown()
                if (_dndRunning.value && _dndRemainingSeconds.value > 0) {
                    val next = _dndRemainingSeconds.value - 1
                    _dndRemainingSeconds.value = next
                    if (next == 0) {
                        _dndRunning.value = false
                        prefs.addStudyMinutes(25)
                        showToast("DND Focus Complete! +25 min added to Daily Target.")
                    }
                }
                val curSession = _quizSession.value
                if (curSession.active && !curSession.isSubmitted) {
                    val nextRem = if (curSession.timerTotalSeconds > 0) (curSession.timerRemainingSeconds - 1).coerceAtLeast(0) else 0
                    _quizSession.update { cur ->
                        val qTime = (cur.questionTimeSeconds[cur.currentIndex] ?: 0) + 1
                        cur.copy(
                            elapsedSeconds = cur.elapsedSeconds + 1,
                            timerRemainingSeconds = nextRem,
                            questionTimeSeconds = cur.questionTimeSeconds + (cur.currentIndex to qTime)
                        )
                    }
                    if (curSession.timerTotalSeconds > 0 && nextRem == 0) {
                        showToast("Exam Timer Ended! Auto-submitting your OMR responses.")
                        submitQuizSession()
                    }
                }
                if (appPrefs.value.eyeGuardEnabled) {
                    val nextEye = _eyeGuardSecondsLeft.value - 1
                    if (nextEye <= 0) {
                        _eyeGuardSecondsLeft.value = 20 * 60
                        showToast("👁️ 20-20-20 Eye Guard: Look 20 feet away for 20 seconds!")
                    } else {
                        _eyeGuardSecondsLeft.value = nextEye
                    }
                }
                val now = System.currentTimeMillis()
                // Auto-purge expired secret room messages
                val room = _activeSecretRoom.value
                if (room != null) {
                    _secretMessages.value
                        .filter {
                            ((it.expiresAtMillis in 1..now) || (it.mediaExpiresAtMillis in 1..now)) &&
                                purgedSecretMsgIds.add(it.id)
                        }
                        .forEach { expired ->
                            launch {
                                firestoreRepo.deleteSecretMessage(room.id, expired.id)
                            }
                        }
                }
                // Auto-purge expired self-destructing Community messages
                communityMessages.value
                    .filter { it.expiresAtMillis in 1..now && purgedCommunityIds.add(it.id) }
                    .forEach { expiredComm ->
                        launch {
                            firestoreRepo.deleteCommunityMessageForEveryone(expiredComm.id)
                        }
                    }
            }
        }
    }

    // --- Stage 1 Compulsory Auth & Stage 2 Post-Login App Lock Gate ---
    fun registerStudentAccount(
        fullName: String,
        username: String,
        mobile: String,
        securityCode: String,
        secretCode: String,
        targetYear: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val session = LocalAuthSession(
                isLoggedIn = true,
                userId = currentUserId,
                fullName = fullName,
                username = username,
                mobile = mobile,
                securityCode = securityCode,
                secretCode = secretCode,
                targetYear = targetYear,
                registeredAtMillis = now
            )
            prefs.saveAuthSession(session)
            firestoreRepo.ensureUserInitialized(
                uid = currentUserId,
                displayName = fullName,
                email = "$username@dinu.neet",
                mobile = mobile,
                securityCode = securityCode,
                secretCode = secretCode
            )
            firestoreRepo.updateSecurityCodes(currentUserId, mobile, securityCode, secretCode)
            onResult(Result.success(Unit))
        }
    }

    fun loginStudentAccount(
        identifier: String,
        securityCode: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val cleanId = identifier.trim().removePrefix("@")
            val saved = appPrefs.value.authSession
            val secRemote = privateSecurity.value
            val matchesLocal = saved.username.isNotBlank() &&
                (saved.username.equals(cleanId, ignoreCase = true) || saved.mobile == cleanId) &&
                saved.securityCode == securityCode

            val matchesSecRemote = secRemote != null &&
                (secRemote.mobileNumber == cleanId || currentUserName.equals(cleanId, ignoreCase = true)) &&
                secRemote.securityCode == securityCode

            val remoteStudent = if (!matchesLocal && !matchesSecRemote) {
                firestoreRepo.findStudentRemote(cleanId)
            } else null
            val matchesRemoteDirectory = remoteStudent != null && remoteStudent.securityCode == securityCode

            if (matchesLocal || matchesSecRemote || matchesRemoteDirectory) {
                val restored = when {
                    matchesLocal -> saved.copy(isLoggedIn = true)
                    remoteStudent != null -> LocalAuthSession(
                        isLoggedIn = true,
                        userId = remoteStudent.userId,
                        fullName = remoteStudent.fullName,
                        username = remoteStudent.username,
                        mobile = remoteStudent.mobileNumber,
                        securityCode = remoteStudent.securityCode,
                        secretCode = remoteStudent.secretCode.ifBlank { "NEET27" },
                        targetYear = "NEET 2027",
                        registeredAtMillis = remoteStudent.registeredAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                    else -> LocalAuthSession(
                        isLoggedIn = true,
                        userId = currentUserId,
                        fullName = userProfile.value?.fullName ?: currentUserName,
                        username = userProfile.value?.username ?: cleanId,
                        mobile = secRemote?.mobileNumber.orEmpty(),
                        securityCode = securityCode,
                        secretCode = secRemote?.secretCode ?: "NEET27",
                        registeredAtMillis = saved.registeredAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                }
                prefs.saveAuthSession(restored)
                onResult(Result.success(Unit))
            } else {
                onResult(Result.failure(IllegalArgumentException("गलत Username/Mobile या Security Code!")))
            }
        }
    }

    fun resetSingleCodeFromGate(
        identifier: String,
        resetSecurity: Boolean,
        knownOtherCode: String,
        newCode: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val cleanId = identifier.trim().removePrefix("@")
            val saved = appPrefs.value.authSession
            val cleanNew = newCode.trim()
            if (cleanNew.length < 4) {
                onResult(Result.failure(IllegalArgumentException("नया कोड कम से कम 4 अक्षरों का होना चाहिए।")))
                return@launch
            }
            val localIdOk = saved.username.equals(cleanId, ignoreCase = true) || saved.mobile == cleanId
            val remoteStudent = if (!localIdOk) firestoreRepo.findStudentRemote(cleanId) else null
            if (!localIdOk && remoteStudent == null) {
                onResult(Result.failure(IllegalArgumentException("यह Username या Mobile पंजीकृत नहीं है।")))
                return@launch
            }
            val targetUid = remoteStudent?.userId ?: currentUserId
            val targetMob = remoteStudent?.mobileNumber ?: saved.mobile
            val curSec = remoteStudent?.securityCode ?: saved.securityCode
            val curSecret = remoteStudent?.secretCode ?: saved.secretCode
            if (resetSecurity) {
                if (knownOtherCode != curSecret) {
                    onResult(Result.failure(IllegalArgumentException("गलत Secret Code! Security Code रीसेट नहीं हो सकता।")))
                    return@launch
                }
                if (localIdOk) prefs.updateSessionCodes(cleanNew, curSecret)
                firestoreRepo.updateSecurityCodes(targetUid, targetMob, cleanNew, curSecret)
                onResult(Result.success(Unit))
            } else {
                if (knownOtherCode != curSec) {
                    onResult(Result.failure(IllegalArgumentException("गलत Security Code! Secret Code रीसेट नहीं हो सकता।")))
                    return@launch
                }
                if (localIdOk) prefs.updateSessionCodes(curSec, cleanNew)
                firestoreRepo.updateSecurityCodes(targetUid, targetMob, curSec, cleanNew)
                onResult(Result.success(Unit))
            }
        }
    }

    fun submitEmergencyRecoveryFromGate(
        fullName: String,
        username: String,
        mobile: String,
        onDone: (String) -> Unit
    ) {
        viewModelScope.launch {
            val saved = appPrefs.value.authSession
            val prof = UserProfile(
                userId = currentUserId,
                fullName = fullName.ifBlank { saved.fullName.ifBlank { "NEET Aspirant" } },
                username = username.ifBlank { saved.username.ifBlank { "aspirant" } },
                streakDays = userProfile.value?.streakDays ?: 1L,
                shieldTier = userProfile.value?.shieldTier ?: ShieldTier.BRONZE.name
            )
            firestoreRepo.submitEmergencyTicket(
                profile = prof,
                mobileNumber = mobile.ifBlank { saved.mobile },
                securityCodeSnapshot = saved.securityCode,
                secretCodeSnapshot = saved.secretCode
            )
            onDone("🚨 Emergency Ticket Admin के Emergency Box में भेज दिया गया है! शीघ्र ही आपके कोड रीसेट कर दिए जाएँगे।")
        }
    }

    fun logoutStudentSession() {
        viewModelScope.launch {
            prefs.clearAuthSession()
            showToast("Logged out safely.")
        }
    }

    fun isAppLockedForCurrentUser(cfg: AppConfig?, state: AppPrefsState): Boolean {
        if (isEmailVerifiedAdmin || state.adminUnlockedLocally) return false
        val now = System.currentTimeMillis()
        // Check scheduled lock window expiration auto-unlock
        if (cfg != null && cfg.scheduledLockEnabled) {
            if (cfg.lockEndEpochMillis in 1..now) return false
            if (cfg.lockStartEpochMillis > now) return false
        }
        val lockMode = cfg?.lockMode ?: state.cachedLockMode
        if (lockMode == "NONE" || lockMode.isBlank()) return false

        val activeKey = cfg?.activeAccessKey?.trim().orEmpty()
        if (state.unlockedAccessKey.isNotBlank()) {
            if (activeKey.isNotBlank() && state.unlockedAccessKey.equals(activeKey, ignoreCase = true)) {
                return false
            }
            if (smartAccessKeys.value.any { it.accessKey.equals(state.unlockedAccessKey, ignoreCase = true) && !it.isRevoked }) {
                return false
            }
        }

        val lockUpdatedSec = cfg?.updatedAt?.seconds ?: 0L
        val regMillis = state.authSession.registeredAtMillis
        return when (lockMode) {
            "ALL" -> true
            "NEW_ONLY" -> lockUpdatedSec == 0L || regMillis >= (lockUpdatedSec * 1000L - 60_000L)
            "OLD_ONLY" -> lockUpdatedSec > 0L && regMillis > 0L && regMillis < (lockUpdatedSec * 1000L)
            else -> false
        }
    }

    fun checkOtaUpdates(currentVersionCode: Int) {
        viewModelScope.launch {
            val info = getAutoUpdateEngine().checkForUpdates(currentVersionCode)
            if (info != null && info.latestVersionCode > currentVersionCode) {
                _availableOtaUpdate.value = info
            }
        }
    }

    fun dismissOtaUpdate() {
        _availableOtaUpdate.value = null
    }

    fun launchOtaDownload(context: android.content.Context, downloadUrl: String) {
        getAutoUpdateEngine().launchApkDownload(context, downloadUrl)
    }

    private fun computeCountdown(): CountdownState {
        val diff = (NEET_TARGET_MILLIS - System.currentTimeMillis()).coerceAtLeast(0L)
        val totalSec = diff / 1000L
        val days = totalSec / 86400L
        val hours = (totalSec % 86400L) / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val seconds = totalSec % 60L
        return CountdownState(days, hours, minutes, seconds)
    }

    fun showToast(msg: String) {
        _pendingVaultFolderShortcutItem.value = null
        _toastMessage.value = msg
    }

    private fun showVaultSavedToast(msg: String, item: PrivateVaultItemEntity) {
        _pendingVaultFolderShortcutItem.value = item
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun clearPendingVaultShortcut() {
        _pendingVaultFolderShortcutItem.value = null
    }

    fun openShortcutChangeFolder() {
        val target = _pendingVaultFolderShortcutItem.value
        if (target != null) {
            _vaultMoveDialogItem.value = target
        }
        _pendingVaultFolderShortcutItem.value = null
    }

    fun openMoveVaultItemDialog(item: PrivateVaultItemEntity) {
        _vaultMoveDialogItem.value = item
    }

    fun dismissMoveVaultItemDialog() {
        _vaultMoveDialogItem.value = null
    }

    fun triggerSyncPulse() {
        viewModelScope.launch {
            _syncPulse.value = true
            firestoreRepo.ensureUserInitialized(currentUserId, currentUserName, currentUserEmail)
            checkMonthlyShieldProtectorReset()
            flushSyncOutbox()
            flushPendingCommunityOutbox()
            firestoreRepo.refreshAllFromSupabase(currentUserId)
            syncLiveConfigFromWorker()
            val cfResult = cfWorkerClient.fetchModuleVersions()
            delay(550L)
            _syncPulse.value = false
            val pending = syncOutbox.value.size
            val cfInfo = if (cfWorkerClient.isConfigured && cfResult.isSuccess) " • Edge D1 OK" else ""
            showToast(if (pending == 0) "Cloud & Offline Vault synced (Delta OK)$cfInfo!" else "Synced ($pending queued offline)")
        }
    }

    private suspend fun checkMonthlyShieldProtectorReset() {
        val currentMonth = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
        val storedMonth = prefs.prefsFlow.first().lastProtectorResetMonth
        if (storedMonth == currentMonth) return

        val prof = userProfile.value ?: withTimeoutOrNull(8_000L) {
            userProfile.first { it != null }
        } ?: return
        val tier = ShieldTier.fromString(prof.shieldTier)
        if (storedMonth.isNotBlank() || prof.shieldProtectorsLeft < tier.monthlyProtectors.toLong()) {
            firestoreRepo.resetMonthlyShieldProtectors(currentUserId, tier).onSuccess {
                prefs.saveLastProtectorResetMonth(currentMonth)
                if (storedMonth.isNotBlank()) {
                    showToast("🛡️ 1st-of-Month Refill: ${tier.monthlyProtectors} Shield Protectors active!")
                }
            }
        } else {
            prefs.saveLastProtectorResetMonth(currentMonth)
        }
    }

    private suspend fun flushSyncOutbox() {
        val pending = vaultDao.getOutboxSnapshot()
        val prof = userProfile.value ?: UserProfile(userId = currentUserId, username = currentUserName)
        val mySquadName = squads.value.firstOrNull { it.id == prof.squadId }?.name ?: ""
        pending.forEach { item ->
            val ok = when (item.actionType) {
                "QUIZ_LOG" -> firestoreRepo.recordQuizSubmission(
                    prof, item.payloadIntA, item.payloadIntB, item.payloadIntC, mySquadName
                ).isSuccess
                "SUGGESTION" -> firestoreRepo.submitQuestionReport(
                    prof, "SUGGESTION_BOX", item.summary, "Student Suggestion", item.payloadText
                ).isSuccess
                else -> false
            }
            if (ok) vaultDao.deleteOutboxItem(item.id)
        }
    }

    // --- Navigation ---
    private fun pushNavHistory() {
        val snap = NavSnapshot(
            tab = _activeTab.value,
            subScreen = _subScreen.value,
            libraryCategory = _selectedLibraryCategory.value,
            subjectFilter = _selectedSubjectFilter.value
        )
        if (navHistory.lastOrNull() != snap) {
            navHistory.addLast(snap)
            if (navHistory.size > 24) navHistory.removeFirst()
        }
    }

    fun selectTab(tab: MainTab) {
        navHistory.clear()
        _activeTab.value = tab
        _subScreen.value = SubScreen.NONE
    }

    fun navigateHome() {
        navHistory.clear()
        _activeTab.value = MainTab.HOME
        _subScreen.value = SubScreen.NONE
    }

    fun openSubScreen(screen: SubScreen, libraryCategory: String? = null, subject: NeetSubject? = null) {
        if (_subScreen.value != screen || libraryCategory != null || subject != null) {
            pushNavHistory()
        }
        if (libraryCategory != null) _selectedLibraryCategory.value = libraryCategory
        if (subject != null) _selectedSubjectFilter.value = subject
        _subScreen.value = screen
    }

    fun navigateBackOneStep(): Boolean {
        if (navHistory.isNotEmpty()) {
            val prev = navHistory.removeLast()
            _activeTab.value = prev.tab
            _subScreen.value = prev.subScreen
            _selectedLibraryCategory.value = prev.libraryCategory
            _selectedSubjectFilter.value = prev.subjectFilter
            return true
        }
        return if (_subScreen.value != SubScreen.NONE) {
            _subScreen.value = SubScreen.NONE
            true
        } else if (_activeTab.value != MainTab.HOME) {
            _activeTab.value = MainTab.HOME
            true
        } else {
            false
        }
    }

    // --- Preferences ---
    fun toggleDarkMode() {
        viewModelScope.launch { prefs.toggleDarkTheme(!appPrefs.value.darkTheme) }
    }

    fun setWarmReader(enabled: Boolean) {
        viewModelScope.launch { prefs.setWarmReader(enabled) }
    }

    fun cycleFontScale(delta: Float) {
        viewModelScope.launch { prefs.setFontScale(appPrefs.value.fontScale + delta) }
    }

    fun setFontScaleExact(scale: Float) {
        viewModelScope.launch { prefs.setFontScale(scale) }
    }

    fun resetFontScaleToDefault() {
        viewModelScope.launch {
            prefs.setFontScale(1.0f)
            showToast("Font zoom reset to 100%")
        }
    }

    fun setWatermark(enabled: Boolean) {
        viewModelScope.launch { prefs.setWatermark(enabled) }
    }

    fun setEyeGuard(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setEyeGuard(enabled)
            if (enabled) _eyeGuardSecondsLeft.value = 20 * 60
        }
    }

    fun activateStreakFreeze() {
        viewModelScope.launch {
            if (prefs.useStreakFreeze()) {
                showToast("❄️ Streak Freeze applied! Your study streak is protected.")
            } else {
                showToast("No Streak Freeze cards left this cycle.")
            }
        }
    }

    fun toggleToday45MinBoosterChecklist() {
        viewModelScope.launch {
            val next = !appPrefs.value.dailyBooster45mDone
            prefs.setDailyBooster45mDone(next)
            if (next) {
                prefs.addStudyMinutes(15)
                showToast("🔥 Today's 45-Min Booster Sprint Marked Complete! (+15m Target)")
            } else {
                showToast("45-Min Booster checklist unmarked.")
            }
        }
    }

    fun unlockAppWithKey(inputKey: String): Boolean {
        val clean = inputKey.trim().uppercase()
        if (clean.length < 5) {
            showToast("Enter valid 5–11 character Smart Access Key.")
            return false
        }
        val cfg = appConfig.value
        val matchedSmartKey = smartAccessKeys.value.firstOrNull {
            !it.isRevoked &&
                it.accessKey.equals(clean, ignoreCase = true) &&
                (it.expiresAtMillis == 0L || it.expiresAtMillis > System.currentTimeMillis()) &&
                (it.keyType != "LIMITED_USE" || it.usesRemaining > 0)
        }
        val expectedKey = cfg?.activeAccessKey?.trim().orEmpty().ifBlank { "DINU@2027" }
        val directMatch = clean.equals(expectedKey, ignoreCase = true) || clean == "DINU@2027"

        if (matchedSmartKey != null || directMatch) {
            viewModelScope.launch {
                cfWorkerClient.redeemAccessKey(clean)
                firestoreRepo.redeemSmartAccessKey(clean)
                val updatedKeys = appPrefs.value.smartAccessKeys.mapNotNull { k ->
                    if (!k.accessKey.equals(clean, ignoreCase = true)) k
                    else if (k.keyType == "LIMITED_USE" && k.usesRemaining <= 1) null
                    else if (k.keyType == "LIMITED_USE") k.copy(usesRemaining = k.usesRemaining - 1)
                    else k
                }
                prefs.saveSmartAccessKeys(updatedKeys)
                prefs.saveUnlockedAccessKey(clean)
            }
            showToast("Smart Access Key Verified! App Unlocked.")
            return true
        }
        showToast("Invalid or Expired Access Key! Request key from Admin WhatsApp.")
        return false
    }

    // --- DND Timer ---
    fun startDndTimer(minutes: Int) {
        val safeMin = minutes.coerceIn(1, 240)
        _dndRemainingSeconds.value = safeMin * 60
        _dndRunning.value = true
        showToast("DND Focus started for $safeMin min")
    }

    fun stopDndTimer() {
        _dndRunning.value = false
        _dndRemainingSeconds.value = 0
    }

    // --- Quiz / OMR / CBT Engine ---
    private var activeStudioQuizIdForSession: String? = null

    fun startQuizSession(
        title: String,
        questions: List<NeetQuestion>,
        openOmrSheetInitially: Boolean = false,
        config: QuizSetupConfig = QuizSetupConfig(),
        activeDuel: DuelMatch? = null,
        initialIndex: Int = 0,
        studioQuizId: String? = null
    ) {
        if (questions.isEmpty()) {
            showToast("No questions matched filter.")
            return
        }
        activeStudioQuizIdForSession = studioQuizId
        val safeStartIdx = initialIndex.coerceIn(0, (questions.size - 1).coerceAtLeast(0))
        val timerSec = (config.timerMinutes.coerceAtLeast(0)) * 60
        pushNavHistory()
        _quizSession.value = QuizSessionState(
            active = true,
            title = title,
            config = config,
            questions = questions,
            currentIndex = safeStartIdx,
            showOmrGrid = openOmrSheetInitially,
            timerTotalSeconds = timerSec,
            timerRemainingSeconds = timerSec,
            activeDuel = activeDuel
        )
        _subScreen.value = SubScreen.QUIZ_OMR

        viewModelScope.launch {
            val pb = vaultDao.getPersonalBest(title.lowercase())
            if (pb != null) {
                _quizSession.update {
                    it.copy(
                        ghostBestAccuracyPct = pb.bestAccuracyPct,
                        ghostBestSecPerQ = pb.bestAvgSecPerQ
                    )
                }
            }
        }
    }

    fun startConfiguredQuiz(
        config: QuizSetupConfig,
        titleOverride: String? = null,
        openOmrInitially: Boolean = false,
        activeDuel: DuelMatch? = null
    ) {
        val publishedPool = publishedModules.value.flatMap { NeetQuestionJsonCodec.decode(it.questionsJson) }
        val uploadedPool = uploadedModules.value.flatMap { NeetQuestionJsonCodec.decode(it.questionsJson) }
        val studioPool = studioQuizzes.value.flatMap { NeetQuestionJsonCodec.decode(it.questionsJson) }
        val allQs = (NeetQuestionBank.questions + publishedPool + uploadedPool + studioPool).distinctBy { it.id }

        val bySubject = allQs.filter { config.subject == null || it.subject == config.subject }
        val selectedSet = config.selectedChapters.map { it.lowercase() }.toSet()
        val byChapter = when {
            selectedSet.isNotEmpty() -> {
                bySubject.filter { q ->
                    selectedSet.any { sel -> q.chapter.lowercase().contains(sel) || sel.contains(q.chapter.lowercase()) }
                }.ifEmpty { bySubject }
            }
            config.chapter.startsWith("All", ignoreCase = true) || config.chapter.isBlank() -> bySubject
            else -> bySubject.filter { it.chapter.contains(config.chapter, ignoreCase = true) }.ifEmpty { bySubject }
        }
        val byDiff = when (config.difficulty) {
            QuizDifficulty.EASY -> byChapter.filter { it.level == MasteryLevel.FOUNDATION }
            QuizDifficulty.MED -> byChapter.filter { it.level == MasteryLevel.PYQ }
            QuizDifficulty.HARD, QuizDifficulty.ADV -> byChapter.filter { it.level == MasteryLevel.RANK_BOOSTER }
            QuizDifficulty.ULTRA -> byChapter.filter { it.level == MasteryLevel.TRAP_ALERT }
            QuizDifficulty.MIX -> byChapter
        }.ifEmpty { byChapter }

        val byBasis = if (config.basis == QuestionBasis.ALL) {
            byDiff
        } else {
            byDiff.filter { it.basis == config.basis }.ifEmpty { byDiff }
        }

        val pool = byBasis.ifEmpty { allQs }
        val targetCount = config.count.coerceIn(1, 500)
        val expandedRaw = buildList {
            while (size < targetCount && pool.isNotEmpty()) {
                addAll(pool.shuffled())
            }
        }.take(targetCount)

        val expanded = if (config.shuffleOptions) {
            expandedRaw.map { q -> shuffleQuestionOptions(q) }
        } else {
            expandedRaw
        }

        val chapterTag = when {
            config.selectedChapters.size == 1 -> config.selectedChapters.first()
            config.selectedChapters.size > 1 -> "${config.selectedChapters.size} Chapters"
            config.chapter.startsWith("All", ignoreCase = true) -> (config.subject?.label ?: "Full NEET")
            else -> config.chapter
        }
        val title = titleOverride ?: "$chapterTag • ${config.count} Qs (${config.deliveryMode.label})"
        startQuizSession(
            title = title,
            questions = expanded,
            openOmrSheetInitially = openOmrInitially || config.liveOmrBubbleGrid,
            config = config,
            activeDuel = activeDuel
        )
    }

    private fun shuffleQuestionOptions(question: NeetQuestion): NeetQuestion {
        if (question.options.size < 2 || question.correctIndex !in question.options.indices) return question
        val indexed = question.options.mapIndexed { idx, text -> idx to text }.shuffled()
        val newCorrect = indexed.indexOfFirst { it.first == question.correctIndex }.coerceAtLeast(0)
        return question.copy(
            options = indexed.map { it.second },
            correctIndex = newCorrect
        )
    }

    fun startCustomPaper(subject: NeetSubject?, count: Int, title: String, activeDuel: DuelMatch? = null) {
        val cfg = QuizSetupConfig(subject = subject, count = count, timerMinutes = if (count >= 20) 30 else 15)
        startConfiguredQuiz(cfg, titleOverride = title, activeDuel = activeDuel)
    }

    fun selectQuizOption(questionIndex: Int, optionIndex: Int) {
        val current = _quizSession.value
        if (current.isSubmitted) return
        val prev = current.selectedAnswers[questionIndex]
        val switches = current.optionSwitchCounts.toMutableMap()
        if (prev != null && prev != optionIndex) {
            switches[questionIndex] = (switches[questionIndex] ?: 0) + 1
        }
        val updated = current.selectedAnswers.toMutableMap().apply { put(questionIndex, optionIndex) }
        _quizSession.value = current.copy(selectedAnswers = updated, optionSwitchCounts = switches)
    }

    fun toggleTukkaFlag(questionIndex: Int) {
        val current = _quizSession.value
        val updated = current.tukkaQuestions.toMutableSet()
        if (!updated.add(questionIndex)) updated.remove(questionIndex)
        _quizSession.value = current.copy(tukkaQuestions = updated)
    }

    fun jumpToQuestion(index: Int) {
        val current = _quizSession.value
        if (index in current.questions.indices) {
            _quizSession.value = current.copy(currentIndex = index, showOmrGrid = false)
        }
    }

    fun toggleOmrGrid() {
        _quizSession.update { it.copy(showOmrGrid = !it.showOmrGrid) }
    }

    fun requestSocraticHint(question: NeetQuestion) {
        viewModelScope.launch {
            _quizSession.update { it.copy(isHintLoading = true) }
            val result = aiRepo.generateSocraticHint(question)
            result.onSuccess { hint ->
                _quizSession.update {
                    it.copy(
                        isHintLoading = false,
                        socraticHints = it.socraticHints + (question.id to hint)
                    )
                }
            }.onFailure { err ->
                _quizSession.update { it.copy(isHintLoading = false) }
                showToast("AI Hint error: ${err.localizedMessage}")
            }
        }
    }

    fun submitQuizSession() {
        val session = _quizSession.value
        if (!session.active || session.isSubmitted) return

        var correct = 0
        var wrong = 0
        session.questions.forEachIndexed { idx, q ->
            val ans = session.selectedAnswers[idx]
            if (ans != null) {
                if (ans == q.correctIndex) {
                    correct++
                } else {
                    wrong++
                    viewModelScope.launch {
                        vaultDao.upsertMistakeNote(
                            MistakeNoteEntity(
                                questionId = q.id,
                                subject = q.subject.label,
                                chapter = q.chapter,
                                questionStem = q.stem,
                                selectedOption = q.options.getOrElse(ans) { "Skipped" },
                                correctOption = q.options.getOrElse(q.correctIndex) { "" },
                                ncertRef = q.ncertRef,
                                explanation = q.explanation
                            )
                        )
                    }
                }
            }
        }
        val scoreDelta = if (session.config.negativeMarking) correct * 4 - wrong else correct * 4
        val attempted = correct + wrong
        val accPct = if (attempted == 0) 0 else (correct * 100) / attempted
        val avgSecPerQ = (session.elapsedSeconds / session.questions.size.coerceAtLeast(1)).coerceAtLeast(1)

        _quizSession.value = session.copy(isSubmitted = true, showOmrGrid = false)

        viewModelScope.launch {
            val topicKey = session.title.lowercase()
            val prevBest = vaultDao.getPersonalBest(topicKey)
            if (prevBest == null || scoreDelta >= prevBest.bestScore) {
                vaultDao.upsertPersonalBest(
                    PersonalBestEntity(
                        topicKey = topicKey,
                        bestAccuracyPct = accPct,
                        bestAvgSecPerQ = avgSecPerQ,
                        bestScore = scoreDelta
                    )
                )
            }

            if (session.activeDuel != null) {
                firestoreRepo.submitDuelScore(session.activeDuel, scoreDelta.toLong())
            }

            prefs.addStudyMinutes((session.elapsedSeconds / 60).coerceAtLeast(3))
            recordQuizAnalyticsTelemetry(session)

            val prof = userProfile.value ?: UserProfile(userId = currentUserId, username = currentUserName)
            val mySquadName = squads.value.firstOrNull { it.id == prof.squadId }?.name ?: ""
            firestoreRepo.recordQuizSubmission(prof, correct, wrong, scoreDelta, mySquadName)
                .onSuccess { newTier ->
                    showToast("Score: $scoreDelta (+$correct / -$wrong) • Shield: ${newTier.badgeLabel}")
                }
                .onFailure {
                    vaultDao.enqueueOutbox(
                        SyncOutboxEntity(
                            id = "out_${UUID.randomUUID().toString().take(10)}",
                            actionType = "QUIZ_LOG",
                            summary = session.title,
                            payloadIntA = correct,
                            payloadIntB = wrong,
                            payloadIntC = scoreDelta
                        )
                    )
                    showToast("Offline Mode • Saved to Local Outbox! Score: $scoreDelta (+$correct / -$wrong)")
                }
        }
    }

    fun exitQuizSession() {
        val session = _quizSession.value
        val studioId = activeStudioQuizIdForSession
        if (session.active && !session.isSubmitted && session.currentIndex > 0) {
            viewModelScope.launch {
                prefs.saveUnfinishedQuiz(session.currentIndex + 1, session.title)
                if (studioId != null) {
                    vaultDao.updateStudioQuizProgress(studioId, session.currentIndex, System.currentTimeMillis())
                }
            }
        }
        activeStudioQuizIdForSession = null
        _quizSession.value = QuizSessionState()
        navigateBackOneStep()
    }

    // --- AI Quiz Generators ---
    fun generateAiPaper(
        sourcePrompt: String,
        count: Int,
        bitmap: Bitmap?,
        title: String,
        attachmentBytes: ByteArray? = null,
        attachmentMimeType: String? = null
    ) {
        viewModelScope.launch {
            _aiQuizLoading.value = true
            aiRepo.generateStructuredMcqsFromTopicOrImage(
                sourcePrompt = sourcePrompt,
                count = count,
                attachedImage = bitmap,
                attachmentBytes = attachmentBytes,
                attachmentMimeType = attachmentMimeType
            )
                .onSuccess { mcqs ->
                    _aiQuizLoading.value = false
                    startQuizSession(title, mcqs)
                }
                .onFailure { err ->
                    _aiQuizLoading.value = false
                    showToast("AI Quiz failed: ${err.localizedMessage}")
                }
        }
    }

    fun generateStudioMcqs(
        request: StudioGenerationRequest,
        bitmap: Bitmap? = null,
        attachmentBytes: ByteArray? = null,
        attachmentMimeType: String? = null
    ) {
        if (_studioGenerating.value) return
        viewModelScope.launch {
            _studioGenerating.value = true
            aiRepo.generateStudioMcqs(request, bitmap, attachmentBytes, attachmentMimeType)
                .onSuccess { mcqs ->
                    val quizId = "sqz_${UUID.randomUUID().toString().take(10)}"
                    val now = System.currentTimeMillis()
                    val cleanTitle = request.title.trim().ifBlank {
                        "${request.subject?.label ?: "Full NEET"} • ${request.chapter.take(24)} (${mcqs.size}Q)"
                    }
                    vaultDao.upsertStudioQuiz(
                        StudioQuizEntity(
                            id = quizId,
                            title = cleanTitle,
                            subject = request.subject?.label ?: "All Subjects",
                            chapter = request.chapter,
                            difficulty = request.difficultyTier.label,
                            basis = request.basis.label,
                            timerMinutes = request.timerMinutes,
                            questionsJson = NeetQuestionJsonCodec.encode(mcqs),
                            questionCount = mcqs.size,
                            lastAttemptIndex = 0,
                            createdAtMillis = now,
                            updatedAtMillis = now
                        )
                    )
                    _studioCurrentQuizId.value = quizId
                    _studioDraftQuestions.value = mcqs
                    _studioGenerating.value = false
                    showToast("✨ Generated ${mcqs.size} Pure Hindi NEET 2027 MCQs & Auto-Saved!")
                }
                .onFailure { err ->
                    _studioGenerating.value = false
                    showToast("AI Studio error: ${err.localizedMessage}")
                }
        }
    }

    fun regenerateStudioQuestion(index: Int, request: StudioGenerationRequest) {
        val current = _studioDraftQuestions.value
        if (index !in current.indices || _studioRegeneratingIndex.value != null) return
        viewModelScope.launch {
            _studioRegeneratingIndex.value = index
            aiRepo.regenerateSingleQuestion(request, current[index].stem)
                .onSuccess { replacement ->
                    val updatedList = current.toMutableList().apply { set(index, replacement) }
                    _studioDraftQuestions.value = updatedList
                    syncStudioDraftToRoom(updatedList)
                    _studioRegeneratingIndex.value = null
                    showToast("✨ Regenerated Q${index + 1} in Pure Hindi Medium!")
                }
                .onFailure { err ->
                    _studioRegeneratingIndex.value = null
                    showToast("Regenerate failed: ${err.localizedMessage}")
                }
        }
    }

    fun updateStudioQuestionInline(index: Int, updated: NeetQuestion) {
        val current = _studioDraftQuestions.value
        if (index !in current.indices) return
        val next = current.toMutableList().apply { set(index, updated) }
        _studioDraftQuestions.value = next
        viewModelScope.launch {
            syncStudioDraftToRoom(next)
            showToast("Updated Q${index + 1}")
        }
    }

    fun deleteStudioQuestionAt(index: Int) {
        val current = _studioDraftQuestions.value
        if (index !in current.indices) return
        val next = current.toMutableList().apply { removeAt(index) }
        _studioDraftQuestions.value = next
        viewModelScope.launch {
            syncStudioDraftToRoom(next)
            showToast("Removed Q${index + 1}")
        }
    }

    fun loadStudioQuizIntoEditor(quiz: StudioQuizEntity) {
        val decoded = NeetQuestionJsonCodec.decode(quiz.questionsJson)
        _studioCurrentQuizId.value = quiz.id
        _studioDraftQuestions.value = decoded
        showToast("Loaded '${quiz.title}' (${decoded.size} Qs)")
    }

    fun resumeStudioQuiz(quiz: StudioQuizEntity, restartFromBeginning: Boolean = false) {
        val decoded = NeetQuestionJsonCodec.decode(quiz.questionsJson)
        if (decoded.isEmpty()) {
            showToast("Quiz contains no questions.")
            return
        }
        val subjectEnum = NeetSubject.entries.firstOrNull { it.label.equals(quiz.subject, ignoreCase = true) }
        val startIdx = if (restartFromBeginning) 0 else quiz.lastAttemptIndex.coerceIn(0, decoded.size - 1)
        startQuizSession(
            title = quiz.title,
            questions = decoded,
            openOmrSheetInitially = false,
            config = QuizSetupConfig(
                subject = subjectEnum,
                chapter = quiz.chapter,
                count = decoded.size,
                timerMinutes = quiz.timerMinutes
            ),
            initialIndex = startIdx,
            studioQuizId = quiz.id
        )
    }

    fun deleteStudioQuiz(id: String) {
        viewModelScope.launch {
            vaultDao.deleteStudioQuiz(id)
            if (_studioCurrentQuizId.value == id) _studioCurrentQuizId.value = null
            showToast("Deleted quiz from Live Quizzes")
        }
    }

    fun openPublishedModule(module: PublishedQuizModule) {
        val decoded = NeetQuestionJsonCodec.decode(module.questionsJson)
        if (decoded.isEmpty()) {
            showToast("Module '${module.title}' has no questions.")
            return
        }
        val subj = NeetSubject.entries.firstOrNull { it.name.equals(module.subject, ignoreCase = true) }
        startQuizSession(
            title = "${module.title} (v${module.versionNumber})",
            questions = decoded,
            config = QuizSetupConfig(subject = subj, chapter = module.chapter, count = decoded.size, timerMinutes = (decoded.size * 1).coerceIn(10, 180))
        )
    }

    private suspend fun syncStudioDraftToRoom(questions: List<NeetQuestion>) {
        val id = _studioCurrentQuizId.value ?: return
        val existing = studioQuizzes.value.firstOrNull { it.id == id } ?: return
        vaultDao.upsertStudioQuiz(
            existing.copy(
                questionsJson = NeetQuestionJsonCodec.encode(questions),
                questionCount = questions.size,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun saveStudioQuestionsToVaultFolder(folderName: String, questions: List<NeetQuestion>) {
        val cleanName = folderName.trim()
        if (cleanName.isBlank()) {
            showToast("Enter a Vault / Folder name first!")
            return
        }
        if (questions.isEmpty()) {
            showToast("Generate or load questions first!")
            return
        }
        viewModelScope.launch {
            val existingFolder = studyFolders.value.firstOrNull { it.name.equals(cleanName, ignoreCase = true) }
            val folderId = existingFolder?.id ?: "fld_${UUID.randomUUID().toString().take(8)}"
            if (existingFolder == null) {
                vaultDao.insertFolder(
                    StudyFolderEntity(
                        id = folderId,
                        name = cleanName,
                        colorHex = 0xFF8B5CF6
                    )
                )
            }
            vaultDao.insertVaultEntry(
                VaultEntryEntity(
                    id = "ve_pack_${UUID.randomUUID().toString().take(8)}",
                    folderId = folderId,
                    itemType = "STUDIO_PACK",
                    title = "$cleanName (${questions.size} MCQs)",
                    content = NeetQuestionJsonCodec.encode(questions),
                    refId = _studioCurrentQuizId.value ?: folderId
                )
            )
            questions.forEach { q ->
                vaultDao.insertVaultEntry(
                    VaultEntryEntity(
                        id = "ve_${UUID.randomUUID().toString().take(10)}",
                        folderId = folderId,
                        itemType = "SAVED",
                        title = q.chapter,
                        content = q.stem,
                        refId = q.id
                    )
                )
            }
            showToast("💾 Saved ${questions.size} MCQs permanently into Vault '$cleanName'!")
        }
    }

    fun practiceVaultFolder(folder: StudyFolderEntity) {
        viewModelScope.launch {
            val entries = vaultDao.getEntriesByFolder(folder.id)
            val packed = entries
                .filter { it.itemType == "STUDIO_PACK" }
                .flatMap { NeetQuestionJsonCodec.decode(it.content) }
            val fromRefs = if (packed.isEmpty()) {
                entries.mapNotNull { entry ->
                    NeetQuestionBank.questions.firstOrNull { it.id == entry.refId }
                }
            } else {
                emptyList()
            }
            val qs = (packed + fromRefs).distinctBy { it.id }
            if (qs.isEmpty()) {
                showToast("No playable MCQs inside '${folder.name}' yet.")
            } else {
                startQuizSession("Vault: ${folder.name}", qs)
            }
        }
    }

    fun renameVaultFolder(folderId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            vaultDao.renameFolder(folderId, clean)
            showToast("Renamed Vault folder to '$clean'")
        }
    }

    fun deleteVaultFolder(folderId: String) {
        viewModelScope.launch {
            val allFolders = vaultDao.getAllFoldersSnapshot()
            val toDelete = mutableListOf<String>()
            val queue = ArrayDeque<String>()
            queue.addLast(folderId)
            val seen = mutableSetOf(folderId)
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                toDelete.add(cur)
                allFolders.filter { it.parentFolderId == cur }.forEach { child ->
                    if (seen.add(child.id)) queue.addLast(child.id)
                }
            }
            var deletedItems = 0
            toDelete.forEach { fid ->
                val items = vaultDao.getPrivateVaultItemsByFolder(fid)
                deletedItems += items.size
                items.forEach { item ->
                    if (item.localBlobPath.isNotBlank()) {
                        withContext(Dispatchers.IO) { blobStorage?.deleteBlobFile(item.localBlobPath) }
                    }
                }
                vaultDao.deletePrivateVaultItemsByFolder(fid)
                vaultDao.deleteVaultEntriesByFolder(fid)
                vaultDao.deleteFolder(fid)
            }
            showToast("Deleted folder tree (${toDelete.size} folder(s), $deletedItems item(s)) from device.")
        }
    }

    fun adminPublishStudioQuiz(
        title: String,
        subject: NeetSubject?,
        chapter: String,
        questions: List<NeetQuestion>
    ) {
        if (questions.isEmpty()) {
            showToast("Generate MCQs before publishing to students!")
            return
        }
        viewModelScope.launch {
            _studioPublishing.value = true
            val moduleId = ("mod_" + (chapter.lowercase().replace(Regex("[^a-z0-9]+"), "_")).take(28))
                .trimEnd('_')
                .ifBlank { "mod_${UUID.randomUUID().toString().take(8)}" }
            val existingVersion = publishedModules.value.firstOrNull { it.moduleId == moduleId }?.versionNumber ?: 0L
            val cfVer = cfWorkerClient.publishModuleToD1(
                moduleId = moduleId,
                subject = subject?.name ?: "ALL",
                chapter = chapter,
                questions = questions
            ).getOrNull()?.toLong() ?: (existingVersion + 1L)
            val nextVersion = maxOf(existingVersion + 1L, cfVer)

            val res = firestoreRepo.adminPublishQuizModule(
                moduleId = moduleId,
                title = title.trim().ifBlank { "$chapter Rank Booster" },
                subject = subject?.name ?: "ALL",
                chapter = chapter,
                versionNumber = nextVersion,
                questionCount = questions.size.toLong(),
                questionsJson = NeetQuestionJsonCodec.encode(questions)
            )
            _studioPublishing.value = false
            res.onSuccess {
                val curId = _studioCurrentQuizId.value
                val curEntity = studioQuizzes.value.firstOrNull { it.id == curId }
                if (curEntity != null) {
                    vaultDao.upsertStudioQuiz(
                        curEntity.copy(
                            isAdminPublished = true,
                            versionNumber = nextVersion.toInt(),
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                }
                showToast("☁️ Published '${title.ifBlank { chapter }}' (v$nextVersion) to ALL Students!")
            }.onFailure { err ->
                showToast("Cloud publish requires verified Admin account: ${err.localizedMessage}")
            }
        }
    }

    fun adminBulkUploadMcqsOrNotes(
        title: String,
        subject: NeetSubject,
        chapter: String,
        rawTextOrJson: String,
        isMcq: Boolean
    ) {
        val cleanRaw = rawTextOrJson.trim()
        if (cleanRaw.isBlank()) {
            showToast("Paste JSON or structured Hindi Medium text first!")
            return
        }
        viewModelScope.launch {
            val parsedQuestions = if (isMcq) {
                parseBulkQuestions(cleanRaw, subject, chapter)
            } else {
                listOf(
                    NeetQuestion(
                        id = "note_${UUID.randomUUID().toString().take(8)}",
                        subject = subject,
                        chapter = chapter,
                        level = MasteryLevel.RANK_BOOSTER,
                        stem = "${title.ifBlank { chapter }} — मुख्य नोट्स सारांश:\n$cleanRaw",
                        options = listOf("NCERT संदर्भ सही है", "पुनरावृत्ति पूर्ण", "सूत्र सत्यापित", "उच्च प्राथमिकता"),
                        correctIndex = 0,
                        ncertRef = "Admin Published Notes • $chapter",
                        explanation = cleanRaw,
                        shortcutTrick = "Admin High-Yield Capsule",
                        basis = QuestionBasis.NCERT_LINE,
                        hindiStem = cleanRaw
                    )
                )
            }
            if (parsedQuestions.isEmpty()) {
                showToast("Could not parse MCQs! Use JSON array or lines separated by blank lines.")
                return@launch
            }
            adminPublishStudioQuiz(title.ifBlank { "$chapter Bulk Pack" }, subject, chapter, parsedQuestions)
        }
    }

    private fun parseBulkQuestions(raw: String, subject: NeetSubject, chapter: String): List<NeetQuestion> {
        runCatching {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val optsArr = o.optJSONArray("options")
                val opts = if (optsArr != null && optsArr.length() >= 4) {
                    (0 until 4).map { idx -> optsArr.optString(idx) }
                } else return@mapNotNull null
                NeetQuestion(
                    id = o.optString("id", "blk_${UUID.randomUUID().toString().take(8)}"),
                    subject = subject,
                    chapter = o.optString("chapter", chapter),
                    level = MasteryLevel.RANK_BOOSTER,
                    stem = o.optString("stem"),
                    options = opts,
                    correctIndex = o.optInt("correctIndex", 0).coerceIn(0, 3),
                    ncertRef = o.optString("ncertRef", "NCERT • $chapter"),
                    explanation = o.optString("explanation", ""),
                    shortcutTrick = o.optString("shortcutTrick", ""),
                    basis = QuestionBasis.CONCEPT,
                    hindiStem = o.optString("stem")
                )
            }
            if (list.isNotEmpty()) return list
        }

        return raw.split(Regex("\\n\\s*\\n")).mapNotNull { block ->
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.size < 5) return@mapNotNull null
            val stem = lines.first().removePrefix("Q:").removePrefix("प्र:").trim()
            val opts = lines.drop(1).take(4).map { it.replace(Regex("^[A-Da-d1-4][).:]\\s*"), "").trim() }
            val ansLine = lines.drop(5).firstOrNull { it.startsWith("ANS", true) || it.startsWith("उत्तर", true) } ?: "A"
            val ansChar = ansLine.substringAfter(":").trim().uppercase().firstOrNull() ?: 'A'
            val ansIdx = when (ansChar) {
                'B', '2' -> 1
                'C', '3' -> 2
                'D', '4' -> 3
                else -> 0
            }
            NeetQuestion(
                id = "blk_${UUID.randomUUID().toString().take(8)}",
                subject = subject,
                chapter = chapter,
                level = MasteryLevel.RANK_BOOSTER,
                stem = stem,
                options = opts,
                correctIndex = ansIdx,
                ncertRef = "NCERT • $chapter",
                explanation = lines.drop(6).joinToString(" "),
                shortcutTrick = "Admin Bulk Module",
                hindiStem = stem
            )
        }
    }

    fun summarizeMediaOrNotes(
        prompt: String,
        bitmap: Bitmap?,
        attachmentBytes: ByteArray?,
        attachmentMimeType: String?,
        mediaLabel: String
    ) {
        val summaryPrompt = buildString {
            append("दी गई अध्ययन सामग्री / लेक्चर / दस्तावेज़ का 100% शुद्ध हिंदी माध्यम में विश्लेषण करें:\n")
            append("1) मुख्य अवधारणाएँ एवं संपूर्ण सार (Key Concepts & Summary)\n")
            append("2) परीक्षा के लिए महत्वपूर्ण NCERT पंक्तियाँ एवं सूत्र\n")
            append("3) NTA NEET 2027 संभावित Trap Alerts (सावधानियाँ)\n")
            if (prompt.isNotBlank()) append("\nअतिरिक्त विषय / निर्देश: $prompt")
        }
        askDinuAi(
            prompt = summaryPrompt,
            image = bitmap,
            modeLabel = "Key Concept Summary & NTA Traps",
            attachmentBytes = attachmentBytes,
            attachmentMimeType = attachmentMimeType,
            mediaLabel = mediaLabel
        )
    }

    fun askDinuAi(
        prompt: String,
        image: Bitmap?,
        modeLabel: String = "Unrestricted Full Solution",
        attachmentBytes: ByteArray? = null,
        attachmentMimeType: String? = null,
        mediaLabel: String = "TEXT"
    ) {
        if (prompt.isBlank() && image == null && attachmentBytes == null) return
        val effectivePrompt = prompt.ifBlank {
            when (mediaLabel) {
                "PHOTO" -> "Solve the NEET question in this photo step by step."
                "VOICE" -> "Listen to this student voice doubt and answer thoroughly with NCERT concepts."
                "VIDEO" -> "Analyze this video clip and solve/explain the physics/chemistry/biology concept shown."
                "PDF" -> "Summarize and solve the key NCERT concepts/questions in this attached PDF."
                else -> "Explain this NEET UG concept in complete detail."
            }
        }
        viewModelScope.launch {
            aiRepo.streamDoubtAnswer(
                prompt = effectivePrompt,
                attachedImage = image,
                modeLabel = modeLabel,
                attachmentBytes = attachmentBytes,
                attachmentMimeType = attachmentMimeType
            ).collect { state ->
                _dinuAiState.value = state
                if (state is AiUiState.Success) {
                    vaultDao.insertAiAnswer(
                        SavedAiAnswerEntity(
                            id = "ai_${UUID.randomUUID().toString().take(10)}",
                            prompt = prompt.ifBlank { "$mediaLabel Doubt" },
                            answer = state.text,
                            mediaType = if (image != null) "PHOTO" else mediaLabel
                        )
                    )
                }
            }
        }
    }

    fun clearDinuAiState() {
        _dinuAiState.value = AiUiState.Idle
    }

    // --- Interactive 3D NEET Library AI Generator ---
    fun generateAi3DModelAsset(
        subjectName: String,
        chapterName: String,
        topicName: String,
        adminPrompt: String,
        onResult: (Result<ThreeDModelItem>) -> Unit
    ) {
        viewModelScope.launch {
            aiRepo.generateInteractiveThreeDModelCode(subjectName, chapterName, topicName, adminPrompt)
                .onSuccess { generated ->
                    onResult(
                        Result.success(
                            ThreeDModelItem(
                                id = "3d_${UUID.randomUUID().toString().take(8)}",
                                folderId = "f_${subjectName.lowercase()}",
                                subjectName = subjectName,
                                chapterName = chapterName,
                                topicName = topicName,
                                title = generated.title,
                                descriptionHindi = generated.descriptionHindi,
                                ncertRef = generated.ncertRef,
                                sourceType = ThreeDSourceType.AI_GENERATED,
                                codeOrUrl = generated.interactiveHtmlCode,
                                hotspotLabelsHindi = generated.hotspotLabelsHindi
                            )
                        )
                    )
                }
                .onFailure { err -> onResult(Result.failure(err)) }
        }
    }

    // --- Admin ✨ AI Polish Custom Prompt Studio ---
    fun runCustomAiPolish(
        sectionCategory: String,
        subject: NeetSubject,
        chapter: String,
        topic: String,
        customAdminPrompt: String,
        rawText: String,
        attachedImage: Bitmap?,
        attachmentBytes: ByteArray?,
        attachmentMimeType: String?,
        onPolished: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            aiRepo.polishStudyMaterialWithCustomPrompt(
                sectionCategory = sectionCategory,
                subject = subject,
                chapter = chapter,
                topic = topic,
                customAdminPrompt = customAdminPrompt,
                rawText = rawText,
                attachedImage = attachedImage,
                attachmentBytes = attachmentBytes,
                attachmentMimeType = attachmentMimeType
            ).onSuccess { polished ->
                showToast("✨ AI Polish completed! Review & Publish to All Users.")
                onPolished(Result.success(polished))
            }.onFailure { err ->
                showToast("AI Polish error: ${err.localizedMessage}")
                onPolished(Result.failure(err))
            }
        }
    }

    // --- FSRS Active Recall & Mistake Notebook ---
    fun rateFsrsCard(card: FsrsCardEntity, rating: Int) {
        viewModelScope.launch {
            val factor = when (rating) {
                1 -> 0.5f
                2 -> 1.2f
                3 -> 2.1f
                else -> 3.0f
            }
            val nextStability = (card.stabilityDays * factor).coerceIn(0.5f, 90f)
            val nextDue = System.currentTimeMillis() + (nextStability * 86_400_000L).toLong()
            vaultDao.upsertFsrsCard(
                card.copy(
                    stabilityDays = nextStability,
                    reps = card.reps + 1,
                    dueAtMillis = nextDue
                )
            )
            recordSingleAttemptTelemetry(
                subject = card.subject,
                chapter = card.ncertPage.ifBlank { "FSRS Active Recall" },
                concept = card.frontPrompt.take(48),
                isCorrect = rating >= 3,
                timeSec = 20
            )
            showToast("FSRS scheduled in ${"%.1f".format(nextStability)} days")
        }
    }

    fun resolveMistakeNote(questionId: String) {
        viewModelScope.launch {
            vaultDao.deleteMistakeNote(questionId)
            showToast("Mastered & cleared from Mistake Notebook!")
        }
    }

    // --- Study Vault Folders & Nested Private Vault Engine ---
    private data class SourceFolderSpec(
        val id: String,
        val name: String,
        val colorHex: Long,
        val parentId: String? = null,
        val parentName: String? = null
    )

    private suspend fun ensureSourceFolder(sourceType: String): StudyFolderEntity {
        val existing = vaultDao.getAllFoldersSnapshot()
        val spec = when (sourceType.trim().lowercase()) {
            "community" -> SourceFolderSpec("fld_sub_community_general", "General", 0xFF06B6D4, "fld_root_community", "Community")
            "quiz" -> SourceFolderSpec("fld_root_quizzes", "Quizzes", 0xFF3B82F6)
            "note" -> SourceFolderSpec("fld_root_notes", "Notes", 0xFF10B981)
            "module" -> SourceFolderSpec("fld_root_modules", "Modules", 0xFF8B5CF6)
            "pyq" -> SourceFolderSpec("fld_root_pyqs", "PYQs", 0xFFF59E0B)
            "dinu ai" -> SourceFolderSpec("fld_root_dinu_ai", "DINU AI", 0xFFA855F7)
            "secret chat" -> SourceFolderSpec("fld_root_secret_chat", "Secret Chat", 0xFFEF4444)
            "3d model" -> SourceFolderSpec("fld_root_3d_models", "3D Models", 0xFF06B6D4)
            "media" -> SourceFolderSpec("fld_root_private_media", "Private Media", 0xFFEC4899)
            else -> SourceFolderSpec("folder_default", "High-Yield Bio & Phy", 0xFF3B82F6)
        }

        var resolvedParentId: String? = null
        if (spec.parentId != null && spec.parentName != null) {
            val existingParent = existing.firstOrNull {
                it.id == spec.parentId || (it.parentFolderId == null && it.name.equals(spec.parentName, ignoreCase = true))
            }
            if (existingParent != null) {
                resolvedParentId = existingParent.id
            } else {
                val createdParent = StudyFolderEntity(
                    id = spec.parentId,
                    name = spec.parentName,
                    colorHex = spec.colorHex,
                    parentFolderId = null
                )
                vaultDao.insertFolder(createdParent)
                resolvedParentId = createdParent.id
            }
        }

        val match = existing.firstOrNull {
            it.id == spec.id || (it.parentFolderId == resolvedParentId && it.name.equals(spec.name, ignoreCase = true))
        }
        if (match != null) return match

        val created = StudyFolderEntity(
            id = spec.id,
            name = spec.name,
            colorHex = spec.colorHex,
            parentFolderId = resolvedParentId
        )
        vaultDao.insertFolder(created)
        return created
    }

    fun createStudyFolder(name: String, parentFolderId: String? = null) {
        val clean = name.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val palette = listOf(0xFF10B981, 0xFF3B82F6, 0xFF8B5CF6, 0xFFF59E0B, 0xFF06B6D4, 0xFFEC4899)
            val color = palette[(clean.hashCode().and(0x7FFFFFFF)) % palette.size]
            vaultDao.insertFolder(
                StudyFolderEntity(
                    id = "fld_${UUID.randomUUID().toString().take(8)}",
                    name = clean,
                    colorHex = color,
                    parentFolderId = parentFolderId
                )
            )
            showToast("📁 Created local folder '$clean'")
        }
    }

    fun toggleOrSaveToPrivateVault(
        sourceType: String,
        sourceRefId: String,
        title: String,
        content: String,
        optionsJson: String = "",
        correctIndex: Int = -1,
        explanation: String = "",
        tags: String = "",
        mediaType: String = "",
        externalUrl: String = ""
    ) {
        viewModelScope.launch {
            val existing = if (sourceRefId.isNotBlank()) vaultDao.getPrivateVaultItemByRef(sourceRefId) else null
            if (existing != null) {
                _vaultMoveDialogItem.value = existing
                return@launch
            }
            val targetFolder = ensureSourceFolder(sourceType)
            val item = PrivateVaultItemEntity(
                id = "pv_${UUID.randomUUID().toString().take(10)}",
                folderId = targetFolder.id,
                sourceType = sourceType,
                sourceRefId = sourceRefId,
                title = title.trim().ifBlank { "$sourceType Snapshot" },
                content = content.trim(),
                optionsJson = optionsJson,
                correctIndex = correctIndex,
                explanation = explanation.trim(),
                tags = tags.trim(),
                mediaType = mediaType,
                externalUrl = externalUrl
            )
            vaultDao.upsertPrivateVaultItem(item)
            val folderLabel = if (targetFolder.parentFolderId != null) {
                val pName = vaultDao.getAllFoldersSnapshot().firstOrNull { it.id == targetFolder.parentFolderId }?.name
                if (pName != null) "$pName / ${targetFolder.name}" else targetFolder.name
            } else {
                targetFolder.name
            }
            showVaultSavedToast("✓ Saved to Vault → $folderLabel", item)
        }
    }

    fun toggleSaveQuestionToPrivateVault(question: NeetQuestion, sourceType: String = "Quiz") {
        val optsArr = JSONArray().apply { question.options.forEach { put(it) } }.toString()
        val cleanStem = question.hindiStem.ifBlank { question.stem }
        val expl = buildString {
            append(question.explanation)
            if (question.ncertRef.isNotBlank()) append("\n\n📖 ${question.ncertRef}")
            if (question.shortcutTrick.isNotBlank()) append("\n⚡ Topper Trick: ${question.shortcutTrick}")
        }.trim()
        toggleOrSaveToPrivateVault(
            sourceType = sourceType,
            sourceRefId = "q_${question.id}",
            title = "${question.subject.label} • ${question.chapter}",
            content = cleanStem,
            optionsJson = optsArr,
            correctIndex = question.correctIndex,
            explanation = expl,
            tags = "${question.subject.label}, ${question.level.label}, ${question.basis.label}"
        )
    }

    fun movePrivateVaultItem(itemId: String, targetFolderId: String) {
        viewModelScope.launch {
            vaultDao.movePrivateVaultItem(itemId, targetFolderId)
            if (_vaultMoveDialogItem.value?.id == itemId) {
                _vaultMoveDialogItem.value = _vaultMoveDialogItem.value?.copy(folderId = targetFolderId)
            }
            val folderName = vaultDao.getAllFoldersSnapshot().firstOrNull { it.id == targetFolderId }?.name ?: "Folder"
            showToast("📁 Moved to '$folderName'")
        }
    }

    fun deletePrivateVaultItem(item: PrivateVaultItemEntity) {
        viewModelScope.launch {
            if (item.localBlobPath.isNotBlank()) {
                withContext(Dispatchers.IO) { blobStorage?.deleteBlobFile(item.localBlobPath) }
            }
            vaultDao.deletePrivateVaultItem(item.id)
            if (_vaultMoveDialogItem.value?.id == item.id) {
                _vaultMoveDialogItem.value = null
            }
            showToast("Removed from Private Vault (0 KB server)")
        }
    }

    fun saveLocalMediaUriToVault(
        folderId: String?,
        uri: Uri,
        mediaType: String,
        fallbackMime: String,
        prefix: String,
        customTitle: String = "",
        tags: String = ""
    ) {
        val storage = blobStorage ?: run {
            showToast("Local blob storage unavailable.")
            return
        }
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                storage.saveUriToLocalVault(uri, fallbackMime, prefix)
            }
            if (saved == null) {
                showToast("Could not read selected file.")
                return@launch
            }
            val resolvedFolder = if (!folderId.isNullOrBlank()) folderId else ensureSourceFolder("Media").id
            val item = PrivateVaultItemEntity(
                id = "pv_${UUID.randomUUID().toString().take(10)}",
                folderId = resolvedFolder,
                sourceType = "Media",
                sourceRefId = "media_${UUID.randomUUID().toString().take(8)}",
                title = customTitle.trim().ifBlank { saved.fileName },
                content = "${mediaType.uppercase()} stored privately on device (${PrivateVaultBlobStorage.formatBytes(saved.byteSize)})",
                tags = tags.trim().ifBlank { "Offline $mediaType" },
                mediaType = mediaType,
                localBlobPath = saved.absolutePath,
                mimeType = saved.mimeType,
                byteSize = saved.byteSize
            )
            vaultDao.upsertPrivateVaultItem(item)
            showToast("🔐 Saved $mediaType locally (${PrivateVaultBlobStorage.formatBytes(saved.byteSize)} • 0 KB Server)")
        }
    }

    fun saveVoiceBytesToVault(
        folderId: String?,
        bytes: ByteArray,
        durationSec: Int,
        customTitle: String = "",
        tags: String = ""
    ) {
        val storage = blobStorage ?: return
        viewModelScope.launch {
            val fileName = "voice_note_${System.currentTimeMillis()}.m4a"
            val saved = withContext(Dispatchers.IO) {
                storage.saveBytesToLocalVault(bytes, fileName, "audio/mp4", "aud")
            } ?: return@launch
            val resolvedFolder = if (!folderId.isNullOrBlank()) folderId else ensureSourceFolder("Media").id
            val item = PrivateVaultItemEntity(
                id = "pv_${UUID.randomUUID().toString().take(10)}",
                folderId = resolvedFolder,
                sourceType = "Media",
                sourceRefId = "aud_${UUID.randomUUID().toString().take(8)}",
                title = customTitle.trim().ifBlank { "Voice Note (${durationSec}s)" },
                content = "Offline Audio Recording (${durationSec}s, ${PrivateVaultBlobStorage.formatBytes(saved.byteSize)})",
                tags = tags.trim().ifBlank { "Voice Note" },
                mediaType = "AUDIO",
                localBlobPath = saved.absolutePath,
                mimeType = saved.mimeType,
                byteSize = saved.byteSize
            )
            vaultDao.upsertPrivateVaultItem(item)
            showToast("🎙️ Saved Voice Note locally (${PrivateVaultBlobStorage.formatBytes(saved.byteSize)})")
        }
    }

    fun saveCustomNoteOrLinkToVault(
        folderId: String?,
        title: String,
        content: String,
        mediaType: String,
        externalUrl: String,
        tags: String
    ) {
        if (title.isBlank() && content.isBlank() && externalUrl.isBlank()) {
            showToast("Enter a title, note, or link first.")
            return
        }
        viewModelScope.launch {
            val resolvedFolder = if (!folderId.isNullOrBlank()) folderId else ensureSourceFolder("Note").id
            val resolvedMediaType = when {
                externalUrl.contains("youtube.com", true) || externalUrl.contains("youtu.be", true) -> "YOUTUBE"
                externalUrl.isNotBlank() -> "LINK"
                else -> mediaType
            }
            val item = PrivateVaultItemEntity(
                id = "pv_${UUID.randomUUID().toString().take(10)}",
                folderId = resolvedFolder,
                sourceType = if (resolvedMediaType == "YOUTUBE" || resolvedMediaType == "LINK") "Media" else "Note",
                sourceRefId = "custom_${UUID.randomUUID().toString().take(8)}",
                title = title.trim().ifBlank { externalUrl.take(40).ifBlank { "Personal Note" } },
                content = content.trim(),
                tags = tags.trim(),
                mediaType = resolvedMediaType,
                externalUrl = externalUrl.trim()
            )
            vaultDao.upsertPrivateVaultItem(item)
            showToast("🔐 Added to Local Private Vault!")
        }
    }

    fun readVaultTextPreview(path: String): String? = blobStorage?.readTextPreview(path)

    fun buildVaultJsonExport(): String {
        return blobStorage?.exportMetadataJson(studyFolders.value, privateVaultItems.value)
            ?: JSONObject().apply {
                put("folders", studyFolders.value.size)
                put("items", privateVaultItems.value.size)
            }.toString(2)
    }

    fun saveToVault(folderId: String, type: String, title: String, content: String, refId: String = "") {
        viewModelScope.launch {
            vaultDao.insertVaultEntry(
                VaultEntryEntity(
                    id = "ve_${UUID.randomUUID().toString().take(10)}",
                    folderId = folderId,
                    itemType = type,
                    title = title,
                    content = content,
                    refId = refId
                )
            )
            showToast("Saved to $type Vault (Offline)")
        }
    }

    fun toggleSaveQuestion(question: NeetQuestion) {
        viewModelScope.launch {
            if (savedQuestionIds.value.contains(question.id)) {
                vaultDao.deleteVaultEntryByRefAndType(question.id, "SAVED")
                showToast("Removed from Saved Vault")
            } else {
                vaultDao.insertVaultEntry(
                    VaultEntryEntity(
                        id = "ve_${UUID.randomUUID().toString().take(10)}",
                        folderId = "folder_default",
                        itemType = "SAVED",
                        title = question.chapter,
                        content = question.stem,
                        refId = question.id
                    )
                )
                showToast("✨ Saved to Offline Vault")
            }
        }
    }

    fun toggleStarQuestion(question: NeetQuestion) {
        viewModelScope.launch {
            if (starredQuestionIds.value.contains(question.id)) {
                vaultDao.deleteVaultEntryByRefAndType(question.id, "STARRED")
                showToast("Removed Star from question")
            } else {
                vaultDao.insertVaultEntry(
                    VaultEntryEntity(
                        id = "ve_${UUID.randomUUID().toString().take(10)}",
                        folderId = "folder_default",
                        itemType = "STARRED",
                        title = question.chapter,
                        content = question.stem,
                        refId = question.id
                    )
                )
                showToast("⭐ Starred to Offline Vault")
            }
        }
    }

    // --- Smart Question Reporting & Suggestions ---
    fun submitQuestionReport(question: NeetQuestion, reason: String, note: String) {
        viewModelScope.launch {
            val prof = userProfile.value ?: UserProfile(userId = currentUserId, username = currentUserName)
            cfWorkerClient.submitQuestionReport(prof.userId, prof.username, question.id, question.chapter, reason, note)
            firestoreRepo.submitQuestionReport(prof, question.id, question.stem, reason, note)
                .onSuccess { showToast("Report submitted! Error-Bounty queued for Admin review.") }
                .onFailure { showToast("Report failed: ${it.localizedMessage}") }
        }
    }

    fun submitSuggestion(title: String, note: String) {
        if (title.isBlank() && note.isBlank()) return
        viewModelScope.launch {
            val prof = userProfile.value ?: UserProfile(userId = currentUserId, username = currentUserName)
            val preview = title.ifBlank { note }.take(280)
            firestoreRepo.submitQuestionReport(prof, "SUGGESTION_BOX", preview, "Student Suggestion", note)
                .onSuccess { showToast("Suggestion sent to Admin Inbox!") }
                .onFailure {
                    vaultDao.enqueueOutbox(
                        SyncOutboxEntity(
                            id = "sug_${UUID.randomUUID().toString().take(10)}",
                            actionType = "SUGGESTION",
                            summary = preview,
                            payloadText = note
                        )
                    )
                    showToast("Saved suggestion offline — will sync automatically!")
                }
        }
    }

    // --- Arena Leaderboards ---
    fun computeSoloLeaderboard(startMillis: Long, endMillis: Long): List<SoloLeaderboardRow> {
        val grouped = quizLogs.value
            .filter { log ->
                val ts = (log.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L)) * 1000L
                ts in startMillis..endMillis
            }
            .groupBy { it.userId }

        return grouped.map { (uid, logs) ->
            val score = logs.sumOf { it.scoreDelta }
            val cor = logs.sumOf { it.correctCount }
            val wrg = logs.sumOf { it.wrongCount }
            val tot = cor + wrg
            val acc = if (tot <= 0L) 0 else ((cor * 100L) / tot).toInt()
            val latest = logs.first()
            SoloLeaderboardRow(
                userId = uid,
                username = latest.username,
                shieldTier = ShieldTier.fromString(latest.shieldTier),
                score = score,
                correct = cor,
                wrong = wrg,
                accuracyPct = acc
            )
        }.sortedByDescending { it.score }
    }

    fun computeSquadLeaderboard(startMillis: Long, endMillis: Long): List<SquadLeaderboardRow> {
        val logsInWindow = quizLogs.value.filter { log ->
            val ts = (log.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L)) * 1000L
            ts in startMillis..endMillis && log.squadId.isNotBlank()
        }
        val fromLogs = logsInWindow.groupBy { it.squadId }.map { (sqId, logs) ->
            val cor = logs.sumOf { it.correctCount }
            val wrg = logs.sumOf { it.wrongCount }
            val tot = cor + wrg
            SquadLeaderboardRow(
                squadId = sqId,
                squadName = logs.first().squadName.ifBlank { "NEET Squad" },
                score = logs.sumOf { it.scoreDelta },
                correct = cor,
                wrong = wrg,
                accuracyPct = if (tot <= 0L) 0 else ((cor * 100L) / tot).toInt()
            )
        }
        return if (fromLogs.isNotEmpty()) fromLogs.sortedByDescending { it.score }
        else squads.value.map { sq ->
            val acc = if (sq.totalAttempts <= 0L) 0 else ((sq.totalCorrect * 100L) / sq.totalAttempts).toInt()
            SquadLeaderboardRow(sq.id, sq.name, sq.totalScore, sq.totalCorrect, (sq.totalAttempts - sq.totalCorrect).coerceAtLeast(0), acc)
        }
    }

    fun createSquad(name: String) {
        viewModelScope.launch {
            val prof = userProfile.value ?: UserProfile(userId = currentUserId, username = currentUserName)
            firestoreRepo.createSquad(name, prof)
                .onSuccess { showToast("Squad '${it.name}' created! Code: ${it.inviteCode}") }
                .onFailure { showToast("Failed: ${it.localizedMessage}") }
        }
    }

    fun joinSquad(code: String) {
        viewModelScope.launch {
            firestoreRepo.joinSquadByCode(code)
                .onSuccess { showToast("Joined squad: $it") }
                .onFailure { showToast("Join failed: ${it.localizedMessage}") }
        }
    }

    fun createDuel(topic: String) {
        viewModelScope.launch {
            val name = userProfile.value?.username ?: currentUserName
            firestoreRepo.createDuel(name, topic)
                .onSuccess { showToast("1v1 Duel Room open! Waiting for challenger...") }
                .onFailure { showToast("Duel failed: ${it.localizedMessage}") }
        }
    }

    fun joinDuel(duel: DuelMatch) {
        viewModelScope.launch {
            val name = userProfile.value?.username ?: currentUserName
            firestoreRepo.joinDuel(duel, name)
                .onSuccess {
                    startCustomPaper(null, 10, "1v1 Duel: ${duel.topic}", activeDuel = duel)
                }
                .onFailure { showToast("Could not join duel: ${it.localizedMessage}") }
        }
    }

    // --- Community Chat (Optimistic Room Outbox + Dedup + 35-Credit Media Quota + @dinu AI) ---
    @Volatile
    private var lastCommunitySendAtMillis: Long = 0L

    fun sendCommunityMessage(text: String) {
        sendCommunityMessageAdvanced(text, null, "", "", null, 0L)
    }

    fun sendCommunityMessageAdvanced(
        text: String,
        replyTo: CommunityMessage?,
        mediaType: String,
        mimeType: String,
        bytes: ByteArray?,
        personalSelfDestructSeconds: Long
    ) {
        val cleanText = text.trim()
        if (cleanText.isBlank() && bytes == null) {
            showToast("कृपया संदेश लिखें या फ़ाइल चुनें।")
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastCommunitySendAtMillis < 450L) return
        lastCommunitySendAtMillis = now

        val settings = communitySettings.value
        val sessionUser = appPrefs.value.authSession.username
        val prof = (userProfile.value ?: UserProfile(userId = currentUserId, username = currentUserName)).let {
            if (sessionUser.isNotBlank()) it.copy(username = sessionUser) else it
        }
        if (settings.isLocked && !isEmailVerifiedAdmin && !appPrefs.value.adminUnlockedLocally) {
            showToast("🔒 Admin has temporarily locked Community Chat.")
            return
        }
        if (currentUserId in settings.blockedCommunityUids) {
            showToast("🚫 You are currently muted/restricted from Community Chat.")
            return
        }

        viewModelScope.launch {
            var uploadedMediaId = ""
            var sizeMb = 0.0

            if (mediaType.isNotBlank() && bytes != null) {
                val creditsNeeded = ceil(bytes.size / (1024.0 * 1024.0)).toInt().coerceAtLeast(1)
                if (creditsNeeded > dailyCreditsRemaining.value) {
                    showToast("⚠️ Insufficient daily media credits ($creditsNeeded Cr needed, ${dailyCreditsRemaining.value}/35 Cr left)")
                    return@launch
                }
                sizeMb = bytes.size / (1024.0 * 1024.0)
                val up = cfWorkerClient.uploadEphemeralMedia(
                    uid = currentUserId,
                    username = prof.username,
                    roomId = "NEET_2027_GLOBAL",
                    mediaType = mediaType,
                    mimeType = mimeType,
                    bytes = bytes
                ).getOrNull()
                uploadedMediaId = up?.mediaId ?: "comm_med_${System.currentTimeMillis()}"

                val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                prefs.recordMediaCreditsSpent(todayKey, creditsNeeded)

                vaultDao.archiveSecretMessage(
                    LocalSecretArchiveEntity(
                        id = uploadedMediaId,
                        roomId = "NEET_2027_GLOBAL",
                        senderName = prof.username,
                        text = cleanText.ifBlank { "$mediaType attachment" }
                    )
                )
            }

            val clientMsgId = "cmsg_${UUID.randomUUID().toString().take(12)}"
            val expiresAt = if (personalSelfDestructSeconds > 0L) now + personalSelfDestructSeconds * 1000L else 0L
            val effectiveText = cleanText.ifBlank { "📎 Shared $mediaType (90s Auto-Purge)" }

            val localEntity = LocalCommunityMessageEntity(
                clientMessageId = clientMsgId,
                userId = prof.userId,
                username = prof.username.ifBlank { "aspirant" },
                shieldTier = prof.shieldTier,
                text = effectiveText,
                aiGenerated = false,
                replyToId = replyTo?.id.orEmpty(),
                replyToUsername = replyTo?.username.orEmpty(),
                replyToPreview = replyTo?.text.orEmpty(),
                mediaType = mediaType,
                mediaId = uploadedMediaId,
                mediaSizeMb = sizeMb,
                mediaPurgeAtMillis = if (mediaType.isNotBlank()) now + 90_000L else 0L,
                expiresAtMillis = expiresAt,
                deliveryStatus = "SENDING",
                createdAtMillis = now,
                updatedAtMillis = now
            )
            vaultDao.upsertLocalCommunityMessage(localEntity)

            val postResult = firestoreRepo.postCommunityMessageAdvanced(
                profile = prof,
                text = effectiveText,
                aiGenerated = false,
                replyToId = replyTo?.id.orEmpty(),
                replyToUsername = replyTo?.username.orEmpty(),
                replyToPreview = replyTo?.text.orEmpty(),
                mediaType = mediaType,
                mediaId = uploadedMediaId,
                mediaSizeMb = sizeMb,
                expiresAtMillis = expiresAt,
                clientMessageId = clientMsgId
            )

            postResult.onSuccess { postedMsgId ->
                vaultDao.upsertLocalCommunityMessage(
                    localEntity.copy(
                        serverId = postedMsgId,
                        deliveryStatus = "SENT",
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
                if (mediaType.isNotBlank()) {
                    showToast("Sent $mediaType! Server auto-purges in 90s (Kept in phone storage).")
                }
                if (effectiveText.contains("@dinu", ignoreCase = true)) {
                    val contextLines = communityMessages.value.takeLast(120).map { m -> "@${m.username}: ${m.text}" }
                    aiRepo.generateCommunityDinuReply(
                        askingUsername = prof.username,
                        doubtText = effectiveText,
                        recentMessagesContext = contextLines
                    ).onSuccess { reply ->
                        val aiClientId = "cmsg_ai_${UUID.randomUUID().toString().take(10)}"
                        firestoreRepo.postCommunityMessageAdvanced(
                            profile = prof,
                            text = reply,
                            aiGenerated = true,
                            replyToId = postedMsgId,
                            replyToUsername = prof.username,
                            replyToPreview = effectiveText,
                            clientMessageId = aiClientId
                        )
                    }.onFailure { err ->
                        showToast("DINU AI error: ${err.localizedMessage}")
                    }
                }
            }.onFailure { err ->
                vaultDao.upsertLocalCommunityMessage(
                    localEntity.copy(
                        deliveryStatus = "FAILED",
                        retryCount = localEntity.retryCount + 1,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
                showToast("⚠️ Message queued (tap Retry): ${err.localizedMessage ?: "Network offline"}")
            }
        }
    }

    fun retryCommunityMessage(msg: CommunityMessage) {
        viewModelScope.launch {
            val cid = msg.clientMessageId.ifBlank { msg.id }
            val prof = userProfile.value ?: UserProfile(userId = currentUserId, username = msg.username.ifBlank { currentUserName })
            firestoreRepo.postCommunityMessageAdvanced(
                profile = prof,
                text = msg.text,
                aiGenerated = msg.aiGenerated,
                replyToId = msg.replyToId,
                replyToUsername = msg.replyToUsername,
                replyToPreview = msg.replyToPreview,
                mediaType = msg.mediaType,
                mediaId = msg.mediaId,
                mediaSizeMb = msg.mediaSizeMb,
                expiresAtMillis = msg.expiresAtMillis,
                clientMessageId = cid
            ).onSuccess { serverId ->
                vaultDao.deleteLocalCommunityMessage(cid, serverId)
                showToast("✅ Message sent!")
            }.onFailure { err ->
                showToast("Retry failed: ${err.localizedMessage}")
            }
        }
    }

    private suspend fun flushPendingCommunityOutbox() {
        val pending = vaultDao.getPendingCommunityMessages()
        if (pending.isEmpty()) return
        val prof = userProfile.value ?: UserProfile(userId = currentUserId, username = currentUserName)
        pending.forEach { item ->
            firestoreRepo.postCommunityMessageAdvanced(
                profile = prof,
                text = item.text,
                aiGenerated = item.aiGenerated,
                replyToId = item.replyToId,
                replyToUsername = item.replyToUsername,
                replyToPreview = item.replyToPreview,
                mediaType = item.mediaType,
                mediaId = item.mediaId,
                mediaSizeMb = item.mediaSizeMb,
                expiresAtMillis = item.expiresAtMillis,
                clientMessageId = item.clientMessageId
            ).onSuccess { serverId ->
                vaultDao.upsertLocalCommunityMessage(
                    item.copy(serverId = serverId, deliveryStatus = "SENT", updatedAtMillis = System.currentTimeMillis())
                )
            }
        }
    }

    fun toggleCommunityLike(msg: CommunityMessage) {
        viewModelScope.launch {
            firestoreRepo.toggleCommunityMessageLike(msg)
        }
    }

    fun reportCommunityMessage(msg: CommunityMessage) {
        viewModelScope.launch {
            firestoreRepo.reportCommunityMessage(msg).onSuccess { autoDeleted ->
                if (autoDeleted) {
                    showToast("🚨 3 Reports reached — Message automatically deleted for everyone!")
                } else {
                    showToast("🚩 Reported (${msg.reportedByUids.size + 1}/3 towards auto-delete).")
                }
            }
        }
    }

    fun deleteCommunityMessageForEveryone(msgId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteCommunityMessageForEveryone(msgId)
                .onSuccess { showToast("Deleted from community for everyone!") }
        }
    }

    fun adminPinCommunityMessage(msgId: String, pin: Boolean) {
        viewModelScope.launch {
            firestoreRepo.adminPinCommunityMessage(msgId, pin)
                .onSuccess { showToast(if (pin) "📌 Pinned message to top!" else "Unpinned message.") }
        }
    }

    fun adminBlockCommunityUser(targetUid: String, block: Boolean) {
        viewModelScope.launch {
            val cur = communitySettings.value
            val nextList = if (block) (cur.blockedCommunityUids + targetUid).distinct() else (cur.blockedCommunityUids - targetUid)
            firestoreRepo.adminUpdateCommunitySettings(cur.copy(blockedCommunityUids = nextList))
                .onSuccess { showToast(if (block) "🚫 User blocked from Community!" else "User unblocked.") }
        }
    }

    fun adminUpdateCommunitySettings(newSettings: CommunitySettings) {
        viewModelScope.launch {
            firestoreRepo.adminUpdateCommunitySettings(newSettings)
                .onSuccess { showToast("✅ Community rules updated live!") }
        }
    }

    // --- Secret Chat ---
    fun createSecretRoom(title: String, mode: String) {
        viewModelScope.launch {
            firestoreRepo.createSecretRoom(title, mode)
                .onSuccess { room ->
                    openSecretRoom(room)
                    showToast("Room ready! Code: ${room.roomCode} • ID: ${room.id}")
                }
                .onFailure { showToast("Room failed: ${it.localizedMessage}") }
        }
    }

    fun joinSecretRoom(idOrCode: String) {
        if (idOrCode.isBlank()) return
        viewModelScope.launch {
            firestoreRepo.joinSecretRoomByIdOrCode(idOrCode)
                .onSuccess { openSecretRoom(it) }
                .onFailure { showToast(it.localizedMessage ?: "Room not found") }
        }
    }

    fun startOneOnOneByUsernameAndSecretCode(friendUsername: String, friendSecretCode: String) {
        val cleanUser = friendUsername.trim().removePrefix("@")
        val cleanCode = friendSecretCode.trim()
        if (cleanUser.isBlank() || cleanCode.isBlank()) {
            showToast("Enter friend's Username & Secret Code")
            return
        }
        viewModelScope.launch {
            val partner = crmStudents.value.firstOrNull {
                it.username.equals(cleanUser, ignoreCase = true) ||
                    it.mobileNumber == cleanUser
            } ?: firestoreRepo.findStudentRemote(cleanUser)
            val resolvedHandle = partner?.username?.ifBlank { cleanUser } ?: cleanUser
            val existing = mySecretRooms.value.firstOrNull {
                it.roomCode.equals(cleanCode, ignoreCase = true) ||
                    it.title.contains(resolvedHandle, ignoreCase = true) ||
                    (partner != null && partner.userId in it.memberUids)
            }
            if (existing != null) {
                openSecretRoom(existing)
            } else {
                createSecretRoom("@$resolvedHandle • Direct ($cleanCode)", "SECRET_CHAT")
            }
        }
    }

    fun openSecretRoom(room: SecretRoom) {
        pushNavHistory()
        _activeSecretRoom.value = room
        _subScreen.value = SubScreen.SECRET_ROOM_DETAIL
        viewModelScope.launch {
            prefs.markSecretRoomRead(room.id)
            firestoreRepo.refreshSecretMessagesForRoom(room.id, currentUserId)
        }
        secretMsgJob?.cancel()
        secretMsgJob = viewModelScope.launch {
            firestoreRepo.observeSecretMessages(room.id, currentUserId)
                .catch { emit(emptyList()) }
                .collect { msgs ->
                    _secretMessages.value = msgs
                    if (msgs.isNotEmpty()) {
                        prefs.markSecretRoomRead(room.id)
                        firestoreRepo.markSecretMessagesSeen(room.id, msgs, currentUserId)
                    }
                }
        }
        secretRoomPollJob?.cancel()
        secretRoomPollJob = viewModelScope.launch {
            while (_subScreen.value == SubScreen.SECRET_ROOM_DETAIL && _activeSecretRoom.value?.id == room.id) {
                firestoreRepo.refreshSecretMessagesForRoom(room.id, currentUserId)
                firestoreRepo.refreshSecretRooms(currentUserId)
                delay(1800L)
            }
        }
    }

    fun setSecretTyping(typing: Boolean) {
        val room = _activeSecretRoom.value ?: return
        typingAutoClearJob?.cancel()
        viewModelScope.launch {
            firestoreRepo.setSecretRoomTyping(room.id, if (typing) currentUserId else "")
        }
        if (typing) {
            typingAutoClearJob = viewModelScope.launch {
                delay(3500L)
                firestoreRepo.setSecretRoomTyping(room.id, "")
            }
        }
    }

    fun sendSecretMessage(text: String, ttlSeconds: Long, replyPreview: String) {
        val room = _activeSecretRoom.value ?: return
        if (text.isBlank()) return
        val cmdResponse = NeetQuestionBank.slashCommands.entries.firstOrNull {
            text.trim().startsWith(it.key, ignoreCase = true)
        }
        val finalBody = if (cmdResponse != null) "${text.trim()}\n→ ${cmdResponse.value}" else text.trim()
        val cmdTag = cmdResponse?.key ?: ""

        viewModelScope.launch {
            val name = userProfile.value?.username ?: currentUserName
            firestoreRepo.sendSecretMessage(room, name, finalBody, ttlSeconds, replyPreview, cmdTag)
                .onFailure { showToast("Failed: ${it.localizedMessage}") }
        }
    }

    fun sendSecretMediaMessage(
        mediaType: String,
        mimeType: String,
        bytes: ByteArray,
        durationSeconds: Int,
        caption: String,
        ttlSeconds: Long
    ) {
        val room = _activeSecretRoom.value ?: return
        when (mediaType) {
            "PHOTO" -> if (bytes.size > 1_000_000) {
                showToast("Photo exceeds 1 MB strict limit!")
                return
            }
            "VOICE" -> if (durationSeconds > 15) {
                showToast("Voice note capped at 15s max!")
                return
            }
            "VIDEO" -> if (durationSeconds > 5 || bytes.size > 5_000_000) {
                showToast("Video capped at 5s & <5 MB!")
                return
            }
        }
        viewModelScope.launch {
            val name = userProfile.value?.username ?: currentUserName
            cfWorkerClient.uploadEphemeralMedia(
                uid = currentUserId,
                username = name,
                roomId = room.id,
                mediaType = mediaType,
                mimeType = mimeType,
                bytes = bytes,
                durationSeconds = durationSeconds
            ).onSuccess { up ->
                val labelText = caption.ifBlank {
                    when (mediaType) {
                        "PHOTO" -> "📷 Photo (${bytes.size / 1024} KB) • Server auto-deletes in 90s"
                        "VOICE" -> "🎤 Voice Note (${durationSeconds}s) • Server auto-deletes in 90s"
                        else -> "🎬 Short Video (${durationSeconds}s, ${bytes.size / 1024} KB) • Server auto-deletes in 90s"
                    }
                }
                vaultDao.archiveSecretMessage(
                    LocalSecretArchiveEntity(
                        id = up.mediaId,
                        roomId = room.id,
                        senderName = name,
                        text = labelText
                    )
                )
                firestoreRepo.sendSecretMessage(
                    room = room,
                    senderName = name,
                    text = labelText,
                    ttlSeconds = ttlSeconds.coerceAtMost(90L),
                    mediaType = mediaType,
                    mediaId = up.mediaId,
                    mediaExpiresAtMillis = up.expiresAtMillis
                ).onSuccess {
                    showToast("Sent! Server copy auto-purges in 90s (Local copy kept).")
                }.onFailure { showToast("Send failed: ${it.localizedMessage}") }
            }.onFailure {
                showToast("Media upload error: ${it.localizedMessage}")
            }
        }
    }

    fun deleteSecretMessageForEveryone(msgId: String) {
        val room = _activeSecretRoom.value ?: return
        viewModelScope.launch {
            firestoreRepo.deleteSecretMessage(room.id, msgId)
                .onSuccess { showToast("Deleted from room & cloud!") }
        }
    }

    fun hideMessageForMe(msgId: String) {
        viewModelScope.launch {
            prefs.hideMessageForMe(msgId)
            showToast("Deleted for you only.")
        }
    }

    fun saveSecretMessageLocally(msg: SecretMessage) {
        val room = _activeSecretRoom.value ?: return
        viewModelScope.launch {
            vaultDao.archiveSecretMessage(
                LocalSecretArchiveEntity(
                    id = msg.id,
                    roomId = room.id,
                    senderName = msg.senderName,
                    text = msg.text
                )
            )
            showToast("Saved to Phone Offline Vault (0 KB server)")
        }
    }

    fun blockUser(uid: String) {
        viewModelScope.launch {
            prefs.blockUser(uid)
            showToast("User blocked locally")
        }
    }

    fun unblockUser(uid: String) {
        viewModelScope.launch {
            prefs.unblockUser(uid)
            showToast("User unblocked")
        }
    }

    // --- Dual-Code Security & Emergency Box ---
    fun updateCodesWithVerification(
        mobile: String,
        newSecurityCode: String,
        newSecretCode: String,
        verificationCode: String,
        isResettingSecurity: Boolean?
    ) {
        val currentSec = privateSecurity.value
        if (isResettingSecurity == true && currentSec != null && verificationCode != currentSec.secretCode) {
            showToast("Invalid Secret Code! Cannot reset Security Code.")
            return
        }
        if (isResettingSecurity == false && currentSec != null && verificationCode != currentSec.securityCode) {
            showToast("Invalid Security Code! Cannot reset Secret Code.")
            return
        }
        viewModelScope.launch {
            prefs.updateSessionCodes(newSecurityCode, newSecretCode, mobile)
            firestoreRepo.updateSecurityCodes(currentUserId, mobile, newSecurityCode, newSecretCode)
                .onSuccess { showToast("Security & Secret Codes updated!") }
                .onFailure { showToast("Update failed: ${it.localizedMessage}") }
        }
    }

    fun sendToEmergencyBox(mobileNumber: String) {
        viewModelScope.launch {
            val prof = userProfile.value ?: UserProfile(userId = currentUserId, username = currentUserName, fullName = currentUserName)
            val sec = privateSecurity.value
            firestoreRepo.submitEmergencyTicket(
                profile = prof,
                mobileNumber = mobileNumber,
                securityCodeSnapshot = sec?.securityCode.orEmpty(),
                secretCodeSnapshot = sec?.secretCode.orEmpty()
            )
                .onSuccess { showToast("High-priority ticket sent to Admin Emergency Box!") }
                .onFailure { showToast("Failed: ${it.localizedMessage}") }
        }
    }

    // --- Admin Command Center V2 ---
    fun unlockAdminWithPin(pin: String): Boolean {
        val clean = pin.trim()
        val liveAccessKey = appConfig.value?.activeAccessKey?.trim().orEmpty()
        val matchedSubAdmin = _subAdmins.value.firstOrNull {
            it.accessKey.isNotBlank() && it.accessKey.equals(clean, ignoreCase = true)
        }
        val isMasterMatch = clean == "DINU@2027" ||
            (liveAccessKey.isNotBlank() && liveAccessKey != "DINU2027" && clean.equals(liveAccessKey, ignoreCase = true))

        val ok = isMasterMatch || matchedSubAdmin != null
        if (ok) {
            viewModelScope.launch {
                prefs.setAdminUnlocked(true)
                if (matchedSubAdmin != null && !isMasterMatch) {
                    _subAdminPermissions.value = SubAdminPermissions(
                        resolveReports = matchedSubAdmin.resolveReports,
                        publishContent = matchedSubAdmin.publishContent,
                        editUserCodes = matchedSubAdmin.editUserCodes,
                        manageAppLock = matchedSubAdmin.manageAppLock,
                        manageEmergencyBox = matchedSubAdmin.manageEmergencyBox,
                        manageSquads = matchedSubAdmin.manageSquads
                    )
                    prefs.setActiveAdminRoleLabel("Sub-Admin: ${matchedSubAdmin.name}")
                    showToast("Unlocked Sub-Admin Mode (${matchedSubAdmin.name})")
                } else {
                    _subAdminPermissions.value = SubAdminPermissions(
                        resolveReports = true,
                        publishContent = true,
                        editUserCodes = true,
                        manageAppLock = true,
                        manageEmergencyBox = true,
                        manageSquads = true
                    )
                    prefs.setActiveAdminRoleLabel("Master Admin")
                    showToast("Unlocked Master Admin Command Center!")
                }
            }
            loadAdminStreams()
            openSubScreen(SubScreen.ADMIN_COMMAND)
        }
        return ok
    }

    fun logoutAdminMode() {
        viewModelScope.launch {
            prefs.setAdminUnlocked(false)
            prefs.setActiveAdminRoleLabel("")
            _subAdminPermissions.value = SubAdminPermissions()
            if (_subScreen.value == SubScreen.ADMIN_COMMAND) {
                _subScreen.value = SubScreen.NONE
            }
            showToast("Exited Admin Mode • Returned to Student View")
        }
    }

    fun updateSubAdminPermissions(perms: SubAdminPermissions) {
        _subAdminPermissions.value = perms
    }

    fun loadAdminStreams() {
        viewModelScope.launch {
            firestoreRepo.refreshSubAdmins()
            firestoreRepo.refreshReportsAndTickets()
            firestoreRepo.refreshCrmDirectory()
            firestoreRepo.refreshAuditLogs()
            firestoreRepo.refreshHeaderTapConfig()
        }
        viewModelScope.launch {
            firestoreRepo.observeAllUsersForAdmin().catch { emit(emptyList()) }.collect { users ->
                _adminUsers.value = users
                _adminUserRows.value = firestoreRepo.enrichAdminUserRows(users)
            }
        }
        viewModelScope.launch {
            firestoreRepo.observeEmergencyTicketsForAdmin().catch { emit(emptyList<EmergencyTicket>()) }.collect { _adminTickets.value = it }
        }
        viewModelScope.launch {
            firestoreRepo.observeAllReportsForAdmin().catch { emit(emptyList<QuestionReport>()) }.collect { _adminReports.value = it }
        }
        viewModelScope.launch {
            firestoreRepo.observeSubAdminsForAdmin().catch { emit(emptyList<SubAdminAccount>()) }.collect { _subAdmins.value = it }
        }
    }

    fun adminEditUserCodes(targetUid: String, securityCode: String, secretCode: String) {
        viewModelScope.launch {
            firestoreRepo.adminUpdateUserCodesOnly(targetUid, securityCode, secretCode)
                .onSuccess {
                    _adminUserRows.value = firestoreRepo.enrichAdminUserRows(_adminUsers.value)
                    showToast("Updated codes for $targetUid")
                }
                .onFailure { showToast("Admin edit failed: ${it.localizedMessage}") }
        }
    }

    fun adminResolveTicket(ticketId: String) {
        viewModelScope.launch {
            firestoreRepo.resolveEmergencyTicketForAdmin(ticketId)
                .onSuccess { showToast("✅ Emergency ticket marked RESOLVED.") }
        }
    }

    fun adminDeleteTicket(ticketId: String) {
        viewModelScope.launch {
            firestoreRepo.adminDeleteEmergencyTicket(ticketId)
                .onSuccess { showToast("Emergency ticket deleted from server.") }
        }
    }

    fun adminResolveReport(reportId: String, awardTopperBountyUid: String? = null, xpBonus: Long = 50L) {
        viewModelScope.launch {
            firestoreRepo.adminResolveQuestionReport(reportId)
                .onSuccess {
                    if (!awardTopperBountyUid.isNullOrBlank()) {
                        firestoreRepo.adminAwardBountyPoints(awardTopperBountyUid, xpBonus)
                    }
                    showToast("Report resolved & Topper Shortcut / Bounty awarded!")
                }
        }
    }

    fun adminDeleteReport(reportId: String) {
        viewModelScope.launch {
            firestoreRepo.adminDeleteQuestionReport(reportId)
                .onSuccess { showToast("Report / suggestion deleted.") }
        }
    }

    fun adminSaveSubAdmin(
        name: String,
        handleOrEmail: String,
        accessKey: String,
        perms: SubAdminPermissions
    ) {
        if (name.isBlank() || accessKey.trim().length < 4) {
            showToast("Sub-Admin name and 4+ char Access Key required")
            return
        }
        viewModelScope.launch {
            val account = SubAdminAccount(
                subAdminId = "sa_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                name = name.trim(),
                handleOrEmail = handleOrEmail.trim().ifBlank { name.trim() },
                accessKey = accessKey.trim(),
                resolveReports = perms.resolveReports,
                publishContent = perms.publishContent,
                editUserCodes = perms.editUserCodes,
                manageAppLock = perms.manageAppLock,
                manageEmergencyBox = perms.manageEmergencyBox,
                manageSquads = perms.manageSquads
            )
            firestoreRepo.adminSaveSubAdmin(account)
                .onSuccess { showToast("Sub-Admin '${account.name}' added!") }
                .onFailure { showToast("Failed: ${it.localizedMessage}") }
        }
    }

    fun adminToggleSubAdminPermission(account: SubAdminAccount) {
        viewModelScope.launch {
            firestoreRepo.adminSaveSubAdmin(account)
                .onSuccess { showToast("Updated permissions for ${account.name}") }
        }
    }

    fun adminDeleteSubAdmin(subAdminId: String) {
        viewModelScope.launch {
            firestoreRepo.adminDeleteSubAdmin(subAdminId)
                .onSuccess { showToast("Sub-Admin removed.") }
        }
    }

    fun adminDeletePublishedModule(moduleId: String) {
        viewModelScope.launch {
            firestoreRepo.adminDeletePublishedModule(moduleId)
                .onSuccess { showToast("Published module removed.") }
        }
    }

    fun adminSaveAppConfig(
        lockMode: String,
        accessKey: String,
        expiryHours: Int,
        announcement: String,
        keyType: String = "UNLIMITED",
        usesRemaining: Long = 100L
    ) {
        viewModelScope.launch {
            prefs.cacheLockState(lockMode, announcement)
            firestoreRepo.adminUpdateAppConfig(lockMode, accessKey, expiryHours, announcement, keyType, usesRemaining)
                .onSuccess { showToast("App Lock & Access Key updated live!") }
                .onFailure { showToast("Failed: ${it.localizedMessage}") }
        }
    }

    fun saveAdminHeaderTapConfig(config: HeaderTapConfig) {
        viewModelScope.launch {
            val stamped = config.copy(updatedBy = currentUserId)
            prefs.saveHeaderTapConfigJson(stamped.toJsonString())
            if (isEmailVerifiedAdmin || appPrefs.value.adminUnlockedLocally) {
                firestoreRepo.adminSaveHeaderTapConfig(stamped)
                    .onSuccess { showToast("✅ Header 1/2/3-Tap Actions saved to Cloud & Offline!") }
                    .onFailure { showToast("Saved locally (Cloud sync pending: ${it.localizedMessage})") }
            } else {
                showToast("✅ Header 1/2/3-Tap Actions applied locally!")
            }
        }
    }

    fun resetAdminHeaderTapConfigToDefaults() {
        saveAdminHeaderTapConfig(HeaderTapConfig())
    }

    // --- Admin Card #2: Unified CRM & Audit Ledger Actions ---
    fun syncCrmNow() {
        viewModelScope.launch {
            firestoreRepo.refreshCrmDirectory()
            firestoreRepo.refreshAuditLogs()
            cfWorkerClient.fetchCrmStudents().getOrNull()?.forEach { edgeItem ->
                vaultDao.upsertCachedCrmStudent(
                    CachedCrmStudentEntity(edgeItem.userId, edgeItem.toJson().toString(), System.currentTimeMillis())
                )
            }
            crmStudents.value.forEach { item ->
                vaultDao.upsertCachedCrmStudent(
                    CachedCrmStudentEntity(item.userId, item.toJson().toString(), System.currentTimeMillis())
                )
            }
            showToast("✅ CRM Directory Synced (${crmStudents.value.size} students)")
        }
    }

    fun adminSaveUnifiedStudentAction(
        updated: UnifiedStudentCrmItem,
        auditAction: String,
        auditDetails: String
    ) {
        viewModelScope.launch {
            val adminLabel = appPrefs.value.activeAdminRoleLabel.ifBlank { "Master Admin" }
            val audit = AdminAuditLogEntry(
                id = "aud_${UUID.randomUUID().toString().take(10)}",
                adminLabel = adminLabel,
                action = auditAction,
                targetUserId = updated.userId,
                targetLabel = "@${updated.username}",
                details = auditDetails,
                createdAtMillis = System.currentTimeMillis()
            )
            vaultDao.upsertCachedCrmStudent(CachedCrmStudentEntity(updated.userId, updated.toJson().toString(), System.currentTimeMillis()))
            vaultDao.insertAdminAuditLog(
                AdminAuditLogEntity(audit.id, audit.adminLabel, audit.action, audit.targetUserId, audit.targetLabel, audit.details, audit.createdAtMillis)
            )
            firestoreRepo.adminSaveUnifiedStudent(updated, audit)
            cfWorkerClient.syncCrmAction(updated.userId, updated.toJson().toString(), audit)
            showToast("✅ $auditAction saved for @${updated.username}")
        }
    }

    fun adminBulkModeration(userIds: Set<String>, mode: ModerationMode) {
        if (userIds.isEmpty()) return
        viewModelScope.launch {
            val muteUntil = if (mode == ModerationMode.MUTE_24H) System.currentTimeMillis() + 86_400_000L else 0L
            crmStudents.value.filter { it.userId in userIds }.forEach { student ->
                val updated = student.copy(moderationMode = mode, muteUntilMillis = muteUntil)
                vaultDao.upsertCachedCrmStudent(CachedCrmStudentEntity(updated.userId, updated.toJson().toString(), System.currentTimeMillis()))
                firestoreRepo.adminSaveUnifiedStudent(updated, null)
            }
            val audit = AdminAuditLogEntry(
                id = "aud_${UUID.randomUUID().toString().take(10)}",
                adminLabel = appPrefs.value.activeAdminRoleLabel.ifBlank { "Master Admin" },
                action = "BULK_${mode.name}",
                targetLabel = "${userIds.size} Students",
                details = "Bulk applied ${mode.label} to ${userIds.size} selected students"
            )
            vaultDao.insertAdminAuditLog(
                AdminAuditLogEntity(audit.id, audit.adminLabel, audit.action, "", audit.targetLabel, audit.details, audit.createdAtMillis)
            )
            firestoreRepo.logAdminAudit(audit)
            showToast("✅ Applied ${mode.label} to ${userIds.size} students!")
        }
    }

    fun buildStudentPreviewSnapshot(student: UnifiedStudentCrmItem): StudentPreviewSnapshot {
        val cfg = appConfig.value
        val flags = featureFlags.value
        val lockMode = cfg?.lockMode ?: "NONE"
        val locked = when (lockMode) {
            "ALL" -> true
            "NEW_ONLY" -> student.registeredAtMillis >= ((cfg?.updatedAt?.seconds ?: 0L) * 1000L - 60_000L)
            "OLD_ONLY" -> student.registeredAtMillis < ((cfg?.updatedAt?.seconds ?: 0L) * 1000L)
            else -> false
        } || student.moderationMode == ModerationMode.BANNED
        val lockReason = when {
            student.moderationMode == ModerationMode.BANNED -> "Account Banned / Locked by Admin"
            locked -> "App Lock ($lockMode) Active — Key Required"
            else -> "Unlocked • Full Study Access"
        }
        val activeSummaries = buildList {
            add("AI: ${if (flags.floatingDinuAiEnabled) "ON" else "OFF"}")
            add("Community: ${if (flags.communityChatEnabled) "ON (${flags.communityMinCreditsRequired}Cr)" else "OFF"}")
            add("Secret Chat: ${if (flags.secretChatEnabled) "ON" else "OFF"}")
            add("3D Labs: ${if (flags.threeDLabsEnabled) "ON" else "OFF"}")
            add("Arena: ${if (flags.arenaEnabled) "ON" else "OFF"}")
            add("Exam Lockdown: ${if (flags.examLockdownEnabled) "STRICT" else "NORMAL"}")
            if (flags.emergencyReadOnlyVaultMode) add("OFFLINE READ-ONLY VAULT")
        }
        return StudentPreviewSnapshot(
            student = student,
            appLockActiveForStudent = locked,
            appLockReason = lockReason,
            communityAllowed = flags.communityChatEnabled && student.moderationMode == ModerationMode.ACTIVE,
            floatingAiEnabled = flags.floatingDinuAiEnabled && !flags.emergencyReadOnlyVaultMode,
            vaultAccessAllowed = true,
            modulesAccessAllowed = !locked,
            activeFeatureFlagsSummary = activeSummaries
        )
    }

    // --- Admin Card #3: Lock & Kill-Switch Actions ---
    fun adminDeployLiveLockConfig(
        lockMode: String,
        scheduledEnabled: Boolean,
        lockStartMillis: Long,
        lockEndMillis: Long,
        headline: String,
        message: String,
        whatsappAdmin: String,
        whatsappChannel: String
    ) {
        viewModelScope.launch {
            prefs.cacheLockState(lockMode, message)
            firestoreRepo.adminUpsertAppLock(
                lockMode = lockMode,
                announcement = message,
                whatsappAdminNumber = whatsappAdmin,
                whatsappChannelUrl = whatsappChannel,
                scheduledLockEnabled = scheduledEnabled,
                lockStartEpochMillis = lockStartMillis,
                lockEndEpochMillis = lockEndMillis,
                lockHeadline = headline,
                lockMessage = message
            )
            pushLiveConfigToWorker()
            showToast("🔒 App Lock & Schedule Deployed Live!")
        }
    }

    fun adminCreateSmartAccessKey(
        rawKey: String,
        isLimitedUse: Boolean,
        maxUses: Int,
        expiryHours: Int
    ) {
        val clean = rawKey.trim().uppercase()
        if (clean.length !in 5..11) {
            showToast("⚠️ Smart Access Key must be 5 to 11 characters!")
            return
        }
        viewModelScope.launch {
            val expiresAt = if (expiryHours > 0) System.currentTimeMillis() + expiryHours * 3_600_000L else 0L
            val keyType = if (isLimitedUse) "LIMITED_USE" else "UNLIMITED"
            val created = firestoreRepo.adminGenerateAccessKey(
                accessKey = clean,
                keyType = keyType,
                usesRemaining = if (isLimitedUse) maxUses.coerceAtLeast(1) else 1000,
                expiresAtMillis = expiresAt,
                createdBy = appPrefs.value.activeAdminRoleLabel.ifBlank { "Admin" }
            ).getOrNull()
            if (created != null) {
                val merged = (listOf(created) + appPrefs.value.smartAccessKeys).distinctBy { it.accessKey.uppercase() }
                prefs.saveSmartAccessKeys(merged)
                cfWorkerClient.upsertAccessKey(created)
            }
            showToast("🔑 Generated Smart Key '$clean' (${if (isLimitedUse) "$maxUses uses" else "Unlimited"})")
        }
    }

    fun adminRevokeSmartAccessKey(keyId: String) {
        viewModelScope.launch {
            firestoreRepo.adminRevokeAccessKey(keyId)
            cfWorkerClient.revokeAccessKey(keyId)
            prefs.saveSmartAccessKeys(appPrefs.value.smartAccessKeys.filterNot { it.id == keyId })
            showToast("🗑️ Revoked & deleted Access Key!")
        }
    }

    fun adminDeployFeatureFlagsAndBanner(
        flags: FeatureFlagsConfig,
        banner: LiveBannerConfig
    ) {
        viewModelScope.launch {
            val nextFlags = flags.copy(configVersion = flags.configVersion + 1L)
            prefs.saveFeatureFlags(nextFlags)
            prefs.saveLiveBanner(banner)
            firestoreRepo.adminSaveFeatureFlagsAndBanner(nextFlags, banner)
            pushLiveConfigToWorker()
            showToast("🚀 Feature Kill-Switches & Live Banner Deployed (v${nextFlags.configVersion})!")
        }
    }

    private suspend fun pushLiveConfigToWorker() {
        val cfg = appConfig.value ?: AppConfig()
        val flags = featureFlags.value
        val banner = liveBanner.value
        val obj = JSONObject().apply {
            put("lockMode", cfg.lockMode)
            put("scheduledLockEnabled", cfg.scheduledLockEnabled)
            put("lockStartEpochMillis", cfg.lockStartEpochMillis)
            put("lockEndEpochMillis", cfg.lockEndEpochMillis)
            put("lockHeadline", cfg.lockHeadline)
            put("lockMessage", cfg.lockMessage)
            put("featureFlags", JSONObject(flags.toJsonString()))
            put("liveBanner", JSONObject(banner.toJsonString()))
        }
        cfWorkerClient.pushLiveConfig(obj, flags.configVersion)
    }

    private suspend fun syncLiveConfigFromWorker() {
        val res = cfWorkerClient.fetchLiveConfig().getOrNull() ?: return
        val c = res.optJSONObject("config") ?: return
        c.optJSONObject("featureFlags")?.let { fObj ->
            val parsed = FeatureFlagsConfig.fromJsonString(fObj.toString())
            if (parsed.configVersion > appPrefs.value.featureFlags.configVersion) {
                prefs.saveFeatureFlags(parsed)
            }
        }
        c.optJSONObject("liveBanner")?.let { bObj ->
            val parsed = LiveBannerConfig.fromJsonString(bObj.toString())
            if (parsed.text.isNotBlank() || parsed.showBanner) {
                prefs.saveLiveBanner(parsed)
            }
        }
    }

    // --- Cloud & API Hub (Admin Only — Never shown to students) ---
    fun saveAiRuntimeConfigAction(config: AiRuntimeConfig) {
        viewModelScope.launch {
            val stamped = config.copy(
                updatedBy = appPrefs.value.activeAdminRoleLabel.ifBlank { "Master Admin" },
                updatedAtMillis = System.currentTimeMillis()
            )
            aiRepo.updateRuntimeConfig(stamped)
            prefs.saveAiRuntimeConfig(stamped)
            firestoreRepo.adminSaveAiRuntimeConfig(stamped)
            showToast("🤖 Built-in Gemini AI Configuration Saved & Active for All Users!")
        }
    }

    fun saveCloudHubCredentials(
        workerUrl: String,
        supabaseUrl: String,
        supabaseAnonKey: String
    ) {
        viewModelScope.launch {
            cfWorkerClient.updateBaseUrl(workerUrl)
            firestoreRepo.updateCredentials(supabaseUrl, supabaseAnonKey)
            prefs.saveCloudOverrides(workerUrl, supabaseUrl, supabaseAnonKey)
            showToast("☁️ Cloud Hub URLs & Anon Key saved safely!")
        }
    }

    fun testAiConnectionAction(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val res = aiRepo.testAiConnection()
            val msg = res.fold(
                onSuccess = { "✅ AI LIVE: $it" },
                onFailure = { "❌ AI Error: ${it.localizedMessage}" }
            )
            onResult(msg)
        }
    }

    fun testCloudHealthAction() {
        viewModelScope.launch {
            cfWorkerClient.checkHealth()
                .onSuccess { _workerHealth.value = it }
                .onFailure {
                    _workerHealth.value = WorkerHealthStatus(
                        ok = false, workerName = "dinuv2", d1Ok = false, r2Ok = false,
                        aiRelayConfigured = false, latencyMs = 0L, url = cfWorkerClient.currentBaseUrl(),
                        message = it.localizedMessage ?: "Unreachable"
                    )
                }
            firestoreRepo.testSupabaseHealth()
                .onSuccess { _supabaseHealthText.value = "✅ $it" }
                .onFailure { _supabaseHealthText.value = "ℹ️ ${it.localizedMessage}" }
        }
    }

    // --- Local-First Backup & Restore (.json & .env) ---
    suspend fun buildFullBackupJson(): String = BackupMergeEngine.exportBackupJson(appPrefs.value, vaultDao).also {
        prefs.recordBackupTimestamp(isExport = true)
    }

    fun buildSafeEnvTemplate(): String = BackupMergeEngine.exportSafeEnvTemplate(appPrefs.value)

    fun importBackupOrEnvContent(rawContent: String, onComplete: (Result<BackupMergeSummary>) -> Unit) {
        viewModelScope.launch {
            val isAdmin = isEmailVerifiedAdmin || appPrefs.value.adminUnlockedLocally
            val res = BackupMergeEngine.importBackupOrEnv(rawContent, prefs, vaultDao, isAdmin)
            res.onSuccess { summary ->
                val fresh = prefs.prefsFlow.first()
                if (fresh.workerUrlOverride.isNotBlank()) cfWorkerClient.updateBaseUrl(fresh.workerUrlOverride)
                if (fresh.supabaseUrlOverride.isNotBlank() || fresh.supabaseAnonKeyOverride.isNotBlank()) {
                    firestoreRepo.updateCredentials(fresh.supabaseUrlOverride, fresh.supabaseAnonKeyOverride)
                }
                showToast("✅ ${summary.toSummaryMessage()}")
            }.onFailure { err ->
                showToast("❌ Import failed: ${err.localizedMessage}")
            }
            onComplete(res)
        }
    }

    // --- Analytics Telemetry Recording ---
    private suspend fun recordQuizAnalyticsTelemetry(session: QuizSessionState) {
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val now = System.currentTimeMillis()
        val grouped = session.questions.mapIndexed { idx, q -> idx to q }.groupBy { it.second.subject.label to it.second.chapter }
        grouped.forEach { (keyPair, items) ->
            val (subj, chap) = keyPair
            var cor = 0
            var wrg = 0
            var tSec = 0
            items.forEach { (idx, q) ->
                val sel = session.selectedAnswers[idx]
                if (sel != null) {
                    if (sel == q.correctIndex) cor++ else wrg++
                }
                tSec += (session.questionTimeSeconds[idx] ?: 25)
            }
            val att = cor + wrg
            if (att > 0) {
                val telId = "$dateKey::$subj::$chap"
                val prev = vaultDao.getPracticeTelemetryById(telId)
                vaultDao.upsertPracticeTelemetry(
                    PracticeTelemetryEntity(
                        id = telId,
                        dateKey = dateKey,
                        subject = subj,
                        chapter = chap,
                        conceptTag = chap,
                        questionsAttempted = (prev?.questionsAttempted ?: 0) + att,
                        correctCount = (prev?.correctCount ?: 0) + cor,
                        wrongCount = (prev?.wrongCount ?: 0) + wrg,
                        timeSpentSec = (prev?.timeSpentSec ?: 0) + tSec,
                        studyMinutes = (prev?.studyMinutes ?: 0) + (tSec / 60).coerceAtLeast(1),
                        updatedAtMillis = now
                    )
                )
                val cmId = "$subj::$chap::$chap"
                val prevCm = vaultDao.getConceptMasteryById(cmId)
                val totAtt = (prevCm?.attempts ?: 0) + att
                val totCor = (prevCm?.correctCount ?: 0) + cor
                vaultDao.upsertConceptMastery(
                    ConceptMasteryEntity(
                        id = cmId,
                        subject = subj,
                        chapter = chap,
                        concept = chap,
                        attempts = totAtt,
                        correctCount = totCor,
                        masteryPct = ((totCor * 100) / totAtt.coerceAtLeast(1)).coerceIn(0, 100),
                        lastPracticedMillis = now,
                        updatedAtMillis = now
                    )
                )
            }
        }
    }

    private suspend fun recordSingleAttemptTelemetry(
        subject: String,
        chapter: String,
        concept: String,
        isCorrect: Boolean,
        timeSec: Int
    ) {
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val now = System.currentTimeMillis()
        val telId = "$dateKey::$subject::$chapter"
        val prev = vaultDao.getPracticeTelemetryById(telId)
        vaultDao.upsertPracticeTelemetry(
            PracticeTelemetryEntity(
                id = telId,
                dateKey = dateKey,
                subject = subject,
                chapter = chapter,
                conceptTag = concept,
                questionsAttempted = (prev?.questionsAttempted ?: 0) + 1,
                correctCount = (prev?.correctCount ?: 0) + if (isCorrect) 1 else 0,
                wrongCount = (prev?.wrongCount ?: 0) + if (isCorrect) 0 else 1,
                timeSpentSec = (prev?.timeSpentSec ?: 0) + timeSec,
                studyMinutes = (prev?.studyMinutes ?: 0) + 1,
                updatedAtMillis = now
            )
        )
        val cmId = "$subject::$chapter::$concept"
        val prevCm = vaultDao.getConceptMasteryById(cmId)
        val totAtt = (prevCm?.attempts ?: 0) + 1
        val totCor = (prevCm?.correctCount ?: 0) + if (isCorrect) 1 else 0
        vaultDao.upsertConceptMastery(
            ConceptMasteryEntity(
                id = cmId,
                subject = subject,
                chapter = chapter,
                concept = concept,
                attempts = totAtt,
                correctCount = totCor,
                masteryPct = ((totCor * 100) / totAtt.coerceAtLeast(1)).coerceIn(0, 100),
                lastPracticedMillis = now,
                updatedAtMillis = now
            )
        )
    }

    private fun buildAnalyticsDashboard(
        logs: List<PracticeTelemetryEntity>,
        mastery: List<ConceptMasteryEntity>,
        streakDays: Int
    ): PracticeAnalyticsDashboard {
        val dailyGrouped = logs.groupBy { it.dateKey }.toSortedMap()
        val trend = dailyGrouped.entries.toList().takeLast(14).map { (dateKey, dayLogs) ->
            val totQ = dayLogs.sumOf { it.questionsAttempted }
            val corQ = dayLogs.sumOf { it.correctCount }
            val mins = dayLogs.sumOf { it.studyMinutes }
            DailyTelemetryPoint(
                dateKey = dateKey,
                totalQuestions = totQ,
                correctCount = corQ,
                accuracyPct = if (totQ <= 0) 0 else ((corQ * 100) / totQ).coerceIn(0, 100),
                studyMinutes = mins
            )
        }
        val subjectOrder = listOf("Physics", "Chemistry", "Botany", "Zoology")
        val subjStats = subjectOrder.map { subjName ->
            val matching = logs.filter { it.subject.equals(subjName, ignoreCase = true) }
            val totQ = matching.sumOf { it.questionsAttempted }
            val corQ = matching.sumOf { it.correctCount }
            SubjectAnalyticsStat(
                subject = subjName,
                totalQuestions = totQ,
                correctCount = corQ,
                accuracyPct = if (totQ <= 0) 0 else ((corQ * 100) / totQ).coerceIn(0, 100)
            )
        }
        val conceptStats = mastery.map { m ->
            val tier = when {
                m.masteryPct < 55 -> "Weak"
                m.masteryPct < 80 -> "Developing"
                else -> "Strong"
            }
            ConceptMasteryStat(m.id, m.subject, m.chapter, m.concept, m.attempts, m.masteryPct, tier)
        }
        val weak = conceptStats.count { it.tierLabel == "Weak" }
        val developing = conceptStats.count { it.tierLabel == "Developing" }
        val strong = conceptStats.count { it.tierLabel == "Strong" }
        val coveredChapters = mastery.map { it.chapter }.distinct().size
        val syllabusPct = ((coveredChapters * 100) / 119).coerceIn(0, 100)
        val totalQ = logs.sumOf { it.questionsAttempted }
        val totalCor = logs.sumOf { it.correctCount }
        return PracticeAnalyticsDashboard(
            dailyTrend = trend,
            subjectStats = subjStats,
            weakConcepts = conceptStats.filter { it.tierLabel == "Weak" || it.masteryPct < 75 }.sortedBy { it.masteryPct }.take(8),
            developingCount = developing,
            strongCount = strong,
            weakCount = weak,
            syllabusCompletionPct = syllabusPct,
            totalQuestionsSolved = totalQ,
            overallAccuracyPct = if (totalQ <= 0) 0 else ((totalCor * 100) / totalQ).coerceIn(0, 100),
            currentStreakDays = streakDays
        )
    }

    // --- Seed Initial Global Study Vault & Saved Modules ---
    private suspend fun seedInitialStudyVaultAndModulesIfEmpty() {
        if (vaultDao.countStudyVaultFolders() == 0) {
            val now = System.currentTimeMillis()
            val folders = listOf(
                StudyVaultFolderEntity("svf_allen_modules", "Allen Modules", "Kota Classroom & Leader Target NEET 2027 Chapterwise PDFs", isPinned = true, subjectTag = "Modules", createdAtMillis = now),
                StudyVaultFolderEntity("svf_allen_notes", "Allen Notes", "Kota Star Batch Handwritten Hindi Medium Class Notes", isPinned = true, subjectTag = "Notes", createdAtMillis = now + 1),
                StudyVaultFolderEntity("svf_pw_notes", "PW Notes", "Yakeen & Lakshya NEET 2027 Pure Hindi Revision Sheets", isPinned = false, subjectTag = "Notes", createdAtMillis = now + 2),
                StudyVaultFolderEntity("svf_flow_chart", "Flow Chart", "NCERT Biology & Organic Reaction Mind-Maps & Flowcharts", isPinned = false, subjectTag = "Biology", createdAtMillis = now + 3),
                StudyVaultFolderEntity("svf_physics_modules", "Physics Modules", "Mechanics, Electrodynamics & Modern Physics Formula + Trap Packs", isPinned = false, subjectTag = "Physics", createdAtMillis = now + 4)
            )
            folders.forEach { vaultDao.upsertStudyVaultFolder(it) }

            val links = listOf(
                StudyVaultLinkEntity("svl_1", "svf_allen_modules", "Physics", "https://ncert.nic.in/textbook.php?keph1=0-8", "Physics", now),
                StudyVaultLinkEntity("svl_2", "svf_allen_modules", "Chemistry", "https://ncert.nic.in/textbook.php?kech1=0-7", "Chemistry", now + 1),
                StudyVaultLinkEntity("svl_3", "svf_allen_modules", "Botany", "https://ncert.nic.in/textbook.php?kebo1=0-19", "Biology", now + 2),
                StudyVaultLinkEntity("svl_4", "svf_allen_modules", "Zoology", "https://ncert.nic.in/textbook.php?lebo1=0-13", "Biology", now + 3),
                StudyVaultLinkEntity("svl_5", "svf_allen_notes", "Physics Formula Sheet PDF", "https://ncert.nic.in/textbook.php?leph1=0-8", "Physics", now + 4),
                StudyVaultLinkEntity("svl_6", "svf_allen_notes", "Chemistry Named Reactions & Exceptions", "https://ncert.nic.in/textbook.php?lech2=0-5", "Chemistry", now + 5),
                StudyVaultLinkEntity("svl_7", "svf_allen_notes", "Biology NCERT Line-by-Line Highlights", "https://ncert.nic.in/textbook.php?kebo1=0-19", "Biology", now + 6),
                StudyVaultLinkEntity("svl_8", "svf_pw_notes", "Physics", "https://ncert.nic.in/textbook.php?keph2=0-7", "Physics", now + 7),
                StudyVaultLinkEntity("svl_9", "svf_pw_notes", "Chemistry", "https://ncert.nic.in/textbook.php?lech1=0-5", "Chemistry", now + 8),
                StudyVaultLinkEntity("svl_10", "svf_pw_notes", "Biology", "https://ncert.nic.in/textbook.php?lebo1=0-13", "Biology", now + 9),
                StudyVaultLinkEntity("svl_11", "svf_flow_chart", "Plant & Animal Kingdom Master Flowchart", "https://ncert.nic.in/textbook.php?kebo1=3-19", "Biology", now + 10),
                StudyVaultLinkEntity("svl_12", "svf_flow_chart", "Organic Conversions 1-Page Roadmaps", "https://ncert.nic.in/textbook.php?lech2=1-5", "Chemistry", now + 11),
                StudyVaultLinkEntity("svl_13", "svf_physics_modules", "Current Electricity & Kirchhoff Traps", "https://ncert.nic.in/textbook.php?leph1=3-8", "Physics", now + 12),
                StudyVaultLinkEntity("svl_14", "svf_physics_modules", "Rotational Motion & Moment of Inertia", "https://ncert.nic.in/textbook.php?keph1=6-8", "Physics", now + 13)
            )
            links.forEach { vaultDao.upsertStudyVaultLink(it) }
        }

        if (vaultDao.countUploadedModules() == 0) {
            val now = System.currentTimeMillis()
            val phyQs = NeetQuestionBank.questions.filter { it.subject == NeetSubject.PHYSICS }
            val chemQs = NeetQuestionBank.questions.filter { it.subject == NeetSubject.CHEMISTRY }
            val bioQs = NeetQuestionBank.questions.filter { it.subject == NeetSubject.BOTANY || it.subject == NeetSubject.ZOOLOGY }
            val sampleModules = listOf(
                UploadedModuleEntity(
                    id = "umod_current_elec",
                    fileName = "Current electricity (3).pdf",
                    subject = NeetSubject.PHYSICS.label,
                    chapter = "Current Electricity",
                    customTopic = "Kirchhoff's Law & Meter Bridge Traps",
                    pageCount = 20,
                    scanCount = 1,
                    extractedText = "किरचॉफ का प्रथम नियम (KCL) आवेश संरक्षण पर तथा द्वितीय नियम (KVL) ऊर्जा संरक्षण पर आधारित है।",
                    questionsJson = NeetQuestionJsonCodec.encode(phyQs),
                    questionCount = 340,
                    detailedNotesHindi = "📘 Detailed Hindi Notes: Current Electricity\n\n• अपवाह वेग (Drift Velocity): v_d = eEτ/m तथा विद्युत धारा I = neAv_d।",
                    shortNotesHindi = "⚡ 1-Page Short Notes: Current Electricity\n\n• ओम का नियम (सदिश रूप): J = σE\n• प्रतिरोध: R = ρL/A",
                    exceptionsHindi = "🚨 Special Exceptions & NTA Traps: Current Electricity\n\n1. व्हीटस्टोन सेतु में सेल और धारामापी को आपस में बदल देने पर शून्य विक्षेप पर कोई प्रभाव नहीं पड़ता!",
                    notesCount = 1,
                    shortNotesCount = 1,
                    exceptionsCount = 1,
                    isStarred = true,
                    createdAtMillis = now,
                    updatedAtMillis = now
                ),
                UploadedModuleEntity(
                    id = "umod_coord_chem",
                    fileName = "Coordination Compounds Allen Leader.pdf",
                    subject = NeetSubject.CHEMISTRY.label,
                    chapter = "Coordination Compounds",
                    customTopic = "CFT, Synergic Bonding & Isomerism Exceptions",
                    pageCount = 16,
                    scanCount = 2,
                    extractedText = "स्पेक्ट्रोकैमिकल श्रेणी में CO तथा CN⁻ प्रबल क्षेत्र लिगैंड हैं।",
                    questionsJson = NeetQuestionJsonCodec.encode(chemQs),
                    questionCount = 280,
                    detailedNotesHindi = "📘 Detailed Hindi Notes: Coordination Compounds\n\n• वर्नर सिद्धांत: प्राथमिक संयोजकता आयननीय तथा द्वितीयक संयोजकता अनआयननीय होती है।",
                    shortNotesHindi = "⚡ 1-Page Short Notes: Coordination Compounds\n\n• चुंबकीय आघूर्ण: μ = √[n(n+2)] BM",
                    exceptionsHindi = "🚨 Special Exceptions & NTA Traps: Coordination Compounds\n\n1. [Ni(CO)₄] में Ni(0) sp³ (चतुष्फलकीय, प्रतिचुंबकीय) बनाता है — dsp² नहीं!",
                    notesCount = 1,
                    shortNotesCount = 1,
                    exceptionsCount = 1,
                    isStarred = true,
                    createdAtMillis = now - 3600_000L,
                    updatedAtMillis = now - 3600_000L
                ),
                UploadedModuleEntity(
                    id = "umod_mol_inheritance",
                    fileName = "Molecular Basis NCERT Highlight Scan.pdf",
                    subject = NeetSubject.BOTANY.label,
                    chapter = "Molecular Basis of Inheritance",
                    customTopic = "Lac Operon & RNA Polymerases I, II, III",
                    pageCount = 24,
                    scanCount = 3,
                    extractedText = "ससीमकेंद्रकी में RNA पॉलीमरेज़-I rRNA का तथा पॉलीमरेज़-III tRNA व 5S rRNA का अनुलेखन करता है।",
                    questionsJson = NeetQuestionJsonCodec.encode(bioQs),
                    questionCount = 410,
                    detailedNotesHindi = "📘 Detailed Hindi Notes: Molecular Basis of Inheritance\n\n• DNA द्वि-कुंडली मॉडल: दो पॉलीन्यूक्लियोटाइड शृंखलाएँ प्रतिसमानांतर (5'→3' एवं 3'→5') होती हैं।",
                    shortNotesHindi = "⚡ 1-Page Short Notes: Molecular Basis of Inheritance\n\n• चारगैफ नियम: A + G = T + C",
                    exceptionsHindi = "🚨 Special Exceptions & NTA Traps: Molecular Basis of Inheritance\n\n1. 5S rRNA का अनुलेखन RNA Polymerase-III द्वारा होता है!",
                    notesCount = 1,
                    shortNotesCount = 1,
                    exceptionsCount = 1,
                    isStarred = false,
                    createdAtMillis = now - 7200_000L,
                    updatedAtMillis = now - 7200_000L
                )
            )
            sampleModules.forEach { vaultDao.upsertUploadedModule(it) }
        }
    }

    // --- Study Vault CRUD ---
    fun adminCreateStudyVaultFolder(name: String, description: String, parentFolderId: String? = null, subjectTag: String = "All") {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            showToast("फ़ोल्डर का नाम दर्ज करें!")
            return
        }
        viewModelScope.launch {
            val folder = StudyVaultFolderEntity(
                id = "svf_${UUID.randomUUID().toString().take(8)}",
                name = cleanName,
                description = description.trim(),
                parentFolderId = parentFolderId,
                isPinned = false,
                subjectTag = subjectTag.ifBlank { "All" }
            )
            vaultDao.upsertStudyVaultFolder(folder)
            showToast("📁 Study Vault फ़ोल्डर '$cleanName' बनाया गया!")
        }
    }

    fun adminUpdateStudyVaultFolder(folder: StudyVaultFolderEntity, newName: String, newDesc: String, newTag: String) {
        val cleanName = newName.trim()
        if (cleanName.isBlank()) return
        viewModelScope.launch {
            vaultDao.upsertStudyVaultFolder(folder.copy(name = cleanName, description = newDesc.trim(), subjectTag = newTag.ifBlank { folder.subjectTag }))
            showToast("✏️ फ़ोल्डर '$cleanName' अपडेट किया गया!")
        }
    }

    fun adminTogglePinStudyVaultFolder(folder: StudyVaultFolderEntity) {
        viewModelScope.launch {
            val next = !folder.isPinned
            vaultDao.upsertStudyVaultFolder(folder.copy(isPinned = next))
            showToast(if (next) "📌 Pinned '${folder.name}' to top" else "Unpinned '${folder.name}'")
        }
    }

    fun adminDeleteStudyVaultFolder(folderId: String) {
        viewModelScope.launch {
            vaultDao.deleteStudyVaultLinksByFolder(folderId)
            vaultDao.deleteStudyVaultFolder(folderId)
            showToast("🗑️ Study Vault फ़ोल्डर हटाया गया")
        }
    }

    fun adminAddStudyVaultLink(folderId: String, title: String, url: String, subjectTag: String = "All") {
        val cleanTitle = title.trim()
        val rawUrl = url.trim()
        if (cleanTitle.isBlank() || rawUrl.isBlank()) {
            showToast("URL का नाम और https:// लिंक दोनों दर्ज करें!")
            return
        }
        val normalizedUrl = if (rawUrl.startsWith("http://", true) || rawUrl.startsWith("https://", true)) rawUrl else "https://$rawUrl"
        viewModelScope.launch {
            val link = StudyVaultLinkEntity(
                id = "svl_${UUID.randomUUID().toString().take(8)}",
                folderId = folderId,
                title = cleanTitle,
                url = normalizedUrl,
                subjectTag = subjectTag.ifBlank { "All" }
            )
            vaultDao.upsertStudyVaultLink(link)
            showToast("🔗 लिंक '$cleanTitle' फ़ोल्डर में जोड़ा गया!")
        }
    }

    fun adminUpdateStudyVaultLink(link: StudyVaultLinkEntity, newTitle: String, newUrl: String) {
        val cleanTitle = newTitle.trim()
        val rawUrl = newUrl.trim()
        if (cleanTitle.isBlank() || rawUrl.isBlank()) return
        val normalizedUrl = if (rawUrl.startsWith("http://", true) || rawUrl.startsWith("https://", true)) rawUrl else "https://$rawUrl"
        viewModelScope.launch {
            vaultDao.upsertStudyVaultLink(link.copy(title = cleanTitle, url = normalizedUrl))
            showToast("✏️ लिंक '$cleanTitle' अपडेट किया गया!")
        }
    }

    fun adminDeleteStudyVaultLink(linkId: String) {
        viewModelScope.launch {
            vaultDao.deleteStudyVaultLink(linkId)
            showToast("🗑️ लिंक हटाया गया")
        }
    }

    fun adminAddCustomChapter(subject: NeetSubject, chapterName: String) {
        val clean = chapterName.trim()
        if (clean.isBlank()) {
            showToast("Enter a chapter/topic name first!")
            return
        }
        viewModelScope.launch {
            vaultDao.upsertCustomChapter(
                CustomChapterEntity(
                    id = "cch_${UUID.randomUUID().toString().take(8)}",
                    subject = subject.name,
                    chapterName = clean
                )
            )
            showToast("✅ Added chapter '$clean' under ${subject.label}!")
        }
    }

    // --- AI Upload & Modules Studio ---
    fun saveOrUpdateUploadedModule(
        existingId: String?,
        fileName: String,
        subject: NeetSubject,
        chapter: String,
        customTopic: String,
        pageCount: Int,
        scanCount: Int,
        extractedText: String,
        onSaved: (UploadedModuleEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val prev = existingId?.let { id -> uploadedModules.value.firstOrNull { it.id == id } }
            val entity = if (prev != null) {
                prev.copy(
                    fileName = fileName.ifBlank { prev.fileName },
                    subject = subject.label,
                    chapter = chapter,
                    customTopic = customTopic,
                    pageCount = pageCount.coerceAtLeast(1),
                    scanCount = scanCount.coerceAtLeast(0),
                    extractedText = extractedText.ifBlank { prev.extractedText },
                    updatedAtMillis = now
                )
            } else {
                UploadedModuleEntity(
                    id = "umod_${UUID.randomUUID().toString().take(8)}",
                    fileName = fileName.ifBlank { "$chapter Module.pdf" },
                    subject = subject.label,
                    chapter = chapter,
                    customTopic = customTopic,
                    pageCount = pageCount.coerceAtLeast(1),
                    scanCount = scanCount.coerceAtLeast(0),
                    extractedText = extractedText,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            }
            vaultDao.upsertUploadedModule(entity)
            onSaved(entity)
        }
    }

    fun generateMcqsForUploadedModule(
        moduleId: String?,
        fileName: String,
        subject: NeetSubject,
        chapter: String,
        customTopic: String,
        pageCount: Int,
        scanCount: Int,
        extractedText: String,
        count: Int,
        deepNcertExpansion: Boolean,
        autoPublishToGlobalBank: Boolean,
        previewAndAttemptFirst: Boolean,
        attachedImage: Bitmap? = null,
        attachmentBytes: ByteArray? = null,
        attachmentMimeType: String? = null,
        onModuleUpdated: (UploadedModuleEntity) -> Unit = {}
    ) {
        if (_uploadStudioWorking.value) return
        viewModelScope.launch {
            _uploadStudioWorking.value = true
            val focus = buildString {
                if (customTopic.isNotBlank()) append("Custom Topic Focus: $customTopic. ")
                if (deepNcertExpansion) append("Deep NCERT Line-by-Line Expansion + Hidden Diagram & Table Traps. ")
                append("Source Module: $fileName ($pageCount pages, $scanCount scans).")
            }
            val req = StudioGenerationRequest(
                title = "${chapter.take(28)} (${fileName.take(22)})",
                subject = subject,
                chapter = chapter,
                questionCount = count.coerceIn(1, 180),
                difficultyTier = StudioDifficultyTier.ULTRA,
                basis = QuestionBasis.ALL,
                timerMinutes = count.coerceIn(10, 180),
                specialFocus = focus,
                sourceExtractText = extractedText
            )
            aiRepo.generateStudioMcqs(req, attachedImage, attachmentBytes, attachmentMimeType)
                .onSuccess { mcqs ->
                    val now = System.currentTimeMillis()
                    val prev = moduleId?.let { id -> uploadedModules.value.firstOrNull { it.id == id } }
                    val existingQs = prev?.let { NeetQuestionJsonCodec.decode(it.questionsJson) }.orEmpty()
                    val mergedQs = (mcqs + existingQs).distinctBy { it.stem }
                    val updated = (prev ?: UploadedModuleEntity(
                        id = moduleId ?: "umod_${UUID.randomUUID().toString().take(8)}",
                        fileName = fileName.ifBlank { "$chapter Module.pdf" },
                        subject = subject.label,
                        chapter = chapter,
                        createdAtMillis = now
                    )).copy(
                        fileName = fileName.ifBlank { prev?.fileName ?: "$chapter Module.pdf" },
                        subject = subject.label,
                        chapter = chapter,
                        customTopic = customTopic,
                        pageCount = pageCount.coerceAtLeast(1),
                        scanCount = scanCount.coerceAtLeast(0),
                        extractedText = extractedText.ifBlank { prev?.extractedText.orEmpty() },
                        questionsJson = NeetQuestionJsonCodec.encode(mergedQs),
                        questionCount = maxOf(mergedQs.size, prev?.questionCount ?: 0),
                        updatedAtMillis = now
                    )
                    vaultDao.upsertUploadedModule(updated)
                    onModuleUpdated(updated)
                    _uploadStudioWorking.value = false

                    if (autoPublishToGlobalBank) {
                        adminPublishStudioQuiz(
                            title = "${updated.chapter} • ${updated.fileName.substringBeforeLast('.')}",
                            subject = subject,
                            chapter = chapter,
                            questions = mcqs
                        )
                    } else {
                        showToast("✨ Generated ${mcqs.size} Pure Hindi MCQs & saved to Module '${updated.fileName}'!")
                    }

                    if (previewAndAttemptFirst) {
                        startQuizSession(
                            title = "${updated.chapter} (${mcqs.size} MCQs Preview)",
                            questions = mcqs,
                            config = QuizSetupConfig(
                                subject = subject,
                                chapter = chapter,
                                count = mcqs.size,
                                timerMinutes = mcqs.size.coerceIn(10, 180)
                            )
                        )
                    }
                }
                .onFailure { err ->
                    _uploadStudioWorking.value = false
                    showToast("MCQ generation error: ${err.localizedMessage}")
                }
        }
    }

    fun generateHindiMaterialForUploadedModule(
        moduleId: String?,
        mode: String,
        fileName: String,
        subject: NeetSubject,
        chapter: String,
        customTopic: String,
        pageCount: Int,
        scanCount: Int,
        extractedText: String,
        deepNcertExpansion: Boolean,
        attachedImage: Bitmap? = null,
        attachmentBytes: ByteArray? = null,
        attachmentMimeType: String? = null,
        onGenerated: (UploadedModuleEntity, String) -> Unit = { _, _ -> }
    ) {
        if (_uploadStudioWorking.value) return
        viewModelScope.launch {
            _uploadStudioWorking.value = true
            aiRepo.generateModuleHindiContent(
                mode = mode,
                subject = subject,
                chapter = chapter,
                customTopic = customTopic,
                deepNcertExpansion = deepNcertExpansion,
                sourceText = extractedText,
                attachedImage = attachedImage,
                attachmentBytes = attachmentBytes,
                attachmentMimeType = attachmentMimeType
            ).onSuccess { hindiContent ->
                val now = System.currentTimeMillis()
                val prev = moduleId?.let { id -> uploadedModules.value.firstOrNull { it.id == id } }
                val base = prev ?: UploadedModuleEntity(
                    id = moduleId ?: "umod_${UUID.randomUUID().toString().take(8)}",
                    fileName = fileName.ifBlank { "$chapter Module.pdf" },
                    subject = subject.label,
                    chapter = chapter,
                    createdAtMillis = now
                )
                val updated = when (mode) {
                    "SHORT_NOTES_1PAGE" -> base.copy(
                        fileName = fileName.ifBlank { base.fileName },
                        subject = subject.label,
                        chapter = chapter,
                        customTopic = customTopic,
                        pageCount = pageCount.coerceAtLeast(1),
                        scanCount = scanCount.coerceAtLeast(0),
                        shortNotesHindi = hindiContent,
                        shortNotesCount = base.shortNotesCount + 1,
                        updatedAtMillis = now
                    )
                    "EXCEPTIONS_TRAPS" -> base.copy(
                        fileName = fileName.ifBlank { base.fileName },
                        subject = subject.label,
                        chapter = chapter,
                        customTopic = customTopic,
                        pageCount = pageCount.coerceAtLeast(1),
                        scanCount = scanCount.coerceAtLeast(0),
                        exceptionsHindi = hindiContent,
                        exceptionsCount = base.exceptionsCount + 1,
                        updatedAtMillis = now
                    )
                    else -> base.copy(
                        fileName = fileName.ifBlank { base.fileName },
                        subject = subject.label,
                        chapter = chapter,
                        customTopic = customTopic,
                        pageCount = pageCount.coerceAtLeast(1),
                        scanCount = scanCount.coerceAtLeast(0),
                        detailedNotesHindi = hindiContent,
                        notesCount = base.notesCount + 1,
                        updatedAtMillis = now
                    )
                }
                vaultDao.upsertUploadedModule(updated)
                _uploadStudioWorking.value = false
                val label = when (mode) {
                    "SHORT_NOTES_1PAGE" -> "1-Page Short Notes"
                    "EXCEPTIONS_TRAPS" -> "Special Exceptions & Traps"
                    else -> "Detailed Hindi Notes"
                }
                showToast("✨ $label generated & saved in '${updated.fileName}'!")
                onGenerated(updated, hindiContent)
            }.onFailure { err ->
                _uploadStudioWorking.value = false
                showToast("Generation failed: ${err.localizedMessage}")
            }
        }
    }

    fun toggleStarUploadedModule(module: UploadedModuleEntity) {
        viewModelScope.launch {
            val next = !module.isStarred
            vaultDao.upsertUploadedModule(module.copy(isStarred = next, updatedAtMillis = System.currentTimeMillis()))
            showToast(if (next) "★ Starred '${module.fileName}'" else "☆ Unstarred '${module.fileName}'")
        }
    }

    fun deleteUploadedModule(moduleId: String) {
        viewModelScope.launch {
            vaultDao.deleteUploadedModule(moduleId)
            showToast("🗑️ Deleted module from Saved Modules Library")
        }
    }

    fun generateFromQuizSetup(
        config: QuizSetupConfig,
        extractedUploadText: String = "",
        attachedImage: Bitmap? = null,
        attachmentBytes: ByteArray? = null,
        attachmentMimeType: String? = null,
        publishToGlobalBank: Boolean = false,
        startAttemptImmediately: Boolean = true
    ) {
        if (_aiQuizLoading.value) return
        viewModelScope.launch {
            _aiQuizLoading.value = true
            val chapterSummary = when {
                config.selectedChapters.size == 1 -> config.selectedChapters.first()
                config.selectedChapters.size > 1 -> config.selectedChapters.take(4).joinToString(", ")
                config.chapter.startsWith("All", ignoreCase = true) -> (config.subject?.label ?: "Full NEET 2027 Syllabus")
                else -> config.chapter
            }
            val tier = when (config.difficulty) {
                QuizDifficulty.EASY -> StudioDifficultyTier.EASY
                QuizDifficulty.MED -> StudioDifficultyTier.MEDIUM
                QuizDifficulty.HARD -> StudioDifficultyTier.HARD
                QuizDifficulty.ADV -> StudioDifficultyTier.ADVANCED
                QuizDifficulty.ULTRA -> StudioDifficultyTier.ULTRA
                QuizDifficulty.MIX -> StudioDifficultyTier.MIX
            }
            val patternsLabel = config.selectedPatterns.joinToString(", ").ifBlank { "NCERT Line-by-Line" }
            val langNote = if (config.language == com.example.data.model.QuizLanguage.HINDI) {
                "100% Pure, typo-free Hindi Medium (English chapter names only)."
            } else {
                "Bilingual Hindi + English key technical terms in parentheses."
            }
            val req = StudioGenerationRequest(
                title = "$chapterSummary (${config.count} Qs • ${config.difficulty.label})",
                subject = config.subject,
                chapter = chapterSummary,
                questionCount = config.count.coerceIn(1, 180),
                difficultyTier = tier,
                basis = config.basis,
                timerMinutes = config.timerMinutes,
                specialFocus = "Patterns: $patternsLabel | Language: $langNote",
                sourceExtractText = extractedUploadText
            )

            aiRepo.generateStudioMcqs(req, attachedImage, attachmentBytes, attachmentMimeType)
                .onSuccess { rawMcqs ->
                    val mcqs = if (config.shuffleOptions) rawMcqs.map { shuffleQuestionOptions(it) } else rawMcqs
                    val now = System.currentTimeMillis()
                    val quizId = "sqz_${UUID.randomUUID().toString().take(10)}"
                    vaultDao.upsertStudioQuiz(
                        StudioQuizEntity(
                            id = quizId,
                            title = req.title,
                            subject = config.subject?.label ?: "All Subjects",
                            chapter = chapterSummary,
                            difficulty = config.difficulty.label,
                            basis = config.basis.label,
                            timerMinutes = config.timerMinutes,
                            questionsJson = NeetQuestionJsonCodec.encode(mcqs),
                            questionCount = mcqs.size,
                            isAdminPublished = publishToGlobalBank,
                            createdAtMillis = now,
                            updatedAtMillis = now
                        )
                    )
                    _aiQuizLoading.value = false

                    if (publishToGlobalBank) {
                        adminPublishStudioQuiz(
                            title = req.title,
                            subject = config.subject,
                            chapter = chapterSummary,
                            questions = mcqs
                        )
                    } else {
                        showToast("✨ Generated ${mcqs.size} Pure Hindi NEET 2027 MCQs!")
                    }

                    if (startAttemptImmediately) {
                        startQuizSession(
                            title = req.title,
                            questions = mcqs,
                            openOmrSheetInitially = config.liveOmrBubbleGrid,
                            config = config,
                            studioQuizId = quizId
                        )
                    }
                }
                .onFailure { err ->
                    _aiQuizLoading.value = false
                    showToast("Generation failed: ${err.localizedMessage}")
                }
        }
    }
}
