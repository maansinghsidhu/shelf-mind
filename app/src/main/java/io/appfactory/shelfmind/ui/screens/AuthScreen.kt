package io.appfactory.shelfmind.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.platform.AuthProvider
import io.appfactory.shelfmind.ui.components.HerbariumPantryEmblem
import io.appfactory.shelfmind.ui.theme.hintItalic

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    onBackOffline: () -> Unit,
    onAuthCompleted: (String) -> Unit,
    onAccountDeleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val defaultNotice = stringResource(R.string.auth_msg_signed_in_synced)
    LaunchedEffect(state.authCompleted) {
        if (state.authCompleted) {
            val notice = state.completionNotice ?: defaultNotice
            viewModel.consumeCompletion()
            onAuthCompleted(notice)
        }
    }
    LaunchedEffect(state.accountDeletedAfterReauth) {
        if (state.accountDeletedAfterReauth) {
            viewModel.consumeCompletion()
            onAccountDeleted()
        }
    }

    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AuthTopBar(mode = state.mode, onBackOffline = onBackOffline)
        AuthHeroSection(mode = state.mode)
        AuthMessageBanners(errorMessage = state.errorMessage, infoMessage = state.infoMessage)

        if (state.mode != AuthMode.REAUTH) {
            AuthModeSegmentedToggle(
                isCreateAccount = state.mode == AuthMode.CREATE_ACCOUNT,
                onSwitch = viewModel::switchSignInOrCreate,
            )
        }

        AuthActionsSection(
            state = state,
            viewModel = viewModel,
            onGoogleClick = { viewModel.continueWithGoogle(context) },
            onBackOffline = onBackOffline,
        )
        Spacer(Modifier.size(8.dp))
    }
}

@Composable
private fun AuthActionsSection(
    state: AuthUiState,
    viewModel: AuthViewModel,
    onGoogleClick: () -> Unit,
    onBackOffline: () -> Unit,
) {
    val showGoogleButton =
        state.mode != AuthMode.REAUTH || state.reauthProvider != AuthProvider.EMAIL_FIREBASE
    if (showGoogleButton) {
        Button(
            onClick = onGoogleClick,
            enabled = !state.isLoading,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.width(10.dp))
            } else {
                Icon(Icons.Filled.AccountCircle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text =
                stringResource(
                    if (state.mode == AuthMode.REAUTH) R.string.auth_btn_google_reauth else R.string.auth_btn_google,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    val showEmailForm =
        state.mode != AuthMode.REAUTH || state.reauthProvider != AuthProvider.GOOGLE_FIREBASE
    if (showEmailForm) {
        if (showGoogleButton) AuthDivider()
        AuthEmailFormCard(state = state, viewModel = viewModel)
    }

    OutlinedButton(
        onClick = onBackOffline,
        enabled = !state.isLoading,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Text(
            text =
            stringResource(
                if (state.mode == AuthMode.REAUTH) {
                    R.string.auth_btn_cancel_deletion
                } else {
                    R.string.auth_btn_continue_without
                },
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AuthTopBar(mode: AuthMode, onBackOffline: () -> Unit) {
    val backCd = stringResource(R.string.action_back)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = onBackOffline,
            modifier = Modifier.size(48.dp).semantics { contentDescription = backCd },
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
        }
        if (mode != AuthMode.REAUTH) {
            TextButton(onClick = onBackOffline, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.auth_btn_continue_offline))
            }
        }
    }
}

@Composable
private fun AuthHeroSection(mode: AuthMode) {
    val headline =
        stringResource(
            when (mode) {
                AuthMode.SIGN_IN -> R.string.auth_hero_sign_in_title
                AuthMode.CREATE_ACCOUNT -> R.string.auth_hero_create_title
                AuthMode.REAUTH -> R.string.auth_hero_reauth_title
            },
        )
    val subtitle =
        stringResource(
            when (mode) {
                AuthMode.SIGN_IN -> R.string.auth_hero_sign_in_subtitle
                AuthMode.CREATE_ACCOUNT -> R.string.auth_hero_create_subtitle
                AuthMode.REAUTH -> R.string.auth_hero_reauth_subtitle
            },
        )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HerbariumPantryEmblem(size = 96.dp)
        Text(
            text = headline,
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AuthMessageBanners(errorMessage: String?, infoMessage: String?) {
    errorMessage?.let { msg ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        ) {
            Text(
                text = msg,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(14.dp),
            )
        }
    }
    infoMessage?.let { msg ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
            Text(
                text = msg,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(14.dp),
            )
        }
    }
}

@Composable
private fun AuthModeSegmentedToggle(isCreateAccount: Boolean, onSwitch: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FilterChip(
            selected = !isCreateAccount,
            onClick = { onSwitch(false) },
            label = { Text(stringResource(R.string.auth_tab_sign_in), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        )
        FilterChip(
            selected = isCreateAccount,
            onClick = { onSwitch(true) },
            label = {
                Text(stringResource(R.string.auth_tab_create_account), maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        )
    }
}

@Composable
private fun AuthDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(R.string.auth_divider_or_email),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun AuthEmailFormCard(state: AuthUiState, viewModel: AuthViewModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.mode == AuthMode.CREATE_ACCOUNT) {
                OutlinedTextField(
                    value = state.displayName,
                    onValueChange = viewModel::updateDisplayName,
                    label = { Text(stringResource(R.string.auth_field_display_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (state.mode != AuthMode.REAUTH) {
                OutlinedTextField(
                    value = state.email,
                    onValueChange = viewModel::updateEmail,
                    label = { Text(stringResource(R.string.auth_field_email)) },
                    singleLine = true,
                    keyboardOptions =
                    KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else if (state.email.isNotBlank()) {
                Text(
                    text = stringResource(R.string.auth_confirm_password_for_format, state.email),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            PasswordField(
                password = state.password,
                visible = state.isPasswordVisible,
                isCreateAccount = state.mode == AuthMode.CREATE_ACCOUNT,
                onPasswordChange = viewModel::updatePassword,
                onToggleVisibility = viewModel::togglePasswordVisibility,
                onDone = viewModel::submitEmailForm,
            )
            if (state.mode == AuthMode.SIGN_IN) {
                TextButton(
                    onClick = viewModel::sendPasswordReset,
                    enabled = !state.isLoading,
                    modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.auth_btn_forgot_password)) }
            }
            val submitLabel =
                stringResource(
                    when (state.mode) {
                        AuthMode.SIGN_IN -> R.string.auth_btn_sign_in_email
                        AuthMode.CREATE_ACCOUNT -> R.string.auth_btn_create_account
                        AuthMode.REAUTH -> R.string.auth_btn_verify_delete
                    },
                )
            Button(
                onClick = viewModel::submitEmailForm,
                enabled = !state.isLoading,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(submitLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun PasswordField(
    password: String,
    visible: Boolean,
    isCreateAccount: Boolean,
    onPasswordChange: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    onDone: () -> Unit,
) {
    val toggleDesc = stringResource(if (visible) R.string.auth_cd_hide_password else R.string.auth_cd_show_password)
    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text(stringResource(R.string.auth_field_password)) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        supportingText =
        if (isCreateAccount) {
            { Text(stringResource(R.string.auth_password_hint), style = MaterialTheme.typography.hintItalic) }
        } else {
            null
        },
        trailingIcon = {
            IconButton(
                onClick = onToggleVisibility,
                modifier = Modifier.size(48.dp).semantics { contentDescription = toggleDesc },
            ) {
                Icon(
                    imageVector = if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = null,
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}
