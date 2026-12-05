package io.appfactory.shelfmind.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.appfactory.shelfmind.AppContainer
import io.appfactory.shelfmind.BuildConfig
import io.appfactory.shelfmind.LaunchDirective
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.data.AppSettings
import io.appfactory.shelfmind.platform.AppTier
import io.appfactory.shelfmind.platform.AuthProvider
import io.appfactory.shelfmind.platform.ExpiryScheduler
import io.appfactory.shelfmind.ui.screens.AuthMode
import io.appfactory.shelfmind.ui.screens.AuthScreen
import io.appfactory.shelfmind.ui.screens.AuthViewModel
import io.appfactory.shelfmind.ui.screens.ChefScreen
import io.appfactory.shelfmind.ui.screens.GroceryScreen
import io.appfactory.shelfmind.ui.screens.GroceryViewModel
import io.appfactory.shelfmind.ui.screens.ProToolsViewModel
import io.appfactory.shelfmind.ui.screens.ScanScreen
import io.appfactory.shelfmind.ui.screens.ScanViewModel
import io.appfactory.shelfmind.ui.screens.SettingsLegalSheet
import io.appfactory.shelfmind.ui.screens.SettingsLegalSheetContent
import io.appfactory.shelfmind.ui.screens.SettingsScreen
import io.appfactory.shelfmind.ui.screens.SettingsViewModel
import io.appfactory.shelfmind.ui.screens.ShelfMindViewModelFactory
import io.appfactory.shelfmind.ui.screens.ShelfScreen
import io.appfactory.shelfmind.ui.screens.ShelfViewModel
import io.appfactory.shelfmind.ui.screens.SubscriptionScreen
import io.appfactory.shelfmind.ui.screens.SubscriptionViewModel
import io.appfactory.shelfmind.ui.theme.hintItalic
import kotlinx.coroutines.launch

private enum class AppOverlayRoute {
    AUTH,
    SUBSCRIPTION,
}

@Composable
fun AppRoot(
    container: AppContainer,
    modifier: Modifier = Modifier,
    launchDirective: LaunchDirective = LaunchDirective(),
    onSettingsLoaded: (AppSettings) -> Unit = {},
) {
    val factory = remember(container) { ShelfMindViewModelFactory(container) }
    val shelf: ShelfViewModel = viewModel(factory = factory)
    val scan: ScanViewModel = viewModel(factory = factory)
    val tools: ProToolsViewModel = viewModel(factory = factory)
    val grocery: GroceryViewModel = viewModel(factory = factory)
    val settingsVm: SettingsViewModel = viewModel(factory = factory)
    val authVm: AuthViewModel = viewModel(factory = factory)
    val subscriptionVm: SubscriptionViewModel = viewModel(factory = factory)

    val tier by container.entitlements.tier.collectAsStateWithLifecycle()
    val settings by container.settings.settings.collectAsStateWithLifecycle(AppSettings())
    val pro = tier == AppTier.PRO
    var tab by rememberSaveable { mutableIntStateOf(launchDirective.tab.ordinal) }
    var overlayRoute by rememberSaveable { mutableStateOf<AppOverlayRoute?>(null) }
    var activeLegalSheet by rememberSaveable { mutableStateOf<SettingsLegalSheet?>(null) }
    var showPro by rememberSaveable { mutableStateOf(false) }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val showSnack: (String, String?, (() -> Unit)?) -> Unit = { msg, actionLabel, onAction ->
        scope.launch {
            snack.currentSnackbarData?.dismiss()
            val res = snack.showSnackbar(msg, actionLabel, duration = SnackbarDuration.Short)
            if (res == SnackbarResult.ActionPerformed) onAction?.invoke()
        }
    }

    BackHandler(enabled = overlayRoute != null) { overlayRoute = null }
    HandleLaunchDirective(launchDirective, scan, tools, pro) { target ->
        overlayRoute = null
        tab = target.ordinal
    }
    LaunchedEffect(settings.alertsEnabled, settings.alertHour) {
        ExpiryScheduler.apply(container.appContext, settings.alertsEnabled, settings.alertHour)
        onSettingsLoaded(settings)
    }

    val safeTab = ShelfTab.entries.getOrElse(tab) { ShelfTab.SHELF }
    AppRootScaffoldHost(
        modifier = modifier,
        snack = snack,
        overlayRoute = overlayRoute,
        safeTab = safeTab,
        container = container,
        tier = tier,
        shelf = shelf,
        scan = scan,
        tools = tools,
        grocery = grocery,
        settingsVm = settingsVm,
        authVm = authVm,
        subscriptionVm = subscriptionVm,
        onSelectTab = { tab = it.ordinal },
        onSetOverlay = { overlayRoute = it },
        onOpenLegalSheet = { activeLegalSheet = it },
        onUnlockPro = { showPro = true },
        onSnack = showSnack,
    )

    val freeEngineLabel = stringResource(R.string.app_engine_free)
    AppRootSheets(
        showPro = showPro,
        activeLegalSheet = activeLegalSheet,
        engineName = engineName(container, pro, freeEngineLabel),
        onDismissPro = { showPro = false },
        onEnablePro = {
            settingsVm.setTier(true)
            showPro = false
        },
        onComparePlans = {
            showPro = false
            overlayRoute = AppOverlayRoute.SUBSCRIPTION
        },
        onDismissLegal = { activeLegalSheet = null },
    )
}

