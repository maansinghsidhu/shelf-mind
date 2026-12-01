package io.appfactory.shelfmind.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.shelfmind.BuildConfig
import io.appfactory.shelfmind.data.AppSettings
import io.appfactory.shelfmind.domain.ExportCodec
import io.appfactory.shelfmind.domain.model.BarcodeMemory
import io.appfactory.shelfmind.platform.AccountAuthRepository
import io.appfactory.shelfmind.platform.AccountState
import io.appfactory.shelfmind.platform.AppTier
import io.appfactory.shelfmind.platform.DistributionInfo
import io.appfactory.shelfmind.ui.components.SectionTitle
import io.appfactory.shelfmind.ui.theme.hintItalic
import io.appfactory.shelfmind.ui.theme.tabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

private const val MAX_IMPORT_BYTES = 8 * 1024 * 1024

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    tier: AppTier,
    auth: AccountAuthRepository,
    engineName: String,
    onSnack: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle(AppSettings())
    val learnedCount by viewModel.learnedCount.collectAsStateWithLifecycle(0)
    val learnedList by viewModel.learnedBarcodes.collectAsStateWithLifecycle(emptyList())
    val account by auth.accountState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var showBarcodes by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(message) {
        message?.let {
            onSnack(it)
            viewModel.consumeMessage()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { Text("Settings", style = MaterialTheme.typography.displaySmall) }
        item { PlanCard(tier = tier, onToggleTier = viewModel::setTier) }
        item {
            ExpiryAlertsCard(
                settings = settings,
                onPreference = viewModel::onPreference,
                onTestAlert = viewModel::sendTestAlert,
            )
        }
        item { AppearanceCard(settings = settings, onPreference = viewModel::onPreference) }
        item {
            DataOwnershipCard(
                learnedCount = learnedCount,
                viewModel = viewModel,
                onOpenBarcodes = { showBarcodes = true },
                onSnack = onSnack,
            )
        }
        item { OptionalAccountCard(account = account, auth = auth, viewModel = viewModel) }
        item { SectionTitle("About") }
        item {
            Text(
                "ShelfMind ${BuildConfig.VERSION_NAME} · ${DistributionInfo.CHANNEL}\nVision engine: $engineName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showBarcodes) {
        ModalBottomSheet(onDismissRequest = { showBarcodes = false }) {
            LearnedBarcodesSheet(
                barcodes = learnedList,
                onForget = viewModel::forgetBarcode,
            )
        }
    }
}

@Composable
private fun PlanCard(tier: AppTier, onToggleTier: (Boolean) -> Unit) {
    SettingsCard("Plan") {
        ToggleRow(
            title = "Pro Preview",
            subtitle = "Unlock Dual-Target Vision HUD, Batch Scanner, Rescue Chef & Receipt Import",
            checked = tier == AppTier.PRO,
            onChange = onToggleTier,
        )
        Text(
            "Billing live: ${BuildConfig.BILLING_ENABLED} · preview tier is free to test.",
            style = MaterialTheme.typography.hintItalic,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ExpiryAlertsCard(
    settings: AppSettings,
    onPreference: (PreferenceChange) -> Unit,
    onTestAlert: () -> Unit,
) {
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    SettingsCard("Expiry alerts") {
        ToggleRow(
            title = "Daily alerts",
            subtitle = "Actions: Mark Consumed, Move to Freezer +30d, Re-add to Grocery List",
            checked = settings.alertsEnabled,
            onChange = { enabled ->
                onPreference(PreferenceChange.Alerts(enabled))
                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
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
        OutlinedButton(onClick = onTestAlert, Modifier.heightIn(min = 48.dp)) {
            Text("Send preview notification")
        }
    }
}

@Composable
private fun AppearanceCard(settings: AppSettings, onPreference: (PreferenceChange) -> Unit) {
    SettingsCard("Appearance & feel") {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DataOwnershipCard(
    learnedCount: Int,
    viewModel: SettingsViewModel,
    onOpenBarcodes: () -> Unit,
    onSnack: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exportJson =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            uri?.let { u ->
                scope.launch {
                    val result = writeTextOnIo(context, u, viewModel.exportBackup(isCsv = false))
                    onSnack(if (result.isSuccess) "Exported JSON backup" else "Could not save export file")
                }
            }
        }
    val exportCsv =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
            uri?.let { u ->
                scope.launch {
                    val result = writeTextOnIo(context, u, viewModel.exportBackup(isCsv = true))
                    onSnack(if (result.isSuccess) "Exported CSV" else "Could not save export file")
                }
            }
        }
    val importDoc =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { u ->
                scope.launch {
                    readTextOnIo(context, u).fold(
                        onSuccess = { text ->
                            val isCsv =
                                ExportCodec.isCsvContent(text) ||
                                    u.lastPathSegment?.endsWith(".csv", ignoreCase = true) == true
                            viewModel.importBackup(text, isCsv = isCsv)
                        },
                        onFailure = { onSnack("Could not read that backup file") },
                    )
                }
            }
        }

    SettingsCard("Your data") {
        Text(
            "Everything stays on this device. Export and import freely.",
            style = MaterialTheme.typography.hintItalic,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { exportJson.launch("shelfmind-backup.json") },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Export JSON") }
            OutlinedButton(
                onClick = { exportCsv.launch("shelfmind-items.csv") },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Export CSV") }
            Button(
                onClick = {
                    val mimeTypes =
                        arrayOf("application/json", "text/csv", "text/comma-separated-values", "text/plain")
                    importDoc.launch(mimeTypes)
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Import JSON / CSV") }
            OutlinedButton(onClick = onOpenBarcodes, Modifier.heightIn(min = 48.dp)) {
                Text("$learnedCount barcodes")
            }
        }
    }
}

@Composable
private fun OptionalAccountCard(account: AccountState, auth: AccountAuthRepository, viewModel: SettingsViewModel) {
    val context = LocalContext.current
    SettingsCard("Account (optional)") {
        when (account) {
            AccountState.SignedOut -> {
                Text(auth.accountDescription, style = MaterialTheme.typography.bodySmall)
                Button(
                    onClick = { viewModel.signIn(context.findActivity()) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(auth.accountActionLabel) }
            }
            is AccountState.SignedIn -> {
                Text("${account.displayName} · ${account.provider}", style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = viewModel::signOut, Modifier.heightIn(min = 48.dp)) { Text("Sign out") }
            }
        }
    }
}

@Composable
private fun LearnedBarcodesSheet(barcodes: List<BarcodeMemory>, onForget: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Personal barcode memory", style = MaterialTheme.typography.headlineSmall)
        if (barcodes.isEmpty()) {
            Text(
                "No learned barcodes yet. Scan any unknown item once and save it.",
                style = MaterialTheme.typography.hintItalic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn(
                Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(barcodes, key = { it.barcode }) { mem ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(mem.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${mem.barcode} · ${mem.zone.label} · ${mem.shelfLifeDays}d",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { onForget(mem.barcode) },
                            modifier = Modifier.size(48.dp).semantics { contentDescription = "Forget ${mem.name}" },
                        ) { Icon(Icons.Filled.Delete, null) }
                    }
                }
            }
        }
    }
}

private suspend fun writeTextOnIo(context: Context, uri: Uri, text: String): Result<Unit> =
    withContext(Dispatchers.IO) {
        runCatching {
            val stream =
                context.contentResolver.openOutputStream(uri)
                    ?: throw IOException("Unable to open output stream")
            stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        }
    }

private suspend fun readTextOnIo(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val stream =
            context.contentResolver.openInputStream(uri)
                ?: throw IOException("Unable to open input stream")
        stream.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
                if (total > MAX_IMPORT_BYTES) throw IOException("Backup exceeds 8 MiB limit")
                out.write(buffer, 0, read)
            }
            out.toString(Charsets.UTF_8.name())
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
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
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun Stepper(title: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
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
