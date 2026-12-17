package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "study_folders")
data class StudyFolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long,
    val parentFolderId: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "private_vault_items")
data class PrivateVaultItemEntity(
    @PrimaryKey val id: String,
    val folderId: String,
    val sourceType: String, // Quiz, Community, Note, Module, PYQ, DINU AI, Secret Chat, Media
    val sourceRefId: String = "",
    val title: String,
    val content: String,
    val optionsJson: String = "",
    val correctIndex: Int = -1,
    val explanation: String = "",
    val tags: String = "",
    val mediaType: String = "", // "", PHOTO, VIDEO, PDF, AUDIO, YOUTUBE, LINK
    val localBlobPath: String = "",
    val mimeType: String = "",
    val byteSize: Long = 0L,
    val externalUrl: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "vault_entries")
data class VaultEntryEntity(
    @PrimaryKey val id: String,
    val folderId: String,
    val itemType: String, // STARRED, SAVED, SPECIAL, YOUTUBE, NOTE
    val title: String,
    val content: String,
    val refId: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_ai_answers")
data class SavedAiAnswerEntity(
    @PrimaryKey val id: String,
    val prompt: String,
    val answer: String,
    val mediaType: String = "TEXT", // TEXT, PHOTO, VOICE, PDF
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "mistake_notes")
data class MistakeNoteEntity(
    @PrimaryKey val questionId: String,
    val subject: String,
    val chapter: String,
    val questionStem: String,
    val selectedOption: String,
    val correctOption: String,
    val ncertRef: String,
    val explanation: String,
    val wrongCount: Int = 1,
    val nextReviewDay: Int = 3, // 3 / 7 / 21 day cycle
    val lastAttemptMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "fsrs_cards")
data class FsrsCardEntity(
    @PrimaryKey val id: String,
    val subject: String,
    val frontPrompt: String,
    val backAnswer: String,
    val ncertPage: String,
    val stabilityDays: Float = 1.0f,
    val difficulty: Float = 5.0f,
    val reps: Int = 0,
    val dueAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_secret_archive")
data class LocalSecretArchiveEntity(
    @PrimaryKey val id: String,
    val roomId: String,
    val senderName: String,
    val text: String,
    val savedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "sync_outbox")
data class SyncOutboxEntity(
    @PrimaryKey val id: String,
    val actionType: String, // QUIZ_LOG, REPORT, SUGGESTION, COMMUNITY_MSG, SECRET_MSG
    val summary: String,
    val payloadIntA: Int = 0,
    val payloadIntB: Int = 0,
    val payloadIntC: Int = 0,
    val payloadText: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "personal_bests")
data class PersonalBestEntity(
    @PrimaryKey val topicKey: String,
    val bestAccuracyPct: Int,
    val bestAvgSecPerQ: Int,
    val bestScore: Int,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "studio_quizzes")
data class StudioQuizEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subject: String,
    val chapter: String,
    val difficulty: String,
    val basis: String,
    val timerMinutes: Int,
    val questionsJson: String,
    val questionCount: Int,
    val lastAttemptIndex: Int = 0,
    val isAdminPublished: Boolean = false,
    val versionNumber: Int = 1,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_vault_folders")
data class StudyVaultFolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val parentFolderId: String? = null,
    val isPinned: Boolean = false,
    val subjectTag: String = "All",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_vault_links")
data class StudyVaultLinkEntity(
    @PrimaryKey val id: String,
    val folderId: String,
    val title: String,
    val url: String,
    val subjectTag: String = "All",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "uploaded_modules")
data class UploadedModuleEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val subject: String,
    val chapter: String,
    val customTopic: String = "",
    val pageCount: Int = 1,
    val scanCount: Int = 0,
    val extractedText: String = "",
    val questionsJson: String = "",
    val questionCount: Int = 0,
    val detailedNotesHindi: String = "",
    val shortNotesHindi: String = "",
    val exceptionsHindi: String = "",
    val notesCount: Int = 0,
    val shortNotesCount: Int = 0,
    val exceptionsCount: Int = 0,
    val isStarred: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_chapters")
data class CustomChapterEntity(
    @PrimaryKey val id: String,
    val subject: String,
    val chapterName: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

// --- New Entities: Local-First Practice Telemetry, Concept Mastery, Chat Outbox/Cache, Admin Audit ---

@Entity(tableName = "practice_telemetry_logs")
data class PracticeTelemetryEntity(
    @PrimaryKey val id: String, // "${dateKey}::${subject}::${chapter}"
    val dateKey: String,        // YYYY-MM-DD
    val subject: String,
    val chapter: String,
    val conceptTag: String = "",
    val questionsAttempted: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val timeSpentSec: Int = 0,
    val studyMinutes: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "concept_mastery_stats")
data class ConceptMasteryEntity(
    @PrimaryKey val id: String, // "${subject}::${chapter}::${concept}"
    val subject: String,
    val chapter: String,
    val concept: String,
    val attempts: Int = 0,
    val correctCount: Int = 0,
    val masteryPct: Int = 0,
    val lastPracticedMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_community_messages")
data class LocalCommunityMessageEntity(
    @PrimaryKey val clientMessageId: String,
    val serverId: String = "",
    val userId: String,
    val username: String,
    val shieldTier: String,
    val text: String,
    val aiGenerated: Boolean = false,
    val replyToId: String = "",
    val replyToUsername: String = "",
    val replyToPreview: String = "",
    val isPinned: Boolean = false,
    val mediaType: String = "",
    val mediaId: String = "",
    val mediaSizeMb: Double = 0.0,
    val mediaPurgeAtMillis: Long = 0L,
    val expiresAtMillis: Long = 0L,
    val likedByJson: String = "[]",
    val reportedByJson: String = "[]",
    val deliveryStatus: String = "SENDING", // SENDING, SENT, FAILED
    val retryCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_secret_messages")
data class LocalSecretMessageEntity(
    @PrimaryKey val clientMessageId: String,
    val serverId: String = "",
    val roomId: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val replyPreview: String = "",
    val commandTag: String = "",
    val mediaType: String = "",
    val mediaId: String = "",
    val mediaExpiresAtMillis: Long = 0L,
    val ttlSeconds: Long = 90L,
    val expiresAtMillis: Long = 0L,
    val deliveredToJson: String = "[]",
    val seenByJson: String = "[]",
    val deliveryStatus: String = "SENDING", // SENDING, SENT, DELIVERED, SEEN, FAILED
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "admin_audit_logs")
data class AdminAuditLogEntity(
    @PrimaryKey val id: String,
    val adminLabel: String,
    val action: String,
    val targetUserId: String = "",
    val targetLabel: String = "",
    val details: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_crm_students")
data class CachedCrmStudentEntity(
    @PrimaryKey val userId: String,
    val jsonPayload: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface DinuVaultDao {
    @Query("SELECT * FROM study_folders ORDER BY createdAtMillis ASC")
    fun observeFolders(): Flow<List<StudyFolderEntity>>

    @Query("SELECT * FROM study_folders")
    suspend fun getAllFoldersSnapshot(): List<StudyFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: StudyFolderEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFolderIfMissing(folder: StudyFolderEntity)

    @Query("DELETE FROM study_folders WHERE id = :id")
    suspend fun deleteFolder(id: String)

    @Query("UPDATE study_folders SET name = :newName WHERE id = :id")
    suspend fun renameFolder(id: String, newName: String)

    // Private Vault Items (100% local nested vault store)
    @Query("SELECT * FROM private_vault_items ORDER BY createdAtMillis DESC")
    fun observePrivateVaultItems(): Flow<List<PrivateVaultItemEntity>>

    @Query("SELECT * FROM private_vault_items")
    suspend fun getAllPrivateVaultItemsSnapshot(): List<PrivateVaultItemEntity>

    @Query("SELECT * FROM private_vault_items WHERE folderId = :folderId ORDER BY createdAtMillis DESC")
    suspend fun getPrivateVaultItemsByFolder(folderId: String): List<PrivateVaultItemEntity>

    @Query("SELECT * FROM private_vault_items WHERE id = :itemId LIMIT 1")
    suspend fun getPrivateVaultItemById(itemId: String): PrivateVaultItemEntity?

    @Query("SELECT * FROM private_vault_items WHERE sourceRefId = :sourceRefId LIMIT 1")
    suspend fun getPrivateVaultItemByRef(sourceRefId: String): PrivateVaultItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrivateVaultItem(item: PrivateVaultItemEntity)

    @Query("UPDATE private_vault_items SET folderId = :targetFolderId WHERE id = :itemId")
    suspend fun movePrivateVaultItem(itemId: String, targetFolderId: String)

    @Query("DELETE FROM private_vault_items WHERE id = :itemId")
    suspend fun deletePrivateVaultItem(itemId: String)

    @Query("DELETE FROM private_vault_items WHERE folderId = :folderId")
    suspend fun deletePrivateVaultItemsByFolder(folderId: String)

    @Query("DELETE FROM private_vault_items WHERE sourceRefId = :sourceRefId")
    suspend fun deletePrivateVaultItemByRef(sourceRefId: String)

    @Query("SELECT * FROM vault_entries ORDER BY createdAtMillis DESC")
    fun observeVaultEntries(): Flow<List<VaultEntryEntity>>

    @Query("SELECT * FROM vault_entries")
    suspend fun getAllVaultEntriesSnapshot(): List<VaultEntryEntity>

    @Query("SELECT * FROM vault_entries WHERE folderId = :folderId ORDER BY createdAtMillis DESC")
    suspend fun getEntriesByFolder(folderId: String): List<VaultEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaultEntry(entry: VaultEntryEntity)

    @Query("DELETE FROM vault_entries WHERE id = :id")
    suspend fun deleteVaultEntry(id: String)

    @Query("DELETE FROM vault_entries WHERE folderId = :folderId")
    suspend fun deleteVaultEntriesByFolder(folderId: String)

    @Query("DELETE FROM vault_entries WHERE refId = :refId AND itemType = :itemType")
    suspend fun deleteVaultEntryByRefAndType(refId: String, itemType: String)

    @Query("SELECT * FROM saved_ai_answers ORDER BY createdAtMillis DESC")
    fun observeAiAnswers(): Flow<List<SavedAiAnswerEntity>>

    @Query("SELECT * FROM saved_ai_answers")
    suspend fun getAllAiAnswersSnapshot(): List<SavedAiAnswerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAiAnswer(answer: SavedAiAnswerEntity)

    @Query("DELETE FROM saved_ai_answers WHERE id = :id")
    suspend fun deleteAiAnswer(id: String)

    @Query("SELECT * FROM mistake_notes ORDER BY lastAttemptMillis DESC")
    fun observeMistakeNotes(): Flow<List<MistakeNoteEntity>>

    @Query("SELECT * FROM mistake_notes")
    suspend fun getAllMistakeNotesSnapshot(): List<MistakeNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMistakeNote(note: MistakeNoteEntity)

    @Query("DELETE FROM mistake_notes WHERE questionId = :questionId")
    suspend fun deleteMistakeNote(questionId: String)

    @Query("SELECT COUNT(*) FROM fsrs_cards")
    suspend fun countFsrsCards(): Int

    @Query("SELECT * FROM fsrs_cards ORDER BY dueAtMillis ASC")
    fun observeFsrsCards(): Flow<List<FsrsCardEntity>>

    @Query("SELECT * FROM fsrs_cards")
    suspend fun getAllFsrsCardsSnapshot(): List<FsrsCardEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFsrsCard(card: FsrsCardEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllFsrsCards(cards: List<FsrsCardEntity>)

    @Query("SELECT * FROM local_secret_archive ORDER BY savedAtMillis DESC")
    fun observeSecretArchive(): Flow<List<LocalSecretArchiveEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun archiveSecretMessage(msg: LocalSecretArchiveEntity)

    @Query("SELECT * FROM sync_outbox ORDER BY createdAtMillis ASC")
    fun observeOutbox(): Flow<List<SyncOutboxEntity>>

    @Query("SELECT * FROM sync_outbox ORDER BY createdAtMillis ASC")
    suspend fun getOutboxSnapshot(): List<SyncOutboxEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueOutbox(item: SyncOutboxEntity)

    @Query("DELETE FROM sync_outbox WHERE id = :id")
    suspend fun deleteOutboxItem(id: String)

    @Query("SELECT * FROM personal_bests WHERE topicKey = :topicKey LIMIT 1")
    suspend fun getPersonalBest(topicKey: String): PersonalBestEntity?

    @Query("SELECT * FROM personal_bests ORDER BY updatedAtMillis DESC")
    fun observeAllPersonalBests(): Flow<List<PersonalBestEntity>>

    @Query("SELECT * FROM personal_bests")
    suspend fun getAllPersonalBestsSnapshot(): List<PersonalBestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPersonalBest(best: PersonalBestEntity)

    @Query("SELECT * FROM studio_quizzes ORDER BY updatedAtMillis DESC")
    fun observeStudioQuizzes(): Flow<List<StudioQuizEntity>>

    @Query("SELECT * FROM studio_quizzes")
    suspend fun getAllStudioQuizzesSnapshot(): List<StudioQuizEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudioQuiz(quiz: StudioQuizEntity)

    @Query("UPDATE studio_quizzes SET lastAttemptIndex = :index, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateStudioQuizProgress(id: String, index: Int, updatedAt: Long)

    @Query("DELETE FROM studio_quizzes WHERE id = :id")
    suspend fun deleteStudioQuiz(id: String)

    // --- Study Vault (Global Admin Links Cached Locally) ---
    @Query("SELECT COUNT(*) FROM study_vault_folders")
    suspend fun countStudyVaultFolders(): Int

    @Query("SELECT * FROM study_vault_folders ORDER BY isPinned DESC, createdAtMillis ASC")
    fun observeStudyVaultFolders(): Flow<List<StudyVaultFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyVaultFolder(folder: StudyVaultFolderEntity)

    @Query("DELETE FROM study_vault_folders WHERE id = :folderId")
    suspend fun deleteStudyVaultFolder(folderId: String)

    @Query("SELECT * FROM study_vault_links ORDER BY createdAtMillis ASC")
    fun observeStudyVaultLinks(): Flow<List<StudyVaultLinkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyVaultLink(link: StudyVaultLinkEntity)

    @Query("DELETE FROM study_vault_links WHERE id = :linkId")
    suspend fun deleteStudyVaultLink(linkId: String)

    @Query("DELETE FROM study_vault_links WHERE folderId = :folderId")
    suspend fun deleteStudyVaultLinksByFolder(folderId: String)

    // --- AI Upload & Modules Studio Library ---
    @Query("SELECT COUNT(*) FROM uploaded_modules")
    suspend fun countUploadedModules(): Int

    @Query("SELECT * FROM uploaded_modules ORDER BY isStarred DESC, updatedAtMillis DESC")
    fun observeUploadedModules(): Flow<List<UploadedModuleEntity>>

    @Query("SELECT * FROM uploaded_modules")
    suspend fun getAllUploadedModulesSnapshot(): List<UploadedModuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUploadedModule(module: UploadedModuleEntity)

    @Query("DELETE FROM uploaded_modules WHERE id = :moduleId")
    suspend fun deleteUploadedModule(moduleId: String)

    // --- Custom Chapters ---
    @Query("SELECT * FROM custom_chapters ORDER BY createdAtMillis ASC")
    fun observeCustomChapters(): Flow<List<CustomChapterEntity>>

    @Query("SELECT * FROM custom_chapters")
    suspend fun getAllCustomChaptersSnapshot(): List<CustomChapterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomChapter(chapter: CustomChapterEntity)

    // --- Local-First Practice Telemetry & Concept Mastery ---
    @Query("SELECT * FROM practice_telemetry_logs ORDER BY dateKey ASC")
    fun observePracticeTelemetry(): Flow<List<PracticeTelemetryEntity>>

    @Query("SELECT * FROM practice_telemetry_logs")
    suspend fun getAllPracticeTelemetrySnapshot(): List<PracticeTelemetryEntity>

    @Query("SELECT * FROM practice_telemetry_logs WHERE id = :id LIMIT 1")
    suspend fun getPracticeTelemetryById(id: String): PracticeTelemetryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPracticeTelemetry(item: PracticeTelemetryEntity)

    @Query("SELECT * FROM concept_mastery_stats ORDER BY masteryPct ASC, attempts DESC")
    fun observeConceptMastery(): Flow<List<ConceptMasteryEntity>>

    @Query("SELECT * FROM concept_mastery_stats")
    suspend fun getAllConceptMasterySnapshot(): List<ConceptMasteryEntity>

    @Query("SELECT * FROM concept_mastery_stats WHERE id = :id LIMIT 1")
    suspend fun getConceptMasteryById(id: String): ConceptMasteryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConceptMastery(item: ConceptMasteryEntity)

    // --- Local Community Chat Optimistic & Outbox Cache ---
    @Query("SELECT * FROM local_community_messages ORDER BY createdAtMillis ASC")
    fun observeLocalCommunityMessages(): Flow<List<LocalCommunityMessageEntity>>

    @Query("SELECT * FROM local_community_messages WHERE deliveryStatus IN ('SENDING', 'FAILED') ORDER BY createdAtMillis ASC")
    suspend fun getPendingCommunityMessages(): List<LocalCommunityMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocalCommunityMessage(msg: LocalCommunityMessageEntity)

    @Query("DELETE FROM local_community_messages WHERE clientMessageId = :clientId OR serverId = :serverId")
    suspend fun deleteLocalCommunityMessage(clientId: String, serverId: String)

    // --- Local Secret Chat Optimistic & Sub-Second Status Cache ---
    @Query("SELECT * FROM local_secret_messages WHERE roomId = :roomId ORDER BY createdAtMillis ASC")
    fun observeLocalSecretMessages(roomId: String): Flow<List<LocalSecretMessageEntity>>

    @Query("SELECT * FROM local_secret_messages ORDER BY createdAtMillis DESC")
    fun observeAllLocalSecretMessages(): Flow<List<LocalSecretMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocalSecretMessage(msg: LocalSecretMessageEntity)

    @Query("DELETE FROM local_secret_messages WHERE roomId = :roomId AND (clientMessageId = :msgId OR serverId = :msgId)")
    suspend fun deleteLocalSecretMessage(roomId: String, msgId: String)

    // --- Admin Audit Ledger & Cached CRM ---
    @Query("SELECT * FROM admin_audit_logs ORDER BY createdAtMillis DESC LIMIT 120")
    fun observeAdminAuditLogs(): Flow<List<AdminAuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdminAuditLog(log: AdminAuditLogEntity)

    @Query("SELECT * FROM cached_crm_students ORDER BY updatedAtMillis DESC")
    fun observeCachedCrmStudents(): Flow<List<CachedCrmStudentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedCrmStudent(student: CachedCrmStudentEntity)
}

@Database(
    entities = [
        StudyFolderEntity::class,
        PrivateVaultItemEntity::class,
        VaultEntryEntity::class,
        SavedAiAnswerEntity::class,
        MistakeNoteEntity::class,
        FsrsCardEntity::class,
        LocalSecretArchiveEntity::class,
        SyncOutboxEntity::class,
        PersonalBestEntity::class,
        StudioQuizEntity::class,
        StudyVaultFolderEntity::class,
        StudyVaultLinkEntity::class,
        UploadedModuleEntity::class,
        CustomChapterEntity::class,
        PracticeTelemetryEntity::class,
        ConceptMasteryEntity::class,
        LocalCommunityMessageEntity::class,
        LocalSecretMessageEntity::class,
        AdminAuditLogEntity::class,
        CachedCrmStudentEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class DinuDatabase : RoomDatabase() {
    abstract fun vaultDao(): DinuVaultDao

    companion object {
        @Volatile
        private var INSTANCE: DinuDatabase? = null

        fun getInstance(context: Context): DinuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DinuDatabase::class.java,
                    "dinu_neet_offline_vault.db"
                ).fallbackToDestructiveMigration(true).build().also { INSTANCE = it }
            }
        }
    }
}
