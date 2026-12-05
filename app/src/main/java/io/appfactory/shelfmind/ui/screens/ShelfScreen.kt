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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.domain.FreshnessCalculator
import io.appfactory.shelfmind.domain.model.FreshnessBucket
import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.platform.LocalizedStrings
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
    val editingDraft = state.editingDraft
    val editingItem = remember(editingDraft?.itemId, state.items) {
        editingDraft?.itemId?.let { id -> state.items.firstOrNull { it.id == id } }
    }

    val undoLabel = stringResource(R.string.action_undo)
    LaunchedEffect(snackEvent) {
        snackEvent?.let { ev ->
            val undoId = ev.undoItemId
            if (undoId != null) {
                onSnack(ev.text, undoLabel) { viewModel.restore(undoId) }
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
        onEditItem = { viewModel.startEditing(it) },
        modifier = modifier,
    )

    editingDraft?.let { draft ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { viewModel.updateEditorDraft(null) }, sheetState = sheetState) {
            ItemDetailSheet(
                draft = draft,
                onDraftChange = { viewModel.updateEditorDraft(it) },
                onSave = { updated ->
                    val base = editingItem ?: PantryItem(
                        id = draft.itemId,
                        name = updated.name,
                        zone = updated.zone,
                        quantity = updated.quantity,
                        addedDay = today,
                        expiresDay = updated.expiresDay,
                    )
                    viewModel.saveItemEdit(
                        base.copy(
                            name = updated.name.trim(),
                            zone = updated.zone,
                            quantity = updated.quantity,
                            expiresDay = updated.expiresDay,
                        ),
                    )
                    viewModel.updateEditorDraft(null)
                },
                onFreeze = {
                    viewModel.moveToFreezer(draft.itemId)
                    viewModel.updateEditorDraft(null)
                },
                onConsume = {
                    viewModel.consume(draft.itemId)
                    viewModel.updateEditorDraft(null)
                },
                onDelete = {
                    viewModel.performAction(draft.itemId, ShelfItemAction.DELETE)
                    viewModel.updateEditorDraft(null)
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
                        SectionTitle(
                            stringResource(
                                R.string.shelf_bucket_header_format,
                                stringResource(bucket.titleRes),
                                bucketItems.size,
                            ),
                        )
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
        Text(stringResource(R.string.shelf_title), style = MaterialTheme.typography.displaySmall)
        Text(
            stringResource(R.string.shelf_subtitle_format, state.totalCount),
            style = MaterialTheme.typography.bodyMedium.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SummaryRow(state = state, onToggleBucket = viewModel::toggleBucketFilter)
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::setQuery,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.shelf_search_placeholder)) },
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
            label = stringResource(R.string.shelf_stat_use_today),
            value = state.useToday,
            selected = state.bucketFilter == FreshnessBucket.USE_TODAY,
            container = MaterialTheme.colorScheme.tertiaryContainer,
            onClick = { onToggleBucket(FreshnessBucket.USE_TODAY) },
            modifier = Modifier.weight(1f).widthIn(min = 96.dp),
        )
        StatCard(
            label = stringResource(R.string.shelf_stat_within_48h),
            value = state.use48h,
            selected = state.bucketFilter == FreshnessBucket.NEXT_48H,
            container = MaterialTheme.colorScheme.secondaryContainer,
            onClick = { onToggleBucket(FreshnessBucket.NEXT_48H) },
            modifier = Modifier.weight(1f).widthIn(min = 96.dp),
        )
        StatCard(
            label = stringResource(R.string.shelf_stat_this_week),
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
                text =
                stringResource(
                    if (firstRun) R.string.shelf_empty_first_title else R.string.shelf_empty_filtered_title,
                ),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text =
                stringResource(
                    if (firstRun) R.string.shelf_empty_first_body else R.string.shelf_empty_filtered_body,
                ),
                style = MaterialTheme.typography.hintItalic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (firstRun) {
                    Button(onClick = onScan, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.shelf_btn_add_food))
                    }
                    OutlinedButton(
                        onClick = onLoadSample,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("btn_load_sample"),
                    ) {
                        Text(stringResource(R.string.shelf_btn_load_sample))
                    }
                } else {
                    OutlinedButton(onClick = onClearFilters, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.shelf_btn_clear_filters))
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
    val arcLabel = when {
        left < 0L -> "!"
        left > 99L -> "99+d"
        else -> "${left}d"
    }
    val consumeCd = stringResource(R.string.shelf_cd_consume_format, item.name)
    val moreCd = stringResource(R.string.shelf_cd_more_format, item.name)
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
            FreshnessArc(FreshnessCalculator.remainingFraction(item, today), freshness, arcLabel)
            ItemCardDetails(item = item, left = left, freshness = freshness, modifier = Modifier.weight(1f))
            IconButton(
                onClick = onConsume,
                modifier = Modifier.size(48.dp).semantics { contentDescription = consumeCd },
            ) { Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary) }
            IconButton(
                onClick = { menu = true },
                modifier = Modifier.size(48.dp).semantics { contentDescription = moreCd },
            ) {
                Icon(Icons.Filled.MoreVert, null)
                ItemOverflowMenu(menu, { menu = false }, onEdit, onFreeze, onReadd, onDelete)
            }
        }
    }
}

