package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dinuPrefs: DataStore<Preferences> by preferencesDataStore(name = "dinu_prefs")

data class LocalAuthSession(
    val isLoggedIn: Boolean = false,
    val userId: String = "",
    val fullName: String = "",
    val username: String = "",
    val mobile: String = "",
    val securityCode: String = "",
    val secretCode: String = "",
    val targetYear: String = "NEET 2027",
    val registeredAtMillis: Long = 0L
)

data class AppPrefsState(
    val darkTheme: Boolean = true,
    val warmReaderMode: Boolean = false,
    val fontScale: Float = 1.0f,
    val watermarkEnabled: Boolean = true,
    val dailyStudyMinutes: Int = 31,
    val dailyTargetMinutes: Int = 45,
    val blockedUserIds: Set<String> = emptySet(),
    val unfinishedQuizIndex: Int = 2,
    val unfinishedQuizTotal: Int = 40,
    val unfinishedQuizTopic: String = "Botany • Cell Cycle & Genetics",
    val adminUnlockedLocally: Boolean = false,
    val streakFreezesLeft: Int = 2,
    val eyeGuardEnabled: Boolean = true,
    val unlockedAccessKey: String = "",
    val unlockedLockCycleId: String = "",
    val cachedLockMode: String = "NONE",
    val cachedLockAnnouncement: String = "",
    val hiddenMessageIds: Set<String> = emptySet(),
    val lastProtectorResetMonth: String = "",
    val headerTapConfigJson: String = "",
    val dailyBooster45mDone: Boolean = false,
    val activeAdminRoleLabel: String = "",
    val authSession: LocalAuthSession = LocalAuthSession(),
    val dailyMediaCreditsUsed: Int = 0,
    val dailyMediaCreditsDate: String = "",
    val lastSyncedModuleVersion: Int = 0
)

