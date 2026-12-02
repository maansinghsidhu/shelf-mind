package io.appfactory.shelfmind.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.shelfmind.domain.FreshnessCalculator
import io.appfactory.shelfmind.domain.model.FreshnessBucket
import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.ui.components.BotanicalEmptyGarden
import io.appfactory.shelfmind.ui.components.FreshnessArc
import io.appfactory.shelfmind.ui.components.SectionTitle
import io.appfactory.shelfmind.ui.components.SwipeToConsume
import io.appfactory.shelfmind.ui.components.ZoneChips
import io.appfactory.shelfmind.ui.theme.freshnessColor
import io.appfactory.shelfmind.ui.theme.hintItalic
import io.appfactory.shelfmind.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShelfScreen(
    viewModel: ShelfViewModel,
    onSnack: (String, String?, (() -> Unit)?) -> Unit,
    onScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackEvent by viewModel.snackEvent.collectAsStateWithLifecycle()
    var editingItemId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editingItem = remember(editingItemId, state.items) {
        editingItemId?.let { id -> state.items.firstOrNull { it.id == id } }
    }

    LaunchedEffect(snackEvent) {
        snackEvent?.let { ev ->
            val undoId = ev.undoItemId
            if (undoId != null) {
                onSnack(ev.text, "Undo") { viewModel.restore(undoId) }
            } else {
                onSnack(ev.text, null, null)
            }
            viewModel.consumeSnack()
        }
    }

    val today = FreshnessCalculator.today()
    ShelfGrid(
        state = state,
        today = today,
        viewModel = viewModel,
        onScan = onScan,
        onEditItem = { editingItemId = it.id },
        modifier = modifier,
    )

    editingItem?.let { target ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { editingItemId = null }, sheetState = sheetState) {
            ItemDetailSheet(
                item = target,
                onSave = { updated ->
                    viewModel.saveItemEdit(updated)
                    editingItemId = null
                },
                onFreeze = {
                    viewModel.moveToFreezer(target.id)
                    editingItemId = null
                },
                onConsume = {
                    viewModel.consume(target.id)
                    editingItemId = null
                },
                onDelete = {
                    viewModel.performAction(target.id, ShelfItemAction.DELETE)
                    editingItemId = null
                },
            )
        }
    }
}

@Composable
private fun ShelfGrid(
    state: ShelfUiState,
    today: Long,
    viewModel: ShelfViewModel,
    onScan: () -> Unit,
    onEditItem: (PantryItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grouped = remember(state.items, today) {
        state.items.groupBy { FreshnessCalculator.bucket(FreshnessCalculator.daysLeft(it, today)) }
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(340.dp),
        modifier = modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            ShelfHeader(state = state, viewModel = viewModel)
        }
        if (state.items.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyShelf(
                    firstRun = state.totalCount == 0,
                    onScan = onScan,
                    onLoadSample = viewModel::loadSampleKitchen,
                    onClearFilters = {
                        viewModel.setZone(null)
                        state.bucketFilter?.let { viewModel.toggleBucketFilter(it) }
                        viewModel.setQuery("")
                    },
                )
            }
        } else {
            FreshnessBucket.entries.forEach { bucket ->
                val bucketItems = grouped[bucket].orEmpty()
                if (bucketItems.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SectionTitle("${bucket.title} (${bucketItems.size})")
                    }
                    items(bucketItems, key = { it.id }) { item ->
                        SwipeToConsume(onConsume = { viewModel.consume(item.id) }) {
                            ItemCard(
                                item = item,
                                today = today,
                                onEdit = { onEditItem(item) },
                                onConsume = { viewModel.consume(item.id) },
                                onFreeze = { viewModel.moveToFreezer(item.id) },
                                onReadd = { viewModel.performAction(item.id, ShelfItemAction.READD_GROCERY) },
                                onDelete = { viewModel.performAction(item.id, ShelfItemAction.DELETE) },
                            )
                        }
                    }
                }
            }
        }
        if (state.recentlyConsumed.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                RecentlyConsumedSection(state.recentlyConsumed, onRestore = viewModel::restore)
            }
        }
    }
}

