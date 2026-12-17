package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

enum class MessageDeliveryStatus(val rank: Int, val symbol: String, val label: String) {
    FAILED(0, "⚠️", "Failed"),
    SENDING(1, "⏱", "Sending"),
    SENT(2, "✓", "Sent"),
    DELIVERED(3, "✓✓", "Delivered"),
    SEEN(4, "🔵✓✓", "Seen");

    companion object {
        fun fromString(raw: String?): MessageDeliveryStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SENT

        fun maxStatus(a: String?, b: String?): MessageDeliveryStatus {
            val s1 = fromString(a)
            val s2 = fromString(b)
            return if (s1.rank >= s2.rank) s1 else s2
        }
    }
}

enum class ModerationMode(val label: String) {
    ACTIVE("Active"),
    MUTE_24H("Mute 24h"),
    PERM_MUTE("Permanent Mute"),
    SHADOW_BAN("Shadow-Ban"),
    BANNED("Locked / Banned");

    companion object {
        fun fromString(raw: String?): ModerationMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class CrmFilterType(val label: String) {
    ALL("All"),
    ONLINE_NOW("Online Now"),
    MULTI_DEVICE("Multi-Device Alert"),
    INACTIVE_7D("Inactive 7d+"),
    TOP_RANKERS("Top Rankers (650+)"),
    MUTED_SHADOW("Muted / Shadow-Banned"),
    LOCKED_BANNED("Locked / Banned")
}

data class UnifiedStudentCrmItem(
    val userId: String,
    val fullName: String,
    val username: String,
    val email: String = "",
    val mobileNumber: String = "",
    val securityCode: String = "4829",
    val secretCode: String = "NEET27",
    val streakDays: Long = 1L,
    val streakFreezesLeft: Int = 2,
    val totalPoints: Long = 0L,
    val totalCorrect: Long = 0L,
    val totalWrong: Long = 0L,
    val shieldTier: String = ShieldTier.BRONZE.name,
    val presenceOnline: Boolean = false,
    val lastSeenAtMillis: Long = System.currentTimeMillis(),
    val activeDeviceCount: Int = 1,
    val primaryDeviceLabel: String = "Android Primary",
    val sessionVersion: Int = 1,
    val moderationMode: ModerationMode = ModerationMode.ACTIVE,
    val muteUntilMillis: Long = 0L,
    val totalMcqsSolved: Int = 0,
    val avgSpeedSec: Int = 38,
    val topWeakChapter: String = "Current Electricity",
    val registeredSource: String = "students",
    val registeredAtMillis: Long = System.currentTimeMillis()
) {
    val accuracyPct: Int
        get() {
            val total = totalCorrect + totalWrong
            return if (total <= 0L) 0 else ((totalCorrect * 100L) / total).toInt().coerceIn(0, 100)
        }

    val dormantBadge: String?
        get() {
            val days = ((System.currentTimeMillis() - lastSeenAtMillis) / 86_400_000L).toInt()
            return when {
                days >= 14 -> "Inactive 14d"
                days >= 7 -> "Inactive 7d"
                else -> null
            }
        }

    fun toJson(): JSONObject = JSONObject().apply {
        put("userId", userId)
        put("fullName", fullName)
        put("username", username)
        put("email", email)
        put("mobileNumber", mobileNumber)
        put("securityCode", securityCode)
        put("secretCode", secretCode)
        put("streakDays", streakDays)
        put("streakFreezesLeft", streakFreezesLeft)
        put("totalPoints", totalPoints)
        put("totalCorrect", totalCorrect)
        put("totalWrong", totalWrong)
        put("shieldTier", shieldTier)
        put("presenceOnline", presenceOnline)
        put("lastSeenAtMillis", lastSeenAtMillis)
        put("activeDeviceCount", activeDeviceCount)
        put("primaryDeviceLabel", primaryDeviceLabel)
        put("sessionVersion", sessionVersion)
        put("moderationMode", moderationMode.name)
        put("muteUntilMillis", muteUntilMillis)
        put("totalMcqsSolved", totalMcqsSolved)
        put("avgSpeedSec", avgSpeedSec)
        put("topWeakChapter", topWeakChapter)
        put("registeredSource", registeredSource)
        put("registeredAtMillis", registeredAtMillis)
    }

    companion object {
        fun fromJson(o: JSONObject): UnifiedStudentCrmItem = UnifiedStudentCrmItem(
            userId = o.optString("userId", ""),
            fullName = o.optString("fullName", "NEET Aspirant"),
            username = o.optString("username", "aspirant"),
            email = o.optString("email", ""),
            mobileNumber = o.optString("mobileNumber", ""),
            securityCode = o.optString("securityCode", "4829"),
            secretCode = o.optString("secretCode", "NEET27"),
            streakDays = o.optLong("streakDays", 1L),
            streakFreezesLeft = o.optInt("streakFreezesLeft", 2),
            totalPoints = o.optLong("totalPoints", 0L),
            totalCorrect = o.optLong("totalCorrect", 0L),
            totalWrong = o.optLong("totalWrong", 0L),
            shieldTier = o.optString("shieldTier", ShieldTier.BRONZE.name),
            presenceOnline = o.optBoolean("presenceOnline", false),
            lastSeenAtMillis = o.optLong("lastSeenAtMillis", System.currentTimeMillis()),
            activeDeviceCount = o.optInt("activeDeviceCount", 1),
            primaryDeviceLabel = o.optString("primaryDeviceLabel", "Android Primary"),
            sessionVersion = o.optInt("sessionVersion", 1),
            moderationMode = ModerationMode.fromString(o.optString("moderationMode")),
            muteUntilMillis = o.optLong("muteUntilMillis", 0L),
            totalMcqsSolved = o.optInt("totalMcqsSolved", 0),
            avgSpeedSec = o.optInt("avgSpeedSec", 38),
            topWeakChapter = o.optString("topWeakChapter", "Current Electricity"),
            registeredSource = o.optString("registeredSource", "students"),
            registeredAtMillis = o.optLong("registeredAtMillis", System.currentTimeMillis())
        )
    }
}

data class StudentPreviewSnapshot(
    val student: UnifiedStudentCrmItem,
    val appLockActiveForStudent: Boolean,
    val appLockReason: String,
    val communityAllowed: Boolean,
    val floatingAiEnabled: Boolean,
    val vaultAccessAllowed: Boolean,
    val modulesAccessAllowed: Boolean,
    val activeFeatureFlagsSummary: List<String>
)

data class AdminAuditLogEntry(
    val id: String,
    val adminLabel: String,
    val action: String,
    val targetUserId: String = "",
    val targetLabel: String = "",
    val details: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class SmartAccessKey(
    val id: String = "",
    val accessKey: String = "DINU@2027",
    val keyType: String = "UNLIMITED", // UNLIMITED, LIMITED_USE
    val usesRemaining: Int = 1,
    val maxUses: Int = 1,
    val expiresAtMillis: Long = 0L, // 0 = Never
    val createdBy: String = "Admin",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val isRevoked: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("accessKey", accessKey)
        put("keyType", keyType)
        put("usesRemaining", usesRemaining)
        put("maxUses", maxUses)
        put("expiresAtMillis", expiresAtMillis)
        put("createdBy", createdBy)
        put("createdAtMillis", createdAtMillis)
        put("isRevoked", isRevoked)
    }

    companion object {
        fun fromJson(o: JSONObject): SmartAccessKey = SmartAccessKey(
            id = o.optString("id"),
            accessKey = o.optString("accessKey"),
            keyType = o.optString("keyType", "UNLIMITED"),
            usesRemaining = o.optInt("usesRemaining", 1),
            maxUses = o.optInt("maxUses", 1),
            expiresAtMillis = o.optLong("expiresAtMillis", 0L),
            createdBy = o.optString("createdBy", "Admin"),
            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
            isRevoked = o.optBoolean("isRevoked", false)
        )

        fun encodeList(list: List<SmartAccessKey>): String =
            JSONArray().apply { list.forEach { put(it.toJson()) } }.toString()

        fun decodeList(raw: String?): List<SmartAccessKey> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { idx ->
                    arr.optJSONObject(idx)?.let { fromJson(it) }
                }
            }.getOrDefault(emptyList())
        }
    }
}