class UserPreferences(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val WARM_READER = booleanPreferencesKey("warm_reader")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val WATERMARK = booleanPreferencesKey("watermark")
        val DAILY_MINUTES = intPreferencesKey("daily_minutes")
        val DAILY_TARGET = intPreferencesKey("daily_target")
        val BLOCKED_USERS = stringSetPreferencesKey("blocked_users")
        val UNFINISHED_INDEX = intPreferencesKey("unfinished_idx")
        val UNFINISHED_TOPIC = stringPreferencesKey("unfinished_topic")
        val ADMIN_UNLOCKED = booleanPreferencesKey("admin_unlocked")
        val STREAK_FREEZES = intPreferencesKey("streak_freezes")
        val EYE_GUARD = booleanPreferencesKey("eye_guard")
        val UNLOCKED_KEY = stringPreferencesKey("unlocked_key")
        val UNLOCKED_LOCK_CYCLE = stringPreferencesKey("unlocked_lock_cycle")
        val CACHED_LOCK_MODE = stringPreferencesKey("cached_lock_mode")
        val CACHED_LOCK_MSG = stringPreferencesKey("cached_lock_msg")
        val HIDDEN_MSGS = stringSetPreferencesKey("hidden_msgs")
        val LAST_PROTECTOR_MONTH = stringPreferencesKey("last_protector_month")
        val HEADER_TAP_CONFIG_JSON = stringPreferencesKey("header_tap_config_json")
        val DAILY_BOOSTER_45M_DONE = booleanPreferencesKey("daily_booster_45m_done")
        val ACTIVE_ADMIN_ROLE_LABEL = stringPreferencesKey("active_admin_role_label")

        // Stage 1 Compulsory Local + Cloud Auth Session Keys
        val AUTH_LOGGED_IN = booleanPreferencesKey("auth_logged_in")
        val AUTH_USER_ID = stringPreferencesKey("auth_user_id")
        val AUTH_FULL_NAME = stringPreferencesKey("auth_full_name")
        val AUTH_USERNAME = stringPreferencesKey("auth_username")
        val AUTH_MOBILE = stringPreferencesKey("auth_mobile")
        val AUTH_SECURITY_CODE = stringPreferencesKey("auth_security_code")
        val AUTH_SECRET_CODE = stringPreferencesKey("auth_secret_code")
        val AUTH_TARGET_YEAR = stringPreferencesKey("auth_target_year")
        val AUTH_REGISTERED_AT = longPreferencesKey("auth_registered_at")

        // Community 35-Credit Daily Bandwidth Quota (1 Credit = 1 MB)
        val MEDIA_CREDITS_USED = intPreferencesKey("media_credits_used")
        val MEDIA_CREDITS_DATE = stringPreferencesKey("media_credits_date")
        val LAST_SYNCED_VERSION = intPreferencesKey("last_synced_module_version")
    }

    val prefsFlow: Flow<AppPrefsState> = context.dinuPrefs.data.map { p ->
        AppPrefsState(
            darkTheme = p[Keys.DARK_THEME] ?: true,
            warmReaderMode = p[Keys.WARM_READER] ?: false,
            fontScale = p[Keys.FONT_SCALE] ?: 1.0f,
            watermarkEnabled = p[Keys.WATERMARK] ?: true,
            dailyStudyMinutes = p[Keys.DAILY_MINUTES] ?: 31,
            dailyTargetMinutes = p[Keys.DAILY_TARGET] ?: 45,
            blockedUserIds = p[Keys.BLOCKED_USERS] ?: emptySet(),
            unfinishedQuizIndex = p[Keys.UNFINISHED_INDEX] ?: 2,
            unfinishedQuizTotal = 40,
            unfinishedQuizTopic = p[Keys.UNFINISHED_TOPIC] ?: "Botany • Cell Cycle & Genetics",
            adminUnlockedLocally = p[Keys.ADMIN_UNLOCKED] ?: false,
            streakFreezesLeft = p[Keys.STREAK_FREEZES] ?: 2,
            eyeGuardEnabled = p[Keys.EYE_GUARD] ?: true,
            unlockedAccessKey = p[Keys.UNLOCKED_KEY] ?: "",
            unlockedLockCycleId = p[Keys.UNLOCKED_LOCK_CYCLE] ?: "",
            cachedLockMode = p[Keys.CACHED_LOCK_MODE] ?: "NONE",
            cachedLockAnnouncement = p[Keys.CACHED_LOCK_MSG] ?: "",
            hiddenMessageIds = p[Keys.HIDDEN_MSGS] ?: emptySet(),
            lastProtectorResetMonth = p[Keys.LAST_PROTECTOR_MONTH] ?: "",
            headerTapConfigJson = p[Keys.HEADER_TAP_CONFIG_JSON] ?: "",
            dailyBooster45mDone = p[Keys.DAILY_BOOSTER_45M_DONE] ?: false,
            activeAdminRoleLabel = p[Keys.ACTIVE_ADMIN_ROLE_LABEL] ?: "",
            authSession = LocalAuthSession(
                isLoggedIn = p[Keys.AUTH_LOGGED_IN] ?: false,
                userId = p[Keys.AUTH_USER_ID] ?: "",
                fullName = p[Keys.AUTH_FULL_NAME] ?: "",
                username = p[Keys.AUTH_USERNAME] ?: "",
                mobile = p[Keys.AUTH_MOBILE] ?: "",
                securityCode = p[Keys.AUTH_SECURITY_CODE] ?: "",
                secretCode = p[Keys.AUTH_SECRET_CODE] ?: "",
                targetYear = p[Keys.AUTH_TARGET_YEAR] ?: "NEET 2027",
                registeredAtMillis = p[Keys.AUTH_REGISTERED_AT] ?: 0L
            ),
            dailyMediaCreditsUsed = p[Keys.MEDIA_CREDITS_USED] ?: 0,
            dailyMediaCreditsDate = p[Keys.MEDIA_CREDITS_DATE] ?: "",
            lastSyncedModuleVersion = p[Keys.LAST_SYNCED_VERSION] ?: 0
        )
    }

    suspend fun saveAuthSession(session: LocalAuthSession) {
        context.dinuPrefs.edit {
            it[Keys.AUTH_LOGGED_IN] = session.isLoggedIn
            it[Keys.AUTH_USER_ID] = session.userId
            it[Keys.AUTH_FULL_NAME] = session.fullName
            it[Keys.AUTH_USERNAME] = session.username
            it[Keys.AUTH_MOBILE] = session.mobile
            it[Keys.AUTH_SECURITY_CODE] = session.securityCode
            it[Keys.AUTH_SECRET_CODE] = session.secretCode
            it[Keys.AUTH_TARGET_YEAR] = session.targetYear
            if (session.registeredAtMillis > 0L) {
                it[Keys.AUTH_REGISTERED_AT] = session.registeredAtMillis
            }
        }
    }

    suspend fun clearAuthSession() {
        context.dinuPrefs.edit {
            it[Keys.AUTH_LOGGED_IN] = false
            it[Keys.ADMIN_UNLOCKED] = false
            it[Keys.ACTIVE_ADMIN_ROLE_LABEL] = ""
        }
    }

    suspend fun updateSessionCodes(securityCode: String, secretCode: String, mobile: String? = null) {
        context.dinuPrefs.edit {
            it[Keys.AUTH_SECURITY_CODE] = securityCode
            it[Keys.AUTH_SECRET_CODE] = secretCode
            if (mobile != null) {
                it[Keys.AUTH_MOBILE] = mobile
            }
        }
    }

    suspend fun toggleDarkTheme(dark: Boolean) {
        context.dinuPrefs.edit {
            it[Keys.DARK_THEME] = dark
            if (dark) it[Keys.WARM_READER] = false
        }
    }

    suspend fun setWarmReader(enabled: Boolean) {
        context.dinuPrefs.edit { it[Keys.WARM_READER] = enabled }
    }

    suspend fun setFontScale(scale: Float) {
        context.dinuPrefs.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.8f, 1.5f) }
    }

    suspend fun setWatermark(enabled: Boolean) {
        context.dinuPrefs.edit { it[Keys.WATERMARK] = enabled }
    }

    suspend fun addStudyMinutes(delta: Int) {
        context.dinuPrefs.edit {
            val cur = it[Keys.DAILY_MINUTES] ?: 31
            it[Keys.DAILY_MINUTES] = (cur + delta).coerceAtMost(360)
        }
    }

    suspend fun blockUser(uid: String) {
        context.dinuPrefs.edit {
            val cur = it[Keys.BLOCKED_USERS] ?: emptySet()
            it[Keys.BLOCKED_USERS] = cur + uid
        }
    }

    suspend fun unblockUser(uid: String) {
        context.dinuPrefs.edit {
            val cur = it[Keys.BLOCKED_USERS] ?: emptySet()
            it[Keys.BLOCKED_USERS] = cur - uid
        }
    }

    suspend fun hideMessageForMe(msgId: String) {
        context.dinuPrefs.edit {
            val cur = it[Keys.HIDDEN_MSGS] ?: emptySet()
            it[Keys.HIDDEN_MSGS] = cur + msgId
        }
    }

    suspend fun saveUnfinishedQuiz(index: Int, topic: String) {
        context.dinuPrefs.edit {
            it[Keys.UNFINISHED_INDEX] = index
            it[Keys.UNFINISHED_TOPIC] = topic
        }
    }

    suspend fun setAdminUnlocked(unlocked: Boolean) {
        context.dinuPrefs.edit { it[Keys.ADMIN_UNLOCKED] = unlocked }
    }

    suspend fun useStreakFreeze(): Boolean {
        var used = false
        context.dinuPrefs.edit {
            val left = it[Keys.STREAK_FREEZES] ?: 2
            if (left > 0) {
                it[Keys.STREAK_FREEZES] = left - 1
                used = true
            }
        }
        return used
    }

    suspend fun setEyeGuard(enabled: Boolean) {
        context.dinuPrefs.edit { it[Keys.EYE_GUARD] = enabled }
    }

    suspend fun saveUnlockedAccessKey(key: String, cycleId: String = "") {
        context.dinuPrefs.edit {
            it[Keys.UNLOCKED_KEY] = key
            if (cycleId.isNotBlank()) it[Keys.UNLOCKED_LOCK_CYCLE] = cycleId
        }
    }

    suspend fun cacheLockState(mode: String, announcement: String) {
        context.dinuPrefs.edit {
            it[Keys.CACHED_LOCK_MODE] = mode
            it[Keys.CACHED_LOCK_MSG] = announcement
        }
    }

    suspend fun saveLastProtectorResetMonth(monthKey: String) {
        context.dinuPrefs.edit { it[Keys.LAST_PROTECTOR_MONTH] = monthKey }
    }

    suspend fun saveHeaderTapConfigJson(json: String) {
        context.dinuPrefs.edit { it[Keys.HEADER_TAP_CONFIG_JSON] = json }
    }

    suspend fun setDailyBooster45mDone(done: Boolean) {
        context.dinuPrefs.edit { it[Keys.DAILY_BOOSTER_45M_DONE] = done }
    }

    suspend fun setActiveAdminRoleLabel(label: String) {
        context.dinuPrefs.edit { it[Keys.ACTIVE_ADMIN_ROLE_LABEL] = label }
    }

    suspend fun recordMediaCreditsSpent(dateKey: String, creditsSpent: Int) {
        context.dinuPrefs.edit {
            val existingDate = it[Keys.MEDIA_CREDITS_DATE] ?: ""
            val currentUsed = if (existingDate == dateKey) (it[Keys.MEDIA_CREDITS_USED] ?: 0) else 0
            it[Keys.MEDIA_CREDITS_DATE] = dateKey
            it[Keys.MEDIA_CREDITS_USED] = (currentUsed + creditsSpent).coerceAtMost(35)
        }
    }

    suspend fun saveLastSyncedModuleVersion(version: Int) {
        context.dinuPrefs.edit { it[Keys.LAST_SYNCED_VERSION] = version }
    }
}
