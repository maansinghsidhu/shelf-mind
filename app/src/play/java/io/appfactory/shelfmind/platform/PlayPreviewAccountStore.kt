package io.appfactory.shelfmind.platform

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import java.io.IOException

private val Context.playPreviewAccountStore: DataStore<Preferences> by preferencesDataStore(
    name = "play_oauth_preview",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

internal class PlayPreviewAccountStore(private val appContext: Context) {
    suspend fun readSavedAccount(): AccountState.SignedIn? {
        val prefs =
            appContext.playPreviewAccountStore.data
                .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
                .first()
        if (prefs[Keys.SIGNED_IN] != true) return null
        val name = prefs[Keys.DISPLAY_NAME]?.ifBlank { null } ?: "ShelfMind Preview"
        val email = prefs[Keys.EMAIL]?.ifBlank { null } ?: "preview@shelfmind.app"
        val provider =
            prefs[Keys.PROVIDER]?.let { raw ->
                runCatching { AuthProvider.valueOf(raw) }.getOrNull()
            } ?: AuthProvider.LOCAL_PREVIEW
        return AccountState.SignedIn(
            uid = "play-preview-user",
            displayName = name,
            email = email,
            provider = provider,
            isPreviewSession = true,
        )
    }

    suspend fun saveSession(
        displayName: String,
        email: String,
        provider: AuthProvider,
        timestampMs: Long,
    ): AccountState.SignedIn {
        safeEdit { prefs ->
            prefs[Keys.SIGNED_IN] = true
            prefs[Keys.DISPLAY_NAME] = displayName
            prefs[Keys.EMAIL] = email
            prefs[Keys.PROVIDER] = provider.name
            prefs[Keys.LAST_SIGN_IN_MS] = timestampMs
        }
        return AccountState.SignedIn(
            uid = "play-preview-user",
            displayName = displayName,
            email = email,
            provider = provider,
            isPreviewSession = true,
        )
    }

    suspend fun touchLastSignIn(timestampMs: Long) {
        safeEdit { it[Keys.LAST_SIGN_IN_MS] = timestampMs }
    }

    suspend fun clear() {
        safeEdit { prefs ->
            prefs[Keys.SIGNED_IN] = false
            prefs.remove(Keys.DISPLAY_NAME)
            prefs.remove(Keys.EMAIL)
            prefs.remove(Keys.PROVIDER)
            prefs.remove(Keys.LAST_SIGN_IN_MS)
        }
    }

    private suspend fun safeEdit(block: (MutablePreferences) -> Unit) {
        try {
            appContext.playPreviewAccountStore.edit(block)
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            // Non-fatal DataStore disk error guard
        } catch (_: IllegalStateException) {
            // Non-fatal closed DataStore guard
        }
    }

    private object Keys {
        val SIGNED_IN = booleanPreferencesKey("play_preview_signed_in")
        val DISPLAY_NAME = stringPreferencesKey("play_preview_name")
        val EMAIL = stringPreferencesKey("play_preview_email")
        val PROVIDER = stringPreferencesKey("play_preview_provider")
        val LAST_SIGN_IN_MS = longPreferencesKey("play_preview_last_sign_in_ms")
    }
}