data class FeatureFlagsConfig(
    val floatingDinuAiEnabled: Boolean = true,
    val communityChatEnabled: Boolean = true,
    val communityMinCreditsRequired: Int = 35,
    val secretChatEnabled: Boolean = true,
    val threeDLabsEnabled: Boolean = true,
    val arenaEnabled: Boolean = true,
    val examLockdownEnabled: Boolean = false,
    val emergencyReadOnlyVaultMode: Boolean = false,
    val configVersion: Long = 1L
) {
    fun toJsonString(): String = JSONObject().apply {
        put("floatingDinuAiEnabled", floatingDinuAiEnabled)
        put("communityChatEnabled", communityChatEnabled)
        put("communityMinCreditsRequired", communityMinCreditsRequired)
        put("secretChatEnabled", secretChatEnabled)
        put("threeDLabsEnabled", threeDLabsEnabled)
        put("arenaEnabled", arenaEnabled)
        put("examLockdownEnabled", examLockdownEnabled)
        put("emergencyReadOnlyVaultMode", emergencyReadOnlyVaultMode)
        put("configVersion", configVersion)
    }.toString()

    companion object {
        fun fromJsonString(raw: String?): FeatureFlagsConfig {
            if (raw.isNullOrBlank()) return FeatureFlagsConfig()
            return runCatching {
                val o = JSONObject(raw)
                FeatureFlagsConfig(
                    floatingDinuAiEnabled = o.optBoolean("floatingDinuAiEnabled", true),
                    communityChatEnabled = o.optBoolean("communityChatEnabled", true),
                    communityMinCreditsRequired = o.optInt("communityMinCreditsRequired", 35),
                    secretChatEnabled = o.optBoolean("secretChatEnabled", true),
                    threeDLabsEnabled = o.optBoolean("threeDLabsEnabled", true),
                    arenaEnabled = o.optBoolean("arenaEnabled", true),
                    examLockdownEnabled = o.optBoolean("examLockdownEnabled", false),
                    emergencyReadOnlyVaultMode = o.optBoolean("emergencyReadOnlyVaultMode", false),
                    configVersion = o.optLong("configVersion", 1L)
                )
            }.getOrDefault(FeatureFlagsConfig())
        }
    }
}

