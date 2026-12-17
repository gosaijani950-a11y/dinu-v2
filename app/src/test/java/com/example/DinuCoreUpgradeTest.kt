package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppPrefsState
import com.example.data.local.BackupMergeEngine
import com.example.data.local.DinuDatabase
import com.example.data.local.PrivateVaultItemEntity
import com.example.data.local.StudyFolderEntity
import com.example.data.local.UserPreferences
import com.example.data.model.AiRuntimeConfig
import com.example.data.model.BannerPriority
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.HeaderIconId
import com.example.data.model.HeaderIconTapBinding
import com.example.data.model.HeaderTapAction
import com.example.data.model.HeaderTapConfig
import com.example.data.model.LiveBannerConfig
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.ModerationMode
import com.example.data.model.NeetSubject
import com.example.data.model.SmartAccessKey
import com.example.data.model.SubAdminAccount
import com.example.data.model.UnifiedStudentCrmItem
import com.example.data.model.UserProfile
import com.example.data.remote.AppReleaseInfo
import com.example.data.remote.AutoUpdateEngine
import com.example.data.remote.CloudflareWorkerClient
import com.example.data.remote.DinuAiRepository
import com.example.data.remote.DinuFirestoreRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DinuCoreUpgradeTest {

    private lateinit var context: Context
    private lateinit var db: DinuDatabase
    private lateinit var prefs: UserPreferences

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, DinuDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = UserPreferences(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `normalizeWorkerUrl handles placeholders blanks and trailing slashes`() {
        assertEquals(
            "https://dinuv2.finu352.workers.dev",
            CloudflareWorkerClient.normalizeWorkerUrl(null)
        )
        assertEquals(
            "https://dinuv2.finu352.workers.dev",
            CloudflareWorkerClient.normalizeWorkerUrl("   ")
        )
        assertEquals(
            "https://dinuv2.finu352.workers.dev",
            CloudflareWorkerClient.normalizeWorkerUrl("https://your-subdomain.workers.dev/")
        )
        assertEquals(
            "https://dinuv2.finu352.workers.dev",
            CloudflareWorkerClient.normalizeWorkerUrl("https://dinuv2.finu352.workers.dev///")
        )
        assertEquals(
            "https://custom-edge.example.com",
            CloudflareWorkerClient.normalizeWorkerUrl(" https://custom-edge.example.com/ ")
        )
    }

    @Test
    fun `messageDeliveryStatus maxStatus is strictly monotonic`() {
        assertEquals(MessageDeliveryStatus.SEEN, MessageDeliveryStatus.maxStatus("SEEN", "SENT"))
        assertEquals(MessageDeliveryStatus.SEEN, MessageDeliveryStatus.maxStatus("SENT", "SEEN"))
        assertEquals(MessageDeliveryStatus.DELIVERED, MessageDeliveryStatus.maxStatus("DELIVERED", "SENDING"))
        assertEquals(MessageDeliveryStatus.SENT, MessageDeliveryStatus.maxStatus("SENDING", "SENT"))
        assertEquals(MessageDeliveryStatus.SENT, MessageDeliveryStatus.maxStatus("FAILED", "SENT"))
        assertEquals(MessageDeliveryStatus.SENDING, MessageDeliveryStatus.maxStatus("FAILED", "SENDING"))
    }

    @Test
    fun `aiRepository parses fenced JSON wrapper into MCQs with fallbacks`() {
        val fencedJson = """
            ```json
            {
              "questions": [
                {
                  "stem": "किरचॉफ का द्वितीय नियम किसके संरक्षण पर आधारित है?",
                  "options": ["आवेश", "ऊर्जा", "संवेग", "द्रव्यमान"],
                  "correctIndex": 1,
                  "ncertRef": "NCERT Class 12 Physics Ch 3",
                  "explanation": "KVL ऊर्जा संरक्षण पर आधारित है।"
                }
              ]
            }
            ```
        """.trimIndent()

        val parsed = DinuAiRepository.parseMcqsFromJsonText(
            rawText = fencedJson,
            defaultSubject = NeetSubject.PHYSICS,
            defaultChapter = "Current Electricity"
        )
        assertEquals(1, parsed.size)
        assertEquals(NeetSubject.PHYSICS, parsed.first().subject)
        assertEquals("Current Electricity", parsed.first().chapter)
        assertEquals(1, parsed.first().correctIndex)
        assertEquals(4, parsed.first().options.size)
    }

    @Test
    fun `unifiedCrmItem accuracy dormantBadge and json roundtrip work`() {
        val now = System.currentTimeMillis()
        val item = UnifiedStudentCrmItem(
            userId = "u_99",
            fullName = "Aarav Verma",
            username = "aarav27",
            mobileNumber = "9876543210",
            totalCorrect = 85L,
            totalWrong = 15L,
            lastSeenAtMillis = now - (15L * 86_400_000L),
            moderationMode = ModerationMode.SHADOW_BAN,
            activeDeviceCount = 3
        )
        assertEquals(85, item.accuracyPct)
        assertEquals("Inactive 14d", item.dormantBadge)

        val decoded = UnifiedStudentCrmItem.fromJson(item.toJson())
        assertEquals(item.userId, decoded.userId)
        assertEquals(ModerationMode.SHADOW_BAN, decoded.moderationMode)
        assertEquals(3, decoded.activeDeviceCount)

        val activeToday = item.copy(lastSeenAtMillis = now)
        assertNull(activeToday.dormantBadge)
    }

    @Test
    fun `featureFlags liveBanner smartKeys and aiRuntimeConfig roundtrip cleanly`() {
        val flags = FeatureFlagsConfig(
            floatingDinuAiEnabled = false,
            communityMinCreditsRequired = 15,
            examLockdownEnabled = true,
            configVersion = 7L
        )
        val parsedFlags = FeatureFlagsConfig.fromJsonString(flags.toJsonString())
        assertEquals(flags, parsedFlags)

        val banner = LiveBannerConfig(showBanner = true, text = "Live CBT at 2 PM", priority = BannerPriority.URGENT)
        assertEquals(banner, LiveBannerConfig.fromJsonString(banner.toJsonString()))

        val keys = listOf(
            SmartAccessKey(id = "k1", accessKey = "DINU27PRO", keyType = "LIMITED_USE", usesRemaining = 4, maxUses = 4),
            SmartAccessKey(id = "k2", accessKey = "ALLDAY99", keyType = "UNLIMITED", usesRemaining = 1000, maxUses = 1000)
        )
        val decodedKeys = SmartAccessKey.decodeList(SmartAccessKey.encodeList(keys))
        assertEquals(2, decodedKeys.size)
        assertEquals("DINU27PRO", decodedKeys[0].accessKey)

        val aiCfg = AiRuntimeConfig(geminiApiKey = "AIzaTestKey123", primaryModel = "gemini-2.5-pro", relayViaWorker = false)
        val decodedAi = AiRuntimeConfig.fromJsonString(aiCfg.toJsonString())
        assertEquals(aiCfg.geminiApiKey, decodedAi.geminiApiKey)
        assertEquals("gemini-2.5-pro", decodedAi.primaryModel)
        assertFalse(decodedAi.relayViaWorker)
    }

    @Test
    fun `backupMergeEngine exports v2 json and merges without duplicates`() = runTest {
        val dao = db.vaultDao()
        val now = System.currentTimeMillis()
        dao.insertFolderIfMissing(StudyFolderEntity(id = "f1", name = "Physics Formulas", colorHex = 0xFF06B6D4L, createdAtMillis = now))
        dao.upsertPrivateVaultItem(
            PrivateVaultItemEntity(
                id = "v1",
                folderId = "f1",
                sourceType = "DINU AI",
                sourceRefId = "ref_ohm",
                title = "Ohm Law Vector Form",
                content = "J = sigma E",
                createdAtMillis = now
            )
        )

        val json = BackupMergeEngine.exportBackupJson(AppPrefsState(), dao)
        assertTrue(json.contains("\"schemaVersion\": 2"))
        assertTrue(json.contains("Ohm Law Vector Form"))

        // Re-importing the exact same backup must skip duplicates instead of doubling rows
        val firstImport = BackupMergeEngine.importBackupOrEnv(json, prefs, dao, isAdmin = false)
        assertTrue(firstImport.isSuccess)
        val summary = firstImport.getOrThrow()
        assertTrue(summary.duplicatesSkipped >= 2)
        assertEquals(1, dao.getAllFoldersSnapshot().size)
        assertEquals(1, dao.getAllPrivateVaultItemsSnapshot().size)

        // Safe .env export must NEVER contain GEMINI_API_KEY value or SUPABASE_SERVICE_ROLE_KEY value
        val safeEnv = BackupMergeEngine.exportSafeEnvTemplate(
            AppPrefsState(aiRuntimeConfigJson = AiRuntimeConfig(geminiApiKey = "AIzaSecretAdminKey").toJsonString())
        )
        assertFalse(safeEnv.contains("AIzaSecretAdminKey"))
        assertTrue(safeEnv.contains("CLOUDFLARE_WORKER_URL=https://dinuv2.finu352.workers.dev"))

        // Non-admin .env import ignores GEMINI_API_KEY
        val envImport = """
            CLOUDFLARE_WORKER_URL=https://dinuv2.finu352.workers.dev/
            GEMINI_API_KEY=AIzaUnauthorizedStudentKey
        """.trimIndent()
        val envRes = BackupMergeEngine.importBackupOrEnv(envImport, prefs, dao, isAdmin = false)
        assertTrue(envRes.isSuccess)
        assertEquals("", prefs.prefsFlow.first().aiRuntimeConfig.geminiApiKey)
    }

    @Test
    fun `headerTapConfig serializes and restores custom tap bindings`() {
        val modified = HeaderTapConfig(updatedBy = "admin_pin")
            .withBinding(
                HeaderIconId.BRAND_DINU,
                HeaderIconTapBinding(
                    tap1 = HeaderTapAction.OPEN_3D_LIBRARY,
                    tap2 = HeaderTapAction.OPEN_ADMIN_LOGIN,
                    tap3 = HeaderTapAction.OPEN_HIDDEN_VAULT_1
                )
            )
        val parsed = HeaderTapConfig.fromJsonString(modified.toJsonString())
        assertEquals("admin_pin", parsed?.updatedBy)
        assertEquals(HeaderTapAction.OPEN_3D_LIBRARY, parsed?.bindingFor(HeaderIconId.BRAND_DINU)?.tap1)
        assertEquals(HeaderTapAction.OPEN_ADMIN_LOGIN, parsed?.bindingFor(HeaderIconId.BRAND_DINU)?.tap2)
        assertEquals(HeaderTapAction.OPEN_HIDDEN_VAULT_1, parsed?.bindingFor(HeaderIconId.BRAND_DINU)?.tap3)
    }

    @Test
    fun `repository supports emergency ticket resolve remote student lookup and key verification`() = runTest {
        val repo = DinuFirestoreRepository(context, "u_test_1")
        repo.ensureUserInitialized(
            uid = "u_test_1",
            displayName = "Priya Sharma",
            email = "priya@dinu.neet",
            mobile = "9123456789",
            securityCode = "4455",
            secretCode = "NEET720"
        )
        repo.adminSaveUnifiedStudent(
            updated = UnifiedStudentCrmItem(
                userId = "u_test_1",
                fullName = "Priya Sharma",
                username = "priya27",
                mobileNumber = "9123456789",
                securityCode = "4455",
                secretCode = "NEET720"
            )
        )

        val foundByMob = repo.findStudentRemote("9123456789")
        assertEquals("u_test_1", foundByMob?.userId)
        assertEquals("priya27", foundByMob?.username)

        repo.submitEmergencyTicket(
            profile = UserProfile(userId = "u_test_1", fullName = "Priya Sharma", username = "priya27"),
            mobileNumber = "9123456789",
            securityCodeSnapshot = "4455",
            secretCodeSnapshot = "NEET720"
        )
        val openTicket = repo.observeEmergencyTicketsForAdmin().first().first()
        assertEquals("OPEN", openTicket.status)
        repo.resolveEmergencyTicketForAdmin(openTicket.id)
        val resolvedTicket = repo.observeEmergencyTicketsForAdmin().first().first()
        assertEquals("RESOLVED", resolvedTicket.status)

        repo.adminSaveSubAdmin(
            SubAdminAccount(
                subAdminId = "sa_1",
                name = "Mentor Raj",
                handleOrEmail = "raj_mentor",
                accessKey = "RAJ@2027",
                resolveReports = true
            )
        )
        val (masterOk, masterSub) = repo.verifyAccessKeyOrSubAdminRemote("DINU@2027")
        assertTrue(masterOk)
        assertNull(masterSub)

        val (subOk, matchedSub) = repo.verifyAccessKeyOrSubAdminRemote("raj@2027")
        assertTrue(subOk)
        assertEquals("Mentor Raj", matchedSub?.name)

        val (badOk, _) = repo.verifyAccessKeyOrSubAdminRemote("WRONG123")
        assertFalse(badOk)
    }

    @Test
    fun `autoUpdateEngine returns null cleanly when blank url and aiRepository uses runtime config`() = runTest {
        val engine = AutoUpdateEngine("")
        assertNull(engine.checkForUpdates(1))

        val release = AppReleaseInfo(
            latestVersionCode = 2,
            latestVersionName = "2.1.0",
            isMandatory = false,
            downloadUrl = "https://dinuv2.finu352.workers.dev/download",
            releaseNotesHindi = "नया OTA अपडेट",
            contentManifestVersion = 3
        )
        assertEquals(2, release.latestVersionCode)

        val aiRepo = DinuAiRepository()
        aiRepo.updateRuntimeConfig(AiRuntimeConfig(geminiApiKey = "", relayViaWorker = false))
        val res = aiRepo.testAiConnection()
        assertTrue(res.isFailure)
        val errMsg = res.exceptionOrNull()?.message.orEmpty()
        assertTrue(errMsg.contains("Admin"))
    }
}
