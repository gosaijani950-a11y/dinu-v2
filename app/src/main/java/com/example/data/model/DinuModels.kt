package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

data class Timestamp(
    val seconds: Long = System.currentTimeMillis() / 1000L,
    val nanoseconds: Int = 0
) {
    companion object {
        fun now(): Timestamp = Timestamp()
    }
}

enum class ShieldTier(
    val title: String,
    val badgeLabel: String,
    val minAccuracyPct: Int,
    val minPoints: Int,
    val monthlyProtectors: Int,
    val ruleSummary: String
) {
    BRONZE("Bronze (Noob)", "Bronze", 0, 0, 2, "0–499 pts • 2 Shield Protectors/mo • Saves against 2-day inactivity or <45% accuracy"),
    SILVER("Silver", "Silver", 65, 500, 3, "65%+ Accuracy & 500+ pts • 3 Protectors/mo • Guards Sunday League bottom-5 drop"),
    GOLD("Gold", "Gold", 72, 1500, 4, "72%+ Accuracy & 1,500+ pts • 4 Protectors/mo • Absorbs negative marking spikes"),
    PLATINUM("Platinum", "Platinum", 78, 3500, 5, "78%+ Accuracy & 3,500+ pts • 5 Protectors/mo • 5-day streak & rank shield"),
    DIAMOND("Diamond", "Diamond", 84, 7000, 6, "84%+ Accuracy & 7,000+ pts • 6 Protectors/mo • Protects rank in 1v1 duels"),
    AIIMS_ELITE("AIIMS Delhi Elite", "AIIMS Elite", 90, 12000, 8, "90%+ Accuracy & 12,000+ pts • 8 Protectors/mo • Top-1% elite monthly shield");

    companion object {
        fun fromString(raw: String?): ShieldTier =
            entries.firstOrNull { it.name == raw } ?: BRONZE

        fun evaluateTier(points: Int, accuracyPct: Int): ShieldTier {
            return entries.reversed().firstOrNull {
                points >= it.minPoints && accuracyPct >= it.minAccuracyPct
            } ?: BRONZE
        }
    }
}

enum class NeetSubject(val label: String, val maxMarks: Int) {
    PHYSICS("Physics", 180),
    CHEMISTRY("Chemistry", 180),
    BOTANY("Botany", 180),
    ZOOLOGY("Zoology", 180)
}

enum class MasteryLevel(val level: Int, val label: String) {
    FOUNDATION(1, "L1 Foundation"),
    PYQ(2, "L2 NEET PYQs"),
    RANK_BOOSTER(3, "L3 Rank Booster"),
    TRAP_ALERT(4, "L4 720/720 Trap")
}

enum class ReportReason(val label: String) {
    WRONG_ANSWER("Wrong Answer"),
    TYPO_FORMULA("Typo / Formula / LaTeX Error"),
    OUT_OF_NCERT("Out of NCERT / Deleted Syllabus"),
    BLURRY_DIAGRAM("Unclear / Missing Diagram"),
    AMBIGUOUS_OPTIONS("Ambiguous / Multiple Correct Options"),
    WRONG_CITATION("Wrong NCERT Page / Line Reference"),
    BETTER_SHORTCUT("Better Shortcut / Bounty Tip")
}

enum class QuizSource(val label: String) {
    ALL("All Sources"),
    NCERT("NCERT Line"),
    PYQ("NEET PYQ"),
    BOOSTER("Rank Booster"),
    VAULT("Offline Vault")
}

enum class QuizDifficulty(val label: String) {
    EASY("Easy"),
    MED("Med"),
    HARD("Hard"),
    ADV("Adv"),
    ULTRA("Ultra"),
    MIX("Mix")
}

enum class QuestionBasis(val label: String) {
    ALL("All Basis"),
    NCERT_LINE("NCERT Line-by-Line"),
    CONCEPT("Concept Basis"),
    ASSERTION_REASON("Assertion-Reason"),
    STATEMENT_1_2("Statement I & II"),
    MULTI_STATEMENT("Multi-Statement"),
    NUMERICAL_TRAP("Numerical & Trap"),
    MATCH_FOLLOWING("Match the Following")
}