enum class BannerPriority(val label: String) {
    INFO("Info Cyan"),
    EVENT("Event Purple"),
    URGENT("Urgent Alert Crimson");

    companion object {
        fun fromString(raw: String?): BannerPriority =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: INFO
    }
}

data class LiveBannerConfig(
    val showBanner: Boolean = false,
    val text: String = "",
    val priority: BannerPriority = BannerPriority.INFO
) {
    fun toJsonString(): String = JSONObject().apply {
        put("showBanner", showBanner)
        put("text", text)
        put("priority", priority.name)
    }.toString()

    companion object {
        fun fromJsonString(raw: String?): LiveBannerConfig {
            if (raw.isNullOrBlank()) return LiveBannerConfig()
            return runCatching {
                val o = JSONObject(raw)
                LiveBannerConfig(
                    showBanner = o.optBoolean("showBanner", false),
                    text = o.optString("text", ""),
                    priority = BannerPriority.fromString(o.optString("priority"))
                )
            }.getOrDefault(LiveBannerConfig())
        }
    }
}

data class AiRuntimeConfig(
    val geminiApiKey: String = "",
    val primaryModel: String = "gemini-2.5-flash",
    val fallbackModel: String = "gemini-2.5-flash-lite",
    val relayViaWorker: Boolean = true,
    val temperature: Double = 0.35,
    val updatedBy: String = "Admin",
    val updatedAtMillis: Long = 0L
) {
    fun toJsonString(): String = JSONObject().apply {
        put("geminiApiKey", geminiApiKey)
        put("primaryModel", primaryModel)
        put("fallbackModel", fallbackModel)
        put("relayViaWorker", relayViaWorker)
        put("temperature", temperature)
        put("updatedBy", updatedBy)
        put("updatedAtMillis", updatedAtMillis)
    }.toString()

    companion object {
        fun fromJsonString(raw: String?): AiRuntimeConfig {
            if (raw.isNullOrBlank()) return AiRuntimeConfig()
            return runCatching {
                val o = JSONObject(raw)
                AiRuntimeConfig(
                    geminiApiKey = o.optString("geminiApiKey", ""),
                    primaryModel = o.optString("primaryModel", "gemini-2.5-flash").ifBlank { "gemini-2.5-flash" },
                    fallbackModel = o.optString("fallbackModel", "gemini-2.5-flash-lite").ifBlank { "gemini-2.5-flash-lite" },
                    relayViaWorker = o.optBoolean("relayViaWorker", true),
                    temperature = o.optDouble("temperature", 0.35),
                    updatedBy = o.optString("updatedBy", "Admin"),
                    updatedAtMillis = o.optLong("updatedAtMillis", 0L)
                )
            }.getOrDefault(AiRuntimeConfig())
        }
    }
}

