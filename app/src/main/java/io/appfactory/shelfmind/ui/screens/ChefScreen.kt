package io.appfactory.shelfmind.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.domain.ChefPlan
import io.appfactory.shelfmind.domain.model.ChefFilter
import io.appfactory.shelfmind.ui.components.BotanicalEmptyGarden
import io.appfactory.shelfmind.ui.components.ProLockedCard
import io.appfactory.shelfmind.ui.theme.hintItalic
import io.appfactory.shelfmind.ui.theme.tabular

@Composable
fun ChefScreen(
    tools: ProToolsViewModel,
    shelf: ShelfViewModel,
    pro: Boolean,
    onSnack: (String) -> Unit,
    onUnlockPro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by tools.state.collectAsStateWithLifecycle()
    val shelfState by shelf.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.message) {
        state.message?.let {
            onSnack(it)
            tools.consumeMessage()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { Text(stringResource(R.string.chef_title), style = MaterialTheme.typography.displaySmall) }
        item {
            Text(
                stringResource(R.string.chef_subtitle_format, shelfState.use48h),
                style = MaterialTheme.typography.hintItalic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!pro) {
            item {
                ProLockedCard(
                    title = stringResource(R.string.chef_locked_title),
                    body = stringResource(R.string.chef_locked_body),
                    onUnlock = onUnlockPro,
                )
            }
        } else {
            item {
                ChefFilterBar(selected = state.chefFilter, onSelect = { tools.cook(it) })
            }
            item {
                Button(
                    onClick = { tools.cook(state.chefFilter) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.chef_btn_compose)) }
            }
            if (state.plans.isEmpty()) {
                item { ChefEmptyCard() }
            } else {
                items(state.plans, key = { it.title }) { plan ->
                    ChefPlanCard(plan = plan, onCooked = { tools.markPlanConsumed(plan) })
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChefFilterBar(selected: ChefFilter, onSelect: (ChefFilter) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ChefFilter.entries.forEach { filter ->
            FilterChip(
                selected = selected == filter,
                onClick = { onSelect(filter) },
                label = { Text(stringResource(filter.labelRes)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@Composable
private fun ChefEmptyCard() {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BotanicalEmptyGarden()
            Text(
                stringResource(R.string.chef_empty_hint),
                style = MaterialTheme.typography.hintItalic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ChefPlanCard(plan: ChefPlan, onCooked: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = plan.title,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(R.string.chef_prep_minutes_format, plan.prepMinutes),
                    style = MaterialTheme.typography.labelLarge.tabular(),
                )
            }
            Text(
                text = plan.summary,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                stringResource(R.string.chef_uses_format, plan.usedItems.joinToString(", ")),
                style = MaterialTheme.typography.bodyMedium,
            )
            plan.steps.forEachIndexed { idx, step ->
                Text(
                    stringResource(R.string.chef_step_format, idx + 1, step),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (plan.substitutions.isNotEmpty()) {
                Text(stringResource(R.string.chef_substitutions_title), style = MaterialTheme.typography.titleSmall)
                plan.substitutions.forEach { tip ->
                    Text(
                        stringResource(R.string.chef_substitution_bullet_format, tip),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            if (plan.usedItemIds.isNotEmpty()) {
                OutlinedButton(
                    onClick = onCooked,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.chef_btn_cooked)) }
            }
        }
    }
}
