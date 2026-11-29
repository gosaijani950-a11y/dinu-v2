package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AdminUserRow
import com.example.data.model.AppConfig
import com.example.data.model.CommunityMessage
import com.example.data.model.CommunitySettings
import com.example.data.model.DuelMatch
import com.example.data.model.EmergencyTicket
import com.example.data.model.HeaderTapConfig
import com.example.data.model.PublishedQuizModule
import com.example.data.model.QuestionReport
import com.example.data.model.QuizActivityLog
import com.example.data.model.SecretMessage
import com.example.data.model.SecretRoom
import com.example.data.model.ShieldTier
import com.example.data.model.Squad
import com.example.data.model.SubAdminAccount
import com.example.data.model.UserPrivateSecurity
import com.example.data.model.UserProfile
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class DinuFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing cloud storage.")

    private fun <T> Flow<T>.wrapFirestoreCatch(op: OperationType, path: String, expectedUid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    suspend fun ensureUserInitialized(
        uid: String,
        displayName: String,
        email: String
    ): Result<Unit> {
        val profilePath = "users/$uid"
        val securityPath = "users/$uid/private/security"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "UID mismatch" }

            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val safeName = displayName.ifBlank { "NEET Aspirant" }.take(80)
            val rawHandle = (email.substringBefore("@").ifBlank { safeName.lowercase().replace(" ", "_") })
                .replace(Regex("[^a-zA-Z0-9_]"), "")
                .take(24)
            val safeHandle = when {
                rawHandle.isBlank() -> "dinu_${uid.take(6)}"
                rawHandle.length < 2 -> "${rawHandle}_neet"
                else -> rawHandle
            }

            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "username" to safeHandle,
                    "fullName" to safeName,
                    "shieldTier" to ShieldTier.BRONZE.name,
                    "shieldProtectorsLeft" to ShieldTier.BRONZE.monthlyProtectors.toLong(),
                    "streakDays" to 1L,
                    "totalPoints" to 0L,
                    "totalCorrect" to 0L,
                    "totalWrong" to 0L,
                    "examTarget" to "NEET_2027",
                    "presenceOnline" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()
            } else {
                userRef.update(
                    mapOf(
                        "presenceOnline" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val secRef = userRef.collection("private").document("security")
            val secSnap = secRef.get().await()
            if (!secSnap.exists()) {
                val secPayload = mapOf(
                    "userId" to uid,
                    "email" to email.take(160),
                    "mobileNumber" to "",
                    "securityCode" to "4829",
                    "secretCode" to "NEET27",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                secRef.set(secPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$profilePath / $securityPath")
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val activeUid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(OperationType.GET, path, activeUid)
        )
    }

    fun observePrivateSecurity(uid: String): Flow<UserPrivateSecurity?> = flow {
        val activeUid = requireUserId()
        val path = "users/$uid/private/security"
        emitAll(
            db.collection("users").document(uid).collection("private").document("security")
                .snapshots()
                .map { it.toObject(UserPrivateSecurity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(OperationType.GET, path, activeUid)
        )
    }

    fun observeQuizActivityLogs(): Flow<List<QuizActivityLog>> = flow {
        val activeUid = requireUserId()
        val path = "quiz_activity_logs"
        emitAll(
            db.collection(path)
                .whereEqualTo("examTarget", "NEET_2027")
                .limit(300)
                .snapshots()
                .map { snap ->
                    snap.toObjects(QuizActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreCatch(OperationType.LIST, path, activeUid)
        )
    }

    fun observeSquads(): Flow<List<Squad>> = flow {
        val activeUid = requireUserId()
        val path = "squads"
        emitAll(
            db.collection(path)
                .whereEqualTo("examTarget", "NEET_2027")
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Squad::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.totalScore }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, activeUid)
        )
    }

    fun observeWaitingAndMyDuels(uid: String): Flow<List<DuelMatch>> = flow {
        val activeUid = requireUserId()
        val path = "duels"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "WAITING")
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DuelMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, activeUid)
        )
    }

    fun observeMyActiveDuels(uid: String): Flow<List<DuelMatch>> = flow {
        val activeUid = requireUserId()
        val path = "duels"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DuelMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, activeUid)
        )
    }

    fun observeCommunityMessages(): Flow<List<CommunityMessage>> = flow {
        val activeUid = requireUserId()
        val path = "community_messages"
        emitAll(
            db.collection(path)
                .whereEqualTo("roomTag", "NEET_2027_GLOBAL")
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, activeUid)
        )
    }

    fun observeCommunitySettings(): Flow<CommunitySettings> = flow {
        val activeUid = requireUserId()
        val path = "community_settings/global"
        emitAll(
            db.collection("community_settings").document("global")
                .snapshots()
                .map { snap ->
                    snap.toObject(CommunitySettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: CommunitySettings()
                }
                .wrapFirestoreCatch(OperationType.GET, path, activeUid)
        )
    }

    suspend fun adminUpdateCommunitySettings(settings: CommunitySettings): Result<Unit> {
        val path = "community_settings/global"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "isLocked" to settings.isLocked,
                "globalSelfDestructEnabled" to settings.globalSelfDestructEnabled,
                "globalSelfDestructSeconds" to settings.globalSelfDestructSeconds.coerceIn(5L, 86400L),
                "slowModeSeconds" to settings.slowModeSeconds.coerceIn(0, 3600),
                "blockedCommunityUids" to settings.blockedCommunityUids.distinct(),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("community_settings").document("global").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMySecretRooms(uid: String): Flow<List<SecretRoom>> = flow {
        val activeUid = requireUserId()
        val path = "secret_rooms"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SecretRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, activeUid)
        )
    }

    fun observePomodoroPods(): Flow<List<SecretRoom>> = flow {
        val activeUid = requireUserId()
        val path = "secret_rooms"
        emitAll(
            db.collection(path)
                .whereEqualTo("roomMode", "POMODORO_POD")
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SecretRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, activeUid)
        )
    }

    fun observeSecretMessages(roomId: String, uid: String): Flow<List<SecretMessage>> = flow {
        val activeUid = requireUserId()
        val path = "secret_rooms/$roomId/messages"
        emitAll(
            db.collection("secret_rooms").document(roomId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .limit(150)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SecretMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, activeUid)
        )
    }

    fun observeMyReports(uid: String): Flow<List<QuestionReport>> = flow {
        val activeUid = requireUserId()
        val path = "question_reports"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(QuestionReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, activeUid)
        )
    }

    fun observeAppConfig(): Flow<AppConfig?> = flow {
        val activeUid = requireUserId()
        val path = "app_config/global"
        emitAll(
            db.collection("app_config").document("global")
                .snapshots()
                .map { it.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreCatch(OperationType.GET, path, activeUid)
        )
    }

    fun observeHeaderTapConfig(): Flow<HeaderTapConfig?> = flow {
        val activeUid = requireUserId()
        val path = "app_ui_tap_config/global"
        emitAll(
            db.collection("app_ui_tap_config").document("global")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else {
                        val rawBindings = snap.get("bindings") as? Map<*, *>
                        val updatedBy = snap.getString("updatedBy") ?: ""
                        HeaderTapConfig.fromFirestoreMap(rawBindings, updatedBy)
                    }
                }
                .wrapFirestoreCatch(OperationType.GET, path, activeUid)
        )
    }

    // --- Admin-only Queries ---
    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        val activeUid = requireUserId()
        val path = "users"
        emitAll(
            db.collection(path)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.totalPoints }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, activeUid)
        )
    }

    suspend fun enrichAdminUserRows(profiles: List<UserProfile>): List<AdminUserRow> {
        return profiles.map { prof ->
            val sec = try {
                db.collection("users").document(prof.userId)
                    .collection("private").document("security").get().await()
                    .toObject(UserPrivateSecurity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } catch (_: Exception) {
                null
            }
            AdminUserRow(
                profile = prof,
                mobileNumber = sec?.mobileNumber.orEmpty(),
                securityCode = sec?.securityCode ?: "4829",
                secretCode = sec?.secretCode ?: "NEET27"
            )
        }
    }

    fun observeEmergencyTicketsForAdmin(): Flow<List<EmergencyTicket>> = flow {
        val activeUid = requireUserId()
        val path = "emergency_tickets"
        emitAll(
            db.collection(path)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(EmergencyTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, activeUid)
        )
    }

    fun observeAllReportsForAdmin(): Flow<List<QuestionReport>> = flow {
        val activeUid = requireUserId()
        val path = "question_reports"
        emitAll(
            db.collection(path)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(QuestionReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, activeUid)
        )
    }

    // --- Mutations ---
    suspend fun recordQuizSubmission(
        profile: UserProfile,
        correct: Int,
        wrong: Int,
        scoreDelta: Int,
        squadName: String
    ): Result<ShieldTier> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userPath = "users/$uid"
        val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val logPath = "quiz_activity_logs/$logId"
        return try {
            val newCorrect = (profile.totalCorrect + correct).coerceAtLeast(0L)
            val newWrong = (profile.totalWrong + wrong).coerceAtLeast(0L)
            val newPoints = (profile.totalPoints + scoreDelta).coerceAtLeast(0L)
            val totalAttempted = newCorrect + newWrong
            val newAcc = if (totalAttempted <= 0L) 0 else ((newCorrect * 100L) / totalAttempted).toInt()

            val oldTier = ShieldTier.fromString(profile.shieldTier)
            var nextTier = ShieldTier.evaluateTier(newPoints.toInt(), newAcc)
            var protectorsLeft = profile.shieldProtectorsLeft

            if (nextTier.ordinal < oldTier.ordinal) {
                if (protectorsLeft > 0L) {
                    protectorsLeft -= 1L
                    nextTier = oldTier // Monthly Shield Protector saved rank!
                }
            } else if (nextTier.ordinal > oldTier.ordinal) {
                protectorsLeft = nextTier.monthlyProtectors.toLong()
            }

            db.collection("users").document(uid).update(
                mapOf(
                    "totalPoints" to newPoints,
                    "totalCorrect" to newCorrect,
                    "totalWrong" to newWrong,
                    "shieldTier" to nextTier.name,
                    "shieldProtectorsLeft" to protectorsLeft,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val safeUsername = profile.username.ifBlank { "aspirant" }
                .let { if (it.length < 2) "${it}_1" else it }
                .take(40)
            val logPayload = mapOf(
                "userId" to uid,
                "username" to safeUsername,
                "squadId" to profile.squadId.ifBlank { null },
                "squadName" to squadName.ifBlank { null },
                "shieldTier" to nextTier.name,
                "correctCount" to correct.coerceIn(0, 300).toLong(),
                "wrongCount" to wrong.coerceIn(0, 300).toLong(),
                "scoreDelta" to scoreDelta.coerceIn(-300, 1200).toLong(),
                "examTarget" to "NEET_2027",
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            db.collection("quiz_activity_logs").document(logId).set(logPayload).await()

            if (profile.squadId.isNotBlank()) {
                try {
                    db.collection("squads").document(profile.squadId).update(
                        mapOf(
                            "totalScore" to FieldValue.increment(scoreDelta.coerceAtLeast(0).toLong()),
                            "totalCorrect" to FieldValue.increment(correct.coerceAtLeast(0).toLong()),
                            "totalAttempts" to FieldValue.increment((correct + wrong).coerceAtLeast(0).toLong()),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) {
                    // Non-fatal if squad was deleted or membership changed
                }
            }

            Result.success(nextTier)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$userPath | $logPath")
            Result.failure(e)
        }
    }

    suspend fun resetMonthlyShieldProtectors(uid: String, tier: ShieldTier): Result<Unit> {
        val userPath = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "UID mismatch" }
            db.collection("users").document(uid).update(
                mapOf(
                    "shieldProtectorsLeft" to tier.monthlyProtectors.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun createSquad(name: String, profile: UserProfile): Result<Squad> {
        val squadId = "sq_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "squads/$squadId"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(60)
            require(cleanName.length >= 2) { "Squad name must be at least 2 characters" }
            val invite = "DN${UUID.randomUUID().toString().take(4).uppercase()}"
            val payload = mapOf(
                "name" to cleanName,
                "inviteCode" to invite,
                "leaderUid" to uid,
                "memberUids" to listOf(uid),
                "totalScore" to profile.totalPoints,
                "totalCorrect" to profile.totalCorrect,
                "totalAttempts" to (profile.totalCorrect + profile.totalWrong),
                "examTarget" to "NEET_2027",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("squads").document(squadId).set(payload).await()
            db.collection("users").document(uid).update(
                mapOf("squadId" to squadId, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(
                Squad(
                    id = squadId,
                    name = cleanName,
                    inviteCode = invite,
                    leaderUid = uid,
                    memberUids = listOf(uid),
                    totalScore = profile.totalPoints
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinSquadByCode(inviteCode: String): Result<String> {
        val path = "squads"
        return try {
            val uid = requireUserId()
            val code = inviteCode.trim().uppercase()
            val snap = db.collection("squads")
                .whereEqualTo("examTarget", "NEET_2027")
                .limit(50)
                .get()
                .await()
            val match = snap.toObjects(Squad::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .firstOrNull { it.inviteCode.equals(code, ignoreCase = true) }
                ?: return Result.failure(IllegalArgumentException("No squad found with code $code"))

            if (match.memberUids.size >= 10) {
                return Result.failure(IllegalStateException("Squad already has max 10 members."))
            }
            if (!match.memberUids.contains(uid)) {
                db.collection("squads").document(match.id).update(
                    mapOf(
                        "memberUids" to (match.memberUids + uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            db.collection("users").document(uid).update(
                mapOf("squadId" to match.id, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(match.name)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createDuel(hostName: String, topic: String): Result<String> {
        val duelId = "duel_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "duels/$duelId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "hostUid" to uid,
                "hostName" to hostName.take(60),
                "participantUids" to listOf(uid),
                "topic" to topic.take(80),
                "status" to "WAITING",
                "hostScore" to 0L,
                "guestScore" to 0L,
                "examTarget" to "NEET_2027",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("duels").document(duelId).set(payload).await()
            Result.success(duelId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinDuel(duel: DuelMatch, guestName: String): Result<Unit> {
        val path = "duels/${duel.id}"
        return try {
            val uid = requireUserId()
            if (duel.hostUid == uid) return Result.success(Unit)
            db.collection("duels").document(duel.id).update(
                mapOf(
                    "guestUid" to uid,
                    "guestName" to guestName.take(60),
                    "participantUids" to listOf(duel.hostUid, uid),
                    "status" to "ACTIVE",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitDuelScore(duel: DuelMatch, myScore: Long): Result<Unit> {
        val path = "duels/${duel.id}"
        return try {
            val uid = requireUserId()
            val isHost = duel.hostUid == uid
            val updates = if (isHost) {
                mapOf(
                    "hostScore" to myScore,
                    "status" to if (duel.guestScore > 0L) "FINISHED" else "ACTIVE",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "guestScore" to myScore,
                    "status" to "FINISHED",
                    "winnerUid" to if (myScore >= duel.hostScore) uid else duel.hostUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection("duels").document(duel.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun postCommunityMessage(
        profile: UserProfile,
        text: String,
        aiGenerated: Boolean = false
    ): Result<Unit> {
        return postCommunityMessageAdvanced(
            profile = profile,
            text = text,
            aiGenerated = aiGenerated
        ).map { Unit }
    }

    /**
     * Ultra-Advanced Community Message Publisher:
     * - Supports WhatsApp-style Quote-Replies (mandatory for @dinu AI replies)
     * - Enforces compulsory un-bypassable 90-second server auto-purge on ALL media/PDF/voice uploads
     * - Supports Admin Global or User Personal self-destruct timers
     */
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
        expiresAtMillis: Long = 0L
    ): Result<String> {
        val msgId = "cm_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "community_messages/$msgId"
        return try {
            val uid = requireUserId()
            val clean = text.trim()
            require(clean.isNotEmpty() || mediaId.isNotBlank()) { "Message cannot be empty" }
            val now = System.currentTimeMillis()
            // Compulsory 90s server auto-purge for all Photo, Video, PDF & Voice attachments
            val purgeAt = if (mediaType.isNotBlank()) now + 90_000L else 0L

            val payload = mapOf(
                "userId" to uid,
                "username" to (if (aiGenerated) "DINU AI" else profile.username.take(40)),
                "shieldTier" to (if (aiGenerated) ShieldTier.AIIMS_ELITE.name else profile.shieldTier),
                "text" to clean,
                "roomTag" to "NEET_2027_GLOBAL",
                "aiGenerated" to aiGenerated,
                "replyToId" to replyToId,
                "replyToUsername" to replyToUsername,
                "replyToPreview" to replyToPreview.take(140),
                "isPinned" to false,
                "mediaType" to mediaType,
                "mediaId" to mediaId,
                "mediaSizeMb" to mediaSizeMb,
                "mediaPurgeAtMillis" to purgeAt,
                "expiresAtMillis" to expiresAtMillis,
                "likedByUids" to emptyList<String>(),
                "reportedByUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("community_messages").document(msgId).set(payload).await()
            Result.success(msgId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCommunityMessageLike(msg: CommunityMessage): Result<Unit> {
        val path = "community_messages/${msg.id}"
        return try {
            val uid = requireUserId()
            val updated = if (msg.likedByUids.contains(uid)) {
                msg.likedByUids - uid
            } else {
                (msg.likedByUids + uid).distinct()
            }
            db.collection("community_messages").document(msg.id)
                .update("likedByUids", updated).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Reports a community message. If unique reports reach >= 3, automatically deletes for everyone!
     */
    suspend fun reportCommunityMessage(msg: CommunityMessage): Result<Boolean> {
        val path = "community_messages/${msg.id}"
        return try {
            val uid = requireUserId()
            if (msg.reportedByUids.contains(uid)) {
                return Result.success(false)
            }
            val updatedReports = (msg.reportedByUids + uid).distinct()
            if (updatedReports.size >= 3) {
                db.collection("community_messages").document(msg.id).delete().await()
                Result.success(true)
            } else {
                db.collection("community_messages").document(msg.id)
                    .update("reportedByUids", updatedReports).await()
                Result.success(false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminPinCommunityMessage(msgId: String, pin: Boolean): Result<Unit> {
        val path = "community_messages/$msgId"
        return try {
            requireUserId()
            db.collection("community_messages").document(msgId)
                .update("isPinned", pin).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityMessageForEveryone(msgId: String): Result<Unit> {
        val path = "community_messages/$msgId"
        return try {
            requireUserId()
            db.collection("community_messages").document(msgId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createSecretRoom(title: String, roomMode: String): Result<SecretRoom> {
        val roomId = "sr_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "secret_rooms/$roomId"
        return try {
            val uid = requireUserId()
            val code = "DN${UUID.randomUUID().toString().take(4).uppercase()}"
            val cleanTitle = title.trim().take(80).ifBlank { "Secret Study Room" }
            val payload = mapOf(
                "roomCode" to code,
                "title" to cleanTitle,
                "creatorUid" to uid,
                "memberUids" to listOf(uid),
                "roomMode" to roomMode,
                "typingUid" to "",
                "pomodoroEndsAtMillis" to (if (roomMode == "POMODORO_POD") System.currentTimeMillis() + 25 * 60_000L else 0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("secret_rooms").document(roomId).set(payload).await()
            Result.success(
                SecretRoom(
                    id = roomId,
                    roomCode = code,
                    title = cleanTitle,
                    creatorUid = uid,
                    memberUids = listOf(uid),
                    roomMode = roomMode
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinSecretRoomByIdOrCode(roomIdOrCode: String): Result<SecretRoom> {
        val path = "secret_rooms"
        return try {
            val uid = requireUserId()
            val target = roomIdOrCode.trim()
            val directDoc = db.collection("secret_rooms").document(target).get().await()
            val room = if (directDoc.exists()) {
                directDoc.toObject(SecretRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                val pods = db.collection("secret_rooms")
                    .whereEqualTo("roomMode", "POMODORO_POD")
                    .limit(20)
                    .get().await()
                    .toObjects(SecretRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                pods.firstOrNull { it.roomCode.equals(target, ignoreCase = true) }
            } ?: return Result.failure(IllegalArgumentException("Room not found. Ask friend for Room ID or Pod Code."))

            if (!room.memberUids.contains(uid)) {
                if (room.memberUids.size >= 10) {
                    return Result.failure(IllegalStateException("Room is full (max 10 members)."))
                }
                db.collection("secret_rooms").document(room.id).update(
                    mapOf(
                        "memberUids" to (room.memberUids + uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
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
        mediaExpiresAtMillis: Long = 0L
    ): Result<Unit> {
        val msgId = "sm_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "secret_rooms/${room.id}/messages/$msgId"
        return try {
            val uid = requireUserId()
            val safeTtl = ttlSeconds.coerceIn(10L, 86400L)
            val expiresAt = System.currentTimeMillis() + safeTtl * 1000L
            val members = if (room.memberUids.contains(uid)) room.memberUids else (room.memberUids + uid)
            val payload = mapOf(
                "senderId" to uid,
                "senderName" to senderName.take(60),
                "memberUids" to members,
                "text" to text.trim().take(2000),
                "replyPreview" to replyPreview.take(200).ifBlank { null },
                "commandTag" to commandTag.take(40).ifBlank { null },
                "mediaType" to mediaType.take(16).ifBlank { null },
                "mediaId" to mediaId.take(128).ifBlank { null },
                "mediaExpiresAtMillis" to (if (mediaExpiresAtMillis > 0L) mediaExpiresAtMillis else null),
                "ttlSeconds" to safeTtl,
                "expiresAtMillis" to expiresAt,
                "seenByUids" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.collection("secret_rooms").document(room.id).collection("messages").document(msgId)
                .set(payload).await()
            db.collection("secret_rooms").document(room.id).update(
                mapOf("typingUid" to "", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun setSecretRoomTyping(roomId: String, typingUid: String) {
        try {
            requireUserId()
            db.collection("secret_rooms").document(roomId).update(
                mapOf("typingUid" to typingUid, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun markSecretMessagesSeen(roomId: String, messages: List<SecretMessage>, myUid: String) {
        messages.filter { !it.seenByUids.contains(myUid) }.take(10).forEach { msg ->
            try {
                db.collection("secret_rooms").document(roomId).collection("messages").document(msg.id)
                    .update("seenByUids", (msg.seenByUids + myUid).distinct().take(10))
                    .await()
            } catch (_: Exception) {
            }
        }
    }

    suspend fun deleteSecretMessage(roomId: String, msgId: String): Result<Unit> {
        val path = "secret_rooms/$roomId/messages/$msgId"
        return try {
            requireUserId()
            db.collection("secret_rooms").document(roomId).collection("messages").document(msgId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitQuestionReport(
        profile: UserProfile,
        questionId: String,
        questionPreview: String,
        reason: String,
        note: String
    ): Result<Unit> {
        val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "question_reports/$reportId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "username" to profile.username.take(40),
                "questionId" to questionId.take(128),
                "questionPreview" to questionPreview.take(300),
                "reason" to reason.take(120),
                "note" to note.trim().take(500).ifBlank { null },
                "status" to "OPEN",
                "examTarget" to "NEET_2027",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.collection("question_reports").document(reportId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSecurityCodes(
        uid: String,
        mobileNumber: String,
        securityCode: String,
        secretCode: String
    ): Result<Unit> {
        val path = "users/$uid/private/security"
        return try {
            requireUserId()
            require(securityCode.length in 4..32) { "Security Code must be 4-32 chars" }
            require(secretCode.length in 4..32) { "Secret Code must be 4-32 chars" }
            db.collection("users").document(uid).collection("private").document("security").update(
                mapOf(
                    "mobileNumber" to mobileNumber.trim().take(32),
                    "securityCode" to securityCode.trim(),
                    "secretCode" to secretCode.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserCodesOnly(
        uid: String,
        securityCode: String,
        secretCode: String
    ): Result<Unit> {
        val path = "users/$uid/private/security"
        return try {
            requireUserId()
            require(securityCode.trim().length in 4..32) { "Security Code must be 4-32 chars" }
            require(secretCode.trim().length in 4..32) { "Secret Code must be 4-32 chars" }
            db.collection("users").document(uid).collection("private").document("security").update(
                mapOf(
                    "securityCode" to securityCode.trim(),
                    "secretCode" to secretCode.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitEmergencyTicket(
        profile: UserProfile,
        mobileNumber: String,
        securityCodeSnapshot: String = "",
        secretCodeSnapshot: String = ""
    ): Result<Unit> {
        val ticketId = "em_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "emergency_tickets/$ticketId"
        return try {
            val uid = requireUserId()
            val safeUsername = profile.username.ifBlank { "aspirant" }
                .let { if (it.length < 2) "${it}_1" else it }
                .take(40)
            val payload = mapOf(
                "userId" to uid,
                "fullName" to profile.fullName.ifBlank { "NEET Aspirant" }.take(80),
                "username" to safeUsername,
                "mobileNumber" to mobileNumber.trim().ifBlank { "Not Provided" }.take(32),
                "streakDays" to profile.streakDays,
                "shieldTier" to profile.shieldTier,
                "securityCode" to securityCodeSnapshot.take(32),
                "secretCode" to secretCodeSnapshot.take(32),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("emergency_tickets").document(ticketId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Admin Actions ---
    suspend fun adminDeleteEmergencyTicket(ticketId: String): Result<Unit> {
        val path = "emergency_tickets/$ticketId"
        return try {
            requireUserId()
            db.collection("emergency_tickets").document(ticketId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResolveQuestionReport(reportId: String): Result<Unit> {
        val path = "question_reports/$reportId"
        return try {
            requireUserId()
            db.collection("question_reports").document(reportId).update(
                mapOf("status" to "RESOLVED", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateAppConfig(
        lockMode: String,
        accessKey: String,
        expiryHours: Int,
        announcement: String,
        keyType: String = "UNLIMITED",
        usesRemaining: Long = 100L
    ): Result<Unit> {
        val path = "app_config/global"
        return try {
            val uid = requireUserId()
            val cleanKey = accessKey.trim().take(11).ifBlank { "DINU@2027" }
            require(cleanKey.length >= 5) { "Access key must be 5 to 11 chars" }
            val expiresAt = System.currentTimeMillis() + expiryHours.coerceAtLeast(1) * 3600_000L
            val payload = mapOf(
                "lockMode" to lockMode,
                "activeAccessKey" to cleanKey,
                "keyType" to keyType,
                "usesRemaining" to usesRemaining.coerceAtLeast(0L),
                "keyExpiresAtMillis" to expiresAt,
                "announcement" to announcement.trim().take(300),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_config").document("global").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSaveHeaderTapConfig(config: HeaderTapConfig): Result<Unit> {
        val path = "app_ui_tap_config/global"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "bindings" to config.toFirestoreBindingsMap(),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_ui_tap_config").document("global").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observePublishedModules(): Flow<List<PublishedQuizModule>> = flow {
        val activeUid = requireUserId()
        val path = "published_modules"
        emitAll(
            db.collection(path)
                .whereEqualTo("examTarget", "NEET_2027")
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublishedQuizModule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, activeUid)
        )
    }

    suspend fun adminPublishQuizModule(
        moduleId: String,
        title: String,
        subject: String,
        chapter: String,
        versionNumber: Long,
        questionCount: Long,
        questionsJson: String
    ): Result<Unit> {
        val path = "published_modules/$moduleId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("published_modules").document(moduleId)
            val existing = ref.get().await()
            val payload = mutableMapOf<String, Any>(
                "moduleId" to moduleId,
                "title" to title.trim().take(160),
                "subject" to subject.take(32),
                "chapter" to chapter.take(128),
                "versionNumber" to versionNumber.coerceIn(1L, 100000L),
                "questionCount" to questionCount.coerceIn(1L, 500L),
                "questionsJson" to questionsJson.take(900_000),
                "publishedBy" to uid,
                "examTarget" to "NEET_2027",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                val created = existing.getTimestamp("createdAt")
                if (created != null) payload["createdAt"] = created
                else payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeletePublishedModule(moduleId: String): Result<Unit> {
        val path = "published_modules/$moduleId"
        return try {
            requireUserId()
            db.collection("published_modules").document(moduleId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteQuestionReport(reportId: String): Result<Unit> {
        val path = "question_reports/$reportId"
        return try {
            requireUserId()
            db.collection("question_reports").document(reportId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminAwardBountyPoints(targetUid: String, xpBonus: Long): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            db.collection("users").document(targetUid).update(
                mapOf(
                    "totalPoints" to FieldValue.increment(xpBonus.coerceIn(1L, 500L)),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeSubAdminsForAdmin(): Flow<List<SubAdminAccount>> = flow {
        val activeUid = requireUserId()
        val path = "sub_admins"
        emitAll(
            db.collection(path)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SubAdminAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, activeUid)
        )
    }

    suspend fun adminSaveSubAdmin(account: SubAdminAccount): Result<Unit> {
        val id = account.subAdminId.ifBlank { "sa_${UUID.randomUUID().toString().replace("-", "").take(10)}" }
        val path = "sub_admins/$id"
        return try {
            val uid = requireUserId()
            val ref = db.collection("sub_admins").document(id)
            val existing = ref.get().await()
            val payload = mutableMapOf<String, Any>(
                "subAdminId" to id,
                "name" to account.name.trim().take(80),
                "handleOrEmail" to account.handleOrEmail.trim().take(160),
                "accessKey" to account.accessKey.trim().take(32),
                "resolveReports" to account.resolveReports,
                "publishContent" to account.publishContent,
                "editUserCodes" to account.editUserCodes,
                "manageAppLock" to account.manageAppLock,
                "manageEmergencyBox" to account.manageEmergencyBox,
                "manageSquads" to account.manageSquads,
                "createdBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                val created = existing.getTimestamp("createdAt")
                payload["createdAt"] = created ?: FieldValue.serverTimestamp()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
            }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteSubAdmin(subAdminId: String): Result<Unit> {
        val path = "sub_admins/$subAdminId"
        return try {
            requireUserId()
            db.collection("sub_admins").document(subAdminId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
