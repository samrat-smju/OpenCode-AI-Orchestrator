package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.security.KeystoreCrypto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.openCodeDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "opencode_settings")

data class UserSettings(
  val openCodeUrl: String = "http://127.0.0.1:4096",
  val openCodeUsername: String = "opencode",
  val openCodePassword: String = "",
  val autoDetectOpenCode: Boolean = true,
  val preferFreeTier: Boolean = true,
  val autoSwitchOnQuota: Boolean = true,
  val themeMode: ThemeMode = ThemeMode.DARK,
  val activeProjectId: Long = -1L,
  val activeConversationId: Long = -1L,
)

class AppPreferences(
  private val context: Context,
  private val crypto: KeystoreCrypto,
) {
  private object Keys {
    val OPENCODE_URL = stringPreferencesKey("opencode_url")
    val OPENCODE_USERNAME = stringPreferencesKey("opencode_username")
    val OPENCODE_PASSWORD_ENC = stringPreferencesKey("opencode_password_enc")
    val AUTO_DETECT_OPENCODE = booleanPreferencesKey("auto_detect_opencode")
    val PREFER_FREE_TIER = booleanPreferencesKey("prefer_free_tier")
    val AUTO_SWITCH_QUOTA = booleanPreferencesKey("auto_switch_quota")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ACTIVE_PROJECT_ID = longPreferencesKey("active_project_id")
    val ACTIVE_CONVERSATION_ID = longPreferencesKey("active_conversation_id")
  }

  val settingsFlow: Flow<UserSettings> =
    context.openCodeDataStore.data.map { prefs ->
      val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
      val theme = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.DARK)
      UserSettings(
        openCodeUrl = prefs[Keys.OPENCODE_URL] ?: "http://127.0.0.1:4096",
        openCodeUsername = prefs[Keys.OPENCODE_USERNAME] ?: "opencode",
        openCodePassword = crypto.decrypt(prefs[Keys.OPENCODE_PASSWORD_ENC] ?: ""),
        autoDetectOpenCode = prefs[Keys.AUTO_DETECT_OPENCODE] ?: true,
        preferFreeTier = prefs[Keys.PREFER_FREE_TIER] ?: true,
        autoSwitchOnQuota = prefs[Keys.AUTO_SWITCH_QUOTA] ?: true,
        themeMode = theme,
        activeProjectId = prefs[Keys.ACTIVE_PROJECT_ID] ?: -1L,
        activeConversationId = prefs[Keys.ACTIVE_CONVERSATION_ID] ?: -1L,
      )
    }

  suspend fun updateOpenCodeConfig(
    url: String,
    username: String,
    password: String,
    autoDetect: Boolean,
  ) {
    context.openCodeDataStore.edit { prefs ->
      prefs[Keys.OPENCODE_URL] = url.trim().trimEnd('/')
      prefs[Keys.OPENCODE_USERNAME] = username.trim().ifEmpty { "opencode" }
      prefs[Keys.OPENCODE_PASSWORD_ENC] = crypto.encrypt(password)
      prefs[Keys.AUTO_DETECT_OPENCODE] = autoDetect
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.openCodeDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setPreferFreeTier(prefer: Boolean) {
    context.openCodeDataStore.edit { it[Keys.PREFER_FREE_TIER] = prefer }
  }

  suspend fun setAutoSwitchOnQuota(enabled: Boolean) {
    context.openCodeDataStore.edit { it[Keys.AUTO_SWITCH_QUOTA] = enabled }
  }

  suspend fun setActiveSelection(projectId: Long, conversationId: Long) {
    context.openCodeDataStore.edit { prefs ->
      prefs[Keys.ACTIVE_PROJECT_ID] = projectId
      prefs[Keys.ACTIVE_CONVERSATION_ID] = conversationId
    }
  }
}