@Composable
private fun ItemCardDetails(
    item: PantryItem,
    left: Long,
    freshness: io.appfactory.shelfmind.domain.model.Freshness,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val freshnessText = LocalizedStrings.describeFreshness(context, left)
    val zoneLabel = stringResource(item.zone.labelRes)
    val metaText =
        if (item.quantity > 1) {
            stringResource(R.string.shelf_item_meta_qty_format, freshnessText, zoneLabel, item.quantity)
        } else {
            stringResource(R.string.shelf_item_meta_format, freshnessText, zoneLabel)
        }
    val categoryLabel =
        LocalizedStrings.categoryLabelRes(item.category)?.let { stringResource(it) } ?: item.category
    Column(modifier) {
        Text(
            text = item.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = metaText,
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = freshnessColor(freshness),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = categoryLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
            text = { Text(stringResource(R.string.shelf_menu_edit)) },
            leadingIcon = { Icon(Icons.Filled.Edit, null) },
            onClick = {
                onDismiss()
                onEdit()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.shelf_menu_freeze)) },
            leadingIcon = { Icon(Icons.Filled.AcUnit, null) },
            onClick = {
                onDismiss()
                onFreeze()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.shelf_menu_readd)) },
            leadingIcon = { Icon(Icons.Filled.AddShoppingCart, null) },
            onClick = {
                onDismiss()
                onReadd()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_delete)) },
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
        SectionTitle(stringResource(R.string.shelf_recently_finished))
        items.take(4).forEach { item ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(item.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { onRestore(item.id) }, Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.Restore, null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_restore))
                }
            }
        }
    }
}

@Composable
private fun ItemDetailSheet(
    draft: ShelfEditorDraft,
    onDraftChange: (ShelfEditorDraft) -> Unit,
    onSave: (ShelfEditorDraft) -> Unit,
    onFreeze: () -> Unit,
    onConsume: () -> Unit,
    onDelete: () -> Unit,
) {
    var showNameError by rememberSaveable(draft.itemId) { mutableStateOf(false) }
    val daysLeft = draft.expiresDay - FreshnessCalculator.today()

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
        Text(stringResource(R.string.shelf_edit_title), style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = draft.name,
            onValueChange = {
                onDraftChange(draft.copy(name = it))
                if (it.isNotBlank()) showNameError = false
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.shelf_field_name)) },
            isError = showNameError,
            supportingText = if (showNameError) ({ Text(stringResource(R.string.shelf_field_name_error)) }) else null,
            singleLine = true,
        )
        ZoneChips(selected = draft.zone, onSelect = { it?.let { z -> onDraftChange(draft.copy(zone = z)) } })
        DetailExpirySection(
            expiresDay = draft.expiresDay,
            daysLeft = daysLeft,
            onAdjust = { delta -> onDraftChange(draft.copy(expiresDay = draft.expiresDay + delta)) },
        )
        DetailQuantityRow(
            quantity = draft.quantity,
            onDecrement = { onDraftChange(draft.copy(quantity = (draft.quantity - 1).coerceAtLeast(1))) },
            onIncrement = { onDraftChange(draft.copy(quantity = (draft.quantity + 1).coerceAtMost(99))) },
        )
        Button(
            onClick = {
                if (draft.name.isBlank()) {
                    showNameError = true
                } else {
                    onSave(draft)
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.shelf_btn_save_changes)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onFreeze, Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text(stringResource(R.string.shelf_btn_freezer_30d))
            }
            OutlinedButton(onClick = onConsume, Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text(stringResource(R.string.shelf_btn_consume))
            }
        }
        TextButton(onClick = onDelete, Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)) {
            Text(stringResource(R.string.shelf_btn_delete_item), color = MaterialTheme.colorScheme.tertiary)
        }
    }
}

@Composable
private fun DetailExpirySection(expiresDay: Long, daysLeft: Long, onAdjust: (Long) -> Unit) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.shelf_expires_format, FreshnessCalculator.safeDate(expiresDay).toString()),
            style = MaterialTheme.typography.titleMedium.tabular(),
        )
        Text(
            LocalizedStrings.describeFreshness(context, daysLeft),
            style = MaterialTheme.typography.bodySmall.tabular(),
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AssistChip(
                onClick = { onAdjust(-1L) },
                label = { Text(stringResource(R.string.shelf_delta_minus_1d)) },
                modifier = Modifier.heightIn(48.dp),
            )
            AssistChip(
                onClick = { onAdjust(3L) },
                label = { Text(stringResource(R.string.shelf_delta_plus_days_format, 3)) },
                modifier = Modifier.heightIn(48.dp),
            )
            AssistChip(
                onClick = { onAdjust(7L) },
                label = { Text(stringResource(R.string.shelf_delta_plus_days_format, 7)) },
                modifier = Modifier.heightIn(48.dp),
            )
        }
    }
}

@Composable
private fun DetailQuantityRow(quantity: Int, onDecrement: () -> Unit, onIncrement: () -> Unit) {
    val decCd = stringResource(R.string.shelf_cd_decrease_qty)
    val incCd = stringResource(R.string.shelf_cd_increase_qty)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.shelf_quantity_format, quantity),
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge.tabular(),
        )
        OutlinedButton(
            onClick = onDecrement,
            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = decCd },
        ) { Icon(Icons.Filled.Remove, contentDescription = null) }
        OutlinedButton(
            onClick = onIncrement,
            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = incCd },
        ) { Icon(Icons.Filled.Add, contentDescription = null) }
    }
}
