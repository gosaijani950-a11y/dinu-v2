package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.AppPrefsState
import com.example.data.local.DinuDatabase
import com.example.data.local.LocalAuthSession
import com.example.data.local.PrivateVaultBlobStorage
import com.example.data.local.UserPreferences
import com.example.data.model.BannerPriority
import com.example.data.model.HeaderTapAction
import com.example.data.model.MainTab
import com.example.data.model.NeetQuestion
import com.example.data.model.NeetSubject
import com.example.data.model.QuestionBasis
import com.example.data.model.QuizDeliveryMode
import com.example.data.model.QuizDifficulty
import com.example.data.model.QuizSetupConfig
import com.example.data.model.ShieldTier
import com.example.data.model.SubScreen
import com.example.data.model.UserProfile
import com.example.data.remote.DinuAiRepository
import com.example.data.remote.DinuFirestoreRepository
import com.example.data.seed.NeetQuestionBank
import com.example.ui.components.AntiPiracyWatermarkOverlay
import com.example.ui.components.AuthScreen
import com.example.ui.components.MoveToVaultFolderDialog
import com.example.ui.components.TopCommandHeader
import com.example.ui.screens.AdminCommandScreen
import com.example.ui.screens.AdminPinDialog
import com.example.ui.screens.AiQuizStudioScreen
import com.example.ui.screens.AiUploadModulesStudioScreen
import com.example.ui.screens.AppLockGateOverlay
import com.example.ui.screens.ArenaScreen
import com.example.ui.screens.Booster45MinDialog
import com.example.ui.screens.ConceptWebScreen
import com.example.ui.screens.DiagnosticInspectorDialog
import com.example.ui.screens.DinuAiBottomSheet
import com.example.ui.screens.DndFocusDialog
import com.example.ui.screens.FsrsRecallScreen
import com.example.ui.screens.HiddenXyzVaultDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MistakeNotebookScreen
import com.example.ui.screens.NcertDecoderScreen
import com.example.ui.screens.OrganicLabScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.PrivateVaultScreen
import com.example.ui.screens.ProfileAndSecurityDialog
import com.example.ui.screens.QuizOmrScreen
import com.example.ui.screens.ReportQuestionSheet
import com.example.ui.screens.SecretChatScreen
import com.example.ui.screens.SecretRoomDetailScreen
import com.example.ui.screens.ShieldRulesDialog
import com.example.ui.screens.SnapToCloneScreen
import com.example.ui.screens.StealthNcertReaderScreen
import com.example.ui.screens.StreakCalendarBottomSheet
import com.example.ui.screens.StudyLibraryScreen
import com.example.ui.screens.StudyVaultScreen
import com.example.ui.screens.TabbedNotificationsDialog
import com.example.ui.screens.TrapHunterLauncherScreen
import com.example.ui.screens.VideoDocQuizScreen
import com.example.ui.screens.VisualLab3DScreen
import com.example.ui.screens.VoiceRevisionScreen
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.DinuNeetTheme
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.VioletAi
import com.example.ui.viewmodel.DinuViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun captureActivityScreenBitmap(activity: Activity?): Bitmap? {
    val rootView = activity?.window?.decorView?.rootView ?: return null
    if (rootView.width <= 0 || rootView.height <= 0) return null
    return runCatching {
        val full = Bitmap.createBitmap(rootView.width, rootView.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(full)
        rootView.draw(canvas)
        val maxWidth = 1080
        if (full.width > maxWidth) {
            val targetHeight = ((full.height.toFloat() / full.width) * maxWidth).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(full, maxWidth, targetHeight, true).also {
                if (it !== full) full.recycle()
            }
        } else {
            full
        }
    }.getOrNull()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {
            AppRoot()
        }
    }
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val localPrefs = remember(appContext) { UserPreferences(appContext) }
    val prefsState by localPrefs.prefsFlow.collectAsStateWithLifecycle(initialValue = AppPrefsState())
    var gateAdminUnlocked by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val gateRepo = remember(appContext, prefsState.authSession.userId) {
        DinuFirestoreRepository(appContext, prefsState.authSession.userId.ifBlank { "dinu_guest" })
    }
    val liveAppConfig by gateRepo.observeAppConfig().collectAsStateWithLifecycle(initialValue = null)
    val liveSmartKeys by gateRepo.observeSmartAccessKeys().collectAsStateWithLifecycle(initialValue = emptyList())
    val liveSubAdmins by gateRepo.observeSubAdminsForAdmin().collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(gateRepo) {
        runCatching {
            gateRepo.refreshAppConfigAndFlags()
            gateRepo.refreshAccessKeys()
            gateRepo.refreshSubAdmins()
        }
    }

    DinuNeetTheme(darkTheme = true) {
        if (!prefsState.authSession.isLoggedIn && !gateAdminUnlocked) {
            AuthScreen(
                existingSession = prefsState.authSession,
                onRegisterStudent = { fullName, username, mobile, secCode, secretCode, targetYear, onResult ->
                    scope.launch {
                        val now = System.currentTimeMillis()
                        val uid = "user_${username.ifBlank { "dinu" }}"
                        localPrefs.saveAuthSession(
                            LocalAuthSession(
                                isLoggedIn = true,
                                userId = uid,
                                fullName = fullName,
                                username = username,
                                mobile = mobile,
                                securityCode = secCode,
                                secretCode = secretCode,
                                targetYear = targetYear,
                                registeredAtMillis = now
                            )
                        )
                        val repo = DinuFirestoreRepository(appContext, uid)
                        repo.ensureUserInitialized(
                            uid = uid,
                            displayName = fullName,
                            email = "$username@dinu.neet",
                            mobile = mobile,
                            securityCode = secCode,
                            secretCode = secretCode
                        )
                        repo.updateSecurityCodes(uid, mobile, secCode, secretCode)
                        onResult(Result.success(Unit))
                    }
                },
                onLoginStudent = { identifier, secCode, onResult ->
                    scope.launch {
                        val cleanId = identifier.trim().removePrefix("@")
                        val currentPrefs = localPrefs.prefsFlow.first()
                        val saved: LocalAuthSession = currentPrefs.authSession
                        val localOk = saved.username.isNotBlank() &&
                            (saved.username.equals(cleanId, ignoreCase = true) || saved.mobile == cleanId) &&
                            saved.securityCode == secCode
                        if (localOk) {
                            localPrefs.saveAuthSession(saved.copy(isLoggedIn = true))
                            onResult(Result.success(Unit))
                        } else {
                            val remoteStudent = gateRepo.findStudentRemote(cleanId)
                            if (remoteStudent != null && remoteStudent.securityCode == secCode) {
                                localPrefs.saveAuthSession(
                                    LocalAuthSession(
                                        isLoggedIn = true,
                                        userId = remoteStudent.userId,
                                        fullName = remoteStudent.fullName,
                                        username = remoteStudent.username,
                                        mobile = remoteStudent.mobileNumber,
                                        securityCode = remoteStudent.securityCode,
                                        secretCode = remoteStudent.secretCode.ifBlank { "NEET27" },
                                        targetYear = "NEET 2027",
                                        registeredAtMillis = remoteStudent.registeredAtMillis.takeIf { it > 0L }
                                            ?: System.currentTimeMillis()
                                    )
                                )
                                onResult(Result.success(Unit))
                            } else {
                                onResult(Result.failure(IllegalArgumentException("गलत Username/Mobile या Security Code!")))
                            }
                        }
                    }
                },
                onResetSingleCode = { identifier, resetSecurity, knownOther, newCode, onResult ->
                    scope.launch {
                        val cleanId = identifier.trim().removePrefix("@")
                        val cleanNew = newCode.trim()
                        if (cleanNew.length < 4) {
                            onResult(Result.failure(IllegalArgumentException("नया कोड कम से कम 4 अक्षरों का होना चाहिए")))
                            return@launch
                        }
                        val saved = localPrefs.prefsFlow.first().authSession
                        val localOk = saved.username.isNotBlank() &&
                            (saved.username.equals(cleanId, ignoreCase = true) || saved.mobile == cleanId)
                        val remoteStudent = if (!localOk) gateRepo.findStudentRemote(cleanId) else null
                        if (!localOk && remoteStudent == null) {
                            onResult(Result.failure(IllegalArgumentException("विवरण जाँचें — खाता नहीं मिला")))
                            return@launch
                        }
                        val targetUid = remoteStudent?.userId ?: saved.userId
                        val targetMob = remoteStudent?.mobileNumber ?: saved.mobile
                        val curSec = remoteStudent?.securityCode ?: saved.securityCode
                        val curSecret = remoteStudent?.secretCode ?: saved.secretCode
                        if (resetSecurity) {
                            if (knownOther != curSecret) {
                                onResult(Result.failure(IllegalArgumentException("गलत Secret Code!")))
                            } else {
                                if (localOk) localPrefs.updateSessionCodes(cleanNew, curSecret)
                                if (targetUid.isNotBlank()) gateRepo.updateSecurityCodes(targetUid, targetMob, cleanNew, curSecret)
                                onResult(Result.success(Unit))
                            }
                        } else {
                            if (knownOther != curSec) {
                                onResult(Result.failure(IllegalArgumentException("गलत Security Code!")))
                            } else {
                                if (localOk) localPrefs.updateSessionCodes(curSec, cleanNew)
                                if (targetUid.isNotBlank()) gateRepo.updateSecurityCodes(targetUid, targetMob, curSec, cleanNew)
                                onResult(Result.success(Unit))
                            }
                        }
                    }
                },
                onSubmitEmergencyRecovery = { recName, recUser, recMobile, onDone ->
                    scope.launch {
                        val cleanUser = recUser.trim().removePrefix("@").ifBlank { prefsState.authSession.username.ifBlank { "aspirant" } }
                        val remoteStudent = gateRepo.findStudentRemote(cleanUser.ifBlank { recMobile.trim() })
                        val uid = remoteStudent?.userId ?: prefsState.authSession.userId.ifBlank { "user_$cleanUser" }
                        val prof = UserProfile(
                            userId = uid,
                            fullName = recName.trim().ifBlank { remoteStudent?.fullName ?: "NEET Aspirant" },
                            username = remoteStudent?.username ?: cleanUser,
                            streakDays = remoteStudent?.streakDays ?: 1L,
                            shieldTier = remoteStudent?.shieldTier ?: ShieldTier.BRONZE.name
                        )
                        gateRepo.submitEmergencyTicket(
                            profile = prof,
                            mobileNumber = recMobile.trim().ifBlank { remoteStudent?.mobileNumber.orEmpty() },
                            securityCodeSnapshot = remoteStudent?.securityCode ?: prefsState.authSession.securityCode,
                            secretCodeSnapshot = remoteStudent?.secretCode ?: prefsState.authSession.secretCode
                        )
                        onDone("🚨 Emergency Ticket Admin के Emergency Box में भेज दिया गया है! शीघ्र सहायता मिलेगी।")
                    }
                },
                onAdminPinUnlock = { pin ->
                    val clean = pin.trim()
                    val liveKey = liveAppConfig?.activeAccessKey?.trim().orEmpty()
                    val matchedSubAdmin = liveSubAdmins.firstOrNull {
                        it.accessKey.isNotBlank() && it.accessKey.equals(clean, ignoreCase = true)
                    }
                    val isMaster = clean.equals("DINU@2027", ignoreCase = true) ||
                        (liveKey.isNotBlank() && liveKey != "DINU2027" && clean.equals(liveKey, ignoreCase = true))
                    val ok = isMaster || matchedSubAdmin != null
                    if (ok) {
                        gateAdminUnlocked = true
                        scope.launch {
                            localPrefs.setAdminUnlocked(true)
                            localPrefs.setActiveAdminRoleLabel(
                                if (matchedSubAdmin != null && !isMaster) "Sub-Admin: ${matchedSubAdmin.name}"
                                else "Master Admin"
                            )
                        }
                    }
                    ok
                },
                onAuthSuccess = {}
            )
        } else {
            val effectiveLockMode = liveAppConfig?.lockMode?.ifBlank { prefsState.cachedLockMode } ?: prefsState.cachedLockMode
            val nowMillis = System.currentTimeMillis()
            val windowAllowsBypass = liveAppConfig?.let { cfg ->
                cfg.scheduledLockEnabled && (
                    (cfg.lockEndEpochMillis in 1..nowMillis) ||
                        (cfg.lockStartEpochMillis > nowMillis)
                    )
            } == true
            val combinedKeys = (liveSmartKeys + prefsState.smartAccessKeys).distinctBy { it.accessKey.uppercase() }
            val unlockedKeyValid = prefsState.unlockedAccessKey.isNotBlank() && (
                prefsState.unlockedAccessKey.equals("DINU@2027", ignoreCase = true) ||
                    (liveAppConfig?.activeAccessKey?.isNotBlank() == true &&
                        prefsState.unlockedAccessKey.equals(liveAppConfig!!.activeAccessKey.trim(), ignoreCase = true)) ||
                    combinedKeys.any {
                        !it.isRevoked &&
                            it.accessKey.equals(prefsState.unlockedAccessKey, ignoreCase = true) &&
                            (it.expiresAtMillis == 0L || it.expiresAtMillis > nowMillis)
                    }
                )
            val locked = !gateAdminUnlocked &&
                !prefsState.adminUnlockedLocally &&
                !windowAllowsBypass &&
                effectiveLockMode != "NONE" &&
                effectiveLockMode.isNotBlank() &&
                !unlockedKeyValid

            if (locked) {
                AppLockGateOverlay(
                    lockMode = effectiveLockMode,
                    announcement = liveAppConfig?.lockMessage?.ifBlank { liveAppConfig?.announcement.orEmpty() }
                        ?.ifBlank { prefsState.cachedLockAnnouncement } ?: prefsState.cachedLockAnnouncement,
                    lockHeadline = liveAppConfig?.lockHeadline ?: "DINU NEET 2027 • Access Lock",
                    lockEndEpochMillis = if (liveAppConfig?.scheduledLockEnabled == true) liveAppConfig!!.lockEndEpochMillis else 0L,
                    whatsappAdminNumber = liveAppConfig?.whatsappAdminNumber.orEmpty(),
                    whatsappChannelUrl = liveAppConfig?.whatsappChannelUrl ?: "https://whatsapp.com/channel/",
                    onVerifyKey = { keyInput ->
                        val clean = keyInput.trim().uppercase()
                        if (clean.length < 5) {
                            false
                        } else {
                            val matchedSmart = combinedKeys.firstOrNull {
                                !it.isRevoked &&
                                    it.accessKey.equals(clean, ignoreCase = true) &&
                                    (it.expiresAtMillis == 0L || it.expiresAtMillis > nowMillis) &&
                                    (it.keyType != "LIMITED_USE" || it.usesRemaining > 0)
                            }
                            val matchedSubAdmin = liveSubAdmins.firstOrNull {
                                it.accessKey.isNotBlank() && it.accessKey.equals(clean, ignoreCase = true)
                            }
                            val activeKey = liveAppConfig?.activeAccessKey?.trim().orEmpty()
                            val directOk = clean == "DINU@2027" ||
                                (activeKey.isNotBlank() && clean.equals(activeKey, ignoreCase = true)) ||
                                matchedSmart != null ||
                                matchedSubAdmin != null
                            if (directOk) {
                                scope.launch {
                                    if (matchedSubAdmin != null && clean != "DINU@2027") {
                                        localPrefs.setAdminUnlocked(true)
                                        localPrefs.setActiveAdminRoleLabel("Sub-Admin: ${matchedSubAdmin.name}")
                                    } else {
                                        gateRepo.redeemSmartAccessKey(clean)
                                        localPrefs.saveUnlockedAccessKey(clean)
                                    }
                                }
                                true
                            } else {
                                // Async fallback against fresh Supabase state for newly issued keys
                                scope.launch {
                                    val (remoteOk, sa) = gateRepo.verifyAccessKeyOrSubAdminRemote(clean)
                                    if (remoteOk) {
                                        if (sa != null) {
                                            localPrefs.setAdminUnlocked(true)
                                            localPrefs.setActiveAdminRoleLabel("Sub-Admin: ${sa.name}")
                                        } else {
                                            localPrefs.saveUnlockedAccessKey(clean)
                                        }
                                    }
                                }
                                false
                            }
                        }
                    }
                )
            } else {
                key(prefsState.authSession.userId.ifBlank { "admin_guest" }) {
                    AuthenticatedDinuApp(session = prefsState.authSession)
                }
            }
        }
    }
}

