package com.example.data.remote

import com.example.data.local.CommunityMessageEntity
import com.example.data.local.DinuVaultDao
import com.example.data.model.CommunityMessage
import com.example.data.model.ShieldTier
import com.example.data.model.Timestamp
import com.example.data.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.UUID

/**
 * Local-First (0ms Optimistic + Room DB) + Cloud Sync (Supabase + Cloudflare Worker) repository
 * for Global NEET 2027 Community Chat. Never drops or hides sent messages even offline or on slow cloud.
 */
class CommunityRepository(
    private val vaultDao: DinuVaultDao,
    private val supabaseRepo: DinuFirestoreRepository,
    private val workerClient: CloudflareWorkerClient
) {
    private val optimisticOverlay = MutableStateFlow<Map<String, CommunityMessage>>(emptyMap())

    fun observeMessages(): Flow<List<CommunityMessage>> {
        return combine(
            vaultDao.observeCommunityMessages(),
            optimisticOverlay
        ) { roomList, optimisticMap ->
            val merged = LinkedHashMap<String, CommunityMessage>(roomList.size + optimisticMap.size)
            roomList.forEach { ent ->
                merged[ent.id] = ent.toModel()
            }
            optimisticMap.values.forEach { opt ->
                val existing = merged[opt.id]
                if (existing == null || existing.deliveryStatus != "SENT" || opt.deliveryStatus == "SENT") {
                    merged[opt.id] = opt
                }
            }
            merged.values.sortedBy { it.createdAt?.seconds ?: 0L }
        }
    }

    suspend fun sendMessage(
        profile: UserProfile,
        senderName: String,
        text: String,
        subjectTag: String = "General",
        aiGenerated: Boolean = false,
        replyTo: CommunityMessage? = null,
        mediaType: String = "",
        mediaId: String = "",
        mediaSizeMb: Double = 0.0,
        expiresAtMillis: Long = 0L
    ): CommunityMessage {
        val msgId = UUID.randomUUID().toString()
        val nowMs = System.currentTimeMillis()
        val nowTs = Timestamp(seconds = nowMs / 1000L, nanoseconds = ((nowMs % 1000L) * 1_000_000L).toInt())
        val mediaPurgeAt = if (mediaType.isNotBlank()) nowMs + 90_000L else 0L

        val initialMsg = CommunityMessage(
            id = msgId,
            userId = profile.userId,
            username = profile.username.ifBlank { "aspirant" },
            senderName = senderName.ifBlank { profile.username.ifBlank { "NEET Aspirant" } },
            shieldTier = profile.shieldTier.ifBlank { ShieldTier.BRONZE.name },
            text = text,
            subjectTag = subjectTag.ifBlank { "General" },
            aiGenerated = aiGenerated,
            replyToId = replyTo?.id.orEmpty(),
            replyToUsername = replyTo?.username.orEmpty(),
            replyToPreview = replyTo?.text.orEmpty(),
            mediaType = mediaType,
            mediaId = mediaId,
            mediaSizeMb = mediaSizeMb,
            mediaPurgeAtMillis = mediaPurgeAt,
            expiresAtMillis = expiresAtMillis,
            deliveryStatus = "SYNCING",
            createdAt = nowTs
        )

        // 1. 0ms Optimistic UI + Room DB insert
        optimisticOverlay.update { it + (msgId to initialMsg) }
        runCatching { vaultDao.upsertCommunityMessage(initialMsg.toEntity()) }

        // 2. Sync to Supabase & Cloudflare Worker on IO
        val finalStatus = withContext(Dispatchers.IO) {
            val supaOk = runCatching {
                supabaseRepo.postCommunityMessageAdvanced(
                    profile = profile,
                    text = text,
                    aiGenerated = aiGenerated,
                    replyToId = replyTo?.id.orEmpty(),
                    replyToUsername = replyTo?.username.orEmpty(),
                    replyToPreview = replyTo?.text.orEmpty(),
                    mediaType = mediaType,
                    mediaId = mediaId,
                    mediaSizeMb = mediaSizeMb,
                    expiresAtMillis = expiresAtMillis,
                    explicitId = msgId,
                    subjectTag = subjectTag,
                    senderName = initialMsg.senderName
                ).isSuccess
            }.getOrDefault(false)

            val workerOk = runCatching {
                workerClient.syncCommunityMessage(
                    id = msgId,
                    senderId = initialMsg.userId,
                    senderName = initialMsg.senderName,
                    username = initialMsg.username,
                    senderBadge = initialMsg.shieldTier,
                    messageText = initialMsg.text,
                    subjectTag = initialMsg.subjectTag,
                    isAiReply = initialMsg.aiGenerated,
                    replyToId = initialMsg.replyToId,
                    upvotes = initialMsg.upvotes,
                    isPinned = initialMsg.isPinned,
                    createdAtMillis = nowMs
                ).isSuccess
            }.getOrDefault(false)

            if (supaOk || workerOk) "SENT" else "CACHED"
        }

        val updated = initialMsg.copy(deliveryStatus = finalStatus)
        optimisticOverlay.update { it + (msgId to updated) }
        runCatching { vaultDao.updateCommunityDeliveryStatus(msgId, finalStatus) }
        return updated
    }

    suspend fun syncFromCloud(fallbackProfile: UserProfile): Boolean = withContext(Dispatchers.IO) {
        var anySynced = false
        runCatching {
            // Retry any cached/pending local messages first
            val localSnap = vaultDao.getCommunityMessagesSnapshot()
            localSnap.filter { it.deliveryStatus != "SENT" }.forEach { pending ->
                val prof = UserProfile(
                    userId = pending.userId.ifBlank { fallbackProfile.userId },
                    username = pending.username.ifBlank { fallbackProfile.username },
                    shieldTier = pending.shieldTier
                )
                val okSupa = runCatching {
                    supabaseRepo.postCommunityMessageAdvanced(
                        profile = prof,
                        text = pending.text,
                        aiGenerated = pending.aiGenerated,
                        replyToId = pending.replyToId,
                        replyToUsername = pending.replyToUsername,
                        replyToPreview = pending.replyToPreview,
                        mediaType = pending.mediaType,
                        mediaId = pending.mediaId,
                        mediaSizeMb = pending.mediaSizeMb,
                        expiresAtMillis = pending.expiresAtMillis,
                        explicitId = pending.id,
                        subjectTag = pending.subjectTag,
                        senderName = pending.senderName,
                        upvotes = pending.upvotes,
                        isPinned = pending.isPinned
                    ).isSuccess
                }.getOrDefault(false)
                val okWorker = runCatching {
                    workerClient.syncCommunityMessage(
                        id = pending.id,
                        senderId = pending.userId,
                        senderName = pending.senderName,
                        username = pending.username,
                        senderBadge = pending.shieldTier,
                        messageText = pending.text,
                        subjectTag = pending.subjectTag,
                        isAiReply = pending.aiGenerated,
                        replyToId = pending.replyToId,
                        upvotes = pending.upvotes,
                        isPinned = pending.isPinned,
                        createdAtMillis = pending.createdAtMillis
                    ).isSuccess
                }.getOrDefault(false)
                if (okSupa || okWorker) {
                    anySynced = true
                    val sentEnt = pending.copy(deliveryStatus = "SENT")
                    vaultDao.upsertCommunityMessage(sentEnt)
                    optimisticOverlay.update { it + (pending.id to sentEnt.toModel()) }
                }
            }

            // Pull cloud messages and ID-merge without wiping local unsynced messages
            val remoteList = supabaseRepo.fetchCommunityMessagesOnce().getOrNull()
            if (remoteList != null) {
                anySynced = true
                if (remoteList.isNotEmpty()) {
                    val existingById = vaultDao.getCommunityMessagesSnapshot().associateBy { it.id }
                    val mergedEntities = remoteList.map { remote ->
                        val local = existingById[remote.id]
                        if (local != null) {
                            remote.copy(
                                senderName = remote.senderName.ifBlank { local.senderName },
                                subjectTag = if (remote.subjectTag == "General" && local.subjectTag != "General") local.subjectTag else remote.subjectTag,
                                replyToId = remote.replyToId.ifBlank { local.replyToId },
                                replyToUsername = remote.replyToUsername.ifBlank { local.replyToUsername },
                                replyToPreview = remote.replyToPreview.ifBlank { local.replyToPreview },
                                mediaType = remote.mediaType.ifBlank { local.mediaType },
                                mediaId = remote.mediaId.ifBlank { local.mediaId },
                                mediaSizeMb = if (remote.mediaSizeMb > 0.0) remote.mediaSizeMb else local.mediaSizeMb,
                                mediaPurgeAtMillis = if (remote.mediaPurgeAtMillis > 0L) remote.mediaPurgeAtMillis else local.mediaPurgeAtMillis,
                                expiresAtMillis = if (remote.expiresAtMillis > 0L) remote.expiresAtMillis else local.expiresAtMillis,
                                likedByUids = if (remote.likedByUids.isNotEmpty()) remote.likedByUids else parseStringListJson(local.likedByJson),
                                reportedByUids = if (remote.reportedByUids.isNotEmpty()) remote.reportedByUids else parseStringListJson(local.reportedByJson),
                                upvotes = maxOf(remote.upvotes, local.upvotes),
                                isPinned = remote.isPinned || local.isPinned,
                                deliveryStatus = "SENT"
                            ).toEntity()
                        } else {
                            remote.copy(deliveryStatus = "SENT").toEntity()
                        }
                    }
                    vaultDao.upsertCommunityMessages(mergedEntities)
                }
            }
        }
        anySynced
    }

    suspend fun toggleUpvote(msg: CommunityMessage, myUid: String) {
        val nextLiked = if (msg.likedByUids.contains(myUid)) {
            msg.likedByUids - myUid
        } else {
            (msg.likedByUids + myUid).distinct()
        }
        val updated = msg.copy(likedByUids = nextLiked, upvotes = nextLiked.size)
        optimisticOverlay.update { it + (msg.id to updated) }
        runCatching { vaultDao.upsertCommunityMessage(updated.toEntity()) }
        withContext(Dispatchers.IO) {
            runCatching { supabaseRepo.toggleCommunityMessageLike(msg) }
        }
    }

    suspend fun reportMessage(msg: CommunityMessage, myUid: String): Boolean {
        val nextReports = (msg.reportedByUids + myUid).distinct()
        val autoDeleted = nextReports.size >= 3
        if (autoDeleted) {
            optimisticOverlay.update { it - msg.id }
            runCatching { vaultDao.deleteCommunityMessageById(msg.id) }
        } else {
            val updated = msg.copy(reportedByUids = nextReports)
            optimisticOverlay.update { it + (msg.id to updated) }
            runCatching { vaultDao.upsertCommunityMessage(updated.toEntity()) }
        }
        withContext(Dispatchers.IO) {
            runCatching { supabaseRepo.reportCommunityMessage(msg) }
        }
        return autoDeleted
    }

    suspend fun adminPinMessage(msgId: String, pin: Boolean) {
        optimisticOverlay.update { map ->
            val cur = map[msgId]
            if (cur != null) map + (msgId to cur.copy(isPinned = pin)) else map
        }
        runCatching {
            val snap = vaultDao.getCommunityMessagesSnapshot().firstOrNull { it.id == msgId }
            if (snap != null) {
                vaultDao.upsertCommunityMessage(snap.copy(isPinned = pin))
            }
        }
        withContext(Dispatchers.IO) {
            runCatching { supabaseRepo.adminPinCommunityMessage(msgId, pin) }
        }
    }

    suspend fun deleteMessageForEveryone(msgId: String) {
        optimisticOverlay.update { it - msgId }
        runCatching { vaultDao.deleteCommunityMessageById(msgId) }
        withContext(Dispatchers.IO) {
            runCatching { supabaseRepo.deleteCommunityMessageForEveryone(msgId) }
        }
    }

    private fun CommunityMessage.toEntity(): CommunityMessageEntity {
        val tsMillis = createdAt?.seconds?.times(1000L) ?: System.currentTimeMillis()
        return CommunityMessageEntity(
            id = id,
            userId = userId,
            username = username,
            senderName = senderName,
            shieldTier = shieldTier,
            text = text,
            roomTag = roomTag,
            subjectTag = subjectTag,
            aiGenerated = aiGenerated,
            replyToId = replyToId,
            replyToUsername = replyToUsername,
            replyToPreview = replyToPreview,
            isPinned = isPinned,
            mediaType = mediaType,
            mediaId = mediaId,
            mediaSizeMb = mediaSizeMb,
            mediaPurgeAtMillis = mediaPurgeAtMillis,
            expiresAtMillis = expiresAtMillis,
            likedByJson = JSONArray(likedByUids).toString(),
            reportedByJson = JSONArray(reportedByUids).toString(),
            upvotes = upvotes,
            deliveryStatus = deliveryStatus,
            createdAtMillis = tsMillis
        )
    }

    private fun CommunityMessageEntity.toModel(): CommunityMessage {
        return CommunityMessage(
            id = id,
            userId = userId,
            username = username,
            senderName = senderName,
            shieldTier = shieldTier,
            text = text,
            roomTag = roomTag,
            subjectTag = subjectTag,
            aiGenerated = aiGenerated,
            replyToId = replyToId,
            replyToUsername = replyToUsername,
            replyToPreview = replyToPreview,
            isPinned = isPinned,
            mediaType = mediaType,
            mediaId = mediaId,
            mediaSizeMb = mediaSizeMb,
            mediaPurgeAtMillis = mediaPurgeAtMillis,
            expiresAtMillis = expiresAtMillis,
            likedByUids = parseStringListJson(likedByJson),
            reportedByUids = parseStringListJson(reportedByJson),
            upvotes = upvotes,
            deliveryStatus = deliveryStatus,
            createdAt = Timestamp(seconds = createdAtMillis / 1000L, nanoseconds = 0)
        )
    }

    private fun parseStringListJson(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        }.getOrDefault(emptyList())
    }
}
