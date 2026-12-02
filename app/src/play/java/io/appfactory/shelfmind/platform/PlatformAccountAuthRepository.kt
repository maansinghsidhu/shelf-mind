package io.appfactory.shelfmind.platform

import android.content.Context
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Play-flavor Google OAuth (Credential Manager) + Email/Password Firebase Auth repository
 * strictly isolated to Identity Platform tenant `BuildConfig.FIREBASE_TENANT_ID` (`shelf-mind-vovp2`).
 * Automatically falls back to a persisted Local Preview session when `google-services.json` is absent.
 */
class PlatformAccountAuthRepository internal constructor(
    context: Context,
    private val gateway: PlayAuthGateway,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val nowMs: () -> Long = System::currentTimeMillis,
) : AccountAuthRepository,
    AutoCloseable {
    constructor(context: Context) : this(
        context = context,
        gateway = LivePlayAuthGateway(context.applicationContext),
    )

    private val previewStore = PlayPreviewAccountStore(context.applicationContext)
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    override val capabilities: AuthCapabilities
        get() {
            val liveFirebase = gateway.isFirebaseReady()
            return AuthCapabilities(
                isSignInSupported = true,
                isEmailAuthSupported = true,
                isCloudSyncSupported = true,
                isLiveFirebaseConfigured = liveFirebase,
                providerLabel = if (liveFirebase) "Google & Email Cloud Account" else "Cloud Account (Preview)",
            )
        }

    init {
        scope.launch {
            restoreSavedAccount(gateway, previewStore)?.let { _accountState.value = it }
        }
    }

    override suspend fun signInWithGoogle(activityContext: Context): Result<AccountState.SignedIn> {
        val activity = PlayFirebaseEnv.unwrapActivity(activityContext)
        return if (!gateway.isGoogleSignInReady() || activity == null) {
            val preview =
                previewStore.saveSession(
                    displayName = "Google Preview User",
                    email = "preview@shelfmind.app",
                    provider = AuthProvider.LOCAL_PREVIEW,
                    timestampMs = nowMs(),
                )
            _accountState.value = preview
            Result.success(preview)
        } else {
            executeAuthCall {
                val signedIn = gateway.signInWithGoogle(activity).toSignedIn()
                _accountState.value = signedIn
                signedIn
            }
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        val validationError = validateCredentials(cleanEmail, password, requireLength = false)
        return when {
            validationError != null -> Result.failure(IllegalArgumentException(validationError))
            !gateway.isFirebaseReady() -> {
                val fallbackName = cleanEmail.substringBefore("@").ifBlank { "Kitchen Member" }
                val preview =
                    previewStore.saveSession(fallbackName, cleanEmail, AuthProvider.LOCAL_PREVIEW, nowMs())
                _accountState.value = preview
                Result.success(preview)
            }
            else ->
                executeAuthCall {
                    val signedIn = gateway.authenticateWithEmail("", cleanEmail, password, false).toSignedIn()
                    _accountState.value = signedIn
                    signedIn
                }
        }
    }

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().take(MAX_NAME_LEN)
        val validationError = validateCredentials(cleanEmail, password, requireLength = true)
        return when {
            validationError != null -> Result.failure(IllegalArgumentException(validationError))
            !gateway.isFirebaseReady() -> {
                val fallbackName = cleanName.ifBlank { cleanEmail.substringBefore("@").ifBlank { "Kitchen Member" } }
                val preview =
                    previewStore.saveSession(fallbackName, cleanEmail, AuthProvider.LOCAL_PREVIEW, nowMs())
                _accountState.value = preview
                Result.success(preview)
            }
            else ->
                executeAuthCall {
                    val signedIn =
                        gateway.authenticateWithEmail(cleanName, cleanEmail, password, true).toSignedIn()
                    _accountState.value = signedIn
                    signedIn
                }
        }
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        return when {
            !EMAIL_PATTERN.matches(cleanEmail) ->
                Result.failure(IllegalArgumentException("Please enter a valid email address."))
            !gateway.isFirebaseReady() -> Result.success(Unit)
            else -> executeAuthCall { gateway.sendPasswordReset(cleanEmail) }
        }
    }

    override suspend fun reauthenticateWithGoogle(activityContext: Context): Result<Unit> {
        val activity = PlayFirebaseEnv.unwrapActivity(activityContext)
        return if (!gateway.isGoogleSignInReady() || activity == null) {
            previewStore.touchLastSignIn(nowMs())
            Result.success(Unit)
        } else {
            executeAuthCall { gateway.reauthenticate(activity = activity, password = null) }
        }
    }

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> = when {
        password.isBlank() -> Result.failure(IllegalArgumentException("Please enter your password to confirm."))
        !gateway.isFirebaseReady() -> {
            previewStore.touchLastSignIn(nowMs())
            Result.success(Unit)
        }
        else -> executeAuthCall { gateway.reauthenticate(activity = null, password = password) }
    }

    override suspend fun signOut() {
        gateway.signOut()
        previewStore.clear()
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(beforeAuthDelete: suspend (uid: String) -> Result<Unit>): DeleteAccountResult {
        val current = _accountState.value as? AccountState.SignedIn
        val usePreview = !gateway.isFirebaseReady() || current?.isPreviewSession == true
        return if (usePreview) {
            deletePreviewSession(
                current = current,
                previewStore = previewStore,
                onCleared = { _accountState.value = AccountState.SignedOut },
                beforeAuthDelete = beforeAuthDelete,
            )
        } else {
            deleteLiveSession(gateway, nowMs, { signOut() }, beforeAuthDelete)
        }
    }

    override fun close() {
        scope.cancel()
    }

    private companion object {
        const val MAX_NAME_LEN = 64
    }
}

private const val MIN_PASSWORD_LEN = 6
private const val RECENT_LOGIN_WINDOW_MS = 4 * 60 * 1000L
private val EMAIL_PATTERN = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

private suspend fun restoreSavedAccount(
    gateway: PlayAuthGateway,
    previewStore: PlayPreviewAccountStore,
): AccountState.SignedIn? = try {
    if (gateway.isFirebaseReady()) {
        gateway.currentUser()?.toSignedIn()
    } else {
        previewStore.readSavedAccount()
    }
} catch (e: CancellationException) {
    throw e
} catch (_: IllegalStateException) {
    null
} catch (_: SecurityException) {
    null
}

private suspend fun deleteLiveSession(
    gateway: PlayAuthGateway,
    nowMs: () -> Long,
    onSignedOut: suspend () -> Unit,
    beforeAuthDelete: suspend (uid: String) -> Result<Unit>,
): DeleteAccountResult {
    val userResult =
        runCatching { gateway.reloadCurrentUser() ?: gateway.currentUser() }
            .recoverCatching { err ->
                gateway.currentUser() ?: throw err
            }
    val user =
        userResult.getOrElse { err ->
            return DeleteAccountResult.Failure(PlayAuthErrorMapper.map(err))
        }
    val isRecent = user != null && user.lastSignInMs > 0L && (nowMs() - user.lastSignInMs) <= RECENT_LOGIN_WINDOW_MS
    return when {
        user == null -> DeleteAccountResult.Failure("No signed-in cloud account found.")
        !isRecent ->
            DeleteAccountResult.RequiresRecentLogin(
                provider = user.provider,
                email = user.email,
                message = "For your security, please verify your sign-in before deleting your account.",
            )
        else -> {
            val cloudCleanup = beforeAuthDelete(user.uid)
            if (cloudCleanup.isFailure) {
                val msg =
                    cloudCleanup.exceptionOrNull()?.let { PlayAuthErrorMapper.map(it) }
                        ?: "Couldn't delete synced cloud data right now. Please try again."
                DeleteAccountResult.Failure(msg)
            } else {
                finishAuthDeletion(gateway, user, onSignedOut)
            }
        }
    }
}

private suspend fun finishAuthDeletion(
    gateway: PlayAuthGateway,
    user: FirebaseUserSnapshot,
    onSignedOut: suspend () -> Unit,
): DeleteAccountResult = try {
    gateway.deleteCurrentUser()
    onSignedOut()
    DeleteAccountResult.Success
} catch (e: CancellationException) {
    throw e
} catch (_: FirebaseAuthRecentLoginRequiredException) {
    DeleteAccountResult.RequiresRecentLogin(
        provider = user.provider,
        email = user.email,
        message = "Please verify your sign-in again to permanently delete your account.",
    )
} catch (e: FirebaseException) {
    DeleteAccountResult.Failure(PlayAuthErrorMapper.map(e))
} catch (e: IllegalStateException) {
    DeleteAccountResult.Failure(PlayAuthErrorMapper.map(e))
}

private suspend fun deletePreviewSession(
    current: AccountState.SignedIn?,
    previewStore: PlayPreviewAccountStore,
    onCleared: () -> Unit,
    beforeAuthDelete: suspend (uid: String) -> Result<Unit>,
): DeleteAccountResult = if (current == null) {
    DeleteAccountResult.Failure("No signed-in account found.")
} else if (beforeAuthDelete(current.uid).isFailure) {
    DeleteAccountResult.Failure("Unable to clear preview cloud backup.")
} else {
    previewStore.clear()
    onCleared()
    DeleteAccountResult.Success
}

private suspend fun <T> executeAuthCall(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: GetCredentialException) {
    Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e), e))
} catch (e: GoogleIdTokenParsingException) {
    Result.failure(IllegalStateException("Google credential response could not be verified.", e))
} catch (e: FirebaseException) {
    Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e), e))
} catch (e: IllegalArgumentException) {
    Result.failure(e)
} catch (e: IllegalStateException) {
    Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e), e))
} catch (e: SecurityException) {
    Result.failure(
        IllegalStateException(
            "Sign-in services are unavailable on this device. Try Email Sign-In or continue offline.",
            e,
        ),
    )
}

private fun FirebaseUserSnapshot.toSignedIn(): AccountState.SignedIn = AccountState.SignedIn(
    uid = uid,
    displayName = displayName,
    email = email,
    provider = provider,
    isPreviewSession = false,
)

private fun validateCredentials(email: String, password: String, requireLength: Boolean): String? = when {
    !EMAIL_PATTERN.matches(email) -> "Please enter a valid email address."
    password.isBlank() -> "Please enter your password."
    requireLength && password.length < MIN_PASSWORD_LEN -> "Password must be at least 6 characters."
    else -> null
}
