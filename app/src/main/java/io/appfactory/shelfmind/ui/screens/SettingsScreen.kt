package io.appfactory.shelfmind.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.shelfmind.BuildConfig
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.data.AppSettings
import io.appfactory.shelfmind.domain.ExportCodec
import io.appfactory.shelfmind.domain.model.BarcodeMemory
import io.appfactory.shelfmind.platform.AccountState
import io.appfactory.shelfmind.platform.AppLocaleManager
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
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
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
        onOpenLanguagePicker = { showLanguageDialog = true },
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
        showLanguageDialog = showLanguageDialog,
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
        onDismissLanguage = { showLanguageDialog = false },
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
    showLanguageDialog: Boolean,
    onDismissBarcodes: () -> Unit,
    onForgetBarcode: (String) -> Unit,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onSetDeleteStep: (Int) -> Unit,
    onConfirmDeleteAccount: () -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
    onDismissLanguage: () -> Unit,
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
        showLanguageDialog = showLanguageDialog,
        onDismissLogout = onDismissLogout,
        onConfirmLogout = onConfirmLogout,
        onSetDeleteStep = onSetDeleteStep,
        onConfirmDeleteAccount = onConfirmDeleteAccount,
        onDismissClearCache = onDismissClearCache,
        onConfirmClearCache = onConfirmClearCache,
        onDismissLanguage = onDismissLanguage,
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
    onOpenLanguagePicker: () -> Unit,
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
        item { Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.displaySmall) }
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
        item { LanguageSectionCard(onOpenLanguagePicker = onOpenLanguagePicker) }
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
    showLanguageDialog: Boolean,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onSetDeleteStep: (Int) -> Unit,
    onConfirmDeleteAccount: () -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
    onDismissLanguage: () -> Unit,
) {
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = onDismissLogout,
            title = { Text(stringResource(R.string.settings_dialog_logout_title)) },
            text = { Text(stringResource(R.string.settings_dialog_logout_body)) },
            confirmButton = {
                Button(onClick = onConfirmLogout) { Text(stringResource(R.string.settings_dialog_logout_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = onDismissLogout) { Text(stringResource(R.string.settings_dialog_logout_dismiss)) }
            },
        )
    }
    DeleteAccountConfirmDialogs(deleteStep, onSetDeleteStep, onConfirmDeleteAccount)
    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = onDismissClearCache,
            title = { Text(stringResource(R.string.settings_dialog_clear_cache_title)) },
            text = { Text(stringResource(R.string.settings_dialog_clear_cache_body)) },
            confirmButton = {
                Button(onClick = onConfirmClearCache) {
                    Text(stringResource(R.string.settings_dialog_clear_cache_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissClearCache) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = onDismissLanguage)
    }
}

@Composable
private fun LanguagePickerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val currentTag = AppLocaleManager.getSelectedLocaleTag(context)
    val options =
        listOf(AppLocaleManager.SYSTEM_DEFAULT_TAG to stringResource(R.string.language_system_default)) +
            AppLocaleManager.supportedLocales.map { it.languageTag to it.nativeName }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_language_dialog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for ((tag, label) in options) {
                    val selected = currentTag.equals(tag, ignoreCase = true)
                    Row(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onDismiss()
                                    context.findActivity()?.let { activity ->
                                        AppLocaleManager.setApplicationLocale(activity, tag)
                                    }
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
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
            title = { Text(stringResource(R.string.settings_dialog_delete_step1_title)) },
            text = { Text(stringResource(R.string.settings_dialog_delete_step1_body)) },
            confirmButton = {
                Button(
                    onClick = { onSetDeleteStep(2) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                ) { Text(stringResource(R.string.action_continue)) }
            },
            dismissButton = {
                TextButton(onClick = { onSetDeleteStep(0) }) {
                    Text(stringResource(R.string.settings_dialog_delete_step1_dismiss))
                }
            },
        )
    }
    if (deleteStep == 2) {
        AlertDialog(
            onDismissRequest = { onSetDeleteStep(0) },
            title = { Text(stringResource(R.string.settings_dialog_delete_step2_title)) },
            text = { Text(stringResource(R.string.settings_dialog_delete_step2_body)) },
            confirmButton = {
                Button(
                    onClick = onConfirmDeleteAccount,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                ) { Text(stringResource(R.string.settings_dialog_delete_step2_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { onSetDeleteStep(0) }) { Text(stringResource(R.string.action_cancel)) }
            },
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
    SettingsCard(stringResource(R.string.settings_data_card_title)) {
        Text(
            stringResource(R.string.settings_data_card_subtitle),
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
            title = stringResource(R.string.settings_row_clear_cache_title),
            subtitle = stringResource(R.string.settings_row_clear_cache_subtitle),
            onClick = onAskClearCache,
        )
        ActionListRow(
            icon = Icons.Filled.PrivacyTip,
            title = stringResource(R.string.settings_row_privacy_policy),
            onClick = onOpenPrivacy,
        )
        ActionListRow(
            icon = Icons.Filled.Description,
            title = stringResource(R.string.settings_row_terms_of_service),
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
                    val res =
                        if (result.isSuccess) {
                            R.string.settings_msg_exported_json
                        } else {
                            R.string.settings_msg_export_failed
                        }
                    onSnack(context.getString(res))
                }
            }
        }
    val exportCsv =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
            uri?.let { u ->
                scope.launch {
                    val result = writeTextOnIo(context, u, viewModel.exportBackup(isCsv = true))
                    val res =
                        if (result.isSuccess) {
                            R.string.settings_msg_exported_csv
                        } else {
                            R.string.settings_msg_export_failed
                        }
                    onSnack(context.getString(res))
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
                        onFailure = { onSnack(context.getString(R.string.settings_msg_read_backup_failed)) },
                    )
                }
            }
        }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = { exportJson.launch("shelfmind-backup.json") },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.settings_btn_export_json)) }
        OutlinedButton(
            onClick = { exportCsv.launch("shelfmind-items.csv") },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.settings_btn_export_csv)) }
        Button(
            onClick = {
                importDoc.launch(arrayOf("application/json", "text/csv", "text/comma-separated-values", "text/plain"))
            },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.settings_btn_import_backup)) }
        OutlinedButton(onClick = onOpenBarcodes, Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.settings_btn_barcodes_count_format, learnedCount))
        }
    }
}

