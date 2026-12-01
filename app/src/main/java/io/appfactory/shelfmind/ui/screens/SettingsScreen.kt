package io.appfactory.shelfmind.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.shelfmind.BuildConfig
import io.appfactory.shelfmind.data.AppSettings
import io.appfactory.shelfmind.domain.ExportCodec
import io.appfactory.shelfmind.domain.model.BarcodeMemory
import io.appfactory.shelfmind.platform.AccountState
import io.appfactory.shelfmind.platform.AppTier
import io.appfactory.shelfmind.platform.AuthCapabilities
import io.appfactory.shelfmind.platform.AuthProvider
import io.appfactory.shelfmind.platform.CloudSyncState
import io.appfactory.shelfmind.platform.DistributionInfo
import io.appfactory.shelfmind.ui.theme.hintItalic
import io.appfactory.shelfmind.ui.theme.tabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

private const val MAX_IMPORT_BYTES = 8 * 1024 * 1024

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    tier: AppTier,
    engineName: String,
    onOpenAuth: () -> Unit,
    onOpenReauth: (AuthProvider, String) -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenLegalSheet: (SettingsLegalSheet) -> Unit,
    onSnack: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle(AppSettings())
    val learnedCount by viewModel.learnedCount.collectAsStateWithLifecycle(0)
    val learnedList by viewModel.learnedBarcodes.collectAsStateWithLifecycle(emptyList())
    val account by viewModel.accountState.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val isDeleting by viewModel.isDeletingAccount.collectAsStateWithLifecycle()
    var showBarcodes by rememberSaveable { mutableStateOf(false) }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var deleteStep by rememberSaveable { mutableIntStateOf(0) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    SettingsEffects(viewModel = viewModel, onSnack = onSnack, onOpenReauth = onOpenReauth)
    SettingsBodyList(
        modifier = modifier,
        tier = tier,
        engineName = engineName,
        settings = settings,
        learnedCount = learnedCount,
        account = account,
        syncState = syncState,
        isDeleting = isDeleting,
        authCapabilities = viewModel.authCapabilities,
        viewModel = viewModel,
        onOpenAuth = onOpenAuth,
        onOpenSubscription = onOpenSubscription,
        onRequestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onOpenBarcodes = { showBarcodes = true },
        onAskLogout = { showLogoutDialog = true },
        onAskDeleteAccount = { deleteStep = 1 },
        onAskClearCache = { showClearCacheDialog = true },
        onOpenLegalSheet = onOpenLegalSheet,
        onSnack = onSnack,
    )
    SettingsScreenOverlays(
        showBarcodes = showBarcodes,
        learnedList = learnedList,
        showLogoutDialog = showLogoutDialog,
        deleteStep = deleteStep,
        showClearCacheDialog = showClearCacheDialog,
        onDismissBarcodes = { showBarcodes = false },
        onForgetBarcode = viewModel::forgetBarcode,
        onDismissLogout = { showLogoutDialog = false },
        onConfirmLogout = {
            showLogoutDialog = false
            viewModel.performAccountAction(SettingsAccountAction.SIGN_OUT)
        },
        onSetDeleteStep = { deleteStep = it },
        onConfirmDeleteAccount = {
            deleteStep = 0
            viewModel.performAccountAction(SettingsAccountAction.DELETE_ACCOUNT)
        },
        onDismissClearCache = { showClearCacheDialog = false },
        onConfirmClearCache = {
            showClearCacheDialog = false
            viewModel.performAccountAction(SettingsAccountAction.CLEAR_CACHE)
        },
    )
}

