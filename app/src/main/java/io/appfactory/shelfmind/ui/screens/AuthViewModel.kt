package io.appfactory.shelfmind.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.shelfmind.AppContainer
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.platform.AccountState
import io.appfactory.shelfmind.platform.AuthProvider
import io.appfactory.shelfmind.platform.DeleteAccountResult
import io.appfactory.shelfmind.platform.LocalizedStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    SIGN_IN,
    CREATE_ACCOUNT,
    REAUTH,
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val reauthProvider: AuthProvider = AuthProvider.EMAIL_FIREBASE,
    val authCompleted: Boolean = false,
    val completionNotice: String? = null,
    val accountDeletedAfterReauth: Boolean = false,
)

class AuthViewModel(
    private val container: AppContainer,
    initialMode: AuthMode = AuthMode.SIGN_IN,
    prefilledEmail: String = "",
    initialReauthProvider: AuthProvider = AuthProvider.EMAIL_FIREBASE,
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            AuthUiState(
                mode = initialMode,
                email = prefilledEmail,
                reauthProvider = initialReauthProvider,
            ),
        )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun configureMode(
        mode: AuthMode,
        prefilledEmail: String = "",
        reauthProvider: AuthProvider = AuthProvider.EMAIL_FIREBASE,
    ) {
        _uiState.update { current ->
            current.copy(
                mode = mode,
                email = if (prefilledEmail.isNotBlank()) prefilledEmail else current.email,
                reauthProvider = reauthProvider,
                password = "",
                errorMessage = null,
                infoMessage = null,
                authCompleted = false,
                completionNotice = null,
                accountDeletedAfterReauth = false,
            )
        }
    }

    fun switchSignInOrCreate(createAccount: Boolean) {
        _uiState.update {
            it.copy(
                mode = if (createAccount) AuthMode.CREATE_ACCOUNT else AuthMode.SIGN_IN,
                errorMessage = null,
                infoMessage = null,
            )
        }
    }

    fun updateDisplayName(value: String) {
        _uiState.update { it.copy(displayName = value, errorMessage = null) }
    }

    fun updateEmail(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null, infoMessage = null) }
    }

    fun updatePassword(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun continueWithGoogle(activityContext: Context) {
        val current = _uiState.value
        if (current.isLoading) return
        viewModelScope.launch {
            val localized = LocalizedStrings.localizedContext(container.appContext)
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            if (current.mode == AuthMode.REAUTH) {
                val reauthRes = container.auth.reauthenticateWithGoogle(activityContext)
                applyReauthCompletion(container, localized, _uiState, reauthRes)
            } else {
                val res = container.auth.signInWithGoogle(activityContext)
                applySignInResult(
                    container,
                    localized,
                    _uiState,
                    res,
                    localized.getString(R.string.auth_err_google_signin),
                )
            }
        }
    }

    fun submitEmailForm() {
        val current = _uiState.value
        if (current.isLoading) return
        val localized = LocalizedStrings.localizedContext(container.appContext)
        val cleanEmail = current.email.trim()
        val validationError = validateAuthForm(localized, current, cleanEmail)
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            when (current.mode) {
                AuthMode.SIGN_IN ->
                    applySignInResult(
                        container,
                        localized,
                        _uiState,
                        container.auth.signInWithEmail(cleanEmail, current.password),
                        localized.getString(R.string.auth_err_email_signin),
                    )
                AuthMode.CREATE_ACCOUNT ->
                    applySignInResult(
                        container,
                        localized,
                        _uiState,
                        container.auth.createAccountWithEmail(current.displayName, cleanEmail, current.password),
                        localized.getString(R.string.auth_err_create_account),
                    )
                AuthMode.REAUTH ->
                    applyReauthCompletion(
                        container,
                        localized,
                        _uiState,
                        container.auth.reauthenticateWithEmail(current.password),
                    )
            }
        }
    }

    fun sendPasswordReset() {
        val current = _uiState.value
        if (current.isLoading) return
        val localized = LocalizedStrings.localizedContext(container.appContext)
        val cleanEmail = current.email.trim()
        if (!EMAIL_REGEX.matches(cleanEmail)) {
            _uiState.update {
                it.copy(errorMessage = localized.getString(R.string.auth_err_reset_enter_email))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val res = container.auth.sendPasswordReset(cleanEmail)
            res.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            infoMessage = localized.getString(R.string.auth_info_reset_sent_format, cleanEmail),
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: localized.getString(R.string.auth_err_reset_failed),
                        )
                    }
                },
            )
        }
    }

    fun consumeCompletion() {
        _uiState.update {
            it.copy(
                authCompleted = false,
                completionNotice = null,
                accountDeletedAfterReauth = false,
            )
        }
    }
}

private const val MIN_PASSWORD_LEN = 6
private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

private fun validateAuthForm(context: Context, state: AuthUiState, cleanEmail: String): String? = when {
    state.mode != AuthMode.REAUTH && !EMAIL_REGEX.matches(cleanEmail) ->
        context.getString(R.string.auth_err_invalid_email)
    state.password.isBlank() ->
        context.getString(R.string.auth_err_empty_password)
    state.mode == AuthMode.CREATE_ACCOUNT && state.password.length < MIN_PASSWORD_LEN ->
        context.getString(R.string.auth_err_short_password)
    else -> null
}

private suspend fun applySignInResult(
    container: AppContainer,
    context: Context,
    stateFlow: MutableStateFlow<AuthUiState>,
    result: Result<AccountState.SignedIn>,
    fallbackError: String,
) {
    result.fold(
        onSuccess = { signedIn ->
            val syncRes = container.cloudSync.syncNow(signedIn.uid)
            val notice =
                context.getString(
                    if (syncRes.isSuccess) R.string.auth_msg_signed_in_synced else R.string.auth_msg_signed_in_retry,
                )
            stateFlow.update {
                it.copy(
                    isLoading = false,
                    password = "",
                    authCompleted = true,
                    completionNotice = notice,
                )
            }
        },
        onFailure = { err ->
            stateFlow.update {
                it.copy(
                    isLoading = false,
                    errorMessage = err.message ?: fallbackError,
                )
            }
        },
    )
}

private suspend fun applyReauthCompletion(
    container: AppContainer,
    context: Context,
    stateFlow: MutableStateFlow<AuthUiState>,
    reauthResult: Result<Unit>,
) {
    if (reauthResult.isFailure) {
        stateFlow.update {
            it.copy(
                isLoading = false,
                errorMessage =
                reauthResult.exceptionOrNull()?.message
                    ?: context.getString(R.string.auth_err_reauth_failed),
            )
        }
        return
    }
    val deleteRes =
        container.auth.deleteAccount { uid ->
            container.cloudSync.deleteUserCloudData(uid)
        }
    when (deleteRes) {
        DeleteAccountResult.Success -> {
            container.cloudSync.resetLocalSyncMetadata()
            stateFlow.update {
                it.copy(
                    isLoading = false,
                    password = "",
                    accountDeletedAfterReauth = true,
                )
            }
        }
        is DeleteAccountResult.RequiresRecentLogin -> {
            stateFlow.update { it.copy(isLoading = false, errorMessage = deleteRes.message) }
        }
        is DeleteAccountResult.Failure -> {
            stateFlow.update { it.copy(isLoading = false, errorMessage = deleteRes.message) }
        }
    }
}
