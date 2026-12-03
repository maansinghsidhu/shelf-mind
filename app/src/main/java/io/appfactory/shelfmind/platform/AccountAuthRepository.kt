package io.appfactory.shelfmind.platform

import android.content.Context
import androidx.annotation.StringRes
import io.appfactory.shelfmind.R
import kotlinx.coroutines.flow.StateFlow

enum class AuthProvider(val label: String) {
    NONE("Offline"),
    LOCAL_PREVIEW("Preview Session"),
    GOOGLE_FIREBASE("Google"),
    EMAIL_FIREBASE("Email"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            NONE -> R.string.auth_provider_offline
            LOCAL_PREVIEW -> R.string.auth_provider_preview
            GOOGLE_FIREBASE -> R.string.auth_provider_google
            EMAIL_FIREBASE -> R.string.auth_provider_email
        }
}

sealed interface AccountState {
    data object SignedOut : AccountState

    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String,
        val provider: AuthProvider,
        val isPreviewSession: Boolean = false,
    ) : AccountState
}

data class AuthCapabilities(
    val isSignInSupported: Boolean,
    val isEmailAuthSupported: Boolean = false,
    val isCloudSyncSupported: Boolean = false,
    val isLiveFirebaseConfigured: Boolean = false,
    val providerLabel: String = "On-Device Storage",
)

sealed interface DeleteAccountResult {
    data object Success : DeleteAccountResult

    data class RequiresRecentLogin(val provider: AuthProvider, val email: String, val message: String) :
        DeleteAccountResult

    data class Failure(val message: String) : DeleteAccountResult
}

/**
 * Optional Google OAuth + Email/Password Firebase Auth abstraction.
 * Never blocks offline-first launch; `foss` uses 100% offline storage and
 * `play` uses Credential Manager + Firebase Auth (with preview fallback when unconfigured).
 */
interface AccountAuthRepository {
    val accountState: StateFlow<AccountState>
    val capabilities: AuthCapabilities

    suspend fun signInWithGoogle(activityContext: Context): Result<AccountState.SignedIn>

    suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn>

    suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun reauthenticateWithGoogle(activityContext: Context): Result<Unit>

    suspend fun reauthenticateWithEmail(password: String): Result<Unit>

    suspend fun signOut()

    /**
     * Safely deletes the user account:
     * 1. Verifies recent login BEFORE deleting cloud data, returning
     *    [DeleteAccountResult.RequiresRecentLogin] if re-authentication is required.
     * 2. Runs [beforeAuthDelete] to erase isolated Firestore documents for `uid`.
     * 3. Deletes the remote auth account and clears local session state.
     */
    suspend fun deleteAccount(beforeAuthDelete: suspend (uid: String) -> Result<Unit>): DeleteAccountResult
}
