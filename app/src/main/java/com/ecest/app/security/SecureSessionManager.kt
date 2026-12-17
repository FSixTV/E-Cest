package com.ecest.app.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.ecest.app.data.model.AppLanguage
import com.ecest.app.data.model.AuthSession
import com.ecest.app.data.model.ThemeMode
import com.ecest.app.data.model.UserRole
import com.ecest.app.data.model.UserSubRole
import java.util.UUID

/**
 * Persists authenticated session metadata in Android Keystore-backed EncryptedSharedPreferences.
 */
class SecureSessionManager(context: Context) {

    private val prefs: SharedPreferences = createEncryptedPrefs(context.applicationContext)

    private fun createEncryptedPrefs(appContext: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                appContext,
                PREFS_FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            // Fallback only if Keystore becomes unavailable on broken emulators; never stores passwords
            appContext.getSharedPreferences(PREFS_FALLBACK_NAME, Context.MODE_PRIVATE)
        }
    }

    fun saveSession(session: AuthSession) {
        prefs.edit()
            .putString(KEY_USER_ID, session.userId)
            .putString(KEY_USERNAME, session.username)
            .putString(KEY_DISPLAY_NAME, session.displayName)
            .putString(KEY_ROLE, session.role.name)
            .putString(KEY_SUB_ROLE, session.subRole.name)
            .putString(KEY_STORE_ID, session.storeId)
            .putString(KEY_TOKEN, session.sessionToken)
            .apply()
    }

    fun loadSession(): AuthSession? {
        val userId = prefs.getString(KEY_USER_ID, null) ?: return null
        val username = prefs.getString(KEY_USERNAME, null) ?: return null
        val displayName = prefs.getString(KEY_DISPLAY_NAME, null) ?: username
        val roleName = prefs.getString(KEY_ROLE, null) ?: return null
        val subRoleName = prefs.getString(KEY_SUB_ROLE, UserSubRole.NONE.name) ?: UserSubRole.NONE.name
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        val storeId = prefs.getString(KEY_STORE_ID, null)

        val role = runCatching { UserRole.valueOf(roleName) }.getOrNull() ?: return null
        val subRole = runCatching { UserSubRole.valueOf(subRoleName) }.getOrDefault(UserSubRole.NONE)

        return AuthSession(
            userId = userId,
            username = username,
            displayName = displayName,
            role = role,
            subRole = subRole,
            storeId = storeId,
            sessionToken = token
        )
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_USER_ID)
            .remove(KEY_USERNAME)
            .remove(KEY_DISPLAY_NAME)
            .remove(KEY_ROLE)
            .remove(KEY_SUB_ROLE)
            .remove(KEY_STORE_ID)
            .remove(KEY_TOKEN)
            .apply()
    }

    fun saveLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
    }

    fun loadLanguage(): AppLanguage {
        val code = prefs.getString(KEY_LANGUAGE, AppLanguage.TH.code)
        return AppLanguage.entries.firstOrNull { it.code == code } ?: AppLanguage.TH
    }

    fun saveThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun loadThemeMode(): ThemeMode {
        val name = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        return runCatching { ThemeMode.valueOf(name) }.getOrDefault(ThemeMode.SYSTEM)
    }

    fun generateSessionToken(): String = "ecs_${UUID.randomUUID()}"

    companion object {
        private const val PREFS_FILE_NAME = "ecest_encrypted_session"
        private const val PREFS_FALLBACK_NAME = "ecest_session_ephemeral"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USERNAME = "username"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_ROLE = "role"
        private const val KEY_SUB_ROLE = "sub_role"
        private const val KEY_STORE_ID = "store_id"
        private const val KEY_TOKEN = "session_token"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_THEME_MODE = "app_theme_mode"
    }
}