@Composable
fun AuthenticatedDinuApp(session: LocalAuthSession) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val localPrefs = remember { UserPreferences(appContext) }
    val userId = session.userId.ifBlank { "dinu_guest" }
    val clipboard = LocalClipboardManager.current

    val vm: DinuViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                val localDb = DinuDatabase.getInstance(appContext)
                DinuViewModel(
                    firestoreRepo = DinuFirestoreRepository(appContext, userId),
                    aiRepo = DinuAiRepository(),
                    vaultDao = localDb.vaultDao(),
                    prefs = UserPreferences(appContext),
                    currentUserId = userId,
                    currentUserName = session.fullName.ifBlank { session.username.ifBlank { "NEET Aspirant" } },
                    currentUserEmail = "",
                    blobStorage = PrivateVaultBlobStorage(appContext)
                )
            }
        }
    )

    val prefs by vm.appPrefs.collectAsStateWithLifecycle()
    val dailyCreditsRemaining by vm.dailyCreditsRemaining.collectAsStateWithLifecycle()
    val profile by vm.userProfile.collectAsStateWithLifecycle()
    val security by vm.privateSecurity.collectAsStateWithLifecycle()
    val activeTab by vm.activeTab.collectAsStateWithLifecycle()
    val subScreen by vm.subScreen.collectAsStateWithLifecycle()
    val countdown by vm.countdown.collectAsStateWithLifecycle()
    val quizSession by vm.quizSession.collectAsStateWithLifecycle()
    val dndSec by vm.dndRemainingSeconds.collectAsStateWithLifecycle()
    val syncPulsing by vm.syncPulse.collectAsStateWithLifecycle()
    val toastMsg by vm.toastMessage.collectAsStateWithLifecycle()
    val aiState by vm.dinuAiState.collectAsStateWithLifecycle()
    val aiQuizLoading by vm.aiQuizLoading.collectAsStateWithLifecycle()

    val folders by vm.studyFolders.collectAsStateWithLifecycle()
    val vaultEntries by vm.vaultEntries.collectAsStateWithLifecycle()
    val privateVaultItems by vm.privateVaultItems.collectAsStateWithLifecycle()
    val privateVaultRefs by vm.privateVaultRefs.collectAsStateWithLifecycle()
    val localVaultBlobBytes by vm.localVaultBlobBytes.collectAsStateWithLifecycle()
    val pendingVaultShortcutItem by vm.pendingVaultFolderShortcutItem.collectAsStateWithLifecycle()
    val vaultMoveDialogItem by vm.vaultMoveDialogItem.collectAsStateWithLifecycle()
    val savedQuestionIds by vm.savedQuestionIds.collectAsStateWithLifecycle()
    val starredQuestionIds by vm.starredQuestionIds.collectAsStateWithLifecycle()
    val savedAi by vm.savedAiAnswers.collectAsStateWithLifecycle()
    val mistakes by vm.mistakeNotes.collectAsStateWithLifecycle()
    val fsrsCards by vm.fsrsCards.collectAsStateWithLifecycle()

    val squads by vm.squads.collectAsStateWithLifecycle()
    val waitingDuels by vm.waitingDuels.collectAsStateWithLifecycle()
    val myDuels by vm.myDuels.collectAsStateWithLifecycle()
    val communityMsgs by vm.communityMessages.collectAsStateWithLifecycle()
    val communitySettings by vm.communitySettings.collectAsStateWithLifecycle()
    val mySecretRooms by vm.mySecretRooms.collectAsStateWithLifecycle()
    val pomodoroPods by vm.pomodoroPods.collectAsStateWithLifecycle()
    val activeRoom by vm.activeSecretRoom.collectAsStateWithLifecycle()
    val secretMsgs by vm.secretMessages.collectAsStateWithLifecycle()
    val appConfig by vm.appConfig.collectAsStateWithLifecycle()
    val headerTapConfig by vm.headerTapConfig.collectAsStateWithLifecycle()

    val adminUsers by vm.adminUsers.collectAsStateWithLifecycle()
    val adminUserRows by vm.adminUserRows.collectAsStateWithLifecycle()
    val adminTickets by vm.adminTickets.collectAsStateWithLifecycle()
    val adminReports by vm.adminReports.collectAsStateWithLifecycle()
    val subAdminPermissions by vm.subAdminPermissions.collectAsStateWithLifecycle()
    val subAdmins by vm.subAdmins.collectAsStateWithLifecycle()
    val publishedModules by vm.publishedModules.collectAsStateWithLifecycle()
    val studioDraftQuestions by vm.studioDraftQuestions.collectAsStateWithLifecycle()
    val studioGenerating by vm.studioGenerating.collectAsStateWithLifecycle()
    val studioPublishing by vm.studioPublishing.collectAsStateWithLifecycle()
    val studioRegeneratingIndex by vm.studioRegeneratingIndex.collectAsStateWithLifecycle()
    val studioQuizzes by vm.studioQuizzes.collectAsStateWithLifecycle()
    val studyVaultFolders by vm.studyVaultFolders.collectAsStateWithLifecycle()
    val studyVaultLinks by vm.studyVaultLinks.collectAsStateWithLifecycle()
    val uploadedModules by vm.uploadedModules.collectAsStateWithLifecycle()
    val customChapters by vm.customChapters.collectAsStateWithLifecycle()
    val uploadStudioWorking by vm.uploadStudioWorking.collectAsStateWithLifecycle()
    val syncOutbox by vm.syncOutbox.collectAsStateWithLifecycle()
    val eyeGuardSec by vm.eyeGuardSecondsLeft.collectAsStateWithLifecycle()

    val selectedLibCat by vm.selectedLibraryCategory.collectAsStateWithLifecycle()
    val selectedSubjectFilter by vm.selectedSubjectFilter.collectAsStateWithLifecycle()

    val featureFlags by vm.featureFlags.collectAsStateWithLifecycle()
    val liveBanner by vm.liveBanner.collectAsStateWithLifecycle()
    val aiRuntimeConfig by vm.aiRuntimeConfig.collectAsStateWithLifecycle()
    val smartAccessKeys by vm.smartAccessKeys.collectAsStateWithLifecycle()
    val crmStudents by vm.crmStudents.collectAsStateWithLifecycle()
    val adminAuditLogs by vm.adminAuditLogs.collectAsStateWithLifecycle()
    val workerHealth by vm.workerHealth.collectAsStateWithLifecycle()
    val supabaseHealthText by vm.supabaseHealthText.collectAsStateWithLifecycle()
    val secretInboxThreads by vm.secretInboxThreads.collectAsStateWithLifecycle()
    val analyticsDashboard by vm.analyticsDashboard.collectAsStateWithLifecycle()
    val availableOtaUpdate by vm.availableOtaUpdate.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var showDinuAiSheet by remember { mutableStateOf(false) }
    var pendingScreenCaptureForAi by remember { mutableStateOf(false) }
    var sharedScreenBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showDndDialog by remember { mutableStateOf(false) }
    var showShieldDialog by remember { mutableStateOf(false) }
    var showHiddenVaultDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showAdminPinDialog by remember { mutableStateOf(false) }
    var showAlertsDialog by remember { mutableStateOf(false) }
    var showStreakDialog by remember { mutableStateOf(false) }
    var showCommandSearch by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showUpdatesDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showContactDialog by remember { mutableStateOf(false) }
    var showDiagnosticDialog by remember { mutableStateOf(false) }
    var showBooster45mDialog by remember { mutableStateOf(false) }
    var showZoomPanel by remember { mutableStateOf(false) }
    var shieldXpExpanded by remember { mutableStateOf(false) }
    var shieldXpBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
    var rootContainerPos by remember { mutableStateOf(Offset.Zero) }
    var reportingQuestion by remember { mutableStateOf<NeetQuestion?>(null) }

    val isAdminActive = vm.isEmailVerifiedAdmin || prefs.adminUnlockedLocally

    fun executeHeaderAction(action: HeaderTapAction) {
        if (action != HeaderTapAction.TOGGLE_SHIELD_XP_INLINE) {
            shieldXpExpanded = false
        }
        when (action) {
            HeaderTapAction.NONE -> {}
            HeaderTapAction.OPEN_3D_LIBRARY -> vm.openSubScreen(SubScreen.THREE_D_LIBRARY)
            HeaderTapAction.SYNC_REFRESH -> vm.triggerSyncPulse()
            HeaderTapAction.NAVIGATE_HOME -> vm.navigateHome()
            HeaderTapAction.TOGGLE_THEME -> vm.toggleDarkMode()
            HeaderTapAction.TOGGLE_ZOOM_PANEL -> showZoomPanel = !showZoomPanel
            HeaderTapAction.RESET_ZOOM_100 -> {
                showZoomPanel = false
                vm.resetFontScaleToDefault()
            }
            HeaderTapAction.OPEN_STREAK_CALENDAR -> showStreakDialog = true
            HeaderTapAction.TOGGLE_BOOSTER_45M -> showBooster45mDialog = true
            HeaderTapAction.TOGGLE_SHIELD_XP_INLINE -> shieldXpExpanded = !shieldXpExpanded
            HeaderTapAction.OPEN_SHIELD_RULES -> showShieldDialog = true
            HeaderTapAction.OPEN_ALERTS -> showAlertsDialog = true
            HeaderTapAction.OPEN_PROFILE -> showProfileDialog = true
            HeaderTapAction.OPEN_DRAWER -> scope.launch { drawerState.open() }
            HeaderTapAction.OPEN_ADMIN_LOGIN -> {
                if (isAdminActive) vm.openSubScreen(SubScreen.ADMIN_COMMAND)
                else showAdminPinDialog = true
            }
            HeaderTapAction.OPEN_COMMAND_SEARCH -> showCommandSearch = true
            HeaderTapAction.OPEN_HIDDEN_VAULT_1,
            HeaderTapAction.OPEN_HIDDEN_VAULT_2,
            HeaderTapAction.OPEN_HIDDEN_XYZ_VAULT -> showHiddenVaultDialog = true
            HeaderTapAction.OPEN_DIAGNOSTIC_INSPECTOR -> showDiagnosticDialog = true
            HeaderTapAction.OPEN_ARENA -> vm.selectTab(MainTab.ARENA)
            HeaderTapAction.OPEN_QUIZ_SETUP -> vm.selectTab(MainTab.PRACTICE)
            HeaderTapAction.OPEN_MISTAKE_NOTEBOOK -> vm.openSubScreen(SubScreen.MISTAKE_NOTEBOOK)
            HeaderTapAction.OPEN_BACKUP_DIALOG -> showBackupDialog = true
            HeaderTapAction.TRIGGER_STEALTH_NCERT -> vm.openSubScreen(SubScreen.STEALTH_NCERT)
        }
    }

    LaunchedEffect(activeTab, subScreen) {
        shieldXpExpanded = false
    }
    val tier = ShieldTier.fromString(profile?.shieldTier)
    val dailyPct = ((prefs.dailyStudyMinutes * 100f) / prefs.dailyTargetMinutes.coerceAtLeast(1)).toInt().coerceIn(0, 100)

    val isExamModeActive = subScreen == SubScreen.QUIZ_OMR &&
        !quizSession.isSubmitted &&
        quizSession.config.deliveryMode == QuizDeliveryMode.EXAM
    val examDisplaySec = if (quizSession.timerTotalSeconds > 0) quizSession.timerRemainingSeconds else quizSession.elapsedSeconds
    val examTimerLabel = String.format(Locale.US, "%02d:%02d", examDisplaySec / 60, examDisplaySec % 60)

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, isExamModeActive, featureFlags.examLockdownEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && isExamModeActive && featureFlags.examLockdownEnabled) {
                vm.showToast("⚠️ Exam Lockdown Alert: App backgrounding recorded!")
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(toastMsg) {
        val msg = toastMsg
        if (msg != null) {
            val hasShortcut = pendingVaultShortcutItem != null
            val res = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = if (hasShortcut) "Change Folder" else null,
                duration = SnackbarDuration.Short
            )
            if (hasShortcut && res == SnackbarResult.ActionPerformed) {
                vm.openShortcutChangeFolder()
            } else {
                vm.clearPendingVaultShortcut()
            }
            vm.clearToast()
        }
    }

    LaunchedEffect(pendingScreenCaptureForAi) {
        if (pendingScreenCaptureForAi) {
            showDinuAiSheet = false
            delay(220L)
            val bmp = captureActivityScreenBitmap(context.findActivity())
            if (bmp != null) {
                sharedScreenBitmap = bmp
                vm.showToast("📺 Screen frame captured for DINU AI!")
            } else {
                vm.showToast("Screen capture unavailable — try Photo upload.")
            }
            pendingScreenCaptureForAi = false
            showDinuAiSheet = true
        }
    }

    LaunchedEffect(isAdminActive) {
        if (isAdminActive) vm.loadAdminStreams()
    }

    BackHandler(enabled = subScreen != SubScreen.NONE || activeTab != MainTab.HOME) {
        if (subScreen == SubScreen.QUIZ_OMR) {
            vm.exitQuizSession()
        } else {
            vm.navigateBackOneStep()
        }
    }

    DinuNeetTheme(
        darkTheme = prefs.darkTheme,
        warmReaderMode = prefs.warmReaderMode,
        fontScaleMultiplier = prefs.fontScale
    ) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "DINU SARAN — NEET 2027 V2",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Text(
                        "@${profile?.username ?: "aspirant"} • ${tier.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    NavigationDrawerItem(
                        icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                        label = { Text("Home Mission Control") },
                        selected = activeTab == MainTab.HOME && subScreen == SubScreen.NONE,
                        onClick = { scope.launch { drawerState.close() }; vm.navigateHome() }
                    )
                    NavigationDrawerItem(
                        label = { Text("🧬 Interactive 3D NEET Library") },
                        selected = subScreen == SubScreen.THREE_D_LIBRARY,
                        onClick = { scope.launch { drawerState.close() }; vm.openSubScreen(SubScreen.THREE_D_LIBRARY) }
                    )
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                        label = { Text("My Profile & Codes") },
                        selected = false,
                        onClick = { scope.launch { drawerState.close() }; showProfileDialog = true }
                    )
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Filled.Backup, contentDescription = null) },
                        label = { Text("Study Data & Backup") },
                        selected = false,
                        onClick = { scope.launch { drawerState.close() }; showBackupDialog = true }
                    )
                    NavigationDrawerItem(
                        label = { Text("📚 Study Vault (Folders & Links)") },
                        selected = subScreen == SubScreen.STUDY_VAULT,
                        onClick = { scope.launch { drawerState.close() }; vm.openSubScreen(SubScreen.STUDY_VAULT) }
                    )
                    NavigationDrawerItem(
                        label = { Text("🔐 Personal Vault (Private Local)") },
                        selected = subScreen == SubScreen.PRO_VAULT,
                        onClick = { scope.launch { drawerState.close() }; vm.openSubScreen(SubScreen.PRO_VAULT) }
                    )
                    NavigationDrawerItem(
                        label = { Text("🧠 FSRS Active Recall") },
                        selected = subScreen == SubScreen.FSRS_RECALL,
                        onClick = { scope.launch { drawerState.close() }; vm.openSubScreen(SubScreen.FSRS_RECALL) }
                    )
                    NavigationDrawerItem(
                        label = { Text("📒 Mistake Notebook") },
                        selected = subScreen == SubScreen.MISTAKE_NOTEBOOK,
                        onClick = { scope.launch { drawerState.close() }; vm.openSubScreen(SubScreen.MISTAKE_NOTEBOOK) }
                    )
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                        label = { Text("AI Quiz & Publishing Studio") },
                        selected = subScreen == SubScreen.AI_QUIZ_STUDIO,
                        onClick = { scope.launch { drawerState.close() }; vm.openSubScreen(SubScreen.AI_QUIZ_STUDIO) }
                    )
                    if (isAdminActive) {
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                            label = { Text("👑 AI Upload & Modules Studio") },
                            selected = subScreen == SubScreen.AI_UPLOAD_STUDIO,
                            onClick = { scope.launch { drawerState.close() }; vm.openSubScreen(SubScreen.AI_UPLOAD_STUDIO) }
                        )
                    }
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null) },
                        label = { Text(if (isAdminActive) "Admin Command Center (Active)" else "Admin Login") },
                        selected = subScreen == SubScreen.ADMIN_COMMAND,
                        onClick = {
                            scope.launch { drawerState.close() }
                            if (isAdminActive) vm.openSubScreen(SubScreen.ADMIN_COMMAND)
                            else showAdminPinDialog = true
                        }
                    )
                    if (isAdminActive) {
                        NavigationDrawerItem(
                            icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                            label = { Text("Exit Admin Mode (Logout)") },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                vm.logoutAdminMode()
                            }
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Filled.Campaign, contentDescription = null) },
                        label = { Text("Latest Updates") },
                        selected = false,
                        onClick = { scope.launch { drawerState.close() }; showUpdatesDialog = true }
                    )
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Filled.Info, contentDescription = null) },
                        label = { Text("About Us") },
                        selected = false,
                        onClick = { scope.launch { drawerState.close() }; showAboutDialog = true }
                    )
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Filled.Mail, contentDescription = null) },
                        label = { Text("Contact & Feedback") },
                        selected = false,
                        onClick = { scope.launch { drawerState.close() }; showContactDialog = true }
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { rootContainerPos = it.positionInRoot() }
                    .pointerInput(shieldXpExpanded) {
                        if (!shieldXpExpanded) return@pointerInput
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val down = event.changes.firstOrNull { it.changedToDownIgnoreConsumed() }
                                if (down != null) {
                                    val bounds = shieldXpBoundsInRoot
                                    val rootTapPos = rootContainerPos + down.position
                                    if (bounds != null && !bounds.contains(rootTapPos)) {
                                        shieldXpExpanded = false
                                    }
                                }
                            }
                        }
                    }
            ) {
                val density = LocalDensity.current
                val maxWidthPx = with(density) { maxWidth.toPx() }
                val maxHeightPx = with(density) { maxHeight.toPx() }
                val fabSizeDp = 62.dp
                val fabSizePx = with(density) { fabSizeDp.toPx() }
                val edgeMarginPx = with(density) { 12.dp.toPx() }
                val bottomReservePx = with(density) { 96.dp.toPx() }
                var fabInitialized by remember { mutableStateOf(false) }
                var fabOffsetX by remember { mutableFloatStateOf(0f) }
                var fabOffsetY by remember { mutableFloatStateOf(0f) }
                if (!fabInitialized && maxWidthPx > 0f && maxHeightPx > 0f) {
                    fabOffsetX = (maxWidthPx - fabSizePx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
                    fabOffsetY = (maxHeightPx - fabSizePx - bottomReservePx).coerceAtLeast(edgeMarginPx)
                    fabInitialized = true
                }
                val clampedFabX = fabOffsetX.coerceIn(edgeMarginPx, (maxWidthPx - fabSizePx - edgeMarginPx).coerceAtLeast(edgeMarginPx))
                val clampedFabY = fabOffsetY.coerceIn(edgeMarginPx, (maxHeightPx - fabSizePx - edgeMarginPx).coerceAtLeast(edgeMarginPx))

                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopCommandHeader(
                            subScreen = subScreen,
                            countdown = countdown,
                            dailyProgressPct = dailyPct,
                            streakDays = profile?.streakDays ?: 1L,
                            booster45mDone = prefs.dailyBooster45mDone,
                            shieldTier = tier,
                            protectorsLeft = profile?.shieldProtectorsLeft ?: tier.monthlyProtectors.toLong(),
                            totalXpPoints = profile?.totalPoints ?: 0L,
                            shieldXpExpanded = shieldXpExpanded,
                            onShieldXpBoundsChanged = { shieldXpBoundsInRoot = it },
                            onlineCount = 142 + (squads.sumOf { it.memberUids.size }),
                            alertCount = if (mistakes.isNotEmpty()) mistakes.size else 3,
                            syncPulsing = syncPulsing,
                            hideCountdownTicker = subScreen == SubScreen.QUIZ_OMR,
                            isExamModeActive = isExamModeActive,
                            examTimerLabel = examTimerLabel,
                            fontScale = prefs.fontScale,
                            warmReaderMode = prefs.warmReaderMode,
                            showZoomPanel = showZoomPanel,
                            headerTapConfig = headerTapConfig,
                            onSetFontScale = { vm.setFontScaleExact(it) },
                            onToggleWarmReader = { vm.setWarmReader(it) },
                            onSubmitExamFromBar = { vm.submitQuizSession() },
                            onBackClick = {
                                if (subScreen == SubScreen.QUIZ_OMR) vm.exitQuizSession()
                                else vm.navigateBackOneStep()
                            },
                            onExecuteHeaderAction = { executeHeaderAction(it) },
                            onDinuLongPressSearch = { showCommandSearch = true }
                        )
                    },
                    bottomBar = {
                        if (subScreen == SubScreen.NONE) {
                            NavigationBar(
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                NavigationBarItem(
                                    selected = activeTab == MainTab.HOME,
                                    onClick = { vm.selectTab(MainTab.HOME) },
                                    icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
                                    label = { Text("Home") },
                                    modifier = Modifier.testTag("tab_home")
                                )
                                NavigationBarItem(
                                    selected = activeTab == MainTab.PRACTICE,
                                    onClick = { vm.selectTab(MainTab.PRACTICE) },
                                    icon = { Icon(Icons.Filled.AutoStories, contentDescription = "Practice") },
                                    label = { Text("Practice") },
                                    modifier = Modifier.testTag("tab_practice")
                                )
                                NavigationBarItem(
                                    selected = activeTab == MainTab.ARENA,
                                    onClick = { vm.selectTab(MainTab.ARENA) },
                                    icon = { Icon(Icons.Filled.EmojiEvents, contentDescription = "Arena") },
                                    label = { Text("Arena") },
                                    modifier = Modifier.testTag("tab_arena")
                                )
                                NavigationBarItem(
                                    selected = activeTab == MainTab.SECRET_CHAT,
                                    onClick = { vm.selectTab(MainTab.SECRET_CHAT) },
                                    icon = { Icon(Icons.Filled.Lock, contentDescription = "Secret Chat") },
                                    label = { Text("Secret") },
                                    modifier = Modifier.testTag("tab_secret_chat")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (liveBanner.showBanner && liveBanner.text.isNotBlank()) {
                            val bannerColor = when (liveBanner.priority) {
                                BannerPriority.URGENT -> DinuCrimson
                                BannerPriority.EVENT -> VioletAi
                                BannerPriority.INFO -> CyanSpark
                            }
                            Surface(
                                color = bannerColor.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, bannerColor.copy(alpha = 0.4f))
                                    .testTag("live_broadcast_banner")
                            ) {
                                Text(
                                    text = liveBanner.text,
                                    color = bannerColor,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }

                        if (featureFlags.emergencyReadOnlyVaultMode && !isAdminActive) {
                            Surface(
                                color = GoldShield.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, GoldShield.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "🛡️ Emergency Read-Only Vault Mode Active — Offline Room Vault & Saved Notes ready",
                                    color = GoldShield,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            when (subScreen) {
                                SubScreen.NONE -> when (activeTab) {
                                    MainTab.HOME -> HomeScreen(
                                        profile = profile,
                                        prefs = prefs,
                                        isAdmin = isAdminActive,
                                        dndRemainingSeconds = dndSec,
                                        whatsappChannelUrl = appConfig?.whatsappChannelUrl?.ifBlank { "https://whatsapp.com/channel/" }
                                            ?: "https://whatsapp.com/channel/",
                                        analyticsDashboard = analyticsDashboard,
                                        onDrillWeakConcept = { concept ->
                                            val subj = NeetSubject.entries.firstOrNull { it.label == concept.subject }
                                            vm.startConfiguredQuiz(
                                                QuizSetupConfig(
                                                    subject = subj,
                                                    chapter = concept.chapter,
                                                    count = 15
                                                )
                                            )
                                        },
                                        onOpenDndModal = { showDndDialog = true },
                                        onStartRelaxBoost = {
                                            vm.startCustomPaper(null, 4, "Relax Boost (4 Qs Confidence)")
                                        },
                                        onStartRapidMock = {
                                            vm.startCustomPaper(null, 20, "1-Tap Rapid Mock (20 Qs)")
                                        },
                                        onResumeQuiz = {
                                            vm.startCustomPaper(null, 15, prefs.unfinishedQuizTopic)
                                        },
                                        onOpenLiveOmr = {
                                            vm.startQuizSession(
                                                "Live NTA OMR (+4/-1)",
                                                NeetQuestionBank.questions.take(15),
                                                openOmrSheetInitially = true
                                            )
                                        },
                                        onOpenSubScreen = { screen, cat, subj ->
                                            vm.openSubScreen(screen, cat, subj)
                                        },
                                        onOpenReportModal = {
                                            reportingQuestion = NeetQuestionBank.questions.first()
                                        }
                                    )

                                MainTab.PRACTICE -> PracticeScreen(
                                    isAdmin = isAdminActive,
                                    isGeneratingAiQuiz = aiQuizLoading,
                                    mistakeCount = mistakes.size,
                                    fsrsDueCount = fsrsCards.size,
                                    extraBankQuestionsCount = publishedModules.sumOf { it.questionCount.toInt() } +
                                        uploadedModules.sumOf { it.questionCount } +
                                        studioQuizzes.sumOf { it.questionCount },
                                    customChapters = customChapters,
                                    onNavigateHome = { vm.navigateHome() },
                                    onNavigateBack = { vm.navigateBackOneStep() },
                                    onAddCustomChapter = { subj, chName -> vm.adminAddCustomChapter(subj, chName) },
                                    onStartConfiguredQuiz = { cfg ->
                                        vm.startConfiguredQuiz(cfg)
                                    },
                                    onGenerateFromQuizSetup = { cfg, extText, bmp, bytes, mime, pubToBank, startAttempt ->
                                        vm.generateFromQuizSetup(
                                            config = cfg,
                                            extractedUploadText = extText,
                                            attachedImage = bmp,
                                            attachmentBytes = bytes,
                                            attachmentMimeType = mime,
                                            publishToGlobalBank = pubToBank,
                                            startAttemptImmediately = startAttempt
                                        )
                                    },
                                    onStartLevelQuiz = { lvl ->
                                        val qs = NeetQuestionBank.questions.filter { it.level == lvl }
                                        vm.startQuizSession(lvl.label, qs)
                                    },
                                    onOpenSubScreen = { s ->
                                        if (s == SubScreen.TRAP_HUNTER) {
                                            val traps = NeetQuestionBank.questions.filter { it.isTrapQuestion }
                                            vm.startQuizSession("NCERT Trap Hunter", traps)
                                        } else {
                                            vm.openSubScreen(s)
                                        }
                                    },
                                    onOpenLiveOmr = {
                                        vm.startQuizSession(
                                            "Live NTA OMR (+4/-1)",
                                            NeetQuestionBank.questions.take(15),
                                            openOmrSheetInitially = true
                                        )
                                    }
                                )

                                MainTab.ARENA -> if (!featureFlags.arenaEnabled && !isAdminActive) {
                                    FeatureDisabledGate(
                                        title = "Arena Duels Paused by Admin",
                                        message = "Admin has temporarily paused 1v1 Arena Duels and Live Leaderboards.",
                                        onGoVault = { vm.openSubScreen(SubScreen.PRO_VAULT) },
                                        onGoHome = { vm.navigateHome() }
                                    )
                                } else {
                                    ArenaScreen(
                                        profile = profile,
                                        squads = squads,
                                        waitingDuels = waitingDuels,
                                        myDuels = myDuels,
                                        computeSolo = { s, e -> vm.computeSoloLeaderboard(s, e) },
                                        computeSquad = { s, e -> vm.computeSquadLeaderboard(s, e) },
                                        onOpenShieldRules = { showShieldDialog = true },
                                        onCreateSquad = { vm.createSquad(it) },
                                        onJoinSquad = { vm.joinSquad(it) },
                                        onCreateDuel = { vm.createDuel(it) },
                                        onJoinDuel = { vm.joinDuel(it) },
                                        onStartSundayMegaCbt = {
                                            vm.startCustomPaper(null, 25, "Sunday All-India Live CBT")
                                        }
                                    )
                                }

                                MainTab.SECRET_CHAT -> if (!featureFlags.secretChatEnabled && !isAdminActive) {
                                    FeatureDisabledGate(
                                        title = "Secret Chat Paused by Admin",
                                        message = "Admin has temporarily paused Community & Secret Chat rooms. Use your offline Personal Vault.",
                                        onGoVault = { vm.openSubScreen(SubScreen.PRO_VAULT) },
                                        onGoHome = { vm.navigateHome() }
                                    )
                                } else {
                                    val effectiveCommunitySettings = if (!isAdminActive && (
                                            !featureFlags.communityChatEnabled ||
                                                featureFlags.emergencyReadOnlyVaultMode ||
                                                (featureFlags.communityMinCreditsRequired > 0 && dailyCreditsRemaining < featureFlags.communityMinCreditsRequired)
                                            )
                                    ) {
                                        communitySettings.copy(isLocked = true)
                                    } else {
                                        communitySettings
                                    }
                                    SecretChatScreen(
                                        currentUserId = userId,
                                        isAdmin = isAdminActive,
                                        onlineCount = 142 + (squads.sumOf { it.memberUids.size }),
                                        blockedUsers = prefs.blockedUserIds,
                                        hiddenMessageIds = prefs.hiddenMessageIds,
                                        dailyCreditsRemaining = dailyCreditsRemaining,
                                        communitySettings = effectiveCommunitySettings,
                                        communityMessages = communityMsgs,
                                        mySecretRooms = mySecretRooms,
                                        secretInboxThreads = secretInboxThreads,
                                        pomodoroPods = pomodoroPods,
                                        privateVaultRefs = privateVaultRefs,
                                        onSaveToPrivateVault = { src, refId, title, content, expl, tags ->
                                            vm.toggleOrSaveToPrivateVault(
                                                sourceType = src,
                                                sourceRefId = refId,
                                                title = title,
                                                content = content,
                                                explanation = expl,
                                                tags = tags
                                            )
                                        },
                                        onSendCommunityMessage = { vm.sendCommunityMessage(it) },
                                        onSendCommunityAdvanced = { txt, reply, mType, mime, bytes, pSec ->
                                            vm.sendCommunityMessageAdvanced(txt, reply, mType, mime, bytes, pSec)
                                        },
                                        onRetryCommunityMessage = { vm.retryCommunityMessage(it) },
                                        onToggleCommunityLike = { vm.toggleCommunityLike(it) },
                                        onReportCommunityMessage = { vm.reportCommunityMessage(it) },
                                        onHideCommunityForMe = { vm.hideMessageForMe(it) },
                                        onDeleteCommunityForEveryone = { vm.deleteCommunityMessageForEveryone(it) },
                                        onAdminPinCommunityMessage = { id, pin -> vm.adminPinCommunityMessage(id, pin) },
                                        onAdminBlockCommunityUser = { uid, block -> vm.adminBlockCommunityUser(uid, block) },
                                        onAdminUpdateCommunitySettings = { cfg -> vm.adminUpdateCommunitySettings(cfg) },
                                        onCreateSecretRoom = { title, mode -> vm.createSecretRoom(title, mode) },
                                        onJoinSecretRoom = { vm.joinSecretRoom(it) },
                                        onStartByUsernameAndCode = { uname, code ->
                                            vm.startOneOnOneByUsernameAndSecretCode(uname, code)
                                        },
                                        onUnblockUser = { vm.unblockUser(it) },
                                        onOpenSecretRoom = { vm.openSecretRoom(it) },
                                        onShowToast = { vm.showToast(it) }
                                    )
                                }
                            }

                            SubScreen.THREE_D_LIBRARY -> if (!featureFlags.threeDLabsEnabled && !isAdminActive) {
                                FeatureDisabledGate(
                                    title = "3D & Interactive Labs Paused",
                                    message = "Admin has temporarily paused the 3D Biology/Chemistry Labs.",
                                    onGoVault = { vm.openSubScreen(SubScreen.PRO_VAULT) },
                                    onGoHome = { vm.navigateHome() }
                                )
                            } else {
                                VisualLab3DScreen(
                                    isAdmin = isAdminActive,
                                    privateVaultRefs = privateVaultRefs,
                                    onSave3DToPrivateVault = { item3d ->
                                        vm.toggleOrSaveToPrivateVault(
                                            sourceType = "3D Model",
                                            sourceRefId = "3d_${item3d.id}",
                                            title = item3d.title,
                                            content = item3d.descriptionHindi,
                                            explanation = "${item3d.ncertRef} • ${item3d.sourceType.label}",
                                            tags = "${item3d.subjectName}, ${item3d.chapterName}, ${item3d.topicName}, 3D Library"
                                        )
                                    },
                                    onGenerateAi3DModel = { subj, chap, topic, pmt, cb ->
                                        vm.generateAi3DModelAsset(subj, chap, topic, pmt, cb)
                                    },
                                    onBackHome = { vm.navigateHome() },
                                    onShowToast = { vm.showToast(it) }
                                )
                            }

                            SubScreen.QUIZ_OMR -> QuizOmrScreen(
                                session = quizSession,
                                savedQuestionIds = savedQuestionIds,
                                starredQuestionIds = starredQuestionIds,
                                privateVaultRefs = privateVaultRefs,
                                onSelectOption = { qIdx, optIdx -> vm.selectQuizOption(qIdx, optIdx) },
                                onToggleTukka = { qIdx -> vm.toggleTukkaFlag(qIdx) },
                                onJumpTo = { vm.jumpToQuestion(it) },
                                onToggleOmr = { vm.toggleOmrGrid() },
                                onRequestHint = { vm.requestSocraticHint(it) },
                                onReportQuestion = { reportingQuestion = it },
                                onSaveToVault = { q, type ->
                                    vm.saveToVault("folder_default", type, q.chapter, q.stem, q.id)
                                },
                                onSaveQuestionToPrivateVault = { q ->
                                    vm.toggleSaveQuestionToPrivateVault(q, sourceType = "Quiz")
                                },
                                onToggleSaveQuestion = { vm.toggleSaveQuestion(it) },
                                onToggleStarQuestion = { vm.toggleStarQuestion(it) },
                                onTriggerStealthPanic = { vm.openSubScreen(SubScreen.STEALTH_NCERT) },
                                onSubmit = { vm.submitQuizSession() },
                                onExit = { vm.exitQuizSession() }
                            )

                            SubScreen.FSRS_RECALL -> FsrsRecallScreen(
                                cards = fsrsCards,
                                privateVaultRefs = privateVaultRefs,
                                onSaveToPrivateVault = { src, refId, title, content, expl, tags ->
                                    vm.toggleOrSaveToPrivateVault(
                                        sourceType = src,
                                        sourceRefId = refId,
                                        title = title,
                                        content = content,
                                        explanation = expl,
                                        tags = tags
                                    )
                                },
                                onRateCard = { card, rating -> vm.rateFsrsCard(card, rating) }
                            )

                            SubScreen.MISTAKE_NOTEBOOK -> MistakeNotebookScreen(
                                mistakes = mistakes,
                                privateVaultRefs = privateVaultRefs,
                                onSaveToPrivateVault = { src, refId, title, content, expl, tags ->
                                    vm.toggleOrSaveToPrivateVault(
                                        sourceType = src,
                                        sourceRefId = refId,
                                        title = title,
                                        content = content,
                                        explanation = expl,
                                        tags = tags
                                    )
                                },
                                onResolve = { vm.resolveMistakeNote(it) }
                            )

                            SubScreen.NCERT_DECODER -> NcertDecoderScreen(
                                privateVaultRefs = privateVaultRefs,
                                onSaveToPrivateVault = { src, refId, title, content, expl, tags ->
                                    vm.toggleOrSaveToPrivateVault(
                                        sourceType = src,
                                        sourceRefId = refId,
                                        title = title,
                                        content = content,
                                        explanation = expl,
                                        tags = tags
                                    )
                                }
                            )

                            SubScreen.ORGANIC_LAB -> OrganicLabScreen(
                                privateVaultRefs = privateVaultRefs,
                                onSaveToPrivateVault = { src, refId, title, content, expl, tags ->
                                    vm.toggleOrSaveToPrivateVault(
                                        sourceType = src,
                                        sourceRefId = refId,
                                        title = title,
                                        content = content,
                                        explanation = expl,
                                        tags = tags
                                    )
                                }
                            )

                            SubScreen.CONCEPT_WEB -> ConceptWebScreen()

                            SubScreen.VOICE_REVISION -> VoiceRevisionScreen(cards = fsrsCards)

                            SubScreen.SNAP_TO_CLONE -> SnapToCloneScreen(
                                isLoading = aiQuizLoading,
                                onGenerateFromImage = { prompt, count, bmp, title ->
                                    vm.generateAiPaper(prompt, count, bmp, title)
                                }
                            )

                            SubScreen.VIDEO_DOC_QUIZ -> VideoDocQuizScreen(
                                isLoading = aiQuizLoading,
                                onGenerateFromText = { prompt, count, bmp, title, bytes, mime ->
                                    vm.generateAiPaper(prompt, count, bmp, title, bytes, mime)
                                },
                                onSummarizeMedia = { prompt, bmp, bytes, mime, mediaLabel ->
                                    vm.summarizeMediaOrNotes(prompt, bmp, bytes, mime, mediaLabel)
                                    showDinuAiSheet = true
                                }
                            )

                            SubScreen.STUDY_LIBRARY -> StudyLibraryScreen(
                                category = selectedLibCat,
                                subjectFilter = selectedSubjectFilter,
                                privateVaultRefs = privateVaultRefs,
                                onSaveToVault = { type, title, content ->
                                    vm.saveToVault("folder_default", type, title, content)
                                },
                                onSaveToPrivateVault = { src, refId, title, content, expl, tags ->
                                    vm.toggleOrSaveToPrivateVault(
                                        sourceType = src,
                                        sourceRefId = refId,
                                        title = title,
                                        content = content,
                                        explanation = expl,
                                        tags = tags
                                    )
                                },
                                onPracticeSubject = { subj ->
                                    vm.startCustomPaper(subj, 10, "${subj.label} Practice")
                                }
                            )

                            SubScreen.STUDY_VAULT -> StudyVaultScreen(
                                isAdmin = isAdminActive,
                                folders = studyVaultFolders,
                                links = studyVaultLinks,
                                privateVaultRefs = privateVaultRefs,
                                onNavigateHome = { vm.navigateHome() },
                                onCreateFolder = { name, desc, parentId, tag ->
                                    vm.adminCreateStudyVaultFolder(name, desc, parentId, tag)
                                },
                                onUpdateFolder = { folder, newName, newDesc, newTag ->
                                    vm.adminUpdateStudyVaultFolder(folder, newName, newDesc, newTag)
                                },
                                onTogglePinFolder = { folder ->
                                    vm.adminTogglePinStudyVaultFolder(folder)
                                },
                                onDeleteFolder = { folderId ->
                                    vm.adminDeleteStudyVaultFolder(folderId)
                                },
                                onAddLink = { folderId, title, url, tag ->
                                    vm.adminAddStudyVaultLink(folderId, title, url, tag)
                                },
                                onUpdateLink = { link, newTitle, newUrl ->
                                    vm.adminUpdateStudyVaultLink(link, newTitle, newUrl)
                                },
                                onDeleteLink = { linkId ->
                                    vm.adminDeleteStudyVaultLink(linkId)
                                },
                                onSaveLinkToPersonalVault = { link, folderName ->
                                    vm.toggleOrSaveToPrivateVault(
                                        sourceType = "Module",
                                        sourceRefId = "study_vault_link_${link.id}",
                                        title = "$folderName • ${link.title}",
                                        content = "Study Vault Resource Link: ${link.title}\nURL: ${link.url}",
                                        tags = "$folderName, ${link.subjectTag}, Study Vault",
                                        mediaType = "LINK",
                                        externalUrl = link.url
                                    )
                                },
                                onShowToast = { msg -> vm.showToast(msg) }
                            )

                            SubScreen.PRO_VAULT -> PrivateVaultScreen(
                                folders = folders,
                                items = privateVaultItems,
                                localBlobBytes = localVaultBlobBytes,
                                legacyEntries = vaultEntries,
                                savedAiAnswers = savedAi,
                                onCreateFolder = { name, parentId -> vm.createStudyFolder(name, parentId) },
                                onRenameFolder = { fid, newName -> vm.renameVaultFolder(fid, newName) },
                                onDeleteFolder = { fid -> vm.deleteVaultFolder(fid) },
                                onMoveItem = { item -> vm.openMoveVaultItemDialog(item) },
                                onDeleteItem = { item -> vm.deletePrivateVaultItem(item) },
                                onUploadMediaUri = { fldId, uri, mType, mime, prefix, title, tags ->
                                    vm.saveLocalMediaUriToVault(fldId, uri, mType, mime, prefix, title, tags)
                                },
                                onSaveVoiceBytes = { fldId, bytes, dur, title, tags ->
                                    vm.saveVoiceBytesToVault(fldId, bytes, dur, title, tags)
                                },
                                onSaveCustomNoteOrLink = { fldId, title, body, mType, url, tags ->
                                    vm.saveCustomNoteOrLinkToVault(fldId, title, body, mType, url, tags)
                                },
                                onReadTextPreview = { path -> vm.readVaultTextPreview(path) },
                                onBuildExportJson = { vm.buildVaultJsonExport() },
                                onShowMessage = { msg -> vm.showToast(msg) }
                            )

                            SubScreen.VISUAL_LAB -> if (!featureFlags.threeDLabsEnabled && !isAdminActive) {
                                FeatureDisabledGate(
                                    title = "3D Visual Lab Paused",
                                    message = "Admin has temporarily paused the 3D Visual Lab.",
                                    onGoVault = { vm.openSubScreen(SubScreen.PRO_VAULT) },
                                    onGoHome = { vm.navigateHome() }
                                )
                            } else {
                                VisualLab3DScreen(
                                    isAdmin = isAdminActive,
                                    privateVaultRefs = privateVaultRefs,
                                    onSave3DToPrivateVault = { item3d ->
                                        vm.toggleOrSaveToPrivateVault(
                                            sourceType = "3D Model",
                                            sourceRefId = "3d_${item3d.id}",
                                            title = item3d.title,
                                            content = item3d.descriptionHindi,
                                            explanation = "${item3d.ncertRef} • ${item3d.sourceType.label}",
                                            tags = "${item3d.subjectName}, ${item3d.chapterName}, ${item3d.topicName}, 3D Library"
                                        )
                                    },
                                    onGenerateAi3DModel = { subj, chap, topic, pmt, cb ->
                                        vm.generateAi3DModelAsset(subj, chap, topic, pmt, cb)
                                    },
                                    onBackHome = { vm.navigateHome() },
                                    onShowToast = { vm.showToast(it) }
                                )
                            }

                            SubScreen.STEALTH_NCERT -> StealthNcertReaderScreen(
                                onExitStealth = { vm.navigateBackOneStep() }
                            )

                            SubScreen.SECRET_ROOM_DETAIL -> {
                                val room = activeRoom
                                if (room != null) {
                                    SecretRoomDetailScreen(
                                        room = room,
                                        currentUserId = userId,
                                        hiddenMessageIds = prefs.hiddenMessageIds,
                                        blockedUsers = prefs.blockedUserIds,
                                        messages = secretMsgs,
                                        privateVaultRefs = privateVaultRefs,
                                        onSaveToPrivateVault = { src, refId, title, content, expl, tags ->
                                            vm.toggleOrSaveToPrivateVault(
                                                sourceType = src,
                                                sourceRefId = refId,
                                                title = title,
                                                content = content,
                                                explanation = expl,
                                                tags = tags
                                            )
                                        },
                                        onTypingChanged = { vm.setSecretTyping(it) },
                                        onSendMessage = { txt, ttl, reply -> vm.sendSecretMessage(txt, ttl, reply) },
                                        onSendMedia = { type, mime, bytes, dur, cap, ttl ->
                                            vm.sendSecretMediaMessage(type, mime, bytes, dur, cap, ttl)
                                        },
                                        onDeleteForEveryone = { vm.deleteSecretMessageForEveryone(it) },
                                        onHideForMe = { vm.hideMessageForMe(it) },
                                        onSaveLocally = { vm.saveSecretMessageLocally(it) },
                                        onBlockUser = { vm.blockUser(it) }
                                    )
                                }
                            }

                            SubScreen.ADMIN_COMMAND -> AdminCommandScreen(
                                adminRoleLabel = prefs.activeAdminRoleLabel.ifBlank { "Master Admin" },
                                users = adminUsers,
                                userRows = adminUserRows,
                                tickets = adminTickets,
                                reports = adminReports,
                                appConfig = appConfig,
                                headerTapConfig = headerTapConfig,
                                subAdminPermissions = subAdminPermissions,
                                subAdmins = subAdmins,
                                publishedModulesCount = publishedModules.size,
                                crmStudents = crmStudents,
                                adminAuditLogs = adminAuditLogs,
                                smartAccessKeys = smartAccessKeys,
                                featureFlags = featureFlags,
                                liveBanner = liveBanner,
                                aiRuntimeConfig = aiRuntimeConfig,
                                appPrefs = prefs,
                                workerHealth = workerHealth,
                                supabaseHealthText = supabaseHealthText,
                                onSyncCrmNow = { vm.syncCrmNow() },
                                onSaveUnifiedStudent = { updated, act, det -> vm.adminSaveUnifiedStudentAction(updated, act, det) },
                                onBulkModeration = { ids, mode -> vm.adminBulkModeration(ids, mode) },
                                buildPreviewSnapshot = { vm.buildStudentPreviewSnapshot(it) },
                                onDeployLiveLockConfig = { m, sch, s, e, h, msg, wa, ch ->
                                    vm.adminDeployLiveLockConfig(m, sch, s, e, h, msg, wa, ch)
                                },
                                onCreateSmartAccessKey = { k, lim, maxU, exp ->
                                    vm.adminCreateSmartAccessKey(k, lim, maxU, exp)
                                },
                                onRevokeSmartAccessKey = { vm.adminRevokeSmartAccessKey(it) },
                                onDeployFeatureFlagsAndBanner = { fl, bn ->
                                    vm.adminDeployFeatureFlagsAndBanner(fl, bn)
                                },
                                onForceClientSync = { vm.triggerSyncPulse() },
                                onSaveAiRuntimeConfig = { vm.saveAiRuntimeConfigAction(it) },
                                onSaveCloudCredentials = { w, su, sk -> vm.saveCloudHubCredentials(w, su, sk) },
                                onTestAiNow = { cb -> vm.testAiConnectionAction(cb) },
                                onTestCloudHealth = { vm.testCloudHealthAction() },
                                onShowToast = { vm.showToast(it) },
                                onUpdateSubAdminPermissions = { vm.updateSubAdminPermissions(it) },
                                onEditUserCodes = { uid, s1, s2 -> vm.adminEditUserCodes(uid, s1, s2) },
                                onResolveTicket = { vm.adminResolveTicket(it) },
                                onDeleteTicket = { vm.adminDeleteTicket(it) },
                                onResolveReportWithBounty = { rId, uid -> vm.adminResolveReport(rId, uid) },
                                onDeleteReport = { vm.adminDeleteReport(it) },
                                onSaveAppConfig = { mode, key, hrs, ann, kType, rem ->
                                    vm.adminSaveAppConfig(mode, key, hrs, ann, kType, rem)
                                },
                                onSaveHeaderTapConfig = { vm.saveAdminHeaderTapConfig(it) },
                                onResetHeaderTapConfig = { vm.resetAdminHeaderTapConfigToDefaults() },
                                onOpenAiStudio = { vm.openSubScreen(SubScreen.AI_QUIZ_STUDIO) },
                                onOpenUploadStudio = { vm.openSubScreen(SubScreen.AI_UPLOAD_STUDIO) },
                                onOpenStudyVault = { vm.openSubScreen(SubScreen.STUDY_VAULT) },
                                onBulkUploadMcqsOrNotes = { t, s, ch, payload, isMcq ->
                                    vm.adminBulkUploadMcqsOrNotes(t, s, ch, payload, isMcq)
                                },
                                onAddSubAdmin = { n, h, k, perms -> vm.adminSaveSubAdmin(n, h, k, perms) },
                                onToggleSubAdmin = { vm.adminToggleSubAdminPermission(it) },
                                onDeleteSubAdmin = { vm.adminDeleteSubAdmin(it) },
                                onLogoutAdmin = { vm.logoutAdminMode() }
                            )

                            SubScreen.AI_QUIZ_STUDIO -> AiQuizStudioScreen(
                                isAdmin = isAdminActive,
                                isGenerating = studioGenerating,
                                isPublishing = studioPublishing,
                                regeneratingIndex = studioRegeneratingIndex,
                                draftQuestions = studioDraftQuestions,
                                liveQuizzes = studioQuizzes,
                                publishedModules = publishedModules,
                                folders = folders,
                                vaultEntries = vaultEntries,
                                savedQuestionIds = savedQuestionIds,
                                privateVaultRefs = privateVaultRefs,
                                onBack = { vm.navigateBackOneStep() },
                                onGenerateMcqs = { req, bmp, bytes, mime ->
                                    vm.generateStudioMcqs(req, bmp, bytes, mime)
                                },
                                onRegenerateQuestion = { idx, req ->
                                    vm.regenerateStudioQuestion(idx, req)
                                },
                                onUpdateQuestionInline = { idx, q ->
                                    vm.updateStudioQuestionInline(idx, q)
                                },
                                onDeleteQuestionAt = { idx ->
                                    vm.deleteStudioQuestionAt(idx)
                                },
                                onToggleSaveQuestion = { q ->
                                    vm.toggleSaveQuestion(q)
                                },
                                onSaveQuestionToPrivateVault = { q ->
                                    vm.toggleSaveQuestionToPrivateVault(q, sourceType = "Quiz")
                                },
                                onSaveModuleToPrivateVault = { mod ->
                                    vm.toggleOrSaveToPrivateVault(
                                        sourceType = "Module",
                                        sourceRefId = "mod_${mod.moduleId}",
                                        title = "${mod.title} (v${mod.versionNumber})",
                                        content = "${mod.subject} • ${mod.chapter} • ${mod.questionCount} MCQs",
                                        explanation = mod.questionsJson.take(1200),
                                        tags = "${mod.subject}, ${mod.chapter}, Published Module"
                                    )
                                },
                                onStartLiveAttempt = { qs, title, mins, subj ->
                                    vm.startQuizSession(
                                        title = title,
                                        questions = qs,
                                        config = QuizSetupConfig(
                                            subject = subj,
                                            count = qs.size,
                                            timerMinutes = mins
                                        )
                                    )
                                },
                                onPublishToAllUsers = { title, subj, ch, qs ->
                                    vm.adminPublishStudioQuiz(title, subj, ch, qs)
                                },
                                onSaveToVaultFolder = { folderName, qs ->
                                    vm.saveStudioQuestionsToVaultFolder(folderName, qs)
                                },
                                onResumeStudioQuiz = { quiz, restart ->
                                    vm.resumeStudioQuiz(quiz, restart)
                                },
                                onEditStudioQuiz = { quiz ->
                                    vm.loadStudioQuizIntoEditor(quiz)
                                },
                                onDeleteStudioQuiz = { id ->
                                    vm.deleteStudioQuiz(id)
                                },
                                onOpenPublishedModule = { mod ->
                                    vm.openPublishedModule(mod)
                                },
                                onDeletePublishedModule = { modId ->
                                    vm.adminDeletePublishedModule(modId)
                                },
                                onPracticeVaultFolder = { folder ->
                                    vm.practiceVaultFolder(folder)
                                },
                                onRenameVaultFolder = { folderId, newName ->
                                    vm.renameVaultFolder(folderId, newName)
                                },
                                onDeleteVaultFolder = { folderId ->
                                    vm.deleteVaultFolder(folderId)
                                },
                                onShowMessage = { msg ->
                                    vm.showToast(msg)
                                }
                            )

                            SubScreen.AI_UPLOAD_STUDIO -> AiUploadModulesStudioScreen(
                                isAdmin = isAdminActive,
                                isWorking = uploadStudioWorking,
                                uploadedModules = uploadedModules,
                                customChapters = customChapters,
                                privateVaultRefs = privateVaultRefs,
                                onBack = { vm.navigateBackOneStep() },
                                onNavigateHome = { vm.navigateHome() },
                                onSaveOrUpdateModule = { existingId, fName, subj, ch, topic, pages, scans, extText, onSaved ->
                                    vm.saveOrUpdateUploadedModule(existingId, fName, subj, ch, topic, pages, scans, extText, onSaved)
                                },
                                onGenerateMcqs = { modId, fName, subj, ch, topic, pages, scans, extText, cnt, deepNcert, autoPub, previewFirst, bmp, bytes, mime, onUpdated ->
                                    vm.generateMcqsForUploadedModule(
                                        moduleId = modId,
                                        fileName = fName,
                                        subject = subj,
                                        chapter = ch,
                                        customTopic = topic,
                                        pageCount = pages,
                                        scanCount = scans,
                                        extractedText = extText,
                                        count = cnt,
                                        deepNcertExpansion = deepNcert,
                                        autoPublishToGlobalBank = autoPub,
                                        previewAndAttemptFirst = previewFirst,
                                        attachedImage = bmp,
                                        attachmentBytes = bytes,
                                        attachmentMimeType = mime,
                                        onModuleUpdated = onUpdated
                                    )
                                },
                                onGenerateHindiMaterial = { modId, mode, fName, subj, ch, topic, pages, scans, extText, deepNcert, bmp, bytes, mime, onGenerated ->
                                    vm.generateHindiMaterialForUploadedModule(
                                        moduleId = modId,
                                        mode = mode,
                                        fileName = fName,
                                        subject = subj,
                                        chapter = ch,
                                        customTopic = topic,
                                        pageCount = pages,
                                        scanCount = scans,
                                        extractedText = extText,
                                        deepNcertExpansion = deepNcert,
                                        attachedImage = bmp,
                                        attachmentBytes = bytes,
                                        attachmentMimeType = mime,
                                        onGenerated = onGenerated
                                    )
                                },
                                onRunCustomAiPolish = { secCat, subj, ch, top, pmt, raw, bmp, bytes, mime, cb ->
                                    vm.runCustomAiPolish(secCat, subj, ch, top, pmt, raw, bmp, bytes, mime, cb)
                                },
                                onToggleStarModule = { mod -> vm.toggleStarUploadedModule(mod) },
                                onDeleteModule = { modId -> vm.deleteUploadedModule(modId) },
                                onAttemptModuleQuestions = { title, subj, ch, qs ->
                                    vm.startQuizSession(
                                        title = "$title ($ch)",
                                        questions = qs,
                                        config = QuizSetupConfig(subject = subj, chapter = ch, count = qs.size, timerMinutes = qs.size.coerceIn(10, 180))
                                    )
                                },
                                onPublishModuleQuestionsToBank = { title, subj, ch, qs ->
                                    vm.adminPublishStudioQuiz(title, subj, ch, qs)
                                },
                                onSaveToPrivateVault = { src, refId, title, content, expl, tags ->
                                    vm.toggleOrSaveToPrivateVault(
                                        sourceType = src,
                                        sourceRefId = refId,
                                        title = title,
                                        content = content,
                                        explanation = expl,
                                        tags = tags
                                    )
                                }
                            )

                            SubScreen.TRAP_HUNTER -> TrapHunterLauncherScreen(
                                isLoadingAi = aiQuizLoading,
                                onStartTrapDrill = { subj, count ->
                                    val pool = NeetQuestionBank.questions.filter { q ->
                                        q.isTrapQuestion && (subj == null || q.subject == subj)
                                    }.ifEmpty {
                                        NeetQuestionBank.questions.filter { subj == null || it.subject == subj }
                                    }
                                    vm.startQuizSession(
                                        title = "${subj?.label ?: "All NEET"} Trap Hunter ($count Qs)",
                                        questions = pool.take(count),
                                        config = QuizSetupConfig(
                                            subject = subj,
                                            count = count,
                                            difficulty = QuizDifficulty.ULTRA,
                                            basis = QuestionBasis.NUMERICAL_TRAP
                                        )
                                    )
                                },
                                onGenerateAiTraps = { subj, count ->
                                    vm.generateFromQuizSetup(
                                        QuizSetupConfig(
                                            subject = subj,
                                            chapter = "NCERT Trap & Assertion-Reason",
                                            count = count,
                                            difficulty = QuizDifficulty.ULTRA,
                                            basis = QuestionBasis.NUMERICAL_TRAP,
                                            selectedPatterns = setOf("Assertion-Reason", "Incorrect Statement", "Except / Not True")
                                        ),
                                        startAttemptImmediately = true
                                    )
                                },
                                onOpenNcertDecoder = { vm.openSubScreen(SubScreen.NCERT_DECODER) },
                                onOpenMistakeNotebook = { vm.openSubScreen(SubScreen.MISTAKE_NOTEBOOK) }
                            )
                            }
                        }
                    }
                }

                if (subScreen != SubScreen.QUIZ_OMR &&
                    subScreen != SubScreen.SECRET_ROOM_DETAIL &&
                    (isAdminActive || (featureFlags.floatingDinuAiEnabled && !featureFlags.emergencyReadOnlyVaultMode))
                ) {
                    FloatingActionButton(
                        onClick = { showDinuAiSheet = true },
                        shape = CircleShape,
                        containerColor = VioletAi,
                        modifier = Modifier
                            .offset { IntOffset(clampedFabX.roundToInt(), clampedFabY.roundToInt()) }
                            .size(fabSizeDp)
                            .border(2.dp, Color.White.copy(alpha = 0.72f), CircleShape)
                            .pointerInput(maxWidthPx, maxHeightPx) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    fabOffsetX = (fabOffsetX + dragAmount.x).coerceIn(
                                        edgeMarginPx,
                                        (maxWidthPx - fabSizePx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
                                    )
                                    fabOffsetY = (fabOffsetY + dragAmount.y).coerceIn(
                                        edgeMarginPx,
                                        (maxHeightPx - fabSizePx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
                                    )
                                }
                            }
                            .testTag("floating_dinu_ai_button")
                    ) {
                        Box(contentAlignment = Alignment.BottomCenter, modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(id = R.drawable.img_dinu_ai_avatar),
                                contentDescription = "Ask DINU AI (Drag anywhere)",
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                            Text(
                                text = "AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier
                                    .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                AntiPiracyWatermarkOverlay(
                    enabled = prefs.watermarkEnabled,
                    username = profile?.username ?: "aspirant",
                    mobile = security?.mobileNumber ?: "NEET2027"
                )

                val cfg = appConfig
                val lockActive = vm.isAppLockedForCurrentUser(cfg, prefs)
                if (lockActive) {
                    AppLockGateOverlay(
                        lockMode = cfg?.lockMode ?: prefs.cachedLockMode,
                        announcement = cfg?.lockMessage?.ifBlank { cfg.announcement } ?: prefs.cachedLockAnnouncement,
                        lockHeadline = cfg?.lockHeadline ?: "DINU NEET 2027 • Access Lock",
                        lockEndEpochMillis = if (cfg?.scheduledLockEnabled == true) cfg.lockEndEpochMillis else 0L,
                        whatsappAdminNumber = cfg?.whatsappAdminNumber ?: "",
                        whatsappChannelUrl = cfg?.whatsappChannelUrl ?: "https://whatsapp.com/channel/",
                        onVerifyKey = { vm.unlockAppWithKey(it) }
                    )
                }
            }
        }

        if (showDinuAiSheet) {
            DinuAiBottomSheet(
                aiState = aiState,
                initialBitmap = sharedScreenBitmap,
                initialSummary = if (sharedScreenBitmap != null) "📺 Live Screen Share frame attached" else null,
                privateVaultRefs = privateVaultRefs,
                onSaveAiToPrivateVault = { qPrompt, answer, refId ->
                    vm.toggleOrSaveToPrivateVault(
                        sourceType = "DINU AI",
                        sourceRefId = refId,
                        title = qPrompt.take(80),
                        content = answer,
                        tags = "DINU AI, Doubt Solution"
                    )
                },
                onRequestScreenShare = { pendingScreenCaptureForAi = true },
                onClearInitialAttachment = { sharedScreenBitmap = null },
                onAskAi = { prompt, bmp, mode, bytes, mime, label ->
                    vm.askDinuAi(prompt, bmp, mode, bytes, mime, label)
                },
                onDismiss = {
                    sharedScreenBitmap = null
                    showDinuAiSheet = false
                }
            )
        }

        val moveItem = vaultMoveDialogItem
        if (moveItem != null) {
            MoveToVaultFolderDialog(
                folders = folders,
                currentFolderId = moveItem.folderId,
                itemTitle = moveItem.title,
                allowRemove = true,
                onSelectFolder = { targetFolderId ->
                    vm.movePrivateVaultItem(moveItem.id, targetFolderId)
                },
                onCreateSubFolder = { name, parentId ->
                    vm.createStudyFolder(name, parentId)
                },
                onRemoveFromVault = {
                    vm.deletePrivateVaultItem(moveItem)
                },
                onDismiss = { vm.dismissMoveVaultItemDialog() }
            )
        }

        if (reportingQuestion != null) {
            ReportQuestionSheet(
                question = reportingQuestion!!,
                onSubmitReport = { q, reason, note -> vm.submitQuestionReport(q, reason, note) },
                onSubmitSuggestion = { title, note -> vm.submitSuggestion(title, note) },
                onDismiss = { reportingQuestion = null }
            )
        }

        if (showDndDialog) {
            DndFocusDialog(
                remainingSeconds = dndSec,
                onStartTimer = { vm.startDndTimer(it) },
                onStopTimer = { vm.stopDndTimer() },
                onDismiss = { showDndDialog = false }
            )
        }

        if (showShieldDialog) {
            ShieldRulesDialog(
                currentTier = tier,
                protectorsLeft = profile?.shieldProtectorsLeft ?: tier.monthlyProtectors.toLong(),
                onDismiss = { showShieldDialog = false }
            )
        }

        if (showHiddenVaultDialog) {
            HiddenXyzVaultDialog(
                onOpenProVault = { vm.openSubScreen(SubScreen.PRO_VAULT) },
                onOpenStealthNcert = { vm.openSubScreen(SubScreen.STEALTH_NCERT) },
                onDismiss = { showHiddenVaultDialog = false }
            )
        }

        if (showProfileDialog) {
            ProfileAndSecurityDialog(
                profile = profile,
                security = security,
                prefs = prefs,
                whatsappAdminNumber = appConfig?.whatsappAdminNumber.orEmpty(),
                onToggleWatermark = { vm.setWatermark(it) },
                onUpdateCodes = { mob, s1, s2, ver, target ->
                    vm.updateCodesWithVerification(mob, s1, s2, ver, target)
                },
                onSendEmergencyTicket = { vm.sendToEmergencyBox(it) },
                onSignOut = {
                    showProfileDialog = false
                    scope.launch {
                        localPrefs.saveAuthSession(LocalAuthSession())
                    }
                },
                onDismiss = { showProfileDialog = false }
            )
        }

        if (showAdminPinDialog) {
            AdminPinDialog(
                onVerifyPin = { pin -> vm.unlockAdminWithPin(pin) },
                onDismiss = { showAdminPinDialog = false }
            )
        }

        if (showAlertsDialog) {
            TabbedNotificationsDialog(
                announcement = appConfig?.announcement ?: "NEET UG 2027 Rank Booster Active!",
                mistakeCount = mistakes.size,
                fsrsCount = fsrsCards.size,
                outboxCount = syncOutbox.size,
                onOpenFsrs = { vm.openSubScreen(SubScreen.FSRS_RECALL) },
                onOpenMistakes = { vm.openSubScreen(SubScreen.MISTAKE_NOTEBOOK) },
                onDismiss = { showAlertsDialog = false }
            )
        }

        if (showStreakDialog) {
            StreakCalendarBottomSheet(
                streakDays = profile?.streakDays ?: 1L,
                dailyMinutes = prefs.dailyStudyMinutes,
                dailyTarget = prefs.dailyTargetMinutes,
                freezesLeft = prefs.streakFreezesLeft,
                protectorsLeft = profile?.shieldProtectorsLeft ?: tier.monthlyProtectors.toLong(),
                tier = tier,
                onUseFreeze = { vm.activateStreakFreeze() },
                onDismiss = { showStreakDialog = false }
            )
        }

        if (showCommandSearch) {
            var qText by remember { mutableStateOf("") }
            val tools = remember {
                listOf(
                    "AI Quiz & Publishing Studio" to { vm.openSubScreen(SubScreen.AI_QUIZ_STUDIO) },
                    "Interactive 3D NEET Library" to { vm.openSubScreen(SubScreen.THREE_D_LIBRARY) },
                    "Live OMR (+4/-1)" to { vm.startQuizSession("Live OMR (+4/-1)", NeetQuestionBank.questions, true) },
                    "Quiz Setup (102 Chapters)" to { vm.selectTab(MainTab.PRACTICE) },
                    "Organic Chain-Builder" to { vm.openSubScreen(SubScreen.ORGANIC_LAB) },
                    "Snap-to-Clone" to { vm.openSubScreen(SubScreen.SNAP_TO_CLONE) },
                    "NCERT Decoder" to { vm.openSubScreen(SubScreen.NCERT_DECODER) },
                    "FSRS Active Recall" to { vm.openSubScreen(SubScreen.FSRS_RECALL) },
                    "Mistake Notebook" to { vm.openSubScreen(SubScreen.MISTAKE_NOTEBOOK) },
                    "Personal Study Vault" to { vm.openSubScreen(SubScreen.PRO_VAULT) },
                    "4D Analytics & Visual Lab" to { vm.openSubScreen(SubScreen.VISUAL_LAB) },
                    "Voice Revision Loop" to { vm.openSubScreen(SubScreen.VOICE_REVISION) }
                )
            }
            val matchedTools = tools.filter { qText.isBlank() || it.first.contains(qText, ignoreCase = true) }
            val matchedChapters = remember(qText) {
                NeetQuestionBank.all102Chapters
                    .filter { qText.isBlank() || it.contains(qText, ignoreCase = true) }
                    .take(12)
            }

            AlertDialog(
                onDismissRequest = { showCommandSearch = false },
                title = { Text("⌘K Quick Command & 102-Chapter Search") },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = qText,
                            onValueChange = { qText = it },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            label = { Text("Search 102 Chapters, Labs, OMR, AI...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (matchedTools.isNotEmpty()) {
                            Text("Tools & Labs", style = MaterialTheme.typography.labelSmall, color = EmeraldRank)
                            matchedTools.forEach { (label, action) ->
                                TextButton(onClick = { showCommandSearch = false; action() }) {
                                    Text(label)
                                }
                            }
                        }
                        if (matchedChapters.isNotEmpty()) {
                            Text("NEET 102 Chapters (Tap for 20-Q Drill)", style = MaterialTheme.typography.labelSmall, color = VioletAi)
                            matchedChapters.forEach { chapter ->
                                TextButton(onClick = {
                                    showCommandSearch = false
                                    vm.startConfiguredQuiz(QuizSetupConfig(chapter = chapter, count = 20))
                                }) {
                                    Text("📘 $chapter")
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showCommandSearch = false }) { Text("Close") } }
            )
        }

        if (showBackupDialog) {
            var importSummaryText by remember { mutableStateOf<String?>(null) }
            val exportBackupJsonLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri: Uri? ->
                if (uri != null) {
                    scope.launch {
                        runCatching {
                            val json = vm.buildFullBackupJson()
                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(json.toByteArray(Charsets.UTF_8))
                            }
                        }.onSuccess {
                            importSummaryText = "✅ Full v2 Backup JSON saved safely!"
                            vm.showToast("✅ Full JSON Backup Exported!")
                        }.onFailure { err ->
                            importSummaryText = "❌ Export error: ${err.localizedMessage}"
                        }
                    }
                }
            }
            val exportEnvLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("text/plain")
            ) { uri: Uri? ->
                if (uri != null) {
                    runCatching {
                        val env = vm.buildSafeEnvTemplate()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(env.toByteArray(Charsets.UTF_8))
                        }
                    }.onSuccess {
                        importSummaryText = "✅ Safe .env template exported (zero secrets exposed)."
                        vm.showToast("✅ .env Template Exported!")
                    }.onFailure { err ->
                        importSummaryText = "❌ .env export error: ${err.localizedMessage}"
                    }
                }
            }
            val importBackupLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                    }.onSuccess { rawText ->
                        vm.importBackupOrEnvContent(rawText) { result ->
                            result.onSuccess { summary ->
                                importSummaryText = "✅ ${summary.toSummaryMessage()}"
                            }.onFailure { err ->
                                importSummaryText = "❌ Import failed: ${err.localizedMessage}"
                            }
                        }
                    }.onFailure { err ->
                        importSummaryText = "❌ File read error: ${err.localizedMessage}"
                    }
                }
            }

            val backupPayload = buildString {
                append("DINU_NEET_2027_BACKUP\n")
                append("User: @${profile?.username ?: "aspirant"} (${tier.title})\n")
                append("Streak: ${profile?.streakDays ?: 1}d | Points: ${profile?.totalPoints ?: 0}\n")
                append("Folders: ${folders.size} | Vault Entries: ${privateVaultItems.size + vaultEntries.size}\n")
                append("Saved DINU AI Answers: ${savedAi.size}\n")
                append("Mistakes: ${mistakes.size} | FSRS Cards: ${fsrsCards.size}\n")
                append("Pending Offline Sync Queue: ${syncOutbox.size}")
            }
            AlertDialog(
                onDismissRequest = { showBackupDialog = false },
                title = { Text("💾 Study Data & Local-First Backup") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Export your full Room Vault, DINU AI answers, FSRS deck & settings as v2 JSON or restore/merge from a backup or .env file without duplicating existing items.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(backupPayload, style = MaterialTheme.typography.labelMedium)
                        if (importSummaryText != null) {
                            Surface(
                                color = EmeraldRank.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    importSummaryText!!,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldRank,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        Button(
                            onClick = { exportBackupJsonLauncher.launch("dinu_neet_backup_v2.json") },
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("backup_export_json_btn")
                        ) {
                            Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export Full Backup (.json)")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "text/*")) },
                                modifier = Modifier.weight(1f).height(46.dp).testTag("backup_import_merge_btn")
                            ) { Text("Import / Merge") }
                            OutlinedButton(
                                onClick = { exportEnvLauncher.launch("dinu.env") },
                                modifier = Modifier.weight(1f).height(46.dp).testTag("backup_export_env_btn")
                            ) { Text("Export .env") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(backupPayload))
                                    vm.showToast("Backup summary copied to clipboard!")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy")
                            }
                            Button(
                                onClick = {
                                    vm.triggerSyncPulse()
                                    showBackupDialog = false
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Sync Now") }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showBackupDialog = false }) { Text("Done") } }
            )
        }

        if (showUpdatesDialog) {
            AlertDialog(
                onDismissRequest = { showUpdatesDialog = false },
                title = { Text("📢 Latest Updates — NEET 2027 V2") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("• Live Notice: ${appConfig?.announcement ?: "NEET UG 2027 Rank Booster Active!"}", style = MaterialTheme.typography.bodySmall)
                        Text("• 102-Chapter Quiz Engine: Custom count, 7 Basis filters, Hindi/English toggle, and Strava Ghost Pace.", style = MaterialTheme.typography.bodySmall)
                        Text("• Post-Test Chess.com Review: Brilliant (!!), Best, Inaccuracy (?!), Mistake (?), Blunder (??).", style = MaterialTheme.typography.bodySmall)
                        Text("• Secret Rooms: 90s auto-purging Photo/Voice/Video with instant local phone backup.", style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = { TextButton(onClick = { showUpdatesDialog = false }) { Text("Got It") } }
            )
        }

        if (showAboutDialog) {
            AlertDialog(
                onDismissRequest = { showAboutDialog = false },
                title = { Text("ℹ️ About DINU SARAN — NEET 2027") },
                text = {
                    Text(
                        "Created by DINU SARAN for serious NEET UG 2027 aspirants.\n\n" +
                            "Built with Local-First Room Vault, FSRS Spaced Repetition, NCERT Trap Hunter, Live OMR (+4/-1), " +
                            "1v1 Arena Duels, Multimodal DINU AI, and Dual-Code Security.",
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                confirmButton = { TextButton(onClick = { showAboutDialog = false }) { Text("Close") } }
            )
        }

        if (showContactDialog) {
            AlertDialog(
                onDismissRequest = { showContactDialog = false },
                title = { Text("✉️ Contact & Feedback") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Share feature ideas, NCERT corrections, or join our official NEET 2027 WhatsApp Channel.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = {
                                showContactDialog = false
                                reportingQuestion = NeetQuestionBank.questions.first()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("💡 Open Suggestion / Report Box") }
                        OutlinedButton(
                            onClick = {
                                val chUrl = appConfig?.whatsappChannelUrl?.ifBlank { "https://whatsapp.com/channel/" }
                                    ?: "https://whatsapp.com/channel/"
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(chUrl)))
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("📢 Join DINU SARAN WhatsApp Channel") }
                    }
                },
                confirmButton = { TextButton(onClick = { showContactDialog = false }) { Text("Close") } }
            )
        }

        if (showDiagnosticDialog) {
            DiagnosticInspectorDialog(
                userId = userId,
                vaultCount = vaultEntries.size,
                fsrsCount = fsrsCards.size,
                mistakeCount = mistakes.size,
                outboxCount = syncOutbox.size,
                savedAiCount = savedAi.size,
                tapConfigSource = if (headerTapConfig.updatedBy == "default") "Default Engine" else "Synced (${headerTapConfig.updatedBy.take(10)})",
                onTriggerSync = { vm.triggerSyncPulse() },
                onDismiss = { showDiagnosticDialog = false }
            )
        }

        if (showBooster45mDialog) {
            Booster45MinDialog(
                boosterDone = prefs.dailyBooster45mDone,
                dailyMinutes = prefs.dailyStudyMinutes,
                dailyTarget = prefs.dailyTargetMinutes,
                onToggleBooster = { vm.toggleToday45MinBoosterChecklist() },
                onStartSprintQuiz = { vm.startCustomPaper(null, 20, "45-Min Booster Rapid Drill") },
                onDismiss = { showBooster45mDialog = false }
            )
        }

        val otaRelease = availableOtaUpdate
        if (otaRelease != null) {
            AlertDialog(
                onDismissRequest = { if (!otaRelease.isMandatory) vm.dismissOtaUpdate() },
                title = { Text("🚀 New App Update v${otaRelease.latestVersionName}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            otaRelease.releaseNotesHindi,
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (otaRelease.isMandatory) {
                            Text(
                                "यह एक Mandatory Security/Feature Update है।",
                                style = MaterialTheme.typography.labelSmall,
                                color = DinuCrimson
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (otaRelease.downloadUrl.isNotBlank()) {
                                vm.launchOtaDownload(context, otaRelease.downloadUrl)
                            } else {
                                vm.showToast("Update URL जल्द ही Admin द्वारा उपलब्ध होगा।")
                            }
                            if (!otaRelease.isMandatory) vm.dismissOtaUpdate()
                        }
                    ) { Text("Update Now") }
                },
                dismissButton = if (!otaRelease.isMandatory) {
                    {
                        TextButton(onClick = { vm.dismissOtaUpdate() }) { Text("Later") }
                    }
                } else null
            )
        }
    }
}

@Composable
private fun FeatureDisabledGate(
    title: String,
    message: String,
    onGoVault: () -> Unit,
    onGoHome: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, GoldShield.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = GoldShield, modifier = Modifier.size(40.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = GoldShield)
                Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onGoHome, modifier = Modifier.weight(1f).height(46.dp)) {
                        Text("Home")
                    }
                    Button(onClick = onGoVault, modifier = Modifier.weight(1f).height(46.dp)) {
                        Text("Personal Vault")
                    }
                }
            }
        }
    }
}
