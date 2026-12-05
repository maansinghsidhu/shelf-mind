package io.appfactory.shelfmind.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.shelfmind.BuildConfig
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.platform.AppTier
import io.appfactory.shelfmind.platform.BillingPlan
import io.appfactory.shelfmind.ui.components.HerbariumPantryEmblem
import io.appfactory.shelfmind.ui.components.StatusPillBadge
import io.appfactory.shelfmind.ui.theme.hintItalic
import io.appfactory.shelfmind.ui.theme.tabular

private data class PlanFeatureRow(
    @StringRes val featureRes: Int,
    @StringRes val freeLabelRes: Int,
    @StringRes val proLabelRes: Int,
)

private val ShelfMindPlanMatrix =
    listOf(
        PlanFeatureRow(R.string.sub_row_items, R.string.sub_matrix_val_unlimited, R.string.sub_matrix_val_unlimited),
        PlanFeatureRow(R.string.sub_row_barcodes, R.string.sub_matrix_val_included, R.string.sub_matrix_val_included),
        PlanFeatureRow(R.string.sub_row_fifo, R.string.sub_matrix_val_included, R.string.sub_matrix_val_included),
        PlanFeatureRow(R.string.sub_row_backup, R.string.sub_matrix_val_included, R.string.sub_matrix_val_included),
        PlanFeatureRow(
            R.string.sub_row_hud,
            R.string.sub_matrix_val_barcode_only,
            R.string.sub_matrix_val_full_hud,
        ),
        PlanFeatureRow(R.string.sub_row_batch, R.string.sub_matrix_val_none, R.string.sub_matrix_val_included),
        PlanFeatureRow(R.string.sub_row_chef, R.string.sub_matrix_val_none, R.string.sub_matrix_val_included),
        PlanFeatureRow(R.string.sub_row_receipt, R.string.sub_matrix_val_none, R.string.sub_matrix_val_included),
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

    Column(modifier = modifier.fillMaxSize()) {
        SubscriptionTopBar(
            onBack = onBack,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        )
        Column(
            modifier =
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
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
}

@Composable
private fun SubscriptionTopBar(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val backCd = stringResource(R.string.action_back)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(48.dp).semantics { contentDescription = backCd },
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
        }
        Text(
            text = stringResource(R.string.sub_title),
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
                    label = stringResource(if (isPro) R.string.sub_badge_pro else R.string.sub_badge_free),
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
                    text = stringResource(if (isPro) R.string.sub_hero_pro_title else R.string.sub_hero_free_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(if (isPro) R.string.sub_hero_pro_body else R.string.sub_hero_free_body),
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
            Text(stringResource(R.string.sub_matrix_title), style = MaterialTheme.typography.titleLarge)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.sub_matrix_col_capability),
                    Modifier.weight(0.52f),
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    stringResource(R.string.sub_matrix_col_free),
                    Modifier.weight(0.24f),
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    stringResource(R.string.sub_matrix_col_pro),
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
                        text = stringResource(row.featureRes),
                        modifier = Modifier.weight(0.52f).padding(end = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = stringResource(row.freeLabelRes),
                        modifier = Modifier.weight(0.24f).padding(end = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(row.proLabelRes),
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
private fun PricingSelectorSection(selectedPlan: BillingPlan, onSelectPlan: (BillingPlan) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.sub_choose_plan), style = MaterialTheme.typography.titleLarge)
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
                            Text(stringResource(plan.titleRes), style = MaterialTheme.typography.titleMedium)
                            plan.badgeRes?.let { badgeRes ->
                                StatusPillBadge(
                                    label = stringResource(badgeRes),
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                        Text(
                            text = stringResource(plan.subtitleRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = stringResource(plan.priceLabelRes),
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
                state.tier == AppTier.PRO -> stringResource(R.string.sub_cta_pro_active)
                state.isFoss -> stringResource(R.string.sub_cta_preview_settings)
                else ->
                    stringResource(
                        R.string.sub_cta_continue_format,
                        stringResource(state.selectedPlan.titleRes),
                        stringResource(state.selectedPlan.priceLabelRes),
                    )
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
                    Text(stringResource(R.string.sub_btn_restore), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onManagePlay,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.sub_btn_manage_play), maxLines = 2, overflow = TextOverflow.Ellipsis)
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
            text = stringResource(R.string.sub_footer_note),
            style = MaterialTheme.typography.hintItalic,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TextButton(onClick = onOpenPrivacy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_row_privacy_policy))
            }
            TextButton(onClick = onOpenTerms, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_row_terms_of_service))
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
        onSnack(context.getString(R.string.sub_msg_no_play_store))
    }
}
