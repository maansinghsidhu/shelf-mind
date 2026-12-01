package io.appfactory.shelfmind.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.shelfmind.BuildConfig
import io.appfactory.shelfmind.data.AppSettings
import io.appfactory.shelfmind.data.AppThemeMode
import io.appfactory.shelfmind.domain.model.StorageZone
import io.appfactory.shelfmind.platform.AccountState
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
        SettingsCard("100% Offline & Private (FOSS)") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f)) {
                    Text("On-device kitchen vault", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Zero internet permission, zero Google services, and zero tracking. " +
                            "Use portable JSON or CSV backup below anytime.",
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
    SettingsCard("Account & Cloud Backup") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                imageVector = Icons.Filled.CloudSync,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Optional free cloud backup", style = MaterialTheme.typography.titleMedium)
                Text(
                    "ShelfMind works 100% offline. Sign in with Google or email to sync your pantry across devices.",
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
            Text("Sign in or create account", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    SettingsCard("Account & Cloud Backup") {
        SignedInHeaderRow(account = account, syncState = syncState)
        val syncDetails =
            if (syncState.lastSyncedAtMs != null) {
                "Last synced ${formatSyncTimestamp(syncState.lastSyncedAtMs)} · " +
                    "${syncState.syncedItemCount} items · ${account.provider.label}"
            } else {
                "Signed in via ${account.provider.label} · Tap Sync now to back up your shelf"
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
                text = if (isDeleting) "Deleting account..." else "Delete account",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SignedInHeaderRow(
    account: AccountState.SignedIn,
    syncState: CloudSyncState,
) {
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
            label = syncState.status.label,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SignedInActionsRow(
    syncing: Boolean,
    isDeleting: Boolean,
    onSyncNow: () -> Unit,
    onAskLogout: () -> Unit,
) {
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
            Text("Sync now", maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onAskLogout,
            enabled = !isDeleting,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Log out", maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun PlanStatusCard(
    tier: AppTier,
    onOpenSubscription: () -> Unit,
) {
    val isPro = tier == AppTier.PRO
    SettingsCard("Subscription & Plan") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isPro) "ShelfMind Pro active" else "Free Plan (Unlimited Items)",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text =
                    if (isPro) {
                        "Dual-Target HUD, Batch Scanner, Rescue Chef & Receipt Importer unlocked."
                    } else {
                        "Upgrade anytime for Dual-Target Vision HUD, Rescue Chef & Batch tools."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StatusPillBadge(
                label = if (isPro) "PRO" else "FREE",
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
            Text("Manage plan & compare features", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun AppPreferencesCard(
    settings: AppSettings,
    onPreference: (PreferenceChange) -> Unit,
    onRequestNotifications: () -> Unit,
    onTestAlert: () -> Unit,
) {
    SettingsCard("App Preferences") {
        Text("Theme", style = MaterialTheme.typography.titleSmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.themeMode == mode,
                    onClick = { onPreference(PreferenceChange.ThemeMode(mode)) },
                    label = { Text(mode.label, maxLines = 1) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
        Text("Default storage zone", style = MaterialTheme.typography.titleSmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StorageZone.entries.forEach { zone ->
                FilterChip(
                    selected = settings.defaultZone == zone,
                    onClick = { onPreference(PreferenceChange.DefaultZone(zone)) },
                    label = { Text(zone.label, maxLines = 1) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 4.dp))
        ToggleRow(
            title = "Daily expiry alerts",
            subtitle = "Notification actions: Mark Consumed, Move to Freezer +30d, Re-add to List",
            checked = settings.alertsEnabled,
            onChange = { enabled ->
                onPreference(PreferenceChange.Alerts(enabled))
                if (enabled) onRequestNotifications()
            },
        )
        Stepper(
            title = "Alert hour",
            value = "${settings.alertHour}:00",
            onMinus = { onPreference(PreferenceChange.AlertHour((settings.alertHour + 23) % 24)) },
            onPlus = { onPreference(PreferenceChange.AlertHour((settings.alertHour + 1) % 24)) },
        )
        Stepper(
            title = "Warn ahead",
            value = "${settings.leadDays} days",
            onMinus = { onPreference(PreferenceChange.LeadDays(settings.leadDays - 1)) },
            onPlus = { onPreference(PreferenceChange.LeadDays(settings.leadDays + 1)) },
        )
        OutlinedButton(onClick = onTestAlert, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Send preview notification")
        }
        HorizontalDivider(Modifier.padding(vertical = 4.dp))
        ToggleRow(
            title = "Dynamic color",
            subtitle = "Use your wallpaper palette instead of Organic Calm",
            checked = settings.dynamicColor,
            onChange = { onPreference(PreferenceChange.DynamicColor(it)) },
        )
        ToggleRow(
            title = "Haptics",
            subtitle = "Spring swipe ticks and scanner lock confirmations",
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
    SettingsCard("About & Growth") {
        ActionListRow(
            icon = Icons.Filled.StarRate,
            title = "Rate ShelfMind",
            subtitle = "Helps others discover zero-ad kitchen tracking",
            onClick = onRateApp,
        )
        ActionListRow(
            icon = Icons.Filled.Share,
            title = "Share ShelfMind",
            subtitle = "Invite family or roommates to waste less food",
            onClick = onShareApp,
        )
        ActionListRow(
            icon = Icons.Filled.Feedback,
            title = "Send feedback",
            subtitle = "Report an issue or request a staple",
            onClick = onSendFeedback,
        )
        ActionListRow(
            icon = Icons.Filled.Info,
            title = "Version & Open-Source Licenses",
            subtitle = "v${BuildConfig.VERSION_NAME} · ${DistributionInfo.CHANNEL} · $engineName",
            onClick = onOpenLicenses,
        )
    }
}

@Composable
internal fun DeveloperPreviewSection(
    tier: AppTier,
    onToggleTier: (Boolean) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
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
                    Text("Developer & Preview", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (tier == AppTier.PRO) "Preview mode: Pro active" else "Preview mode: Free tier",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse Developer Preview" else "Expand Developer Preview",
                )
            }
            if (expanded) {
                HorizontalDivider()
                ToggleRow(
                    title = "Pro Preview",
                    subtitle = "Test Dual-Target Vision HUD, Batch Scanner, Rescue Chef & Receipt Import",
                    checked = tier == AppTier.PRO,
                    onChange = onToggleTier,
                )
                Text(
                    text = "Switch freely between Free and Pro tiers before Play Billing launches.",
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
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        IconButton(
            onClick = onMinus,
            modifier = Modifier.size(48.dp).semantics { contentDescription = "Decrease $title" },
        ) { Icon(Icons.Filled.Remove, contentDescription = null) }
        Text(value, style = MaterialTheme.typography.bodyLarge.tabular())
        IconButton(
            onClick = onPlus,
            modifier = Modifier.size(48.dp).semantics { contentDescription = "Increase $title" },
        ) { Icon(Icons.Filled.Add, contentDescription = null) }
    }
}

@Composable
internal fun ActionListRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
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