data class SecretChatInboxThread(
    val room: SecretRoom,
    val lastMessagePreview: String,
    val unreadCount: Int,
    val lastMessageAtMillis: Long,
    val partnerOnline: Boolean,
    val partnerLastSeenMillis: Long,
    val partnerTyping: Boolean
)

data class DailyTelemetryPoint(
    val dateKey: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val accuracyPct: Int,
    val studyMinutes: Int
)

data class SubjectAnalyticsStat(
    val subject: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val accuracyPct: Int
)

data class ConceptMasteryStat(
    val id: String,
    val subject: String,
    val chapter: String,
    val concept: String,
    val attempts: Int,
    val masteryPct: Int,
    val tierLabel: String // Weak, Developing, Strong
)

data class PracticeAnalyticsDashboard(
    val dailyTrend: List<DailyTelemetryPoint> = emptyList(),
    val subjectStats: List<SubjectAnalyticsStat> = emptyList(),
    val weakConcepts: List<ConceptMasteryStat> = emptyList(),
    val developingCount: Int = 0,
    val strongCount: Int = 0,
    val weakCount: Int = 0,
    val syllabusCompletionPct: Int = 0,
    val totalQuestionsSolved: Int = 0,
    val overallAccuracyPct: Int = 0,
    val currentStreakDays: Int = 1
)

data class BackupMergeSummary(
    val quizzesMerged: Int = 0,
    val mistakesMerged: Int = 0,
    val fsrsMerged: Int = 0,
    val foldersMerged: Int = 0,
    val vaultItemsMerged: Int = 0,
    val vaultEntriesMerged: Int = 0,
    val aiAnswersMerged: Int = 0,
    val uploadedModulesMerged: Int = 0,
    val telemetryMerged: Int = 0,
    val conceptMasteryMerged: Int = 0,
    val duplicatesSkipped: Int = 0,
    val envKeysUpdated: Int = 0
) {
    fun toSummaryMessage(): String = buildString {
        if (envKeysUpdated > 0) {
            append("✅ Imported .env Config ($envKeysUpdated settings updated).")
        } else {
            append("Merged: $quizzesMerged quizzes, $mistakesMerged mistakes, $fsrsMerged FSRS, $vaultItemsMerged vault items, $telemetryMerged daily logs ($duplicatesSkipped duplicates prevented)")
        }
    }
}