@Composable
private fun LearnedBarcodesSheet(barcodes: List<BarcodeMemory>, onForget: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.settings_barcodes_title), style = MaterialTheme.typography.headlineSmall)
        if (barcodes.isEmpty()) {
            Text(
                stringResource(R.string.settings_barcodes_empty),
                style = MaterialTheme.typography.hintItalic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn(
                Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(barcodes, key = { it.barcode }) { mem ->
                    val meta =
                        stringResource(
                            R.string.settings_barcode_meta_format,
                            mem.barcode,
                            stringResource(mem.zone.labelRes),
                            mem.shelfLifeDays,
                        )
                    val forgetCd = stringResource(R.string.settings_cd_forget_format, mem.name)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(mem.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                meta,
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { onForget(mem.barcode) },
                            modifier = Modifier.size(48.dp).semantics { contentDescription = forgetCd },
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
        onSnack(context.getString(R.string.settings_msg_no_browser))
    }
}

private fun shareShelfMind(context: Context, onSnack: (String) -> Unit) {
    val send =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                context.getString(R.string.settings_share_text),
            )
        }
    try {
        val chooser = Intent.createChooser(send, context.getString(R.string.settings_share_chooser))
        context.startActivity(chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        onSnack(context.getString(R.string.settings_msg_no_share_app))
    }
}

private fun sendShelfMindFeedback(context: Context, onSnack: (String) -> Unit) {
    val subject = Uri.encode(context.getString(R.string.settings_feedback_subject_format, BuildConfig.VERSION_NAME))
    val uri = Uri.parse("mailto:maanindersinghsidhu@gmail.com?subject=$subject")
    val intent = Intent(Intent.ACTION_SENDTO, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onSnack(context.getString(R.string.settings_msg_no_email_app))
    }
}