enum class StudioDifficultyTier(val label: String, val masteryLevel: MasteryLevel) {
    EASY("Easy", MasteryLevel.FOUNDATION),
    MEDIUM("Medium", MasteryLevel.PYQ),
    HARD("Hard", MasteryLevel.RANK_BOOSTER),
    ADVANCED("Advanced (Top-500)", MasteryLevel.RANK_BOOSTER),
    ULTRA("Ultra (AIR-1)", MasteryLevel.TRAP_ALERT),
    MIX("Mix", MasteryLevel.RANK_BOOSTER)
}

enum class QuizDeliveryMode(val label: String) {
    INSTANT("Instant"),
    EXAM("Exam")
}

enum class QuizDisplayLayout(val label: String) {
    SINGLE_Q("1-Q"),
    SCROLL("Scroll")
}

enum class QuizLanguage(val label: String) {
    HINDI("Hindi Only"),
    ENGLISH("Bilingual (Hindi + English)"),
    BILINGUAL("Bilingual")
}

enum class QuizSourceMode(val label: String) {
    BANK("Bank"),
    AI_GEN("AI Gen"),
    UPLOAD("Upload")
}

data class QuizSetupConfig(
    val subject: NeetSubject? = null,
    val chapter: String = "All 119 Chapters",
    val selectedChapters: List<String> = emptyList(),
    val source: QuizSource = QuizSource.ALL,
    val sourceMode: QuizSourceMode = QuizSourceMode.BANK,
    val count: Int = 20,
    val difficulty: QuizDifficulty = QuizDifficulty.MIX,
    val basis: QuestionBasis = QuestionBasis.ALL,
    val timerMinutes: Int = 30, // 0 = Off
    val deliveryMode: QuizDeliveryMode = QuizDeliveryMode.INSTANT,
    val displayLayout: QuizDisplayLayout = QuizDisplayLayout.SINGLE_Q,
    val neetPattern: Boolean = true,
    val negativeMarking: Boolean = true,
    val language: QuizLanguage = QuizLanguage.HINDI,
    val selectedPatterns: Set<String> = setOf("NCERT Line"),
    val showGhostPace: Boolean = true,
    val liveOmrBubbleGrid: Boolean = false,
    val shuffleOptions: Boolean = false
)

enum class MainTab { HOME, PRACTICE, ARENA, SECRET_CHAT }

enum class SubScreen {
    NONE,
    STUDY_LIBRARY,
    STUDY_VAULT,
    QUIZ_OMR,
    TRAP_HUNTER,
    FSRS_RECALL,
    MISTAKE_NOTEBOOK,
    NCERT_DECODER,
    ORGANIC_LAB,
    CONCEPT_WEB,
    VOICE_REVISION,
    SNAP_TO_CLONE,
    VIDEO_DOC_QUIZ,
    PRO_VAULT,
    VISUAL_LAB,
    THREE_D_LIBRARY,
    STEALTH_NCERT,
    SECRET_ROOM_DETAIL,
    ADMIN_COMMAND,
    AI_QUIZ_STUDIO,
    AI_UPLOAD_STUDIO
}

data class NeetQuestion(
    val id: String,
    val subject: NeetSubject,
    val chapter: String,
    val level: MasteryLevel,
    val stem: String,
    val options: List<String>,
    val correctIndex: Int,
    val ncertRef: String,
    val explanation: String,
    val shortcutTrick: String,
    val isTrapQuestion: Boolean = false,
    val trapHint: String = "",
    val basis: QuestionBasis = QuestionBasis.CONCEPT,
    val hindiStem: String = ""
)

data class StudyResourceItem(
    val id: String,
    val category: String, // NOTES, SHORT_NOTES, PYQS, MODULES, SPECIAL
    val subject: NeetSubject,
    val title: String,
    val ncertRef: String,
    val summary: String,
    val bulletPoints: List<String>,
    val youtubeUrl: String = ""
)

data class OrganicReactionNode(
    val id: String,
    val title: String,
    val startCompound: String,
    val reagentOptions: List<String>,
    val correctReagentIndex: Int,
    val productCompound: String,
    val mechanismNote: String
)

data class AdminUserRow(
    val profile: UserProfile,
    val mobileNumber: String = "",
    val securityCode: String = "4829",
    val secretCode: String = "NEET27"
)

// --- Interactive 3D NEET Library Models ---

