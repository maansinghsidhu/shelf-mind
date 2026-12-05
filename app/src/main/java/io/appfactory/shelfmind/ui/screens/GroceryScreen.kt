package io.appfactory.shelfmind.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.domain.model.GroceryEntry
import io.appfactory.shelfmind.domain.model.StorageZone
import io.appfactory.shelfmind.ui.components.BotanicalEmptyGarden
import io.appfactory.shelfmind.ui.components.ZoneChips
import io.appfactory.shelfmind.ui.theme.hintItalic

@Composable
fun GroceryScreen(viewModel: GroceryViewModel, onSnack: (String) -> Unit, modifier: Modifier = Modifier) {
    val entries by viewModel.entries.collectAsStateWithLifecycle(emptyList())
    val context = LocalContext.current
    var newName by rememberSaveable { mutableStateOf("") }
    var newZone by rememberSaveable { mutableStateOf(StorageZone.FRIDGE) }

    LazyColumn(
        modifier = modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            GroceryHeaderRow(
                hasEntries = entries.isNotEmpty(),
                onShare = {
                    val shareText = viewModel.formatShareText(context, entries)
                    val send =
                        Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                    val title = context.getString(R.string.grocery_share_title)
                    runCatching { context.startActivity(Intent.createChooser(send, title)) }
                        .onFailure { onSnack(context.getString(R.string.grocery_share_failed)) }
                },
            )
        }
        item {
            Text(
                stringResource(R.string.grocery_subtitle),
                style = MaterialTheme.typography.hintItalic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            GroceryAddRow(
                newName = newName,
                newZone = newZone,
                onNameChange = { newName = it },
                onZoneChange = { newZone = it },
                onAdd = {
                    viewModel.add(newName, newZone)
                    newName = ""
                },
            )
        }
        if (entries.isEmpty()) {
            item { EmptyGroceryCard() }
        }
        items(entries, key = { it.id }) { entry ->
            GroceryRowCard(
                entry = entry,
                onToggle = { viewModel.toggle(entry.id, it) },
                onRestock = { zone ->
                    viewModel.stock(entry.id, entry.name, zone)
                    val zoneLabel = context.getString(zone.labelRes)
                    onSnack(context.getString(R.string.grocery_restocked_format, entry.name, zoneLabel))
                },
                onDelete = { viewModel.delete(entry.id) },
            )
        }
        if (entries.any { it.checked }) {
            item {
                OutlinedButton(onClick = viewModel::clearChecked, Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.grocery_btn_clear_checked))
                }
            }
        }
    }
}

@Composable
private fun GroceryHeaderRow(hasEntries: Boolean, onShare: () -> Unit) {
    val shareCd = stringResource(R.string.grocery_share_title)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.grocery_title),
            Modifier.weight(1f),
            style = MaterialTheme.typography.displaySmall,
        )
        if (hasEntries) {
            IconButton(
                onClick = onShare,
                modifier = Modifier.size(48.dp).semantics { contentDescription = shareCd },
            ) { Icon(Icons.Filled.Share, null) }
        }
    }
}

@Composable
private fun EmptyGroceryCard() {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BotanicalEmptyGarden()
            Text(stringResource(R.string.grocery_empty_title), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.grocery_empty_body),
                style = MaterialTheme.typography.hintItalic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GroceryAddRow(
    newName: String,
    newZone: StorageZone,
    onNameChange: (String) -> Unit,
    onZoneChange: (StorageZone) -> Unit,
    onAdd: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = newName,
                onValueChange = onNameChange,
                modifier = Modifier.weight(1f).testTag("field_grocery_add"),
                label = { Text(stringResource(R.string.grocery_field_add)) },
                singleLine = true,
            )
            Button(
                onClick = onAdd,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_grocery_add"),
            ) {
                Text(stringResource(R.string.grocery_btn_add))
            }
        }
        ZoneChips(selected = newZone, onSelect = { it?.let(onZoneChange) })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroceryRowCard(
    entry: GroceryEntry,
    onToggle: (Boolean) -> Unit,
    onRestock: (StorageZone) -> Unit,
    onDelete: () -> Unit,
) {
    var targetZone by rememberSaveable(entry.id) { mutableStateOf(entry.zone) }
    val removeCd = stringResource(R.string.scan_cd_remove_item_format, entry.name)
    val restockCd = stringResource(R.string.grocery_cd_restock_format, entry.name)
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(entry.checked, onToggle)
                Text(
                    text = entry.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp).semantics { contentDescription = removeCd },
                ) { Icon(Icons.Filled.Delete, null) }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AssistChip(
                    onClick = {
                        val zones = StorageZone.entries
                        targetZone = zones[(targetZone.ordinal + 1) % zones.size]
                    },
                    label = { Text(stringResource(targetZone.labelRes)) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
                FilledTonalButton(
                    onClick = { onRestock(targetZone) },
                    modifier =
                    Modifier
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = restockCd },
                ) {
                    Icon(Icons.Filled.Inventory2, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.grocery_btn_restock))
                }
            }
        }
    }
}