@Composable
private fun ShelfHeader(state: ShelfUiState, viewModel: ShelfViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Your shelf", style = MaterialTheme.typography.displaySmall)
        Text(
            "${state.totalCount} tracked · unlimited · FIFO order",
            style = MaterialTheme.typography.bodyMedium.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SummaryRow(state = state, onToggleBucket = viewModel::toggleBucketFilter)
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::setQuery,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search your food or category") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
        )
        ZoneChips(state.zoneFilter, viewModel::setZone, includeAll = true)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryRow(state: ShelfUiState, onToggleBucket: (FreshnessBucket) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        StatCard(
            label = "Use today",
            value = state.useToday,
            selected = state.bucketFilter == FreshnessBucket.USE_TODAY,
            container = MaterialTheme.colorScheme.tertiaryContainer,
            onClick = { onToggleBucket(FreshnessBucket.USE_TODAY) },
            modifier = Modifier.weight(1f).widthIn(min = 96.dp),
        )
        StatCard(
            label = "Within 48h",
            value = state.use48h,
            selected = state.bucketFilter == FreshnessBucket.NEXT_48H,
            container = MaterialTheme.colorScheme.secondaryContainer,
            onClick = { onToggleBucket(FreshnessBucket.NEXT_48H) },
            modifier = Modifier.weight(1f).widthIn(min = 96.dp),
        )
        StatCard(
            label = "This week",
            value = state.thisWeek,
            selected = state.bucketFilter == FreshnessBucket.THIS_WEEK,
            container = MaterialTheme.colorScheme.primaryContainer,
            onClick = { onToggleBucket(FreshnessBucket.THIS_WEEK) },
            modifier = Modifier.weight(1f).widthIn(min = 96.dp),
        )
    }
}

@Composable
private fun StatCard(
    label: String,
    value: Int,
    selected: Boolean,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        border = border,
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                text = "$value",
                style = MaterialTheme.typography.headlineLarge.tabular(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyShelf(firstRun: Boolean, onScan: () -> Unit, onLoadSample: () -> Unit, onClearFilters: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BotanicalEmptyGarden()
            Text(
                text = if (firstRun) "A calm, empty shelf" else "Nothing matches those filters",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text =
                if (firstRun) {
                    "Add your first item by barcode, photo, or quick entry. No account or item caps."
                } else {
                    "Try clearing your search or switching zones."
                },
                style = MaterialTheme.typography.hintItalic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (firstRun) {
                    Button(onClick = onScan, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Add food")
                    }
                    OutlinedButton(onClick = onLoadSample, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Load sample kitchen")
                    }
                } else {
                    OutlinedButton(onClick = onClearFilters, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Clear filters")
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemCard(
    item: PantryItem,
    today: Long,
    onEdit: () -> Unit,
    onConsume: () -> Unit,
    onFreeze: () -> Unit,
    onReadd: () -> Unit,
    onDelete: () -> Unit,
) {
    val left = FreshnessCalculator.daysLeft(item, today)
    val freshness = FreshnessCalculator.status(left)
    var menu by remember { mutableStateOf(false) }
    val qtySuffix = if (item.quantity > 1) " · x${item.quantity}" else ""
    val arcLabel =
        when {
            left < 0L -> "!"
            left > 99L -> "99+d"
            else -> "${left}d"
        }
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onEdit),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            FreshnessArc(
                fraction = FreshnessCalculator.remainingFraction(item, today),
                freshness = freshness,
                label = arcLabel,
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${FreshnessCalculator.describe(left)} · ${item.zone.label}$qtySuffix",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = freshnessColor(freshness),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onConsume,
                modifier = Modifier.size(48.dp).semantics { contentDescription = "Consume ${item.name}" },
            ) {
                Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(
                onClick = { menu = true },
                modifier = Modifier.size(48.dp).semantics { contentDescription = "More for ${item.name}" },
            ) {
                Icon(Icons.Filled.MoreVert, null)
                ItemOverflowMenu(
                    expanded = menu,
                    onDismiss = { menu = false },
                    onEdit = onEdit,
                    onFreeze = onFreeze,
                    onReadd = onReadd,
                    onDelete = onDelete,
                )
            }
        }
    }
}

@Composable
private fun ItemOverflowMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onFreeze: () -> Unit,
    onReadd: () -> Unit,
    onDelete: () -> Unit,
) {
    DropdownMenu(expanded, onDismiss) {
        DropdownMenuItem(
            text = { Text("Edit details") },
            leadingIcon = { Icon(Icons.Filled.Edit, null) },
            onClick = {
                onDismiss()
                onEdit()
            },
        )
        DropdownMenuItem(
            text = { Text("Move to Freezer +30d") },
            leadingIcon = { Icon(Icons.Filled.AcUnit, null) },
            onClick = {
                onDismiss()
                onFreeze()
            },
        )
        DropdownMenuItem(
            text = { Text("Re-add to Restock") },
            leadingIcon = { Icon(Icons.Filled.AddShoppingCart, null) },
            onClick = {
                onDismiss()
                onReadd()
            },
        )
        DropdownMenuItem(
            text = { Text("Delete") },
            leadingIcon = { Icon(Icons.Filled.Delete, null) },
            onClick = {
                onDismiss()
                onDelete()
            },
        )
    }
}

@Composable
private fun RecentlyConsumedSection(items: List<PantryItem>, onRestore: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle("Recently finished")
        items.take(4).forEach { item ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(item.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { onRestore(item.id) }, Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.Restore, null)
                    Text("  Restore")
                }
            }
        }
    }
}