enum class ThreeDSourceType(val label: String) {
    PROCEDURAL("Built-in Interactive 3D"),
    AI_GENERATED("AI Generated 3D"),
    GLB_OR_CODE("3D File (.glb) / Custom Code"),
    VIDEO_3D("3D Video Explainer"),
    EXTERNAL_LINK("External 3D Viewer Link")
}

data class ThreeDTopicFolder(
    val id: String,
    val subjectName: String,
    val chapterName: String,
    val topicName: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class ThreeDModelItem(
    val id: String,
    val folderId: String,
    val subjectName: String,
    val chapterName: String,
    val topicName: String,
    val title: String,
    val descriptionHindi: String,
    val ncertRef: String,
    val sourceType: ThreeDSourceType,
    val presetKey: String = "",
    val codeOrUrl: String = "",
    val hotspotLabelsHindi: List<String> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis()
)

// --- Cloud / Realtime Entities ---

data class UserProfile(
    val id: String = "",
    val userId: String = "",
    val username: String = "aspirant",
    val fullName: String = "NEET Aspirant",
    val shieldTier: String = ShieldTier.BRONZE.name,
    val shieldProtectorsLeft: Long = 2L,
    val streakDays: Long = 1L,
    val totalPoints: Long = 0L,
    val totalCorrect: Long = 0L,
    val totalWrong: Long = 0L,
    val squadId: String = "",
    val examTarget: String = "NEET_2027",
    val presenceOnline: Boolean = true,
    val createdAt: Timestamp? = Timestamp.now(),
    val updatedAt: Timestamp? = Timestamp.now()
) {
    val accuracyPct: Int
        get() {
            val total = totalCorrect + totalWrong
            return if (total <= 0) 0 else ((totalCorrect * 100L) / total).toInt()
        }
}

data class UserPrivateSecurity(
    val id: String = "",
    val userId: String = "",
    val email: String = "",
    val mobileNumber: String = "",
    val securityCode: String = "4829",
    val secretCode: String = "NEET27",
    val createdAt: Timestamp? = Timestamp.now(),
    val updatedAt: Timestamp? = Timestamp.now()
)

data class QuizActivityLog(
    val id: String = "",
    val userId: String = "",
    val username: String = "",
    val squadId: String = "",
    val squadName: String = "",
    val shieldTier: String = ShieldTier.BRONZE.name,
    val correctCount: Long = 0L,
    val wrongCount: Long = 0L,
    val scoreDelta: Long = 0L,
    val examTarget: String = "NEET_2027",
    val createdAt: Timestamp? = Timestamp.now()
)

data class Squad(
    val id: String = "",
    val name: String = "",
    val inviteCode: String = "",
    val leaderUid: String = "",
    val memberUids: List<String> = emptyList(),
    val totalScore: Long = 0L,
    val totalCorrect: Long = 0L,
    val totalAttempts: Long = 0L,
    val examTarget: String = "NEET_2027",
    val createdAt: Timestamp? = Timestamp.now(),
    val updatedAt: Timestamp? = Timestamp.now()
)

data class DuelMatch(
    val id: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val guestUid: String = "",
    val guestName: String = "",
    val participantUids: List<String> = emptyList(),
    val topic: String = "Full NEET Mix",
    val status: String = "WAITING",
    val hostScore: Long = 0L,
    val guestScore: Long = 0L,
    val winnerUid: String = "",
    val examTarget: String = "NEET_2027",
    val createdAt: Timestamp? = Timestamp.now(),
    val updatedAt: Timestamp? = Timestamp.now()
)

data class CommunityMessage(
    val id: String = "",
    val clientMessageId: String = "",
    val userId: String = "",
    val username: String = "",
    val shieldTier: String = ShieldTier.BRONZE.name,
    val text: String = "",
    val roomTag: String = "NEET_2027_GLOBAL",
    val aiGenerated: Boolean = false,
    val replyToId: String = "",
    val replyToUsername: String = "",
    val replyToPreview: String = "",
    val isPinned: Boolean = false,
    val mediaType: String = "", // "", PHOTO, VIDEO, PDF, VOICE
    val mediaId: String = "",
    val mediaSizeMb: Double = 0.0,
    val mediaPurgeAtMillis: Long = 0L, // Compulsory 90s server purge for all media
    val expiresAtMillis: Long = 0L, // Admin Global or User Personal self-destruct
    val likedByUids: List<String> = emptyList(),
    val reportedByUids: List<String> = emptyList(),
    val deliveryStatus: String = "SENT", // SENDING, SENT, DELIVERED, SEEN, FAILED
    val createdAt: Timestamp? = Timestamp.now()
)

data class CommunitySettings(
    val id: String = "global",
    val isLocked: Boolean = false,
    val globalSelfDestructEnabled: Boolean = false,
    val globalSelfDestructSeconds: Long = 30L,
    val slowModeSeconds: Int = 0,
    val blockedCommunityUids: List<String> = emptyList(),
    val updatedBy: String = "",
    val updatedAt: Timestamp? = Timestamp.now()
)

data class SecretRoom(
    val id: String = "",
    val roomCode: String = "",
    val title: String = "",
    val creatorUid: String = "",
    val memberUids: List<String> = emptyList(),
    val roomMode: String = "SECRET_CHAT",
    val typingUid: String = "",
    val typingUpdatedAtMillis: Long = 0L,
    val partnerOnline: Boolean = false,
    val partnerLastSeenMillis: Long = 0L,
    val pomodoroEndsAtMillis: Long = 0L,
    val createdAt: Timestamp? = Timestamp.now(),
    val updatedAt: Timestamp? = Timestamp.now()
)

data class SecretMessage(
    val id: String = "",
    val clientMessageId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val memberUids: List<String> = emptyList(),
    val text: String = "",
    val replyPreview: String = "",
    val commandTag: String = "",
    val mediaType: String = "", // "", PHOTO, VOICE, VIDEO
    val mediaId: String = "",
    val mediaExpiresAtMillis: Long = 0L,
    val ttlSeconds: Long = 90L,
    val expiresAtMillis: Long = 0L,
    val deliveredToUids: List<String> = emptyList(),
    val seenByUids: List<String> = emptyList(),
    val deliveryStatus: String = "SENT",
    val createdAt: Timestamp? = Timestamp.now()
)

data class QuestionReport(
    val id: String = "",
    val userId: String = "",
    val username: String = "",
    val questionId: String = "",
    val questionPreview: String = "",
    val reason: String = "",
    val note: String = "",
    val status: String = "OPEN",
    val examTarget: String = "NEET_2027",
    val createdAt: Timestamp? = Timestamp.now(),
    val updatedAt: Timestamp? = Timestamp.now()
)

data class EmergencyTicket(
    val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val username: String = "",
    val mobileNumber: String = "",
    val streakDays: Long = 0L,
    val shieldTier: String = ShieldTier.BRONZE.name,
    val securityCode: String = "",
    val secretCode: String = "",
    val status: String = "OPEN",
    val createdAt: Timestamp? = Timestamp.now()
)

data class AppConfig(
    val id: String = "global",
    val lockMode: String = "NONE",
    val activeAccessKey: String = "DINU@2027",
    val keyType: String = "UNLIMITED",
    val usesRemaining: Long = 100L,
    val keyExpiresAtMillis: Long = 0L,
    val announcement: String = "NEET UG 2027 Rank Booster Mode Active!",
    val scheduledLockEnabled: Boolean = false,
    val lockStartEpochMillis: Long = 0L,
    val lockEndEpochMillis: Long = 0L,
    val lockHeadline: String = "DINU NEET 2027 • Access Lock",
    val lockMessage: String = "Admin has activated Smart Access Key lock. Enter your 5–11 char key to unlock.",
    val whatsappAdminNumber: String = "",
    val whatsappChannelUrl: String = "https://whatsapp.com/channel/",
    val configVersion: Long = 1L,
    val updatedBy: String = "",
    val updatedAt: Timestamp? = Timestamp.now()
)

// --- Admin-Editable Header 1/2/3-Tap Action Engine ---

enum class HeaderIconId(val label: String, val badge: String) {
    LOGO("App Logo", "AL"),
    BRAND_DINU("App Name", "DINU"),
    ONLINE_COUNTER("Live Online", "🟢"),
    STREAK("Streak Fire", "🔥"),
    SHIELD_XP("Shield & XP Cluster", "🛡️⚡"),
    FONT_ZOOM("Font Zoom", "A±"),
    THEME("Theme Toggle", "🌗"),
    NOTIFICATIONS("Notifications", "🔔"),
    PROFILE("Profile & Security", "👤"),
    MENU("Master Menu", "☰");

    companion object {
        fun fromString(raw: String?): HeaderIconId? = entries.firstOrNull { it.name == raw }
    }
}

enum class HeaderTapAction(val label: String) {
    NONE("No Action"),
    OPEN_3D_LIBRARY("Open Interactive 3D NEET Library"),
    SYNC_REFRESH("Sync & Refresh Cloud/Edge"),
    NAVIGATE_HOME("Jump to Home"),
    TOGGLE_THEME("Switch Dark ↔ Crisp Light"),
    TOGGLE_ZOOM_PANEL("Toggle Zoom & Warm Reader"),
    RESET_ZOOM_100("Reset Font Zoom to 100%"),
    OPEN_STREAK_CALENDAR("Open Streak Calendar & Freeze"),
    TOGGLE_BOOSTER_45M("Toggle 45-Min Daily Booster"),
    TOGGLE_SHIELD_XP_INLINE("Expand/Collapse Shield & XP Inline"),
    OPEN_SHIELD_RULES("Open Shield Tiers & Protectors"),
    OPEN_ALERTS("Open Notifications Center"),
    OPEN_PROFILE("Open Profile & Dual-Code Security"),
    OPEN_DRAWER("Open Master Navigation Drawer"),
    OPEN_ADMIN_LOGIN("Open Admin Command / PIN Login"),
    OPEN_COMMAND_SEARCH("Open ⌘K Quick Command Search"),
    OPEN_HIDDEN_VAULT_1("Hidden Vault Hook #1"),
    OPEN_HIDDEN_VAULT_2("Hidden Vault Hook #2"),
    OPEN_HIDDEN_XYZ_VAULT("Open Hidden XYZ Vault"),
    OPEN_DIAGNOSTIC_INSPECTOR("Open Diagnostic & Cache Inspector"),
    OPEN_ARENA("Open Arena Leaderboards & Duels"),
    OPEN_QUIZ_SETUP("Open 102-Chapter Quiz Setup"),
    OPEN_MISTAKE_NOTEBOOK("Open Mistake Notebook"),
    OPEN_BACKUP_DIALOG("Open Study Data & Backup"),
    TRIGGER_STEALTH_NCERT("Stealth NCERT Reader Mode");

    companion object {
        fun fromString(raw: String?): HeaderTapAction =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

data class HeaderIconTapBinding(
    val tap1: HeaderTapAction,
    val tap2: HeaderTapAction,
    val tap3: HeaderTapAction
)

data class HeaderTapConfig(
    val bindings: Map<HeaderIconId, HeaderIconTapBinding> = defaultBindings(),
    val updatedBy: String = "default"
) {
    fun bindingFor(icon: HeaderIconId): HeaderIconTapBinding =
        bindings[icon] ?: defaultBindings().getValue(icon)

    fun withBinding(icon: HeaderIconId, binding: HeaderIconTapBinding): HeaderTapConfig =
        copy(bindings = bindings + (icon to binding))

    fun toFirestoreBindingsMap(): Map<String, Map<String, String>> =
        HeaderIconId.entries.associate { icon ->
            val b = bindingFor(icon)
            icon.name to mapOf(
                "tap1" to b.tap1.name,
                "tap2" to b.tap2.name,
                "tap3" to b.tap3.name
            )
        }

    fun toJsonString(): String {
        val root = JSONObject()
        val bObj = JSONObject()
        HeaderIconId.entries.forEach { icon ->
            val b = bindingFor(icon)
            val entry = JSONObject().apply {
                put("tap1", b.tap1.name)
                put("tap2", b.tap2.name)
                put("tap3", b.tap3.name)
            }
            bObj.put(icon.name, entry)
        }
        root.put("bindings", bObj)
        root.put("updatedBy", updatedBy)
        return root.toString()
    }

    companion object {
        fun defaultBindings(): Map<HeaderIconId, HeaderIconTapBinding> = mapOf(
            HeaderIconId.LOGO to HeaderIconTapBinding(
                tap1 = HeaderTapAction.OPEN_3D_LIBRARY,
                tap2 = HeaderTapAction.SYNC_REFRESH,
                tap3 = HeaderTapAction.OPEN_DIAGNOSTIC_INSPECTOR
            ),
            HeaderIconId.BRAND_DINU to HeaderIconTapBinding(
                tap1 = HeaderTapAction.NAVIGATE_HOME,
                tap2 = HeaderTapAction.OPEN_HIDDEN_VAULT_2,
                tap3 = HeaderTapAction.OPEN_ADMIN_LOGIN
            ),
            HeaderIconId.ONLINE_COUNTER to HeaderIconTapBinding(
                tap1 = HeaderTapAction.OPEN_ARENA,
                tap2 = HeaderTapAction.SYNC_REFRESH,
                tap3 = HeaderTapAction.NONE
            ),
            HeaderIconId.STREAK to HeaderIconTapBinding(
                tap1 = HeaderTapAction.OPEN_STREAK_CALENDAR,
                tap2 = HeaderTapAction.TOGGLE_BOOSTER_45M,
                tap3 = HeaderTapAction.NONE
            ),
            HeaderIconId.SHIELD_XP to HeaderIconTapBinding(
                tap1 = HeaderTapAction.TOGGLE_SHIELD_XP_INLINE,
                tap2 = HeaderTapAction.OPEN_SHIELD_RULES,
                tap3 = HeaderTapAction.NONE
            ),
            HeaderIconId.FONT_ZOOM to HeaderIconTapBinding(
                tap1 = HeaderTapAction.TOGGLE_ZOOM_PANEL,
                tap2 = HeaderTapAction.RESET_ZOOM_100,
                tap3 = HeaderTapAction.NONE
            ),
            HeaderIconId.THEME to HeaderIconTapBinding(
                tap1 = HeaderTapAction.TOGGLE_THEME,
                tap2 = HeaderTapAction.OPEN_HIDDEN_XYZ_VAULT,
                tap3 = HeaderTapAction.NONE
            ),
            HeaderIconId.NOTIFICATIONS to HeaderIconTapBinding(
                tap1 = HeaderTapAction.OPEN_ALERTS,
                tap2 = HeaderTapAction.OPEN_MISTAKE_NOTEBOOK,
                tap3 = HeaderTapAction.NONE
            ),
            HeaderIconId.PROFILE to HeaderIconTapBinding(
                tap1 = HeaderTapAction.OPEN_PROFILE,
                tap2 = HeaderTapAction.OPEN_BACKUP_DIALOG,
                tap3 = HeaderTapAction.NONE
            ),
            HeaderIconId.MENU to HeaderIconTapBinding(
                tap1 = HeaderTapAction.OPEN_DRAWER,
                tap2 = HeaderTapAction.TRIGGER_STEALTH_NCERT,
                tap3 = HeaderTapAction.NONE
            )
        )

        fun fromFirestoreMap(rawMap: Map<*, *>?, updatedBy: String = ""): HeaderTapConfig {
            val base = defaultBindings().toMutableMap()
            rawMap?.forEach { (k, v) ->
                val icon = HeaderIconId.fromString(k as? String) ?: return@forEach
                val entry = v as? Map<*, *> ?: return@forEach
                val fallback = base.getValue(icon)
                base[icon] = HeaderIconTapBinding(
                    tap1 = (entry["tap1"] as? String)?.let { HeaderTapAction.fromString(it) } ?: fallback.tap1,
                    tap2 = (entry["tap2"] as? String)?.let { HeaderTapAction.fromString(it) } ?: fallback.tap2,
                    tap3 = (entry["tap3"] as? String)?.let { HeaderTapAction.fromString(it) } ?: fallback.tap3
                )
            }
            return HeaderTapConfig(bindings = base, updatedBy = updatedBy)
        }

        fun fromJsonString(rawJson: String?): HeaderTapConfig? {
            if (rawJson.isNullOrBlank()) return null
            return runCatching {
                val root = JSONObject(rawJson)
                val bObj = root.optJSONObject("bindings") ?: return null
                val base = defaultBindings().toMutableMap()
                HeaderIconId.entries.forEach { icon ->
                    val entry = bObj.optJSONObject(icon.name) ?: return@forEach
                    val fallback = base.getValue(icon)
                    base[icon] = HeaderIconTapBinding(
                        tap1 = if (entry.has("tap1")) HeaderTapAction.fromString(entry.optString("tap1")) else fallback.tap1,
                        tap2 = if (entry.has("tap2")) HeaderTapAction.fromString(entry.optString("tap2")) else fallback.tap2,
                        tap3 = if (entry.has("tap3")) HeaderTapAction.fromString(entry.optString("tap3")) else fallback.tap3
                    )
                }
                HeaderTapConfig(
                    bindings = base,
                    updatedBy = root.optString("updatedBy", "local")
                )
            }.getOrNull()
        }
    }
}

data class StudioGenerationRequest(
    val title: String,
    val subject: NeetSubject? = null,
    val chapter: String = "All 119 Chapters",
    val questionCount: Int = 15,
    val timerMinutes: Int = 20,
    val difficultyTier: StudioDifficultyTier = StudioDifficultyTier.ULTRA,
    val basis: QuestionBasis = QuestionBasis.ALL,
    val specialFocus: String = "",
    val youtubeUrl: String = "",
    val sourceExtractText: String = ""
)

data class PublishedQuizModule(
    val id: String = "",
    val moduleId: String = "",
    val title: String = "",
    val subject: String = "ALL",
    val chapter: String = "All 102 Chapters",
    val versionNumber: Long = 1L,
    val questionCount: Long = 0L,
    val questionsJson: String = "[]",
    val publishedBy: String = "",
    val examTarget: String = "NEET_2027",
    val createdAt: Timestamp? = Timestamp.now(),
    val updatedAt: Timestamp? = Timestamp.now()
)

data class SubAdminAccount(
    val id: String = "",
    val subAdminId: String = "",
    val name: String = "",
    val handleOrEmail: String = "",
    val accessKey: String = "",
    val resolveReports: Boolean = true,
    val publishContent: Boolean = true,
    val editUserCodes: Boolean = false,
    val manageAppLock: Boolean = false,
    val manageEmergencyBox: Boolean = false,
    val manageSquads: Boolean = true,
    val createdBy: String = "",
    val createdAt: Timestamp? = Timestamp.now(),
    val updatedAt: Timestamp? = Timestamp.now()
)

object NeetQuestionJsonCodec {
    fun encode(questions: List<NeetQuestion>): String {
        val arr = JSONArray()
        questions.forEach { q ->
            val obj = JSONObject().apply {
                put("id", q.id)
                put("subject", q.subject.name)
                put("chapter", q.chapter)
                put("level", q.level.name)
                put("stem", q.stem)
                put("options", JSONArray(q.options.take(4)))
                put("correctIndex", q.correctIndex)
                put("ncertRef", q.ncertRef)
                put("explanation", q.explanation)
                put("shortcutTrick", q.shortcutTrick)
                put("isTrapQuestion", q.isTrapQuestion)
                put("trapHint", q.trapHint)
                put("basis", q.basis.name)
                put("hindiStem", q.hindiStem)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decode(rawJson: String?): List<NeetQuestion> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val optsArr = obj.optJSONArray("options")
                val opts = if (optsArr != null && optsArr.length() >= 4) {
                    (0 until 4).map { idx -> optsArr.optString(idx, "विकल्प ${idx + 1}") }
                } else {
                    listOf("विकल्प A", "विकल्प B", "विकल्प C", "विकल्प D")
                }
                NeetQuestion(
                    id = obj.optString("id", "q_${i + 1}"),
                    subject = NeetSubject.entries.firstOrNull { it.name == obj.optString("subject") } ?: NeetSubject.BOTANY,
                    chapter = obj.optString("chapter", "All 102 Chapters"),
                    level = MasteryLevel.entries.firstOrNull { it.name == obj.optString("level") } ?: MasteryLevel.RANK_BOOSTER,
                    stem = obj.optString("stem", ""),
                    options = opts,
                    correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, 3),
                    ncertRef = obj.optString("ncertRef", "NCERT संदर्भ"),
                    explanation = obj.optString("explanation", ""),
                    shortcutTrick = obj.optString("shortcutTrick", ""),
                    isTrapQuestion = obj.optBoolean("isTrapQuestion", false),
                    trapHint = obj.optString("trapHint", ""),
                    basis = QuestionBasis.entries.firstOrNull { it.name == obj.optString("basis") } ?: QuestionBasis.CONCEPT,
                    hindiStem = obj.optString("hindiStem", obj.optString("stem", ""))
                )
            }
        }.getOrDefault(emptyList())
    }
}
