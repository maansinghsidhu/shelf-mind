package io.appfactory.shelfmind.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.appfactory.shelfmind.AppContainer
import io.appfactory.shelfmind.LaunchDirective
import io.appfactory.shelfmind.data.AppSettings
import io.appfactory.shelfmind.platform.AppTier
import io.appfactory.shelfmind.platform.ExpiryScheduler
import io.appfactory.shelfmind.ui.screens.ChefScreen
import io.appfactory.shelfmind.ui.screens.GroceryScreen
import io.appfactory.shelfmind.ui.screens.GroceryViewModel
import io.appfactory.shelfmind.ui.screens.ProToolsViewModel
import io.appfactory.shelfmind.ui.screens.ScanScreen
import io.appfactory.shelfmind.ui.screens.ScanViewModel
import io.appfactory.shelfmind.ui.screens.SettingsScreen
import io.appfactory.shelfmind.ui.screens.SettingsViewModel
import io.appfactory.shelfmind.ui.screens.ShelfMindViewModelFactory
import io.appfactory.shelfmind.ui.screens.ShelfScreen
import io.appfactory.shelfmind.ui.screens.ShelfViewModel
import io.appfactory.shelfmind.ui.theme.hintItalic
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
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

    val tier by container.entitlements.tier.collectAsStateWithLifecycle()
    val settings by container.settings.settings.collectAsStateWithLifecycle(AppSettings())
    val pro = tier == AppTier.PRO
    var tab by rememberSaveable { mutableIntStateOf(launchDirective.tab.ordinal) }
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

    HandleLaunchDirective(launchDirective, scan, tools, pro) { target -> tab = target.ordinal }
    LaunchedEffect(settings.alertsEnabled, settings.alertHour) {
        ExpiryScheduler.apply(container.appContext, settings.alertsEnabled, settings.alertHour)
        onSettingsLoaded(settings)
    }

    val safeTab = ShelfTab.entries.getOrElse(tab) { ShelfTab.SHELF }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snack) },
            bottomBar = { if (!wide) ShelfBottomBar(selected = safeTab.ordinal, onSelect = { tab = it }) },
        ) { inner ->
            Row(Modifier.fillMaxSize().padding(inner)) {
                if (wide) ShelfNavRail(selected = safeTab.ordinal, onSelect = { tab = it })
                Box(Modifier.weight(1f)) {
                    ActiveTabHost(
                        tab = safeTab,
                        container = container,
                        tier = tier,
                        shelf = shelf,
                        scan = scan,
                        tools = tools,
                        grocery = grocery,
                        settingsVm = settingsVm,
                        onSelectTab = { tab = it.ordinal },
                        onSnack = showSnack,
                        onUnlockPro = { showPro = true },
                    )
                }
            }
        }
    }

    if (showPro) {
        ModalBottomSheet(onDismissRequest = { showPro = false }) {
            ProPreviewSheet(
                onEnable = {
                    settingsVm.setTier(true)
                    showPro = false
                },
                onDismiss = { showPro = false },
            )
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
                auth = container.auth,
                engineName = engineName(container, pro),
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
                label = { Text(t.label) },
                modifier = Modifier.heightIn(min = 48.dp),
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
                label = { Text(t.label) },
            )
        }
    }
}

private fun engineName(container: AppContainer, pro: Boolean): String =
    if (pro) container.visionEngine.engineDisplayName else "Barcode only (Free)"

@Composable
private fun ProPreviewSheet(onEnable: () -> Unit, onDismiss: () -> Unit) {
    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("ShelfMind Pro", style = MaterialTheme.typography.headlineMedium)
        Text("• Dual-Target live HUD: barcode + stamped BEST BY / EXP / MHD / BB dates at once")
        Text("• Grocery bag & photo batch scanner with zone shelf-life estimation")
        Text("• On-device Rescue Chef with 48h priority recipes & substitutions")
        Text("• Receipt-to-Pantry photo & text bulk importer")
        Text(
            "Free stays unlimited: zero item caps, ever.",
            style = MaterialTheme.typography.hintItalic,
            color = MaterialTheme.colorScheme.primary,
        )
        Button(onClick = onEnable, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Switch to Pro Preview")
        }
        OutlinedButton(onClick = onDismiss, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Not now")
        }
    }
}