@Composable
private fun AppRootScaffoldHost(
    modifier: Modifier,
    snack: SnackbarHostState,
    overlayRoute: AppOverlayRoute?,
    safeTab: ShelfTab,
    container: AppContainer,
    tier: AppTier,
    shelf: ShelfViewModel,
    scan: ScanViewModel,
    tools: ProToolsViewModel,
    grocery: GroceryViewModel,
    settingsVm: SettingsViewModel,
    authVm: AuthViewModel,
    subscriptionVm: SubscriptionViewModel,
    onSelectTab: (ShelfTab) -> Unit,
    onSetOverlay: (AppOverlayRoute?) -> Unit,
    onOpenLegalSheet: (SettingsLegalSheet) -> Unit,
    onUnlockPro: () -> Unit,
    onSnack: (String, String?, (() -> Unit)?) -> Unit,
) {
    AppRootLayout(
        modifier = modifier,
        snack = snack,
        wideChrome = overlayRoute == null,
        selectedTab = safeTab,
        onSelectTab = onSelectTab,
    ) {
        AppRootScreenContent(
            overlayRoute = overlayRoute,
            safeTab = safeTab,
            container = container,
            tier = tier,
            shelf = shelf,
            scan = scan,
            tools = tools,
            grocery = grocery,
            settingsVm = settingsVm,
            authVm = authVm,
            subscriptionVm = subscriptionVm,
            onSelectTab = onSelectTab,
            onSetOverlay = onSetOverlay,
            onOpenLegalSheet = onOpenLegalSheet,
            onUnlockPro = onUnlockPro,
            onSnack = onSnack,
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun AppRootLayout(
    modifier: Modifier,
    snack: SnackbarHostState,
    wideChrome: Boolean,
    selectedTab: ShelfTab,
    onSelectTab: (ShelfTab) -> Unit,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
        val wide = maxWidth >= 600.dp
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snack) },
            bottomBar = {
                if (wideChrome && !wide) {
                    ShelfBottomBar(selected = selectedTab.ordinal, onSelect = { onSelectTab(ShelfTab.entries[it]) })
                }
            },
        ) { inner ->
            Row(Modifier.fillMaxSize().padding(inner).consumeWindowInsets(inner)) {
                if (wideChrome && wide) {
                    ShelfNavRail(selected = selectedTab.ordinal, onSelect = { onSelectTab(ShelfTab.entries[it]) })
                }
                Box(Modifier.weight(1f)) { content() }
            }
        }
    }
}

