package com.example.data.preferences

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.UserPlaylistEntity
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "revolution_prefs")

@Immutable
data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val language: AppLanguage = AppLanguage.EN,
    val splashTitle: String = DEFAULT_SPLASH_TITLE,
    val adminPinHash: String = DEFAULT_ADMIN_PIN_HASH,
    val isAdminUnlocked: Boolean = false,
    val profileKey: String = UserPlaylistEntity.DEFAULT_PROFILE_KEY
) {
    fun verifyAdminPin(candidate: String): Boolean {
        return sha256(candidate.trim()) == adminPinHash
    }

    companion object {
        const val DEFAULT_ADMIN_PIN_HASH = "3f08d8fadb4b67fb056623565edbbc2c788091d78fd24cbc473fce3043ce3473"
        val LEGACY_DEFAULT_PIN_HASHES = setOf(
            "8f8472a2f6ec348bfc7577a035c7f34a04c62f0c757b54687e1175236dcf393b",
            "e3e48c36ef97890b30c299293a5beb71ae686f26d7600f54f6aab7a280dd2f05"
        )
        const val DEFAULT_SPLASH_TITLE = "Śrīpād Aindra Prabhu"

        fun sha256(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            return digest.digest(input.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        }
    }
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val SPLASH_TITLE = stringPreferencesKey("splash_title")
        val ADMIN_PIN_HASH = stringPreferencesKey("admin_pin_hash")
        val IS_ADMIN_UNLOCKED = booleanPreferencesKey("is_admin_unlocked")
        val PROFILE_KEY = stringPreferencesKey("profile_key")
        val TRACK_POSITIONS = stringPreferencesKey("track_positions")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { name ->
            AppThemeMode.entries.firstOrNull { it.name == name }
        } ?: AppThemeMode.DARK

        val lang = prefs[Keys.LANGUAGE]?.let { name ->
            AppLanguage.entries.firstOrNull { it.name == name }
        } ?: AppLanguage.EN

        val storedPinHash = prefs[Keys.ADMIN_PIN_HASH]
        val resolvedPinHash = if (storedPinHash.isNullOrBlank() || storedPinHash in UserPreferences.LEGACY_DEFAULT_PIN_HASHES) {
            UserPreferences.DEFAULT_ADMIN_PIN_HASH
        } else {
            storedPinHash
        }

        val rawSplash = prefs[Keys.SPLASH_TITLE]
        val resolvedSplash = when {
            rawSplash.isNullOrBlank() -> UserPreferences.DEFAULT_SPLASH_TITLE
            rawSplash.trim() == "Sripad Aindra Prabhu" -> UserPreferences.DEFAULT_SPLASH_TITLE
            else -> rawSplash
        }

        val resolvedProfile = prefs[Keys.PROFILE_KEY]
            ?.takeIf { it.isNotBlank() }
            ?: UserPlaylistEntity.DEFAULT_PROFILE_KEY

        UserPreferences(
            themeMode = theme,
            language = lang,
            splashTitle = resolvedSplash,
            adminPinHash = resolvedPinHash,
            isAdminUnlocked = prefs[Keys.IS_ADMIN_UNLOCKED] ?: false,
            profileKey = resolvedProfile
        )
    }

    suspend fun isAdminUnlockedNow(): Boolean = preferencesFlow.first().isAdminUnlocked

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun updateSplashTitle(title: String) {
        val trimmed = title.trim()
        if (trimmed.isNotBlank()) {
            context.dataStore.edit { it[Keys.SPLASH_TITLE] = trimmed }
        }
    }

    suspend fun setAdminUnlocked(unlocked: Boolean) {
        context.dataStore.edit { it[Keys.IS_ADMIN_UNLOCKED] = unlocked }
    }

    suspend fun updateAdminPin(newPin: String) {
        val trimmed = newPin.trim()
        if (trimmed.length >= 4) {
            context.dataStore.edit {
                it[Keys.ADMIN_PIN_HASH] = UserPreferences.sha256(trimmed)
            }
        }
    }

    suspend fun setProfileKey(profileKey: String) {
        val sanitized = profileKey.trim().ifBlank { UserPlaylistEntity.DEFAULT_PROFILE_KEY }
        context.dataStore.edit { it[Keys.PROFILE_KEY] = sanitized }
    }

    suspend fun getSavedTrackPosition(trackId: String): Long {
        val raw = context.dataStore.data.first()[Keys.TRACK_POSITIONS].orEmpty()
        return parseTrackPositions(raw)[trackId] ?: 0L
    }

    suspend fun saveTrackPosition(trackId: String, positionMs: Long) {
        if (trackId.isBlank()) return
        context.dataStore.edit { prefs ->
            val map = parseTrackPositions(prefs[Keys.TRACK_POSITIONS].orEmpty())
            if (positionMs <= 5_000L) {
                map.remove(trackId)
            } else {
                map.remove(trackId)
                map[trackId] = positionMs
                while (map.size > 60) {
                    val oldestKey = map.keys.firstOrNull() ?: break
                    map.remove(oldestKey)
                }
            }
            prefs[Keys.TRACK_POSITIONS] = map.entries.joinToString(";") { "${it.key}=${it.value}" }
        }
    }

    private fun parseTrackPositions(raw: String): LinkedHashMap<String, Long> {
        val result = LinkedHashMap<String, Long>()
        if (raw.isBlank()) return result
        raw.split(';').forEach { entry ->
            val idx = entry.indexOf('=')
            if (idx > 0) {
                val id = entry.substring(0, idx)
                val pos = entry.substring(idx + 1).toLongOrNull()
                if (id.isNotBlank() && pos != null && pos > 0L) {
                    result[id] = pos
                }
            }
        }
        return result
    }
}