@Composable
private fun SettingsEffects(
    viewModel: SettingsViewModel,
    onSnack: (String) -> Unit,
    onOpenReauth: (AuthProvider, String) -> Unit,
) {
    val message by viewModel.message.collectAsStateWithLifecycle()
    val reauthRequired by viewModel.reauthRequired.collectAsStateWithLifecycle()
    LaunchedEffect(message) {
        message?.let {
            onSnack(it)
            viewModel.consumeMessage()
        }
    }
    LaunchedEffect(reauthRequired) {
        reauthRequired?.let { req ->
            viewModel.consumeMessage(clearReauth = true)
            onSnack(req.message)
            onOpenReauth(req.provider, req.email)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreenOverlays(
    showBarcodes: Boolean,
    learnedList: List<BarcodeMemory>,
    showLogoutDialog: Boolean,
    deleteStep: Int,
    showClearCacheDialog: Boolean,
    onDismissBarcodes: () -> Unit,
    onForgetBarcode: (String) -> Unit,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onSetDeleteStep: (Int) -> Unit,
    onConfirmDeleteAccount: () -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
) {
    if (showBarcodes) {
        val barcodesSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = onDismissBarcodes, sheetState = barcodesSheetState) {
            LearnedBarcodesSheet(barcodes = learnedList, onForget = onForgetBarcode)
        }
    }
    SettingsDialogs(
        showLogoutDialog = showLogoutDialog,
        deleteStep = deleteStep,
        showClearCacheDialog = showClearCacheDialog,
        onDismissLogout = onDismissLogout,
        onConfirmLogout = onConfirmLogout,
        onSetDeleteStep = onSetDeleteStep,
        onConfirmDeleteAccount = onConfirmDeleteAccount,
        onDismissClearCache = onDismissClearCache,
        onConfirmClearCache = onConfirmClearCache,
    )
}

@Composable
private fun SettingsBodyList(
    modifier: Modifier,
    tier: AppTier,
    engineName: String,
    settings: AppSettings,
    learnedCount: Int,
    account: AccountState,
    syncState: CloudSyncState,
    isDeleting: Boolean,
    authCapabilities: AuthCapabilities,
    viewModel: SettingsViewModel,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenBarcodes: () -> Unit,
    onAskLogout: () -> Unit,
    onAskDeleteAccount: () -> Unit,
    onAskClearCache: () -> Unit,
    onOpenLegalSheet: (SettingsLegalSheet) -> Unit,
    onSnack: (String) -> Unit,
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { Text("Settings", style = MaterialTheme.typography.displaySmall) }
        item {
            AccountAndCloudCard(
                account = account,
                capabilities = authCapabilities,
                syncState = syncState,
                isDeleting = isDeleting,
                onOpenAuth = onOpenAuth,
                onSyncNow = { viewModel.performAccountAction(SettingsAccountAction.SYNC_NOW) },
                onAskLogout = onAskLogout,
                onAskDeleteAccount = onAskDeleteAccount,
            )
        }
        item { PlanStatusCard(tier = tier, onOpenSubscription = onOpenSubscription) }
        item {
            AppPreferencesCard(
                settings = settings,
                onPreference = viewModel::onPreference,
                onRequestNotifications = onRequestNotifications,
                onTestAlert = viewModel::sendTestAlert,
            )
        }
        item {
            DataAndPrivacyCard(
                learnedCount = learnedCount,
                viewModel = viewModel,
                onOpenBarcodes = onOpenBarcodes,
                onAskClearCache = onAskClearCache,
                onOpenPrivacy = { onOpenLegalSheet(SettingsLegalSheet.PRIVACY_POLICY) },
                onOpenTerms = { onOpenLegalSheet(SettingsLegalSheet.TERMS_OF_SERVICE) },
                onSnack = onSnack,
            )
        }
        item {
            AboutAndGrowthCard(
                engineName = engineName,
                onRateApp = { openRateShelfMind(context, onSnack) },
                onShareApp = { shareShelfMind(context, onSnack) },
                onSendFeedback = { sendShelfMindFeedback(context, onSnack) },
                onOpenLicenses = { onOpenLegalSheet(SettingsLegalSheet.OPEN_SOURCE_LICENSES) },
            )
        }
        item { DeveloperPreviewSection(tier = tier, onToggleTier = viewModel::setTier) }
    }
}

@Composable
private fun SettingsDialogs(
    showLogoutDialog: Boolean,
    deleteStep: Int,
    showClearCacheDialog: Boolean,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onSetDeleteStep: (Int) -> Unit,
    onConfirmDeleteAccount: () -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
) {
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = onDismissLogout,
            title = { Text("Log out of ShelfMind?") },
            text = {
                Text(
                    "Cloud sync will pause until you sign back in. All pantry items, restock entries, and " +
                        "learned barcodes saved on this device stay safe.",
                )
            },
            confirmButton = { Button(onClick = onConfirmLogout) { Text("Log out") } },
            dismissButton = { TextButton(onClick = onDismissLogout) { Text("Stay signed in") } },
        )
    }
    DeleteAccountConfirmDialogs(deleteStep, onSetDeleteStep, onConfirmDeleteAccount)
    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = onDismissClearCache,
            title = { Text("Clear temporary cache?") },
            text = {
                Text("Clears temporary files without touching your saved pantry items, grocery list, or barcodes.")
            },
            confirmButton = { Button(onClick = onConfirmClearCache) { Text("Clear cache") } },
            dismissButton = { TextButton(onClick = onDismissClearCache) { Text("Cancel") } },
        )
    }
}