@Composable
private fun AppRootScreenContent(
    overlayRoute: AppOverlayRoute?,
    safeTab: ShelfTab,
    container: AppContainer,
    tier: AppTier,
    shelf: ShelfViewModel,
    scan: ScanViewModel,
    tools: ProToolsViewModel,
    grocery: GroceryViewModel,
    settingsVm: SettingsViewModel,
    authVm: AuthViewModel,
    subscriptionVm: SubscriptionViewModel,
    onSelectTab: (ShelfTab) -> Unit,
    onSetOverlay: (AppOverlayRoute?) -> Unit,
    onOpenLegalSheet: (SettingsLegalSheet) -> Unit,
    onUnlockPro: () -> Unit,
    onSnack: (String, String?, (() -> Unit)?) -> Unit,
) {
    val context = LocalContext.current
    when (overlayRoute) {
        AppOverlayRoute.AUTH ->
            AuthScreen(
                viewModel = authVm,
                onBackOffline = { onSetOverlay(null) },
                onAuthCompleted = { notice ->
                    onSetOverlay(null)
                    onSnack(notice, null, null)
                },
                onAccountDeleted = {
                    onSetOverlay(null)
                    onSnack(context.getString(R.string.auth_msg_account_deleted), null, null)
                },
            )
        AppOverlayRoute.SUBSCRIPTION ->
            SubscriptionScreen(
                viewModel = subscriptionVm,
                onBack = { onSetOverlay(null) },
                onOpenPrivacy = { onOpenLegalSheet(SettingsLegalSheet.PRIVACY_POLICY) },
                onOpenTerms = { onOpenLegalSheet(SettingsLegalSheet.TERMS_OF_SERVICE) },
                onSnack = { onSnack(it, null, null) },
            )
        null ->
            ActiveTabHost(
                tab = safeTab,
                container = container,
                tier = tier,
                shelf = shelf,
                scan = scan,
                tools = tools,
                grocery = grocery,
                settingsVm = settingsVm,
                onSelectTab = onSelectTab,
                onOpenAuth = {
                    authVm.configureMode(AuthMode.SIGN_IN)
                    onSetOverlay(AppOverlayRoute.AUTH)
                },
                onOpenReauth = { provider, email ->
                    authVm.configureMode(AuthMode.REAUTH, prefilledEmail = email, reauthProvider = provider)
                    onSetOverlay(AppOverlayRoute.AUTH)
                },
                onOpenSubscription = { onSetOverlay(AppOverlayRoute.SUBSCRIPTION) },
                onOpenLegalSheet = onOpenLegalSheet,
                onSnack = onSnack,
                onUnlockPro = onUnlockPro,
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRootSheets(
    showPro: Boolean,
    activeLegalSheet: SettingsLegalSheet?,
    engineName: String,
    onDismissPro: () -> Unit,
    onEnablePro: () -> Unit,
    onComparePlans: () -> Unit,
    onDismissLegal: () -> Unit,
) {
    if (showPro) {
        val proSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = onDismissPro, sheetState = proSheetState) {
            ProPreviewSheet(
                onEnable = onEnablePro,
                onComparePlans = onComparePlans,
                onDismiss = onDismissPro,
            )
        }
    }
    activeLegalSheet?.let { sheet ->
        val legalSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = onDismissLegal, sheetState = legalSheetState) {
            SettingsLegalSheetContent(sheet = sheet, engineName = engineName, onDismiss = onDismissLegal)
        }
    }
}

@Composable
private fun HandleLaunchDirective(
    directive: LaunchDirective,
    scan: ScanViewModel,
    tools: ProToolsViewModel,
    pro: Boolean,
    onSelectTab: (ShelfTab) -> Unit,
) {
    var handledEventId by rememberSaveable { mutableLongStateOf(0L) }
    LaunchedEffect(directive.eventId) {
        if (directive.eventId <= 0L || directive.eventId == handledEventId) return@LaunchedEffect
        handledEventId = directive.eventId
        onSelectTab(directive.tab)
        directive.sharedImageUri?.let { uri -> scan.scanPhotoUri(uri, dualTarget = pro) }
        directive.sharedText?.let { shared ->
            if (!scan.applyExpiryText(shared)) {
                tools.previewReceipt(shared)
                tools.previewBatch(shared)
            }
        }
    }
}

@Composable
private fun ActiveTabHost(
    tab: ShelfTab,
    container: AppContainer,
    tier: AppTier,
    shelf: ShelfViewModel,
    scan: ScanViewModel,
    tools: ProToolsViewModel,
    grocery: GroceryViewModel,
    settingsVm: SettingsViewModel,
    onSelectTab: (ShelfTab) -> Unit,
    onOpenAuth: () -> Unit,
    onOpenReauth: (AuthProvider, String) -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenLegalSheet: (SettingsLegalSheet) -> Unit,
    onSnack: (String, String?, (() -> Unit)?) -> Unit,
    onUnlockPro: () -> Unit,
) {
    val pro = tier == AppTier.PRO
    when (tab) {
        ShelfTab.SHELF ->
            ShelfScreen(
                viewModel = shelf,
                onSnack = onSnack,
                onScan = { onSelectTab(ShelfTab.SCAN) },
            )
        ShelfTab.SCAN ->
            ScanScreen(
                viewModel = scan,
                tools = tools,
                pro = pro,
                onSnack = { onSnack(it, null, null) },
                onUnlockPro = onUnlockPro,
            )
        ShelfTab.CHEF ->
            ChefScreen(
                tools = tools,
                shelf = shelf,
                pro = pro,
                onSnack = { onSnack(it, null, null) },
                onUnlockPro = onUnlockPro,
            )
        ShelfTab.GROCERY ->
            GroceryScreen(
                viewModel = grocery,
                onSnack = { onSnack(it, null, null) },
            )
        ShelfTab.SETTINGS ->
            SettingsScreen(
                viewModel = settingsVm,
                tier = tier,
                engineName = engineName(container, pro, stringResource(R.string.app_engine_free)),
                onOpenAuth = onOpenAuth,
                onOpenReauth = onOpenReauth,
                onOpenSubscription = onOpenSubscription,
                onOpenLegalSheet = onOpenLegalSheet,
                onSnack = { onSnack(it, null, null) },
            )
    }
}

@Composable
private fun ShelfBottomBar(selected: Int, onSelect: (Int) -> Unit) {
    NavigationBar {
        ShelfTab.entries.forEach { t ->
            NavigationBarItem(
                selected = selected == t.ordinal,
                onClick = { onSelect(t.ordinal) },
                icon = { Icon(t.icon, null) },
                label = { Text(stringResource(t.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("tab_${t.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun ShelfNavRail(selected: Int, onSelect: (Int) -> Unit) {
    NavigationRail(windowInsets = WindowInsets(0)) {
        ShelfTab.entries.forEach { t ->
            NavigationRailItem(
                selected = selected == t.ordinal,
                onClick = { onSelect(t.ordinal) },
                icon = { Icon(t.icon, null) },
                label = { Text(stringResource(t.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("tab_${t.name.lowercase()}"),
            )
        }
    }
}

private fun engineName(container: AppContainer, pro: Boolean, freeLabel: String): String =
    if (pro) container.visionEngine.engineDisplayName else freeLabel

@Composable
private fun ProPreviewSheet(onEnable: () -> Unit, onComparePlans: () -> Unit, onDismiss: () -> Unit) {
    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.pro_sheet_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.pro_sheet_bullet_hud))
        Text(stringResource(R.string.pro_sheet_bullet_batch))
        Text(stringResource(R.string.pro_sheet_bullet_chef))
        Text(stringResource(R.string.pro_sheet_bullet_receipt))
        Text(
            stringResource(R.string.pro_sheet_free_note),
            style = MaterialTheme.typography.hintItalic,
            color = MaterialTheme.colorScheme.primary,
        )
        if (BuildConfig.DEBUG) {
            Button(onClick = onEnable, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.pro_sheet_btn_enable))
            }
        }
        OutlinedButton(onClick = onDismiss, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.action_not_now))
        }
        TextButton(
            onClick = onComparePlans,
            modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.pro_sheet_btn_compare))
        }
    }
}