@Composable
private fun ItemDetailSheet(
    item: PantryItem,
    onSave: (PantryItem) -> Unit,
    onFreeze: () -> Unit,
    onConsume: () -> Unit,
    onDelete: () -> Unit,
) {
    var name by rememberSaveable(item.id) { mutableStateOf(item.name) }
    var showNameError by rememberSaveable(item.id) { mutableStateOf(false) }
    var zone by rememberSaveable(item.id) { mutableStateOf(item.zone) }
    var quantity by rememberSaveable(item.id) { mutableIntStateOf(item.quantity) }
    var expiresDay by rememberSaveable(item.id) { mutableLongStateOf(item.expiresDay) }
    val daysLeft = expiresDay - FreshnessCalculator.today()

    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Edit item", style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                if (it.isNotBlank()) showNameError = false
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Name") },
            isError = showNameError,
            supportingText = if (showNameError) ({ Text("Give this item a name") }) else null,
            singleLine = true,
        )
        ZoneChips(selected = zone, onSelect = { it?.let { z -> zone = z } })
        DetailExpirySection(expiresDay = expiresDay, daysLeft = daysLeft, onAdjust = { expiresDay += it })
        DetailQuantityRow(
            quantity = quantity,
            onDecrement = { quantity = (quantity - 1).coerceAtLeast(1) },
            onIncrement = { quantity = (quantity + 1).coerceAtMost(99) },
        )
        Button(
            onClick = {
                if (name.isBlank()) {
                    showNameError = true
                } else {
                    onSave(item.copy(name = name.trim(), zone = zone, quantity = quantity, expiresDay = expiresDay))
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) { Text("Save changes") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onFreeze, Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text("Freezer +30d")
            }
            OutlinedButton(onClick = onConsume, Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text("Consume")
            }
        }
        TextButton(onClick = onDelete, Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)) {
            Text("Delete item", color = MaterialTheme.colorScheme.tertiary)
        }
    }
}

@Composable
private fun DetailExpirySection(expiresDay: Long, daysLeft: Long, onAdjust: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Expires ${FreshnessCalculator.safeDate(expiresDay)}",
            style = MaterialTheme.typography.titleMedium.tabular(),
        )
        Text(
            FreshnessCalculator.describe(daysLeft),
            style = MaterialTheme.typography.bodySmall.tabular(),
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AssistChip(onClick = { onAdjust(-1L) }, label = { Text("-1d") }, modifier = Modifier.heightIn(48.dp))
            AssistChip(onClick = { onAdjust(3L) }, label = { Text("+3d") }, modifier = Modifier.heightIn(48.dp))
            AssistChip(onClick = { onAdjust(7L) }, label = { Text("+7d") }, modifier = Modifier.heightIn(48.dp))
        }
    }
}

@Composable
private fun DetailQuantityRow(quantity: Int, onDecrement: () -> Unit, onIncrement: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Quantity $quantity", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge.tabular())
        OutlinedButton(
            onClick = onDecrement,
            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Decrease quantity" },
        ) { Icon(Icons.Filled.Remove, contentDescription = null) }
        OutlinedButton(
            onClick = onIncrement,
            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Increase quantity" },
        ) { Icon(Icons.Filled.Add, contentDescription = null) }
    }
}
