package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.nexoraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nexora_preferences"
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val HAS_EXPLICIT_THEME = booleanPreferencesKey("has_explicit_theme")
        val IS_CALM_MODE = booleanPreferencesKey("is_calm_mode")
        val IS_SOUND_ENABLED = booleanPreferencesKey("is_sound_enabled")
        val OPENROUTER_API_KEY = androidx.datastore.preferences.core.stringPreferencesKey("openrouter_api_key")
        val GROQ_API_KEY = androidx.datastore.preferences.core.stringPreferencesKey("groq_api_key")

        fun keyForProvider(provider: com.example.domain.model.AiProvider) = when (provider) {
            com.example.domain.model.AiProvider.OPENROUTER -> OPENROUTER_API_KEY
            com.example.domain.model.AiProvider.GROQ -> GROQ_API_KEY
            else -> androidx.datastore.preferences.core.stringPreferencesKey("provider_${provider.name.lowercase()}_api_key")
        }
    }

    val preferences: Flow<UserPreferences> = context.nexoraDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val dynamicKeys = com.example.domain.model.AiProvider.entries
                .filter { it.requiresKey }
                .associate { provider ->
                    provider.name to (prefs[Keys.keyForProvider(provider)] ?: "")
                }
            UserPreferences(
                isDarkMode = prefs[Keys.IS_DARK_MODE] ?: false,
                hasExplicitThemeChoice = prefs[Keys.HAS_EXPLICIT_THEME] ?: false,
                isCalmMode = prefs[Keys.IS_CALM_MODE] ?: false,
                isSoundEnabled = prefs[Keys.IS_SOUND_ENABLED] ?: true,
                openRouterApiKey = prefs[Keys.OPENROUTER_API_KEY] ?: "",
                groqApiKey = prefs[Keys.GROQ_API_KEY] ?: "",
                providerApiKeys = dynamicKeys
            )
        }

    suspend fun setDarkMode(enabled: Boolean) {
        context.nexoraDataStore.edit { prefs ->
            prefs[Keys.IS_DARK_MODE] = enabled
            prefs[Keys.HAS_EXPLICIT_THEME] = true
        }
    }

    suspend fun setCalmMode(enabled: Boolean) {
        context.nexoraDataStore.edit { prefs ->
            prefs[Keys.IS_CALM_MODE] = enabled
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.nexoraDataStore.edit { prefs ->
            prefs[Keys.IS_SOUND_ENABLED] = enabled
        }
    }

    suspend fun setOpenRouterApiKey(key: String) {
        setProviderApiKey(com.example.domain.model.AiProvider.OPENROUTER, key)
    }

    suspend fun setGroqApiKey(key: String) {
        setProviderApiKey(com.example.domain.model.AiProvider.GROQ, key)
    }

    suspend fun setProviderApiKey(provider: com.example.domain.model.AiProvider, key: String) {
        if (!provider.requiresKey) return
        context.nexoraDataStore.edit { prefs ->
            prefs[Keys.keyForProvider(provider)] = key.trim()
        }
    }
}
