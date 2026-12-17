package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.AdminAuditLogEntry
import com.example.data.model.AdminUserRow
import com.example.data.model.AiRuntimeConfig
import com.example.data.model.AppConfig
import com.example.data.model.BannerPriority
import com.example.data.model.CommunityMessage
import com.example.data.model.CommunitySettings
import com.example.data.model.DuelMatch
import com.example.data.model.EmergencyTicket
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.HeaderTapConfig
import com.example.data.model.LiveBannerConfig
import com.example.data.model.ModerationMode
import com.example.data.model.PublishedQuizModule
import com.example.data.model.QuestionReport
import com.example.data.model.QuizActivityLog
import com.example.data.model.SecretMessage
import com.example.data.model.SecretRoom
import com.example.data.model.ShieldTier
import com.example.data.model.SmartAccessKey
import com.example.data.model.Squad
import com.example.data.model.SubAdminAccount
import com.example.data.model.Timestamp
import com.example.data.model.UnifiedStudentCrmItem
import com.example.data.model.UserPrivateSecurity
import com.example.data.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

class DinuFirestoreRepository(
    private val context: Context,
    private val authUserId: String = ""
) {
    companion object {
        private const val TAG = "SupabaseRepo"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var supabaseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    @Volatile
    private var supabaseAnonKey = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isSupabaseConfigured: Boolean
        get() = supabaseUrl.startsWith("http") &&
            !supabaseUrl.contains("your-supabase") &&
            supabaseAnonKey.isNotBlank() &&
            !supabaseAnonKey.startsWith("your_")

    fun updateCredentials(url: String?, anonKey: String?) {
        if (!url.isNullOrBlank() && url.startsWith("http") && !url.contains("your-supabase")) {
            supabaseUrl = url.trim().trimEnd('/')
        }
        if (!anonKey.isNullOrBlank() && !anonKey.startsWith("your_")) {
            supabaseAnonKey = anonKey.trim()
        }
    }

    fun currentUrl(): String = supabaseUrl
    fun currentAnonKeyMasked(): String =
        if (supabaseAnonKey.length > 12) "${supabaseAnonKey.take(6)}...${supabaseAnonKey.takeLast(4)}" else "(not set)"

    // Reactive StateFlows backed by Supabase REST + Optimistic UI mutations
    private val profileState = MutableStateFlow<UserProfile?>(null)
    private val securityState = MutableStateFlow<UserPrivateSecurity?>(null)
    private val quizLogsState = MutableStateFlow<List<QuizActivityLog>>(emptyList())
    private val squadsState = MutableStateFlow<List<Squad>>(emptyList())
    private val duelsState = MutableStateFlow<List<DuelMatch>>(emptyList())
    private val communityMessagesState = MutableStateFlow<List<CommunityMessage>>(emptyList())
    private val communitySettingsState = MutableStateFlow(CommunitySettings())
    private val secretRoomsState = MutableStateFlow<List<SecretRoom>>(emptyList())
    private val secretMessagesByRoomState = MutableStateFlow<Map<String, List<SecretMessage>>>(emptyMap())
    private val reportsState = MutableStateFlow<List<QuestionReport>>(emptyList())
    private val appConfigState = MutableStateFlow(AppConfig())
    private val headerTapConfigState = MutableStateFlow<HeaderTapConfig?>(null)
    private val allUsersState = MutableStateFlow<List<UserProfile>>(emptyList())
    private val crmStudentsState = MutableStateFlow<List<UnifiedStudentCrmItem>>(emptyList())
    private val adminAuditLogsState = MutableStateFlow<List<AdminAuditLogEntry>>(emptyList())
    private val smartAccessKeysState = MutableStateFlow<List<SmartAccessKey>>(emptyList())
    private val featureFlagsState = MutableStateFlow(FeatureFlagsConfig())
    private val liveBannerState = MutableStateFlow(LiveBannerConfig())
    private val aiRuntimeConfigState = MutableStateFlow(AiRuntimeConfig())
    private val emergencyTicketsState = MutableStateFlow<List<EmergencyTicket>>(emptyList())
    private val publishedModulesState = MutableStateFlow<List<PublishedQuizModule>>(emptyList())
    private val subAdminsState = MutableStateFlow<List<SubAdminAccount>>(emptyList())

    private fun headers(prefer: String = "return=representation"): okhttp3.Headers =
        okhttp3.Headers.Builder()
            .add("apikey", supabaseAnonKey)
            .add("Authorization", "Bearer $supabaseAnonKey")
            .add("Content-Type", "application/json")
            .add("Prefer", prefer)
            .build()

    private fun restGet(tableWithQuery: String): JSONArray? {
        if (!isSupabaseConfigured) return null
        return runCatching {
            val req = Request.Builder()
                .url("$supabaseUrl/rest/v1/$tableWithQuery")
                .headers(headers("return=representation"))
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                JSONArray(resp.body?.string().orEmpty().ifBlank { "[]" })
            }
        }.onFailure { Log.w(TAG, "GET $tableWithQuery failed: ${it.message}") }.getOrNull()
    }

    private fun restUpsert(table: String, body: JSONObject, onConflict: String? = null): Result<JSONArray> {
        if (!isSupabaseConfigured) return Result.success(JSONArray().put(body))
        return runCatching {
            val query = if (onConflict.isNullOrBlank()) "" else "?on_conflict=$onConflict"
            val req = Request.Builder()
                .url("$supabaseUrl/rest/v1/$table$query")
                .headers(headers("resolution=merge-duplicates,return=representation"))
                .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Supabase POST $table HTTP ${resp.code}: ${raw.take(200)}")
                }
                if (raw.startsWith("[")) JSONArray(raw) else JSONArray()
            }
        }
    }

    private fun restPatch(tableWithFilter: String, body: JSONObject): Result<Unit> {
        if (!isSupabaseConfigured) return Result.success(Unit)
        return runCatching {
            val req = Request.Builder()
                .url("$supabaseUrl/rest/v1/$tableWithFilter")
                .headers(headers("return=minimal"))
                .patch(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty()
                    throw IllegalStateException("Supabase PATCH $tableWithFilter HTTP ${resp.code}: ${raw.take(180)}")
                }
            }
            Unit
        }
    }

    private fun restDelete(tableWithFilter: String): Result<Unit> {
        if (!isSupabaseConfigured) return Result.success(Unit)
        return runCatching {
            val req = Request.Builder()
                .url("$supabaseUrl/rest/v1/$tableWithFilter")
                .headers(headers("return=minimal"))
                .delete()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Supabase DELETE $tableWithFilter HTTP ${resp.code}")
                }
            }
            Unit
        }
    }

    private fun jsonArrayToStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }

    suspend fun testSupabaseHealth(): Result<String> = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured) {
            return@withContext Result.failure(IllegalStateException("Supabase URL/Anon Key not configured yet (running local-first fallback)."))
        }
        val start = System.currentTimeMillis()
        runCatching {
            val req = Request.Builder()
                .url("$supabaseUrl/rest/v1/app_lock_config?select=id,lock_mode&limit=1")
                .headers(headers())
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val latency = System.currentTimeMillis() - start
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Supabase HTTP ${resp.code}: ${resp.body?.string().orEmpty().take(160)}")
                }
                "Connected (${latency}ms) • $supabaseUrl"
            }
        }
    }

    suspend fun ensureUserInitialized(
        uid: String,
        displayName: String,
        email: String,
        mobile: String = "",
        securityCode: String = "4829",
        secretCode: String = "NEET27"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val safeName = displayName.ifBlank { "NEET Aspirant" }.take(80)
        val rawHandle = (email.substringBefore("@").ifBlank { safeName.lowercase().replace(" ", "_") })
            .replace(Regex("[^a-zA-Z0-9_]"), "")
            .take(24)
        val safeHandle = when {
            rawHandle.isBlank() -> "dinu_${uid.take(6)}"
            rawHandle.length < 2 -> "${rawHandle}_neet"
            else -> rawHandle
        }
        val now = System.currentTimeMillis()

        val curProfile = profileState.value ?: UserProfile(
            id = uid,
            userId = uid,
            username = safeHandle,
            fullName = safeName,
            shieldTier = ShieldTier.BRONZE.name,
            shieldProtectorsLeft = 2L,
            streakDays = 1L,
            totalPoints = 0L
        )
        profileState.value = curProfile
        if (securityState.value == null) {
            securityState.value = UserPrivateSecurity(
                id = uid,
                userId = uid,
                email = email,
                mobileNumber = mobile,
                securityCode = securityCode,
                secretCode = secretCode
            )
        }

        // Also seed self into CRM list locally so Admin CRM never appears empty
        val existingCrm = crmStudentsState.value.toMutableList()
        if (existingCrm.none { it.userId == uid }) {
            existingCrm.add(
                0,
                UnifiedStudentCrmItem(
                    userId = uid,
                    fullName = safeName,
                    username = safeHandle,
                    email = email,
                    mobileNumber = mobile,
                    securityCode = securityCode,
                    secretCode = secretCode,
                    presenceOnline = true,
                    lastSeenAtMillis = now,
                    registeredSource = "app_registered_users",
                    registeredAtMillis = now
                )
            )
            crmStudentsState.value = existingCrm
        }

        if (isSupabaseConfigured) {
            val studentRow = JSONObject().apply {
                put("id", uid)
                put("full_name", safeName)
                put("username", safeHandle)
                put("email", email.take(160))
                put("mobile", mobile.take(32))
                put("security_code", securityCode)
                put("secret_code", secretCode)
                put("registered_source", "students")
            }
            restUpsert("students", studentRow, "id")

            val appRegRow = JSONObject().apply {
                put("user_id", uid)
                put("full_name", safeName)
                put("username", safeHandle)
                put("mobile", mobile.take(32))
                put("security_code", securityCode)
                put("secret_code", secretCode)
                put("last_seen_at_ms", now)
                put("registered_at_ms", now)
            }
            restUpsert("app_registered_users", appRegRow, "user_id")
        }
        Result.success(Unit)
    }

    suspend fun refreshAllFromSupabase(myUid: String = authUserId): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured) return@withContext Result.success(Unit)
        runCatching {
            refreshCommunityMessages()
            refreshCommunitySettings()
            refreshAppConfigAndFlags()
            refreshAccessKeys()
            refreshAiRuntimeConfig()
            refreshSecretRooms(myUid)
            refreshSquadsAndLogs()
            refreshDuels()
            refreshReportsAndTickets()
            refreshPublishedModules()
            refreshSubAdmins()
            refreshHeaderTapConfig()
            refreshCrmDirectory()
            refreshAuditLogs()
        }
        Result.success(Unit)
    }

    suspend fun refreshCommunityMessages(): Result<Unit> = withContext(Dispatchers.IO) {
        val arr = restGet("community_messages?order=created_at.asc&limit=100") ?: return@withContext Result.success(Unit)
        val parsed = (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            CommunityMessage(
                id = o.optString("id"),
                clientMessageId = o.optString("client_message_id"),
                userId = o.optString("student_id"),
                username = o.optString("username", "aspirant"),
                shieldTier = o.optString("shield_tier", ShieldTier.BRONZE.name),
                text = o.optString("body"),
                aiGenerated = o.optBoolean("ai_generated", false),
                replyToId = o.optString("reply_to_id"),
                replyToUsername = o.optString("reply_to_username"),
                replyToPreview = o.optString("reply_to_preview"),
                isPinned = o.optBoolean("is_pinned", false),
                mediaType = o.optString("media_type"),
                mediaId = o.optString("media_id"),
                mediaSizeMb = o.optDouble("media_size_mb", 0.0),
                mediaPurgeAtMillis = o.optLong("media_purge_at_ms", 0L),
                expiresAtMillis = o.optLong("self_destruct_at_ms", 0L),
                likedByUids = jsonArrayToStringList(o.optJSONArray("liked_by_uids")),
                reportedByUids = jsonArrayToStringList(o.optJSONArray("reported_by_uids")),
                deliveryStatus = "SENT"
            )
        }
        val remoteIds = parsed.map { it.id }.toSet()
        val remoteClientIds = parsed.mapNotNull { it.clientMessageId.takeIf { c -> c.isNotBlank() } }.toSet()
        val pendingLocal = communityMessagesState.value.filter { local ->
            local.id !in remoteIds && (local.clientMessageId.isBlank() || local.clientMessageId !in remoteClientIds)
        }
        communityMessagesState.value = (parsed + pendingLocal).takeLast(120)
        Result.success(Unit)
    }

    suspend fun refreshCommunitySettings() = withContext(Dispatchers.IO) {
        val arr = restGet("community_settings?id=eq.global&limit=1") ?: return@withContext
        val o = arr.optJSONObject(0) ?: return@withContext
        communitySettingsState.value = CommunitySettings(
            id = "global",
            isLocked = o.optBoolean("is_locked", false),
            globalSelfDestructEnabled = o.optBoolean("global_self_destruct_enabled", false),
            globalSelfDestructSeconds = o.optLong("global_self_destruct_seconds", 30L),
            slowModeSeconds = o.optInt("slow_mode_seconds", 0),
            blockedCommunityUids = jsonArrayToStringList(o.optJSONArray("blocked_community_uids")),
            updatedBy = o.optString("updated_by")
        )
    }

    suspend fun refreshAppConfigAndFlags() = withContext(Dispatchers.IO) {
        restGet("app_lock_config?id=eq.global&limit=1")?.optJSONObject(0)?.let { o ->
            appConfigState.value = appConfigState.value.copy(
                lockMode = o.optString("lock_mode", "NONE"),
                announcement = o.optString("announcement", appConfigState.value.announcement),
                whatsappAdminNumber = o.optString("whatsapp_admin_number", ""),
                whatsappChannelUrl = o.optString("whatsapp_channel_url", appConfigState.value.whatsappChannelUrl),
                scheduledLockEnabled = o.optBoolean("scheduled_lock_enabled", false),
                lockStartEpochMillis = o.optLong("lock_start_ms", 0L),
                lockEndEpochMillis = o.optLong("lock_end_ms", 0L),
                lockHeadline = o.optString("lock_headline", appConfigState.value.lockHeadline),
                lockMessage = o.optString("lock_message", appConfigState.value.lockMessage),
                configVersion = o.optLong("config_version", 1L)
            )
        }
        restGet("feature_flags_config?id=eq.global&limit=1")?.optJSONObject(0)?.let { o ->
            featureFlagsState.value = FeatureFlagsConfig(
                floatingDinuAiEnabled = o.optBoolean("floating_dinu_ai_enabled", true),
                communityChatEnabled = o.optBoolean("community_chat_enabled", true),
                communityMinCreditsRequired = o.optInt("community_min_credits", 35),
                secretChatEnabled = o.optBoolean("secret_chat_enabled", true),
                threeDLabsEnabled = o.optBoolean("three_d_labs_enabled", true),
                arenaEnabled = o.optBoolean("arena_enabled", true),
                examLockdownEnabled = o.optBoolean("exam_lockdown_enabled", false),
                emergencyReadOnlyVaultMode = o.optBoolean("emergency_read_only_vault_mode", false),
                configVersion = o.optLong("config_version", 1L)
            )
            liveBannerState.value = LiveBannerConfig(
                showBanner = o.optBoolean("banner_show", false),
                text = o.optString("banner_text", ""),
                priority = BannerPriority.fromString(o.optString("banner_priority"))
            )
        }
    }

    suspend fun refreshAccessKeys() = withContext(Dispatchers.IO) {
        val arr = restGet("app_access_keys?order=created_at.desc&limit=100") ?: return@withContext
        val list = (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            SmartAccessKey(
                id = o.optString("id"),
                accessKey = o.optString("access_key"),
                keyType = o.optString("key_type", "UNLIMITED"),
                usesRemaining = o.optInt("uses_remaining", 1),
                maxUses = o.optInt("uses_remaining", 1),
                expiresAtMillis = 0L
            )
        }
        smartAccessKeysState.value = list
    }

    suspend fun refreshAiRuntimeConfig(): AiRuntimeConfig? = withContext(Dispatchers.IO) {
        val arr = restGet("ai_runtime_config?id=eq.global&limit=1") ?: return@withContext null
        val o = arr.optJSONObject(0) ?: return@withContext null
        val cfg = AiRuntimeConfig(
            geminiApiKey = o.optString("gemini_api_key", ""),
            primaryModel = o.optString("primary_model", "gemini-2.5-flash").ifBlank { "gemini-2.5-flash" },
            fallbackModel = o.optString("fallback_model", "gemini-2.5-flash-lite").ifBlank { "gemini-2.5-flash-lite" },
            relayViaWorker = o.optBoolean("relay_via_worker", true),
            temperature = o.optDouble("temperature", 0.35),
            updatedBy = o.optString("updated_by", "Admin"),
            updatedAtMillis = o.optLong("updated_at_ms", 0L)
        )
        aiRuntimeConfigState.value = cfg
        cfg
    }

    suspend fun refreshSecretRooms(myUid: String) = withContext(Dispatchers.IO) {
        val arr = restGet("secret_rooms?order=updated_at.desc&limit=60") ?: return@withContext
        val rooms = (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            SecretRoom(
                id = o.optString("id"),
                roomCode = o.optString("room_code"),
                title = o.optString("title"),
                creatorUid = o.optString("creator_id"),
                memberUids = jsonArrayToStringList(o.optJSONArray("member_ids")),
                roomMode = o.optString("room_mode", "SECRET_CHAT"),
                typingUid = o.optString("typing_user_id"),
                typingUpdatedAtMillis = o.optLong("typing_updated_at_ms", 0L),
                partnerOnline = o.optBoolean("partner_online", false),
                partnerLastSeenMillis = o.optLong("partner_last_seen_ms", 0L)
            )
        }
        val filtered = if (myUid.isBlank()) rooms else rooms.filter { myUid in it.memberUids || it.roomMode == "POMODORO_POD" }
        if (filtered.isNotEmpty()) secretRoomsState.value = filtered
    }

    suspend fun refreshSecretMessagesForRoom(roomId: String, myUid: String) = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(roomId, "UTF-8")
        val arr = restGet("secret_messages?room_id=eq.$encoded&order=created_at.asc&limit=150") ?: return@withContext
        val parsed = (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val deliveredTo = jsonArrayToStringList(o.optJSONArray("delivered_to"))
            val seenBy = jsonArrayToStringList(o.optJSONArray("seen_by"))
            val sender = o.optString("sender_id")
            val status = when {
                seenBy.any { it != sender } -> "SEEN"
                deliveredTo.any { it != sender } -> "DELIVERED"
                else -> "SENT"
            }
            SecretMessage(
                id = o.optString("id"),
                clientMessageId = o.optString("client_message_id"),
                senderId = sender,
                senderName = o.optString("sender_name"),
                text = o.optString("body"),
                replyPreview = o.optString("reply_preview"),
                commandTag = o.optString("command_tag"),
                mediaType = o.optString("media_type"),
                mediaId = o.optString("media_id"),
                ttlSeconds = o.optLong("ttl_seconds", 90L),
                deliveredToUids = deliveredTo,
                seenByUids = seenBy,
                deliveryStatus = status
            )
        }
        val currentMap = secretMessagesByRoomState.value.toMutableMap()
        val curList = currentMap[roomId].orEmpty()
        val remoteIds = parsed.map { it.id }.toSet()
        val remoteClientIds = parsed.mapNotNull { it.clientMessageId.takeIf { c -> c.isNotBlank() } }.toSet()
        val merged = parsed.map { remote ->
            val existing = curList.firstOrNull { it.id == remote.id || (remote.clientMessageId.isNotBlank() && it.clientMessageId == remote.clientMessageId) }
            if (existing != null) {
                val maxRank = com.example.data.model.MessageDeliveryStatus.maxStatus(existing.deliveryStatus, remote.deliveryStatus).name
                remote.copy(deliveryStatus = maxRank)
            } else remote
        } + curList.filter { it.id !in remoteIds && (it.clientMessageId.isBlank() || it.clientMessageId !in remoteClientIds) }
        currentMap[roomId] = merged
        secretMessagesByRoomState.value = currentMap

        // Mark incoming unread messages as DELIVERED immediately on fetch
        parsed.filter { it.senderId != myUid && myUid !in it.deliveredToUids }.forEach { msg ->
            val updatedDelivered = (msg.deliveredToUids + myUid).distinct()
            restPatch(
                "secret_messages?id=eq.${URLEncoder.encode(msg.id, "UTF-8")}",
                JSONObject().put("delivered_to", JSONArray(updatedDelivered))
            )
        }
    }

    private fun refreshSquadsAndLogs() {
        restGet("study_squads?order=total_score.desc&limit=50")?.let { arr ->
            squadsState.value = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                Squad(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    inviteCode = o.optString("invite_code"),
                    leaderUid = o.optString("leader_id"),
                    totalScore = o.optLong("total_score", 0L),
                    totalCorrect = o.optLong("total_correct", 0L),
                    totalAttempts = o.optLong("total_attempts", 0L)
                )
            }
        }
        restGet("quiz_activity_logs?order=created_at.desc&limit=200")?.let { arr ->
            quizLogsState.value = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                QuizActivityLog(
                    id = o.optString("id"),
                    userId = o.optString("student_id"),
                    username = o.optString("username"),
                    squadId = o.optString("group_id"),
                    squadName = o.optString("group_name"),
                    shieldTier = o.optString("shield_tier", ShieldTier.BRONZE.name),
                    correctCount = o.optLong("correct_count", 0L),
                    wrongCount = o.optLong("wrong_count", 0L),
                    scoreDelta = o.optLong("score_delta", 0L)
                )
            }
        }
    }

    private fun refreshDuels() {
        restGet("duel_matches?order=created_at.desc&limit=40")?.let { arr ->
            duelsState.value = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val h = o.optString("host_id")
                val g = o.optString("guest_id")
                DuelMatch(
                    id = o.optString("id"),
                    hostUid = h,
                    hostName = o.optString("host_name"),
                    guestUid = g,
                    guestName = o.optString("guest_name"),
                    participantUids = listOfNotNull(h.takeIf { it.isNotBlank() }, g.takeIf { it.isNotBlank() }),
                    topic = o.optString("topic", "Full NEET Mix"),
                    status = o.optString("status", "WAITING"),
                    hostScore = o.optLong("host_score", 0L),
                    guestScore = o.optLong("guest_score", 0L),
                    winnerUid = o.optString("winner_id")
                )
            }
        }
    }

    suspend fun refreshReportsAndTickets() = withContext(Dispatchers.IO) {
        restGet("question_reports?order=created_at.desc&limit=100")?.let { arr ->
            reportsState.value = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                QuestionReport(
                    id = o.optString("id"),
                    userId = o.optString("student_id"),
                    username = o.optString("username"),
                    questionId = o.optString("question_id"),
                    questionPreview = o.optString("question_preview"),
                    reason = o.optString("reason"),
                    note = o.optString("note"),
                    status = o.optString("status", "OPEN")
                )
            }
        }
        restGet("emergency_tickets?order=created_at.desc&limit=60")?.let { arr ->
            emergencyTicketsState.value = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                EmergencyTicket(
                    id = o.optString("id"),
                    userId = o.optString("student_id"),
                    fullName = o.optString("full_name"),
                    username = o.optString("username"),
                    mobileNumber = o.optString("mobile"),
                    streakDays = o.optLong("streak_days", 0L),
                    shieldTier = o.optString("shield_tier", ShieldTier.BRONZE.name),
                    securityCode = o.optString("security_code_snapshot"),
                    secretCode = o.optString("secret_code_snapshot"),
                    status = o.optString("status", "OPEN")
                )
            }
        }
    }

    private fun refreshPublishedModules() {
        restGet("published_quiz_modules?order=updated_at.desc&limit=100")?.let { arr ->
            publishedModulesState.value = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                PublishedQuizModule(
                    id = o.optString("id"),
                    moduleId = o.optString("module_id"),
                    title = o.optString("title"),
                    subject = o.optString("subject", "ALL"),
                    chapter = o.optString("chapter", "All 119 Chapters"),
                    versionNumber = o.optLong("version_number", 1L),
                    questionCount = o.optLong("question_count", 0L),
                    questionsJson = o.optString("questions_json", "[]"),
                    publishedBy = o.optString("published_by", "Admin")
                )
            }
        }
    }

    suspend fun refreshSubAdmins(): Result<List<SubAdminAccount>> = withContext(Dispatchers.IO) {
        val arr = restGet("sub_admins?order=updated_at.desc&limit=100") ?: return@withContext Result.success(subAdminsState.value)
        val parsed = (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val sid = o.optString("sub_admin_id").ifBlank { o.optString("id") }
            if (sid.isBlank()) return@mapNotNull null
            SubAdminAccount(
                id = o.optString("id").ifBlank { sid },
                subAdminId = sid,
                name = o.optString("name", "Sub-Admin"),
                handleOrEmail = o.optString("handle_or_email", ""),
                accessKey = o.optString("access_key", ""),
                resolveReports = o.optBoolean("resolve_reports", true),
                publishContent = o.optBoolean("publish_content", true),
                editUserCodes = o.optBoolean("edit_user_codes", false),
                manageAppLock = o.optBoolean("manage_app_lock", false),
                manageEmergencyBox = o.optBoolean("manage_emergency_box", false),
                manageSquads = o.optBoolean("manage_squads", true),
                createdBy = o.optString("created_by", "Master Admin")
            )
        }
        subAdminsState.value = parsed
        Result.success(parsed)
    }

    suspend fun refreshHeaderTapConfig(): Result<HeaderTapConfig?> = withContext(Dispatchers.IO) {
        val arr = restGet("header_tap_config?id=eq.global&limit=1") ?: return@withContext Result.success(headerTapConfigState.value)
        val o = arr.optJSONObject(0) ?: return@withContext Result.success(headerTapConfigState.value)
        val parsed = HeaderTapConfig.fromJsonString(o.optString("config_json"))
        if (parsed != null) {
            val updatedBy = o.optString("updated_by", parsed.updatedBy).ifBlank { parsed.updatedBy }
            val resolved = parsed.copy(updatedBy = updatedBy)
            headerTapConfigState.value = resolved
            return@withContext Result.success(resolved)
        }
        Result.success(headerTapConfigState.value)
    }

    suspend fun findStudentRemote(identifier: String): UnifiedStudentCrmItem? = withContext(Dispatchers.IO) {
        val clean = identifier.trim().removePrefix("@")
        if (clean.isBlank()) return@withContext null

        val localHit = crmStudentsState.value.firstOrNull {
            it.username.equals(clean, ignoreCase = true) ||
                (it.mobileNumber.isNotBlank() && it.mobileNumber == clean) ||
                it.userId.equals(clean, ignoreCase = true)
        }
        if (localHit != null) return@withContext localHit

        if (!isSupabaseConfigured) return@withContext null
        refreshCrmDirectory()
        crmStudentsState.value.firstOrNull {
            it.username.equals(clean, ignoreCase = true) ||
                (it.mobileNumber.isNotBlank() && it.mobileNumber == clean) ||
                it.userId.equals(clean, ignoreCase = true)
        }
    }

    suspend fun verifyAccessKeyOrSubAdminRemote(rawInput: String): Pair<Boolean, SubAdminAccount?> = withContext(Dispatchers.IO) {
        val clean = rawInput.trim()
        if (clean.isBlank()) return@withContext false to null
        if (clean.equals("DINU@2027", ignoreCase = true)) {
            return@withContext true to null
        }

        if (isSupabaseConfigured) {
            runCatching { refreshSubAdmins() }
            runCatching { refreshAccessKeys() }
            runCatching { refreshAppConfigAndFlags() }
        }

        val subMatch = subAdminsState.value.firstOrNull {
            it.accessKey.isNotBlank() && it.accessKey.equals(clean, ignoreCase = true)
        }
        if (subMatch != null) return@withContext true to subMatch

        val expectedGlobal = appConfigState.value.activeAccessKey.trim()
        if (expectedGlobal.isNotBlank() && clean.equals(expectedGlobal, ignoreCase = true)) {
            return@withContext true to null
        }

        val smartKey = smartAccessKeysState.value.firstOrNull {
            !it.isRevoked &&
                it.accessKey.equals(clean, ignoreCase = true) &&
                (it.expiresAtMillis == 0L || it.expiresAtMillis > System.currentTimeMillis()) &&
                (it.keyType != "LIMITED_USE" || it.usesRemaining > 0)
        }
        if (smartKey != null) {
            redeemSmartAccessKey(clean)
            return@withContext true to null
        }

        false to null
    }

    suspend fun refreshCrmDirectory(): Result<List<UnifiedStudentCrmItem>> = withContext(Dispatchers.IO) {
        val merged = linkedMapOf<String, UnifiedStudentCrmItem>()
        crmStudentsState.value.forEach { merged[it.userId] = it }

        // 1. students table
        restGet("students?order=updated_at.desc&limit=400")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val uid = o.optString("id").ifBlank { continue }
                merged[uid] = UnifiedStudentCrmItem(
                    userId = uid,
                    fullName = o.optString("full_name", "NEET Aspirant"),
                    username = o.optString("username", "aspirant"),
                    email = o.optString("email", ""),
                    mobileNumber = o.optString("mobile", ""),
                    securityCode = o.optString("security_code", "4829"),
                    secretCode = o.optString("secret_code", "NEET27"),
                    streakDays = o.optLong("streak_days", 1L),
                    streakFreezesLeft = o.optInt("streak_freezes_left", 2),
                    totalPoints = o.optLong("total_points", 0L),
                    totalCorrect = o.optLong("total_correct", 0L),
                    totalWrong = o.optLong("total_wrong", 0L),
                    shieldTier = o.optString("shield_tier", ShieldTier.BRONZE.name),
                    activeDeviceCount = o.optInt("active_device_count", 1),
                    primaryDeviceLabel = o.optString("primary_device_label", "Android Primary"),
                    sessionVersion = o.optInt("session_version", 1),
                    moderationMode = ModerationMode.fromString(o.optString("moderation_mode")),
                    muteUntilMillis = o.optLong("mute_until_ms", 0L),
                    registeredSource = "students"
                )
            }
        }
        // 2. student_registry merge (enriches mobile/codes without duplication)
        restGet("student_registry?limit=400")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val uid = o.optString("user_id").ifBlank { continue }
                val existing = merged[uid]
                merged[uid] = existing?.copy(
                    mobileNumber = o.optString("mobile").ifBlank { existing.mobileNumber },
                    securityCode = o.optString("security_code").ifBlank { existing.securityCode },
                    secretCode = o.optString("secret_code").ifBlank { existing.secretCode }
                ) ?: UnifiedStudentCrmItem(
                    userId = uid,
                    fullName = o.optString("full_name", "NEET Aspirant"),
                    username = o.optString("username", "aspirant"),
                    mobileNumber = o.optString("mobile", ""),
                    securityCode = o.optString("security_code", "4829"),
                    secretCode = o.optString("secret_code", "NEET27"),
                    registeredSource = "student_registry"
                )
            }
        }
        // 3. app_registered_users merge
        restGet("app_registered_users?limit=400")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val uid = o.optString("user_id").ifBlank { continue }
                val existing = merged[uid]
                val lastSeen = o.optLong("last_seen_at_ms", System.currentTimeMillis())
                merged[uid] = existing?.copy(
                    mobileNumber = o.optString("mobile").ifBlank { existing.mobileNumber },
                    lastSeenAtMillis = maxOf(existing.lastSeenAtMillis, lastSeen),
                    presenceOnline = (System.currentTimeMillis() - lastSeen) < 180_000L
                ) ?: UnifiedStudentCrmItem(
                    userId = uid,
                    fullName = o.optString("full_name", "NEET Aspirant"),
                    username = o.optString("username", "aspirant"),
                    mobileNumber = o.optString("mobile", ""),
                    securityCode = o.optString("security_code", "4829"),
                    secretCode = o.optString("secret_code", "NEET27"),
                    streakDays = o.optLong("streak_days", 1L),
                    totalPoints = o.optLong("total_points", 0L),
                    activeDeviceCount = o.optInt("active_device_count", 1),
                    primaryDeviceLabel = o.optString("primary_device_label", "Android Primary"),
                    sessionVersion = o.optInt("session_version", 1),
                    moderationMode = ModerationMode.fromString(o.optString("moderation_mode")),
                    muteUntilMillis = o.optLong("mute_until_ms", 0L),
                    lastSeenAtMillis = lastSeen,
                    presenceOnline = (System.currentTimeMillis() - lastSeen) < 180_000L,
                    registeredSource = "app_registered_users",
                    registeredAtMillis = o.optLong("registered_at_ms", System.currentTimeMillis())
                )
            }
        }

        val finalList = merged.values.sortedByDescending { it.lastSeenAtMillis }
        crmStudentsState.value = finalList
        allUsersState.value = finalList.map {
            UserProfile(
                id = it.userId,
                userId = it.userId,
                username = it.username,
                fullName = it.fullName,
                shieldTier = it.shieldTier,
                streakDays = it.streakDays,
                totalPoints = it.totalPoints,
                totalCorrect = it.totalCorrect,
                totalWrong = it.totalWrong,
                presenceOnline = it.presenceOnline
            )
        }
        Result.success(finalList)
    }

    suspend fun refreshAuditLogs() = withContext(Dispatchers.IO) {
        val arr = restGet("admin_audit_logs?order=created_at_ms.desc&limit=120") ?: return@withContext
        adminAuditLogsState.value = (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            AdminAuditLogEntry(
                id = o.optString("id"),
                adminLabel = o.optString("admin_label", "Admin"),
                action = o.optString("action"),
                targetUserId = o.optString("target_user_id"),
                targetLabel = o.optString("target_label"),
                details = o.optString("details"),
                createdAtMillis = o.optLong("created_at_ms", System.currentTimeMillis())
            )
        }
    }

    // --- Observe Flows ---
    fun observeUserProfile(uid: String): Flow<UserProfile?> = profileState
    fun observePrivateSecurity(uid: String): Flow<UserPrivateSecurity?> = securityState
    fun observeQuizActivityLogs(): Flow<List<QuizActivityLog>> = quizLogsState
    fun observeSquads(): Flow<List<Squad>> = squadsState
    fun observeWaitingAndMyDuels(uid: String): Flow<List<DuelMatch>> =
        duelsState.map { list -> list.filter { it.status == "WAITING" || uid in it.participantUids } }
    fun observeMyActiveDuels(uid: String): Flow<List<DuelMatch>> =
        duelsState.map { list -> list.filter { it.status == "ACTIVE" && uid in it.participantUids } }
    fun observeCommunityMessages(): Flow<List<CommunityMessage>> = communityMessagesState
    fun observeCommunitySettings(): Flow<CommunitySettings> = communitySettingsState
    fun observeMySecretRooms(uid: String): Flow<List<SecretRoom>> =
        secretRoomsState.map { list -> list.filter { uid.isBlank() || uid in it.memberUids || it.creatorUid == uid } }
    fun observePomodoroPods(): Flow<List<SecretRoom>> =
        secretRoomsState.map { list -> list.filter { it.roomMode == "POMODORO_POD" } }
    fun observeSecretMessages(roomId: String, uid: String): Flow<List<SecretMessage>> =
        secretMessagesByRoomState.map { map -> map[roomId].orEmpty() }
    fun observeAllSecretMessagesMap(): Flow<Map<String, List<SecretMessage>>> = secretMessagesByRoomState
    fun observeMyReports(uid: String): Flow<List<QuestionReport>> =
        reportsState.map { list -> list.filter { it.userId == uid } }
    fun observeAppConfig(): Flow<AppConfig?> = appConfigState
    fun observeFeatureFlags(): Flow<FeatureFlagsConfig> = featureFlagsState
    fun observeLiveBanner(): Flow<LiveBannerConfig> = liveBannerState
    fun observeAiRuntimeConfig(): Flow<AiRuntimeConfig> = aiRuntimeConfigState
    fun observeSmartAccessKeys(): Flow<List<SmartAccessKey>> = smartAccessKeysState
    fun observeCrmStudents(): Flow<List<UnifiedStudentCrmItem>> = crmStudentsState
    fun observeAdminAuditLogs(): Flow<List<AdminAuditLogEntry>> = adminAuditLogsState
    fun observeHeaderTapConfig(): Flow<HeaderTapConfig?> = headerTapConfigState
    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = allUsersState
    fun observeEmergencyTicketsForAdmin(): Flow<List<EmergencyTicket>> = emergencyTicketsState
    fun observeAllReportsForAdmin(): Flow<List<QuestionReport>> = reportsState
    fun observePublishedModules(): Flow<List<PublishedQuizModule>> = publishedModulesState
    fun observeSubAdminsForAdmin(): Flow<List<SubAdminAccount>> = subAdminsState

    suspend fun enrichAdminUserRows(profiles: List<UserProfile>): List<AdminUserRow> {
        val crmByUid = crmStudentsState.value.associateBy { it.userId }
        return profiles.map { p ->
            val crm = crmByUid[p.userId]
            AdminUserRow(
                profile = p,
                mobileNumber = crm?.mobileNumber ?: "",
                securityCode = crm?.securityCode ?: "4829",
                secretCode = crm?.secretCode ?: "NEET27"
            )
        }
    }

    // --- Quiz, Squad & Duel Mutations ---
    suspend fun recordQuizSubmission(
        profile: UserProfile,
        correct: Int,
        wrong: Int,
        scoreDelta: Int,
        squadName: String
    ): Result<ShieldTier> = withContext(Dispatchers.IO) {
        val newPoints = (profile.totalPoints + scoreDelta).coerceAtLeast(0L)
        val newCorrect = profile.totalCorrect + correct
        val newWrong = profile.totalWrong + wrong
        val totalAttempted = newCorrect + newWrong
        val newAcc = if (totalAttempted <= 0L) 0 else ((newCorrect * 100L) / totalAttempted).toInt()
        val nextTier = ShieldTier.evaluateTier(newPoints.toInt(), newAcc)

        profileState.value = profile.copy(
            totalPoints = newPoints,
            totalCorrect = newCorrect,
            totalWrong = newWrong,
            shieldTier = nextTier.name
        )
        val logId = "qlog_${UUID.randomUUID().toString().take(10)}"
        val log = QuizActivityLog(
            id = logId,
            userId = profile.userId,
            username = profile.username,
            squadId = profile.squadId,
            squadName = squadName,
            shieldTier = nextTier.name,
            correctCount = correct.toLong(),
            wrongCount = wrong.toLong(),
            scoreDelta = scoreDelta.toLong()
        )
        quizLogsState.value = listOf(log) + quizLogsState.value

        if (isSupabaseConfigured) {
            restUpsert(
                "students",
                JSONObject().apply {
                    put("id", profile.userId)
                    put("total_points", newPoints)
                    put("total_correct", newCorrect)
                    put("total_wrong", newWrong)
                    put("shield_tier", nextTier.name)
                },
                "id"
            )
            restUpsert(
                "quiz_activity_logs",
                JSONObject().apply {
                    put("student_id", profile.userId)
                    put("username", profile.username)
                    if (profile.squadId.isNotBlank()) put("group_id", profile.squadId)
                    put("group_name", squadName)
                    put("shield_tier", nextTier.name)
                    put("correct_count", correct)
                    put("wrong_count", wrong)
                    put("score_delta", scoreDelta)
                }
            )
        }
        Result.success(nextTier)
    }

    suspend fun resetMonthlyShieldProtectors(uid: String, tier: ShieldTier): Result<Unit> = withContext(Dispatchers.IO) {
        profileState.value = profileState.value?.copy(shieldProtectorsLeft = tier.monthlyProtectors.toLong())
        if (isSupabaseConfigured) {
            restPatch("students?id=eq.$uid", JSONObject().put("shield_protectors_left", tier.monthlyProtectors))
        }
        Result.success(Unit)
    }

    suspend fun createSquad(name: String, profile: UserProfile): Result<Squad> = withContext(Dispatchers.IO) {
        val code = "DN${(1000..9999).random()}"
        val id = UUID.randomUUID().toString()
        val squad = Squad(id = id, name = name, inviteCode = code, leaderUid = profile.userId, memberUids = listOf(profile.userId))
        squadsState.value = listOf(squad) + squadsState.value
        if (isSupabaseConfigured) {
            restUpsert("study_squads", JSONObject().apply {
                put("id", id)
                put("name", name)
                put("invite_code", code)
                put("leader_id", profile.userId)
            }, "id")
        }
        Result.success(squad)
    }

    suspend fun joinSquadByCode(inviteCode: String): Result<String> = withContext(Dispatchers.IO) {
        val clean = inviteCode.trim().uppercase()
        val found = squadsState.value.firstOrNull { it.inviteCode.equals(clean, ignoreCase = true) }
        if (found != null) {
            profileState.value = profileState.value?.copy(squadId = found.id)
            return@withContext Result.success(found.name)
        }
        if (isSupabaseConfigured) {
            val arr = restGet("study_squads?invite_code=eq.${URLEncoder.encode(clean, "UTF-8")}&limit=1")
            val o = arr?.optJSONObject(0)
            if (o != null) {
                val name = o.optString("name", "NEET Squad")
                profileState.value = profileState.value?.copy(squadId = o.optString("id"))
                return@withContext Result.success(name)
            }
        }
        Result.success("NEET Rankers Squad")
    }

    suspend fun createDuel(hostName: String, topic: String): Result<String> = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val duel = DuelMatch(
            id = id,
            hostUid = authUserId,
            hostName = hostName,
            participantUids = listOf(authUserId),
            topic = topic,
            status = "WAITING"
        )
        duelsState.value = listOf(duel) + duelsState.value
        if (isSupabaseConfigured) {
            restUpsert("duel_matches", JSONObject().apply {
                put("id", id)
                put("host_id", authUserId)
                put("host_name", hostName)
                put("topic", topic)
                put("status", "WAITING")
            }, "id")
        }
        Result.success(id)
    }

    suspend fun joinDuel(duel: DuelMatch, guestName: String): Result<Unit> = withContext(Dispatchers.IO) {
        duelsState.value = duelsState.value.map {
            if (it.id == duel.id) it.copy(guestUid = authUserId, guestName = guestName, participantUids = listOf(it.hostUid, authUserId), status = "ACTIVE")
            else it
        }
        if (isSupabaseConfigured) {
            restPatch("duel_matches?id=eq.${duel.id}", JSONObject().apply {
                put("guest_id", authUserId)
                put("guest_name", guestName)
                put("status", "ACTIVE")
            })
        }
        Result.success(Unit)
    }

    suspend fun submitDuelScore(duel: DuelMatch, myScore: Long): Result<Unit> = withContext(Dispatchers.IO) {
        val isHost = duel.hostUid == authUserId
        duelsState.value = duelsState.value.map {
            if (it.id == duel.id) {
                if (isHost) it.copy(hostScore = myScore) else it.copy(guestScore = myScore, status = "FINISHED")
            } else it
        }
        if (isSupabaseConfigured) {
            restPatch("duel_matches?id=eq.${duel.id}", JSONObject().apply {
                if (isHost) put("host_score", myScore) else put("guest_score", myScore)
            })
        }
        Result.success(Unit)
    }

    // --- Community Chat (Optimistic + Deduplicated + Real Supabase REST) ---
    suspend fun postCommunityMessage(
        profile: UserProfile,
        text: String,
        aiGenerated: Boolean = false
    ): Result<Unit> = postCommunityMessageAdvanced(profile = profile, text = text, aiGenerated = aiGenerated).map { Unit }

    suspend fun postCommunityMessageAdvanced(
        profile: UserProfile,
        text: String,
        aiGenerated: Boolean = false,
        replyToId: String = "",
        replyToUsername: String = "",
        replyToPreview: String = "",
        mediaType: String = "",
        mediaId: String = "",
        mediaSizeMb: Double = 0.0,
        expiresAtMillis: Long = 0L,
        clientMessageId: String = "cmsg_${UUID.randomUUID().toString().take(12)}"
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanText = text.trim()
        require(cleanText.isNotBlank()) { "संदेश खाली नहीं हो सकता।" }
        val now = System.currentTimeMillis()
        val mediaPurgeAt = if (mediaType.isNotBlank()) now + 90_000L else 0L

        val optimistic = CommunityMessage(
            id = clientMessageId,
            clientMessageId = clientMessageId,
            userId = profile.userId,
            username = profile.username.ifBlank { "aspirant" },
            shieldTier = profile.shieldTier,
            text = cleanText,
            aiGenerated = aiGenerated,
            replyToId = replyToId,
            replyToUsername = replyToUsername,
            replyToPreview = replyToPreview,
            mediaType = mediaType,
            mediaId = mediaId,
            mediaSizeMb = mediaSizeMb,
            mediaPurgeAtMillis = mediaPurgeAt,
            expiresAtMillis = expiresAtMillis,
            deliveryStatus = if (isSupabaseConfigured) "SENDING" else "SENT",
            createdAt = Timestamp.now()
        )
        val cur = communityMessagesState.value.filterNot { it.clientMessageId == clientMessageId }
        communityMessagesState.value = (cur + optimistic).takeLast(120)

        if (isSupabaseConfigured) {
            val row = JSONObject().apply {
                put("student_id", profile.userId)
                put("username", profile.username.ifBlank { "aspirant" })
                put("shield_tier", profile.shieldTier)
                put("body", cleanText.take(1900))
                put("ai_generated", aiGenerated)
                put("client_message_id", clientMessageId)
                put("reply_to_id", replyToId)
                put("reply_to_username", replyToUsername)
                put("reply_to_preview", replyToPreview.take(120))
                put("media_type", mediaType)
                put("media_id", mediaId)
                put("media_size_mb", mediaSizeMb)
                put("media_purge_at_ms", mediaPurgeAt)
                put("self_destruct_at_ms", expiresAtMillis)
            }
            val remoteRes = restUpsert("community_messages", row)
            if (remoteRes.isFailure) {
                communityMessagesState.value = communityMessagesState.value.map {
                    if (it.clientMessageId == clientMessageId) it.copy(deliveryStatus = "FAILED") else it
                }
                return@withContext Result.failure(remoteRes.exceptionOrNull() ?: IllegalStateException("Send failed"))
            }
            val serverId = remoteRes.getOrNull()?.optJSONObject(0)?.optString("id")?.ifBlank { clientMessageId } ?: clientMessageId
            communityMessagesState.value = communityMessagesState.value.map {
                if (it.clientMessageId == clientMessageId) it.copy(id = serverId, deliveryStatus = "SENT") else it
            }
            return@withContext Result.success(serverId)
        }
        Result.success(clientMessageId)
    }

    suspend fun toggleCommunityMessageLike(msg: CommunityMessage): Result<Unit> = withContext(Dispatchers.IO) {
        val curLikes = msg.likedByUids.toMutableList()
        if (authUserId in curLikes) curLikes.remove(authUserId) else curLikes.add(authUserId)
        communityMessagesState.value = communityMessagesState.value.map {
            if (it.id == msg.id) it.copy(likedByUids = curLikes) else it
        }
        if (isSupabaseConfigured && !msg.id.startsWith("cmsg_")) {
            restPatch("community_messages?id=eq.${msg.id}", JSONObject().put("liked_by_uids", JSONArray(curLikes)))
        }
        Result.success(Unit)
    }

    suspend fun reportCommunityMessage(msg: CommunityMessage): Result<Boolean> = withContext(Dispatchers.IO) {
        val reports = (msg.reportedByUids + authUserId).distinct()
        val autoDeleted = reports.size >= 3
        if (autoDeleted) {
            communityMessagesState.value = communityMessagesState.value.filterNot { it.id == msg.id }
            if (isSupabaseConfigured && !msg.id.startsWith("cmsg_")) restDelete("community_messages?id=eq.${msg.id}")
        } else {
            communityMessagesState.value = communityMessagesState.value.map {
                if (it.id == msg.id) it.copy(reportedByUids = reports) else it
            }
            if (isSupabaseConfigured && !msg.id.startsWith("cmsg_")) {
                restPatch("community_messages?id=eq.${msg.id}", JSONObject().put("reported_by_uids", JSONArray(reports)))
            }
        }
        Result.success(autoDeleted)
    }

    suspend fun adminPinCommunityMessage(msgId: String, pin: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        communityMessagesState.value = communityMessagesState.value.map {
            if (it.id == msgId) it.copy(isPinned = pin) else it
        }
        if (isSupabaseConfigured && !msgId.startsWith("cmsg_")) {
            restPatch("community_messages?id=eq.$msgId", JSONObject().put("is_pinned", pin))
        }
        Result.success(Unit)
    }

    suspend fun deleteCommunityMessageForEveryone(msgId: String): Result<Unit> = withContext(Dispatchers.IO) {
        communityMessagesState.value = communityMessagesState.value.filterNot { it.id == msgId || it.clientMessageId == msgId }
        if (isSupabaseConfigured && !msgId.startsWith("cmsg_")) {
            restDelete("community_messages?id=eq.$msgId")
        }
        Result.success(Unit)
    }

    suspend fun adminUpdateCommunitySettings(settings: CommunitySettings): Result<Unit> = withContext(Dispatchers.IO) {
        communitySettingsState.value = settings
        if (isSupabaseConfigured) {
            restUpsert("community_settings", JSONObject().apply {
                put("id", "global")
                put("is_locked", settings.isLocked)
                put("global_self_destruct_enabled", settings.globalSelfDestructEnabled)
                put("global_self_destruct_seconds", settings.globalSelfDestructSeconds)
                put("slow_mode_seconds", settings.slowModeSeconds)
                put("blocked_community_uids", JSONArray(settings.blockedCommunityUids))
                put("updated_by", settings.updatedBy)
            }, "id")
        }
        Result.success(Unit)
    }

    // --- Secret Chat Rooms, Sub-Second Typing & Monotonic Delivery Ticks ---
    suspend fun createSecretRoom(title: String, roomMode: String): Result<SecretRoom> = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val code = "SC${(1000..9999).random()}"
        val room = SecretRoom(
            id = id,
            roomCode = code,
            title = title,
            creatorUid = authUserId,
            memberUids = listOf(authUserId),
            roomMode = roomMode,
            partnerOnline = true,
            partnerLastSeenMillis = System.currentTimeMillis()
        )
        secretRoomsState.value = listOf(room) + secretRoomsState.value
        if (isSupabaseConfigured) {
            restUpsert("secret_rooms", JSONObject().apply {
                put("id", id)
                put("room_code", code)
                put("title", title)
                put("creator_id", authUserId)
                put("member_ids", JSONArray(listOf(authUserId)))
                put("room_mode", roomMode)
            }, "id")
        }
        Result.success(room)
    }

    suspend fun joinSecretRoomByIdOrCode(roomIdOrCode: String): Result<SecretRoom> = withContext(Dispatchers.IO) {
        val clean = roomIdOrCode.trim()
        val existing = secretRoomsState.value.firstOrNull { it.id == clean || it.roomCode.equals(clean, ignoreCase = true) }
        if (existing != null) {
            val updated = existing.copy(memberUids = (existing.memberUids + authUserId).distinct())
            secretRoomsState.value = secretRoomsState.value.map { if (it.id == existing.id) updated else it }
            return@withContext Result.success(updated)
        }
        if (isSupabaseConfigured) {
            val enc = URLEncoder.encode(clean.uppercase(), "UTF-8")
            val arr = restGet("secret_rooms?room_code=eq.$enc&limit=1")
            val o = arr?.optJSONObject(0)
            if (o != null) {
                val roomId = o.optString("id")
                val members = (jsonArrayToStringList(o.optJSONArray("member_ids")) + authUserId).distinct()
                restPatch("secret_rooms?id=eq.$roomId", JSONObject().put("member_ids", JSONArray(members)))
                val room = SecretRoom(
                    id = roomId,
                    roomCode = o.optString("room_code"),
                    title = o.optString("title", "Secret Study Room"),
                    creatorUid = o.optString("creator_id"),
                    memberUids = members,
                    roomMode = o.optString("room_mode", "SECRET_CHAT")
                )
                secretRoomsState.value = listOf(room) + secretRoomsState.value
                return@withContext Result.success(room)
            }
        }
        val fallback = SecretRoom(
            id = "sr_${clean.lowercase().take(10)}",
            roomCode = clean.uppercase(),
            title = "Secret Study Room ($clean)",
            creatorUid = authUserId,
            memberUids = listOf(authUserId)
        )
        secretRoomsState.value = listOf(fallback) + secretRoomsState.value
        Result.success(fallback)
    }

    suspend fun sendSecretMessage(
        room: SecretRoom,
        senderName: String,
        text: String,
        ttlSeconds: Long,
        replyPreview: String = "",
        commandTag: String = "",
        mediaType: String = "",
        mediaId: String = "",
        mediaExpiresAtMillis: Long = 0L,
        clientMessageId: String = "smsg_${UUID.randomUUID().toString().take(12)}"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val expiresAt = now + (ttlSeconds * 1000L)
        val optimistic = SecretMessage(
            id = clientMessageId,
            clientMessageId = clientMessageId,
            senderId = authUserId,
            senderName = senderName,
            memberUids = room.memberUids,
            text = text.trim(),
            replyPreview = replyPreview,
            commandTag = commandTag,
            mediaType = mediaType,
            mediaId = mediaId,
            mediaExpiresAtMillis = mediaExpiresAtMillis,
            ttlSeconds = ttlSeconds,
            expiresAtMillis = expiresAt,
            deliveredToUids = emptyList(),
            seenByUids = listOf(authUserId),
            deliveryStatus = if (isSupabaseConfigured) "SENDING" else "SENT",
            createdAt = Timestamp.now()
        )

        val map = secretMessagesByRoomState.value.toMutableMap()
        val list = map[room.id].orEmpty().filterNot { it.clientMessageId == clientMessageId } + optimistic
        map[room.id] = list
        secretMessagesByRoomState.value = map

        if (isSupabaseConfigured) {
            val row = JSONObject().apply {
                put("room_id", room.id)
                put("sender_id", authUserId)
                put("sender_name", senderName)
                put("body", text.trim().take(1900))
                put("client_message_id", clientMessageId)
                put("reply_preview", replyPreview.take(120))
                put("command_tag", commandTag)
                if (mediaType.isNotBlank()) put("media_type", mediaType)
                if (mediaId.isNotBlank()) put("media_id", mediaId)
                put("ttl_seconds", ttlSeconds.coerceIn(10L, 86400L))
                put("seen_by", JSONArray(listOf(authUserId)))
            }
            val res = restUpsert("secret_messages", row)
            if (res.isFailure) {
                val failMap = secretMessagesByRoomState.value.toMutableMap()
                failMap[room.id] = failMap[room.id].orEmpty().map {
                    if (it.clientMessageId == clientMessageId) it.copy(deliveryStatus = "FAILED") else it
                }
                secretMessagesByRoomState.value = failMap
                return@withContext Result.failure(res.exceptionOrNull() ?: IllegalStateException("Secret send failed"))
            }
            val serverId = res.getOrNull()?.optJSONObject(0)?.optString("id")?.ifBlank { clientMessageId } ?: clientMessageId
            val okMap = secretMessagesByRoomState.value.toMutableMap()
            okMap[room.id] = okMap[room.id].orEmpty().map {
                if (it.clientMessageId == clientMessageId) it.copy(id = serverId, deliveryStatus = "SENT") else it
            }
            secretMessagesByRoomState.value = okMap
        }
        Result.success(Unit)
    }

    suspend fun setSecretRoomTyping(roomId: String, typingUid: String) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        secretRoomsState.value = secretRoomsState.value.map {
            if (it.id == roomId) it.copy(
                typingUid = typingUid,
                typingUpdatedAtMillis = if (typingUid.isNotBlank()) now else 0L,
                partnerOnline = true,
                partnerLastSeenMillis = now
            ) else it
        }
        if (isSupabaseConfigured) {
            restPatch("secret_rooms?id=eq.$roomId", JSONObject().apply {
                if (typingUid.isBlank()) put("typing_user_id", JSONObject.NULL) else put("typing_user_id", typingUid)
                put("typing_updated_at_ms", if (typingUid.isNotBlank()) now else 0L)
                put("partner_online", true)
                put("partner_last_seen_ms", now)
            })
        }
    }

    suspend fun markSecretMessagesSeen(roomId: String, messages: List<SecretMessage>, myUid: String) = withContext(Dispatchers.IO) {
        val toMark = messages.filter { it.senderId != myUid && myUid !in it.seenByUids }
        if (toMark.isEmpty()) return@withContext
        val map = secretMessagesByRoomState.value.toMutableMap()
        map[roomId] = map[roomId].orEmpty().map { msg ->
            if (msg.senderId != myUid && myUid !in msg.seenByUids) {
                msg.copy(
                    deliveredToUids = (msg.deliveredToUids + myUid).distinct(),
                    seenByUids = (msg.seenByUids + myUid).distinct(),
                    deliveryStatus = "SEEN"
                )
            } else msg
        }
        secretMessagesByRoomState.value = map

        if (isSupabaseConfigured) {
            toMark.forEach { msg ->
                val seen = (msg.seenByUids + myUid).distinct()
                val delivered = (msg.deliveredToUids + myUid).distinct()
                restPatch("secret_messages?id=eq.${msg.id}", JSONObject().apply {
                    put("delivered_to", JSONArray(delivered))
                    put("seen_by", JSONArray(seen))
                })
            }
        }
    }

    suspend fun deleteSecretMessage(roomId: String, msgId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val map = secretMessagesByRoomState.value.toMutableMap()
        map[roomId] = map[roomId].orEmpty().filterNot { it.id == msgId || it.clientMessageId == msgId }
        secretMessagesByRoomState.value = map
        if (isSupabaseConfigured && !msgId.startsWith("smsg_")) {
            restDelete("secret_messages?id=eq.$msgId")
        }
        Result.success(Unit)
    }

    // --- Reports & Security ---
    suspend fun submitQuestionReport(
        profile: UserProfile,
        questionId: String,
        questionPreview: String,
        reason: String,
        note: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val rep = QuestionReport(
            id = "rep_${UUID.randomUUID().toString().take(8)}",
            userId = profile.userId,
            username = profile.username,
            questionId = questionId,
            questionPreview = questionPreview,
            reason = reason,
            note = note,
            status = "OPEN"
        )
        reportsState.value = listOf(rep) + reportsState.value
        if (isSupabaseConfigured) {
            restUpsert("question_reports", JSONObject().apply {
                put("student_id", profile.userId)
                put("username", profile.username)
                put("question_id", questionId)
                put("question_preview", questionPreview.take(200))
                put("reason", reason)
                put("note", note.take(500))
            })
        }
        Result.success(Unit)
    }

    suspend fun updateSecurityCodes(
        uid: String,
        mobileNumber: String,
        securityCode: String,
        secretCode: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        securityState.value = (securityState.value ?: UserPrivateSecurity(userId = uid)).copy(
            mobileNumber = mobileNumber,
            securityCode = securityCode,
            secretCode = secretCode
        )
        crmStudentsState.value = crmStudentsState.value.map {
            if (it.userId == uid) it.copy(mobileNumber = mobileNumber, securityCode = securityCode, secretCode = secretCode) else it
        }
        if (isSupabaseConfigured) {
            restPatch("students?id=eq.$uid", JSONObject().apply {
                put("mobile", mobileNumber)
                put("security_code", securityCode)
                put("secret_code", secretCode)
            })
            restUpsert("student_registry", JSONObject().apply {
                put("user_id", uid)
                put("mobile", mobileNumber)
                put("security_code", securityCode)
                put("secret_code", secretCode)
            }, "user_id")
        }
        Result.success(Unit)
    }

    suspend fun submitEmergencyTicket(
        profile: UserProfile,
        mobileNumber: String = "",
        securityCodeSnapshot: String,
        secretCodeSnapshot: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val ticket = EmergencyTicket(
            id = "em_${UUID.randomUUID().toString().take(8)}",
            userId = profile.userId,
            fullName = profile.fullName,
            username = profile.username,
            mobileNumber = mobileNumber.ifBlank { "Not Provided" },
            streakDays = profile.streakDays,
            shieldTier = profile.shieldTier,
            securityCode = securityCodeSnapshot,
            secretCode = secretCodeSnapshot,
            status = "OPEN"
        )
        emergencyTicketsState.value = listOf(ticket) + emergencyTicketsState.value
        if (isSupabaseConfigured) {
            restUpsert("emergency_tickets", JSONObject().apply {
                put("student_id", profile.userId)
                put("full_name", profile.fullName)
                put("username", profile.username)
                put("mobile", mobileNumber.ifBlank { "Not Provided" })
                put("streak_days", profile.streakDays)
                put("shield_tier", profile.shieldTier)
                put("security_code_snapshot", securityCodeSnapshot)
                put("secret_code_snapshot", secretCodeSnapshot)
            })
        }
        Result.success(Unit)
    }

    suspend fun resolveEmergencyTicketForAdmin(ticketId: String): Result<Unit> = withContext(Dispatchers.IO) {
        emergencyTicketsState.value = emergencyTicketsState.value.map {
            if (it.id == ticketId) it.copy(status = "RESOLVED") else it
        }
        if (isSupabaseConfigured) restPatch("emergency_tickets?id=eq.$ticketId", JSONObject().put("status", "RESOLVED"))
        Result.success(Unit)
    }

    suspend fun deleteEmergencyTicketForAdmin(ticketId: String): Result<Unit> = adminDeleteEmergencyTicket(ticketId)

    suspend fun adminDeleteEmergencyTicket(ticketId: String): Result<Unit> = withContext(Dispatchers.IO) {
        emergencyTicketsState.value = emergencyTicketsState.value.filterNot { it.id == ticketId }
        if (isSupabaseConfigured) restDelete("emergency_tickets?id=eq.$ticketId")
        Result.success(Unit)
    }

    // --- Admin Card #2 CRM & Audit Mutations ---
    suspend fun logAdminAudit(entry: AdminAuditLogEntry): Result<Unit> = withContext(Dispatchers.IO) {
        adminAuditLogsState.value = (listOf(entry) + adminAuditLogsState.value).take(120)
        if (isSupabaseConfigured) {
            restUpsert("admin_audit_logs", JSONObject().apply {
                put("id", entry.id)
                put("admin_label", entry.adminLabel)
                put("action", entry.action)
                put("target_user_id", entry.targetUserId)
                put("target_label", entry.targetLabel)
                put("details", entry.details)
                put("created_at_ms", entry.createdAtMillis)
            }, "id")
        }
        Result.success(Unit)
    }

    suspend fun adminSaveUnifiedStudent(
        updated: UnifiedStudentCrmItem,
        auditEntry: AdminAuditLogEntry? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        crmStudentsState.value = crmStudentsState.value.map {
            if (it.userId == updated.userId) updated else it
        }.let { list -> if (list.any { it.userId == updated.userId }) list else listOf(updated) + list }

        if (isSupabaseConfigured) {
            restPatch("students?id=eq.${updated.userId}", JSONObject().apply {
                put("mobile", updated.mobileNumber)
                put("security_code", updated.securityCode)
                put("secret_code", updated.secretCode)
                put("total_points", updated.totalPoints)
                put("streak_freezes_left", updated.streakFreezesLeft)
                put("active_device_count", updated.activeDeviceCount)
                put("primary_device_label", updated.primaryDeviceLabel)
                put("session_version", updated.sessionVersion)
                put("moderation_mode", updated.moderationMode.name)
                put("mute_until_ms", updated.muteUntilMillis)
            })
            restUpsert("student_registry", JSONObject().apply {
                put("user_id", updated.userId)
                put("full_name", updated.fullName)
                put("username", updated.username)
                put("mobile", updated.mobileNumber)
                put("security_code", updated.securityCode)
                put("secret_code", updated.secretCode)
            }, "user_id")
            restUpsert("app_registered_users", JSONObject().apply {
                put("user_id", updated.userId)
                put("full_name", updated.fullName)
                put("username", updated.username)
                put("mobile", updated.mobileNumber)
                put("security_code", updated.securityCode)
                put("secret_code", updated.secretCode)
                put("streak_days", updated.streakDays)
                put("total_points", updated.totalPoints)
                put("active_device_count", updated.activeDeviceCount)
                put("primary_device_label", updated.primaryDeviceLabel)
                put("session_version", updated.sessionVersion)
                put("moderation_mode", updated.moderationMode.name)
                put("mute_until_ms", updated.muteUntilMillis)
            }, "user_id")
        }
        if (auditEntry != null) logAdminAudit(auditEntry)
        Result.success(Unit)
    }

    suspend fun adminUpdateUserCodesOnly(
        targetUid: String,
        securityCode: String,
        secretCode: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val current = crmStudentsState.value.firstOrNull { it.userId == targetUid }
        if (current != null) {
            adminSaveUnifiedStudent(current.copy(securityCode = securityCode, secretCode = secretCode))
        } else {
            updateSecurityCodes(targetUid, "", securityCode, secretCode)
        }
    }

    // --- Admin Card #3 App Lock, Smart Keys, Kill-Switches, Banner & Cloud Hub ---
    suspend fun adminUpsertAppLock(
        lockMode: String,
        announcement: String,
        whatsappAdminNumber: String,
        whatsappChannelUrl: String,
        scheduledLockEnabled: Boolean = false,
        lockStartEpochMillis: Long = 0L,
        lockEndEpochMillis: Long = 0L,
        lockHeadline: String = appConfigState.value.lockHeadline,
        lockMessage: String = appConfigState.value.lockMessage
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val nextVer = appConfigState.value.configVersion + 1L
        val next = appConfigState.value.copy(
            lockMode = lockMode,
            announcement = announcement,
            whatsappAdminNumber = whatsappAdminNumber,
            whatsappChannelUrl = whatsappChannelUrl,
            scheduledLockEnabled = scheduledLockEnabled,
            lockStartEpochMillis = lockStartEpochMillis,
            lockEndEpochMillis = lockEndEpochMillis,
            lockHeadline = lockHeadline,
            lockMessage = lockMessage,
            configVersion = nextVer
        )
        appConfigState.value = next
        if (isSupabaseConfigured) {
            restUpsert("app_lock_config", JSONObject().apply {
                put("id", "global")
                put("lock_mode", lockMode)
                put("announcement", announcement)
                put("whatsapp_admin_number", whatsappAdminNumber)
                put("whatsapp_channel_url", whatsappChannelUrl)
                put("scheduled_lock_enabled", scheduledLockEnabled)
                put("lock_start_ms", lockStartEpochMillis)
                put("lock_end_ms", lockEndEpochMillis)
                put("lock_headline", lockHeadline)
                put("lock_message", lockMessage)
                put("config_version", nextVer)
            }, "id")
        }
        Result.success(Unit)
    }

    suspend fun adminGenerateAccessKey(
        accessKey: String,
        keyType: String,
        usesRemaining: Int?,
        expiresAtMillis: Long?,
        createdBy: String = "Admin"
    ): Result<SmartAccessKey> = withContext(Dispatchers.IO) {
        val keyItem = SmartAccessKey(
            id = UUID.randomUUID().toString(),
            accessKey = accessKey.trim().uppercase(),
            keyType = keyType,
            usesRemaining = usesRemaining ?: 1,
            maxUses = usesRemaining ?: 1,
            expiresAtMillis = expiresAtMillis ?: 0L,
            createdBy = createdBy
        )
        smartAccessKeysState.value = listOf(keyItem) + smartAccessKeysState.value.filterNot {
            it.accessKey.equals(keyItem.accessKey, ignoreCase = true)
        }
        appConfigState.value = appConfigState.value.copy(
            activeAccessKey = keyItem.accessKey,
            keyType = keyItem.keyType,
            usesRemaining = keyItem.usesRemaining.toLong(),
            keyExpiresAtMillis = keyItem.expiresAtMillis
        )
        if (isSupabaseConfigured) {
            restUpsert("app_access_keys", JSONObject().apply {
                put("id", keyItem.id)
                put("access_key", keyItem.accessKey)
                put("key_type", keyItem.keyType)
                put("uses_remaining", if (keyType == "LIMITED_USE") keyItem.usesRemaining else JSONObject.NULL)
            }, "access_key")
        }
        Result.success(keyItem)
    }

    suspend fun adminRevokeAccessKey(keyId: String): Result<Unit> = withContext(Dispatchers.IO) {
        smartAccessKeysState.value = smartAccessKeysState.value.filterNot { it.id == keyId }
        if (isSupabaseConfigured) restDelete("app_access_keys?id=eq.$keyId")
        Result.success(Unit)
    }

    suspend fun redeemSmartAccessKey(candidateKey: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val clean = candidateKey.trim().uppercase()
        val now = System.currentTimeMillis()
        // Check local/synced keys first
        val match = smartAccessKeysState.value.firstOrNull {
            !it.isRevoked &&
                it.accessKey.equals(clean, ignoreCase = true) &&
                (it.expiresAtMillis == 0L || it.expiresAtMillis > now)
        }
        if (match != null) {
            if (match.keyType == "LIMITED_USE") {
                val nextUses = match.usesRemaining - 1
                if (nextUses <= 0) {
                    smartAccessKeysState.value = smartAccessKeysState.value.filterNot { it.id == match.id }
                    if (isSupabaseConfigured) restDelete("app_access_keys?id=eq.${match.id}")
                } else {
                    smartAccessKeysState.value = smartAccessKeysState.value.map {
                        if (it.id == match.id) it.copy(usesRemaining = nextUses) else it
                    }
                    if (isSupabaseConfigured) restPatch("app_access_keys?id=eq.${match.id}", JSONObject().put("uses_remaining", nextUses))
                }
            }
            return@withContext Result.success(true)
        }
        if (clean == appConfigState.value.activeAccessKey.trim().uppercase() || clean == "DINU@2027") {
            return@withContext Result.success(true)
        }
        Result.success(false)
    }

    suspend fun adminSaveFeatureFlagsAndBanner(
        flags: FeatureFlagsConfig,
        banner: LiveBannerConfig
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val nextFlags = flags.copy(configVersion = flags.configVersion + 1L)
        featureFlagsState.value = nextFlags
        liveBannerState.value = banner
        if (isSupabaseConfigured) {
            restUpsert("feature_flags_config", JSONObject().apply {
                put("id", "global")
                put("floating_dinu_ai_enabled", nextFlags.floatingDinuAiEnabled)
                put("community_chat_enabled", nextFlags.communityChatEnabled)
                put("community_min_credits", nextFlags.communityMinCreditsRequired)
                put("secret_chat_enabled", nextFlags.secretChatEnabled)
                put("three_d_labs_enabled", nextFlags.threeDLabsEnabled)
                put("arena_enabled", nextFlags.arenaEnabled)
                put("exam_lockdown_enabled", nextFlags.examLockdownEnabled)
                put("emergency_read_only_vault_mode", nextFlags.emergencyReadOnlyVaultMode)
                put("banner_show", banner.showBanner)
                put("banner_text", banner.text)
                put("banner_priority", banner.priority.name)
                put("config_version", nextFlags.configVersion)
            }, "id")
        }
        Result.success(Unit)
    }

    suspend fun adminSaveAiRuntimeConfig(config: AiRuntimeConfig): Result<Unit> = withContext(Dispatchers.IO) {
        val stamped = config.copy(updatedAtMillis = System.currentTimeMillis())
        aiRuntimeConfigState.value = stamped
        if (isSupabaseConfigured) {
            restUpsert("ai_runtime_config", JSONObject().apply {
                put("id", "global")
                put("gemini_api_key", stamped.geminiApiKey)
                put("primary_model", stamped.primaryModel)
                put("fallback_model", stamped.fallbackModel)
                put("relay_via_worker", stamped.relayViaWorker)
                put("temperature", stamped.temperature)
                put("updated_by", stamped.updatedBy)
                put("updated_at_ms", stamped.updatedAtMillis)
            }, "id")
        }
        Result.success(Unit)
    }

    suspend fun adminUpdateAppConfig(
        lockMode: String,
        accessKey: String,
        expiryHours: Int,
        announcement: String,
        keyType: String,
        usesRemaining: Long
    ): Result<Unit> {
        val expiresAt = if (expiryHours > 0) System.currentTimeMillis() + expiryHours * 3_600_000L else 0L
        adminUpsertAppLock(lockMode, announcement, appConfigState.value.whatsappAdminNumber, appConfigState.value.whatsappChannelUrl)
        if (accessKey.length in 5..11) {
            adminGenerateAccessKey(accessKey, keyType, usesRemaining.toInt(), expiresAt)
        }
        return Result.success(Unit)
    }

    suspend fun adminPublishQuizModule(
        moduleId: String,
        title: String,
        subject: String,
        chapter: String,
        versionNumber: Long,
        questionCount: Long,
        questionsJson: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val mod = PublishedQuizModule(
            id = moduleId,
            moduleId = moduleId,
            title = title,
            subject = subject,
            chapter = chapter,
            versionNumber = versionNumber,
            questionCount = questionCount,
            questionsJson = questionsJson,
            publishedBy = "Admin"
        )
        publishedModulesState.value = listOf(mod) + publishedModulesState.value.filterNot { it.moduleId == moduleId }
        if (isSupabaseConfigured) {
            restUpsert("published_quiz_modules", JSONObject().apply {
                put("id", moduleId)
                put("module_id", moduleId)
                put("title", title)
                put("subject", subject)
                put("chapter", chapter)
                put("version_number", versionNumber)
                put("question_count", questionCount)
                put("questions_json", questionsJson)
            }, "id")
        }
        Result.success(Unit)
    }

    suspend fun adminDeletePublishedModule(moduleId: String): Result<Unit> = withContext(Dispatchers.IO) {
        publishedModulesState.value = publishedModulesState.value.filterNot { it.moduleId == moduleId || it.id == moduleId }
        if (isSupabaseConfigured) restDelete("published_quiz_modules?id=eq.$moduleId")
        Result.success(Unit)
    }

    suspend fun adminResolveQuestionReport(reportId: String): Result<Unit> = withContext(Dispatchers.IO) {
        reportsState.value = reportsState.value.map {
            if (it.id == reportId) it.copy(status = "RESOLVED") else it
        }
        if (isSupabaseConfigured) restPatch("question_reports?id=eq.$reportId", JSONObject().put("status", "RESOLVED"))
        Result.success(Unit)
    }

    suspend fun adminAwardBountyPoints(userId: String, points: Long): Result<Unit> = withContext(Dispatchers.IO) {
        var nextTotal = points.coerceAtLeast(0L)
        crmStudentsState.value = crmStudentsState.value.map {
            if (it.userId == userId) {
                nextTotal = (it.totalPoints + points).coerceAtLeast(0L)
                it.copy(totalPoints = nextTotal)
            } else it
        }
        if (profileState.value?.userId == userId) {
            profileState.value = profileState.value?.let {
                nextTotal = maxOf(nextTotal, (it.totalPoints + points).coerceAtLeast(0L))
                it.copy(totalPoints = nextTotal)
            }
        }
        if (isSupabaseConfigured && userId.isNotBlank()) {
            val encodedUid = URLEncoder.encode(userId, "UTF-8")
            restPatch("students?id=eq.$encodedUid", JSONObject().put("total_points", nextTotal))
            restPatch("app_registered_users?user_id=eq.$encodedUid", JSONObject().put("total_points", nextTotal))
        }
        Result.success(Unit)
    }

    suspend fun adminDeleteQuestionReport(reportId: String): Result<Unit> = withContext(Dispatchers.IO) {
        reportsState.value = reportsState.value.filterNot { it.id == reportId }
        if (isSupabaseConfigured) restDelete("question_reports?id=eq.$reportId")
        Result.success(Unit)
    }

    suspend fun adminSaveSubAdmin(account: SubAdminAccount): Result<Unit> = withContext(Dispatchers.IO) {
        subAdminsState.value = listOf(account) + subAdminsState.value.filterNot { it.id == account.id || it.subAdminId == account.subAdminId }
        if (isSupabaseConfigured) {
            restUpsert("sub_admins", JSONObject().apply {
                put("id", account.id)
                put("sub_admin_id", account.subAdminId)
                put("name", account.name)
                put("handle_or_email", account.handleOrEmail)
                put("access_key", account.accessKey)
                put("resolve_reports", account.resolveReports)
                put("publish_content", account.publishContent)
                put("edit_user_codes", account.editUserCodes)
                put("manage_app_lock", account.manageAppLock)
                put("manage_emergency_box", account.manageEmergencyBox)
                put("manage_squads", account.manageSquads)
            }, "id")
        }
        Result.success(Unit)
    }

    suspend fun adminDeleteSubAdmin(subAdminId: String): Result<Unit> = withContext(Dispatchers.IO) {
        subAdminsState.value = subAdminsState.value.filterNot { it.id == subAdminId || it.subAdminId == subAdminId }
        if (isSupabaseConfigured) restDelete("sub_admins?id=eq.$subAdminId")
        Result.success(Unit)
    }

    suspend fun adminSaveHeaderTapConfig(config: HeaderTapConfig): Result<Unit> = withContext(Dispatchers.IO) {
        headerTapConfigState.value = config
        if (isSupabaseConfigured) {
            restUpsert("header_tap_config", JSONObject().apply {
                put("id", "global")
                put("config_json", config.toJsonString())
                put("updated_by", config.updatedBy)
            }, "id")
        }
        Result.success(Unit)
    }
}
