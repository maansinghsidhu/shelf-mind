package io.appfactory.shelfmind.platform

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS, 100% FOSS offline account repository for F-Droid and GitHub Releases.
 * Never makes network calls and never imports Google or Firebase SDKs.
 */
class PlatformAccountAuthRepository : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    override val capabilities: AuthCapabilities =
        AuthCapabilities(
            isSignInSupported = false,
            isEmailAuthSupported = false,
            isCloudSyncSupported = false,
            isLiveFirebaseConfigured = false,
            providerLabel = "100% Offline (FOSS)",
        )

    override suspend fun signInWithGoogle(activityContext: Context): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException(OFFLINE_MESSAGE))

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = Result.failure(UnsupportedOperationException(OFFLINE_MESSAGE))

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = Result.failure(UnsupportedOperationException(OFFLINE_MESSAGE))

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        Result.failure(UnsupportedOperationException(OFFLINE_MESSAGE))

    override suspend fun reauthenticateWithGoogle(activityContext: Context): Result<Unit> =
        Result.failure(UnsupportedOperationException(OFFLINE_MESSAGE))

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> =
        Result.failure(UnsupportedOperationException(OFFLINE_MESSAGE))

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        beforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        _accountState.value = AccountState.SignedOut
        return DeleteAccountResult.Success
    }

    private companion object {
        const val OFFLINE_MESSAGE =
            "This FOSS release stays 100% offline. Export JSON or CSV backups directly in Settings."
    }
}
