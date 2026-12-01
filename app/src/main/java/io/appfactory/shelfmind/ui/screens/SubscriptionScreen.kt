package io.appfactory.shelfmind.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.shelfmind.BuildConfig
import io.appfactory.shelfmind.platform.AppTier
import io.appfactory.shelfmind.platform.BillingPlan
import io.appfactory.shelfmind.ui.components.HerbariumPantryEmblem
import io.appfactory.shelfmind.ui.components.StatusPillBadge
import io.appfactory.shelfmind.ui.theme.hintItalic
import io.appfactory.shelfmind.ui.theme.tabular

private data class PlanFeatureRow(
    val feature: String,
    val freeLabel: String,
    val proLabel: String,
)

private val ShelfMindPlanMatrix =
    listOf(
        PlanFeatureRow("Pantry, Fridge & Freezer items", "Unlimited", "Unlimited"),
        PlanFeatureRow("Offline barcode + 144 staples", "Included", "Included"),
        PlanFeatureRow("FIFO timeline, alerts & Glance widget", "Included", "Included"),
        PlanFeatureRow("Portable JSON & CSV backup", "Included", "Included"),
        PlanFeatureRow("Dual-Target Live Vision HUD (Barcode + Expiry)", "Barcode only", "Full HUD"),
        PlanFeatureRow("Grocery bag & photo batch scanner", "—", "Included"),
        PlanFeatureRow("On-device Rescue Chef (48h meal plans)", "—", "Included"),
        PlanFeatureRow("Receipt-to-Pantry photo & text importer", "—", "Included"),
    )

@Composable
fun SubscriptionScreen(
    viewModel: SubscriptionViewModel,
    onBack: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onSnack: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            onSnack(msg)
            viewModel.clearStatus()
        }
    }

    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SubscriptionTopBar(onBack = onBack)
        CurrentPlanHeroCard(tier = state.tier)
        PlanComparisonCard()
        if (!state.isFoss) {
            PricingSelectorSection(
                selectedPlan = state.selectedPlan,
                onSelectPlan = viewModel::selectPlan,
            )
        }
        SubscriptionActionButtons(
            state = state,
            onUpgrade = viewModel::requestUpgrade,
            onRestore = viewModel::restorePurchases,
            onManagePlay = { openPlaySubscriptions(context, onSnack) },
        )
        LegalFooterLinks(onOpenPrivacy = onOpenPrivacy, onOpenTerms = onOpenTerms)
        Spacer(Modifier.size(16.dp))
    }
}

@Composable
private fun SubscriptionTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(48.dp).semantics { contentDescription = "Back" },
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
        }
        Text(
            text = "Plans & ShelfMind Pro",
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CurrentPlanHeroCard(tier: AppTier) {
    val isPro = tier == AppTier.PRO
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors =
        CardDefaults.cardColors(
            containerColor =
            if (isPro) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HerbariumPantryEmblem(size = 72.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusPillBadge(
                    label = if (isPro) "ShelfMind Pro" else "Free Plan",
                    containerColor =
                    if (isPro) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    contentColor =
                    if (isPro) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                )
                Text(
                    text = if (isPro) "All kitchen intelligence unlocked" else "Free stays unlimited forever",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text =
                    if (isPro) {
                        "Dual-Target HUD, Batch Scan, Rescue Chef & Receipt Import are active on-device."
                    } else {
                        "Zero item caps, zero ads. Upgrade anytime for camera OCR, Rescue Chef & batch tools."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PlanComparisonCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Free vs. Pro", style = MaterialTheme.typography.titleLarge)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Capability", Modifier.weight(0.52f), style = MaterialTheme.typography.labelMedium)
                Text("Free", Modifier.weight(0.24f), style = MaterialTheme.typography.labelMedium)
                Text(
                    "Pro",
                    Modifier.weight(0.24f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            HorizontalDivider()
            ShelfMindPlanMatrix.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = row.feature,
                        modifier = Modifier.weight(0.52f).padding(end = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = row.freeLabel,
                        modifier = Modifier.weight(0.24f).padding(end = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = row.proLabel,
                        modifier = Modifier.weight(0.24f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PricingSelectorSection(
    selectedPlan: BillingPlan,
    onSelectPlan: (BillingPlan) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Choose a plan", style = MaterialTheme.typography.titleLarge)
        BillingPlan.entries.forEach { plan ->
            val selected = plan == selectedPlan
            Card(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = { onSelectPlan(plan) },
                    ),
                shape = RoundedCornerShape(24.dp),
                colors =
                CardDefaults.cardColors(
                    containerColor =
                    if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                ),
                border =
                BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color =
                    if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RadioButton(selected = selected, onClick = null)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(plan.title, style = MaterialTheme.typography.titleMedium)
                            plan.badge?.let { badge ->
                                StatusPillBadge(
                                    label = badge,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                        Text(
                            text = plan.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = plan.priceLabel,
                        style = MaterialTheme.typography.titleSmall.tabular(),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubscriptionActionButtons(
    state: SubscriptionUiState,
    onUpgrade: () -> Unit,
    onRestore: () -> Unit,
    onManagePlay: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val primaryLabel =
            when {
                state.tier == AppTier.PRO -> "ShelfMind Pro is active"
                state.isFoss -> "Preview Pro in Settings"
                else -> "Continue with ${state.selectedPlan.title} · ${state.selectedPlan.priceLabel}"
            }
        Button(
            onClick = onUpgrade,
            enabled = !state.isProcessing,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
            Icon(
                imageVector = if (state.tier == AppTier.PRO) Icons.Filled.CheckCircle else Icons.Filled.Spa,
                contentDescription = null,
            )
            Spacer(Modifier.width(8.dp))
            Text(primaryLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }

        if (!state.isFoss) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onRestore,
                    enabled = !state.isProcessing,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Restore purchases", maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onManagePlay,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Manage on Play", maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun LegalFooterLinks(onOpenPrivacy: () -> Unit, onOpenTerms: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "Cancel anytime in Google Play. All pantry records remain yours offline.",
            style = MaterialTheme.typography.hintItalic,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TextButton(onClick = onOpenPrivacy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Privacy Policy")
            }
            TextButton(onClick = onOpenTerms, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Terms of Service")
            }
        }
    }
}

private fun openPlaySubscriptions(context: Context, onSnack: (String) -> Unit) {
    val uri = Uri.parse("https://play.google.com/store/account/subscriptions?package=${BuildConfig.APPLICATION_ID}")
    val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onSnack("Open Google Play Store → Payments & subscriptions to manage plans.")
    }
}