@Composable
private fun DeleteAccountConfirmDialogs(
    deleteStep: Int,
    onSetDeleteStep: (Int) -> Unit,
    onConfirmDeleteAccount: () -> Unit,
) {
    if (deleteStep == 1) {
        AlertDialog(
            onDismissRequest = { onSetDeleteStep(0) },
            title = { Text("Delete cloud account?") },
            text = {
                Text(
                    "Deleting your account permanently erases your ShelfMind login and synced cloud backups. " +
                        "Your local on-device pantry stays available offline.",
                )
            },
            confirmButton = {
                Button(
                    onClick = { onSetDeleteStep(2) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                ) { Text("Continue") }
            },
            dismissButton = { TextButton(onClick = { onSetDeleteStep(0) }) { Text("Keep account") } },
        )
    }
    if (deleteStep == 2) {
        AlertDialog(
            onDismissRequest = { onSetDeleteStep(0) },
            title = { Text("Confirm permanent deletion") },
            text = {
                Text(
                    "This action cannot be undone. All cloud backup snapshots and preferences tied to your " +
                        "account will be permanently deleted.",
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmDeleteAccount,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                ) { Text("Permanently delete") }
            },
            dismissButton = { TextButton(onClick = { onSetDeleteStep(0) }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun DataAndPrivacyCard(
    learnedCount: Int,
    viewModel: SettingsViewModel,
    onOpenBarcodes: () -> Unit,
    onAskClearCache: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onSnack: (String) -> Unit,
) {
    SettingsCard("Data & Privacy") {
        Text(
            "Everything stays on this device. Export and import freely.",
            style = MaterialTheme.typography.hintItalic,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DataBackupButtonsRow(
            learnedCount = learnedCount,
            viewModel = viewModel,
            onOpenBarcodes = onOpenBarcodes,
            onSnack = onSnack,
        )
        HorizontalDivider(Modifier.padding(vertical = 4.dp))
        ActionListRow(
            icon = Icons.Filled.CleaningServices,
            title = "Clear temporary cache",
            subtitle = "Frees cached files; keeps your pantry safe",
            onClick = onAskClearCache,
        )
        ActionListRow(
            icon = Icons.Filled.PrivacyTip,
            title = "Privacy Policy",
            onClick = onOpenPrivacy,
        )
        ActionListRow(
            icon = Icons.Filled.Description,
            title = "Terms of Service",
            onClick = onOpenTerms,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DataBackupButtonsRow(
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
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                importDoc.launch(arrayOf("application/json", "text/csv", "text/comma-separated-values", "text/plain"))
            },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text("Import JSON / CSV") }
        OutlinedButton(onClick = onOpenBarcodes, Modifier.heightIn(min = 48.dp)) {
            Text("$learnedCount barcodes")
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

private fun openRateShelfMind(context: Context, onSnack: (String) -> Unit) {
    val storeUrl =
        if (DistributionInfo.IS_FOSS) {
            "https://f-droid.org/packages/${BuildConfig.APPLICATION_ID}/"
        } else {
            "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
        }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(storeUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onSnack("No browser or store app available on this device")
    }
}

private fun shareShelfMind(context: Context, onSnack: (String) -> Unit) {
    val send =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "Track groceries, scan expiry dates offline, and waste less food with ShelfMind: " +
                    "https://github.com/maansinghsidhu/shelf-mind",
            )
        }
    try {
        context.startActivity(Intent.createChooser(send, "Share ShelfMind").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        onSnack("No app available to share ShelfMind")
    }
}

private fun sendShelfMindFeedback(context: Context, onSnack: (String) -> Unit) {
    val subject = Uri.encode("ShelfMind Feedback (v${BuildConfig.VERSION_NAME})")
    val uri = Uri.parse("mailto:maanindersinghsidhu@gmail.com?subject=$subject")
    val intent = Intent(Intent.ACTION_SENDTO, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onSnack("No email app found — reach us via github.com/maansinghsidhu/shelf-mind")
    }
}
