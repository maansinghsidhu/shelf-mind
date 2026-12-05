package io.appfactory.shelfmind.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.shelfmind.BuildConfig
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.data.AppSettings
import io.appfactory.shelfmind.data.AppThemeMode
import io.appfactory.shelfmind.domain.model.StorageZone
import io.appfactory.shelfmind.platform.AccountState
import io.appfactory.shelfmind.platform.AppLocaleManager
import io.appfactory.shelfmind.platform.AppTier
import io.appfactory.shelfmind.platform.AuthCapabilities
import io.appfactory.shelfmind.platform.CloudSyncState
import io.appfactory.shelfmind.platform.CloudSyncStatus
import io.appfactory.shelfmind.platform.DistributionInfo
import io.appfactory.shelfmind.ui.components.StatusPillBadge
import io.appfactory.shelfmind.ui.theme.hintItalic
import io.appfactory.shelfmind.ui.theme.tabular
import java.text.DateFormat
import java.util.Date

@Composable
internal fun AccountAndCloudCard(
    account: AccountState,
    capabilities: AuthCapabilities,
    syncState: CloudSyncState,
    isDeleting: Boolean,
    onOpenAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onAskLogout: () -> Unit,
    onAskDeleteAccount: () -> Unit,
) {
    if (DistributionInfo.IS_FOSS || !capabilities.isSignInSupported) {
        SettingsCard(stringResource(R.string.settings_foss_card_title)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.settings_foss_vault_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        stringResource(R.string.settings_foss_vault_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }

    when (account) {
        AccountState.SignedOut -> SignedOutAccountCard(onOpenAuth = onOpenAuth)
        is AccountState.SignedIn ->
            SignedInAccountCard(
                account = account,
                syncState = syncState,
                isDeleting = isDeleting,
                onSyncNow = onSyncNow,
                onAskLogout = onAskLogout,
                onAskDeleteAccount = onAskDeleteAccount,
            )
    }
}

@Composable
private fun SignedOutAccountCard(onOpenAuth: () -> Unit) {
    SettingsCard(stringResource(R.string.settings_account_card_title)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                imageVector = Icons.Filled.CloudSync,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(R.string.settings_account_signed_out_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(R.string.settings_account_signed_out_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Button(
            onClick = onOpenAuth,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(
                stringResource(R.string.settings_btn_sign_in_create),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SignedInAccountCard(
    account: AccountState.SignedIn,
    syncState: CloudSyncState,
    isDeleting: Boolean,
    onSyncNow: () -> Unit,
    onAskLogout: () -> Unit,
    onAskDeleteAccount: () -> Unit,
) {
    SettingsCard(stringResource(R.string.settings_account_card_title)) {
        SignedInHeaderRow(account = account, syncState = syncState)
        val providerLabel = stringResource(account.provider.labelRes)
        val syncDetails =
            if (syncState.lastSyncedAtMs != null) {
                stringResource(
                    R.string.settings_sync_details_format,
                    formatSyncTimestamp(syncState.lastSyncedAtMs),
                    syncState.syncedItemCount,
                    providerLabel,
                )
            } else {
                stringResource(R.string.settings_sync_ready_format, providerLabel)
            }
        Text(
            text = syncDetails,
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SignedInActionsRow(
            syncing = syncState.status == CloudSyncStatus.SYNCING,
            isDeleting = isDeleting,
            onSyncNow = onSyncNow,
            onAskLogout = onAskLogout,
        )
        OutlinedButton(
            onClick = onAskDeleteAccount,
            enabled = !isDeleting,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.tertiary),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text =
                stringResource(
                    if (isDeleting) R.string.settings_deleting_account else R.string.settings_btn_delete_account,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SignedInHeaderRow(account: AccountState.SignedIn, syncState: CloudSyncState) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier =
            Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = userInitials(account.displayName),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = account.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (account.email.isNotBlank()) {
                Text(
                    text = account.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        StatusPillBadge(
            label = stringResource(syncState.status.labelRes),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SignedInActionsRow(syncing: Boolean, isDeleting: Boolean, onSyncNow: () -> Unit, onAskLogout: () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onSyncNow,
            enabled = !syncing && !isDeleting,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) {
            if (syncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.settings_btn_sync_now), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onAskLogout,
            enabled = !isDeleting,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.settings_btn_log_out), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun PlanStatusCard(tier: AppTier, onOpenSubscription: () -> Unit) {
    val isPro = tier == AppTier.PRO
    SettingsCard(stringResource(R.string.settings_plan_card_title)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text =
                    stringResource(
                        if (isPro) R.string.settings_plan_pro_title else R.string.settings_plan_free_title,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text =
                    stringResource(
                        if (isPro) R.string.settings_plan_pro_body else R.string.settings_plan_free_body,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StatusPillBadge(
                label = stringResource(if (isPro) R.string.settings_tier_pro else R.string.settings_tier_free),
                containerColor =
                if (isPro) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                contentColor =
                if (isPro) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
            )
        }
        Button(
            onClick = onOpenSubscription,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Filled.Spa, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.settings_btn_manage_plan),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun LanguageSectionCard(onOpenLanguagePicker: () -> Unit) {
    val context = LocalContext.current
    val currentLanguage =
        AppLocaleManager.displayNameForTag(
            AppLocaleManager.getSelectedLocaleTag(context),
            stringResource(R.string.language_system_default),
        )
    Card(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).clickable(onClick = onOpenLanguagePicker),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Filled.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = currentLanguage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = stringResource(R.string.settings_language_change),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppPreferencesCard(
    settings: AppSettings,
    onPreference: (PreferenceChange) -> Unit,
    onRequestNotifications: () -> Unit,
    onTestAlert: () -> Unit,
) {
    SettingsCard(stringResource(R.string.settings_prefs_card_title)) {
        Text(stringResource(R.string.settings_theme_label), style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.themeMode == mode,
                    onClick = { onPreference(PreferenceChange.ThemeMode(mode)) },
                    label = { Text(stringResource(mode.labelRes), maxLines = 1) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
        Text(stringResource(R.string.settings_default_zone_label), style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StorageZone.entries.forEach { zone ->
                FilterChip(
                    selected = settings.defaultZone == zone,
                    onClick = { onPreference(PreferenceChange.DefaultZone(zone)) },
                    label = { Text(stringResource(zone.labelRes), maxLines = 1) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 4.dp))
        ToggleRow(
            title = stringResource(R.string.settings_alerts_title),
            subtitle = stringResource(R.string.settings_alerts_subtitle),
            checked = settings.alertsEnabled,
            onChange = { enabled ->
                onPreference(PreferenceChange.Alerts(enabled))
                if (enabled) onRequestNotifications()
            },
        )
        Stepper(
            title = stringResource(R.string.settings_alert_hour_title),
            value = stringResource(R.string.settings_alert_hour_format, settings.alertHour),
            onMinus = { onPreference(PreferenceChange.AlertHour((settings.alertHour + 23) % 24)) },
            onPlus = { onPreference(PreferenceChange.AlertHour((settings.alertHour + 1) % 24)) },
        )
        Stepper(
            title = stringResource(R.string.settings_warn_ahead_title),
            value = stringResource(R.string.settings_warn_ahead_format, settings.leadDays),
            onMinus = { onPreference(PreferenceChange.LeadDays(settings.leadDays - 1)) },
            onPlus = { onPreference(PreferenceChange.LeadDays(settings.leadDays + 1)) },
        )
        OutlinedButton(onClick = onTestAlert, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.settings_btn_test_alert))
        }
        HorizontalDivider(Modifier.padding(vertical = 4.dp))
        ToggleRow(
            title = stringResource(R.string.settings_dynamic_color_title),
            subtitle = stringResource(R.string.settings_dynamic_color_subtitle),
            checked = settings.dynamicColor,
            onChange = { onPreference(PreferenceChange.DynamicColor(it)) },
        )
        ToggleRow(
            title = stringResource(R.string.settings_haptics_title),
            subtitle = stringResource(R.string.settings_haptics_subtitle),
            checked = settings.haptics,
            onChange = { onPreference(PreferenceChange.Haptics(it)) },
        )
    }
}

@Composable
internal fun AboutAndGrowthCard(
    engineName: String,
    onRateApp: () -> Unit,
    onShareApp: () -> Unit,
    onSendFeedback: () -> Unit,
    onOpenLicenses: () -> Unit,
) {
    SettingsCard(stringResource(R.string.settings_about_card_title)) {
        ActionListRow(
            icon = Icons.Filled.StarRate,
            title = stringResource(R.string.settings_row_rate_title),
            subtitle = stringResource(R.string.settings_row_rate_subtitle),
            onClick = onRateApp,
        )
        ActionListRow(
            icon = Icons.Filled.Share,
            title = stringResource(R.string.settings_row_share_title),
            subtitle = stringResource(R.string.settings_row_share_subtitle),
            onClick = onShareApp,
        )
        ActionListRow(
            icon = Icons.Filled.Feedback,
            title = stringResource(R.string.settings_row_feedback_title),
            subtitle = stringResource(R.string.settings_row_feedback_subtitle),
            onClick = onSendFeedback,
        )
        ActionListRow(
            icon = Icons.Filled.Info,
            title = stringResource(R.string.settings_row_licenses_title),
            subtitle =
            stringResource(
                R.string.settings_row_licenses_subtitle_format,
                BuildConfig.VERSION_NAME,
                DistributionInfo.CHANNEL,
                engineName,
            ),
            onClick = onOpenLicenses,
        )
    }
}

@Composable
internal fun DeveloperPreviewSection(tier: AppTier, onToggleTier: (Boolean) -> Unit) {
    if (!BuildConfig.DEBUG && BuildConfig.FLAVOR != "foss") return
    var expanded by rememberSaveable { mutableStateOf(false) }
    val collapseCd = stringResource(R.string.settings_dev_cd_collapse)
    val expandCd = stringResource(R.string.settings_dev_cd_expand)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_dev_title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text =
                        stringResource(
                            if (tier == AppTier.PRO) {
                                R.string.settings_dev_pro_active
                            } else {
                                R.string.settings_dev_free_active
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) collapseCd else expandCd,
                )
            }
            if (expanded) {
                HorizontalDivider()
                ToggleRow(
                    title = stringResource(R.string.settings_dev_toggle_title),
                    subtitle = stringResource(R.string.settings_dev_toggle_subtitle),
                    checked = tier == AppTier.PRO,
                    onChange = onToggleTier,
                )
                Text(
                    text = stringResource(R.string.settings_dev_note),
                    style = MaterialTheme.typography.hintItalic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

@Composable
internal fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 52.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
internal fun Stepper(title: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    val decCd = stringResource(R.string.settings_cd_decrease_format, title)
    val incCd = stringResource(R.string.settings_cd_increase_format, title)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        IconButton(
            onClick = onMinus,
            modifier = Modifier.size(48.dp).semantics { contentDescription = decCd },
        ) { Icon(Icons.Filled.Remove, contentDescription = null) }
        Text(value, style = MaterialTheme.typography.bodyLarge.tabular())
        IconButton(
            onClick = onPlus,
            modifier = Modifier.size(48.dp).semantics { contentDescription = incCd },
        ) { Icon(Icons.Filled.Add, contentDescription = null) }
    }
}

@Composable
internal fun ActionListRow(icon: ImageVector, title: String, subtitle: String? = null, onClick: () -> Unit) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatSyncTimestamp(epochMs: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(epochMs))

private fun userInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    val letters = parts.take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
    return letters.ifEmpty { "S" }
}
