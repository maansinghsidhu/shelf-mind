package io.appfactory.shelfmind.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.domain.DemoBench
import io.appfactory.shelfmind.domain.FreshnessCalculator
import io.appfactory.shelfmind.domain.ReceiptParser
import io.appfactory.shelfmind.platform.LocalizedStrings
import io.appfactory.shelfmind.ui.components.LiveScannerCard
import io.appfactory.shelfmind.ui.components.ProLockedCard
import io.appfactory.shelfmind.ui.components.SectionTitle
import io.appfactory.shelfmind.ui.components.ZoneChips
import io.appfactory.shelfmind.ui.components.rememberHaptics
import io.appfactory.shelfmind.ui.theme.hintItalic
import io.appfactory.shelfmind.ui.theme.tabular

@Composable
fun ScanScreen(
    viewModel: ScanViewModel,
    tools: ProToolsViewModel,
    pro: Boolean,
    onSnack: (String) -> Unit,
    onUnlockPro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toolState by tools.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.message) {
        state.message?.let {
            onSnack(it)
            viewModel.consumeMessage()
        }
    }
    LaunchedEffect(toolState.message) {
        toolState.message?.let {
            onSnack(it)
            tools.consumeMessage()
        }
    }
    val haptics = rememberHaptics()
    LaunchedEffect(state.hud.locked) { if (state.hud.locked) haptics.confirm() }

    LazyColumn(
        modifier = modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { Text(stringResource(R.string.scan_title), style = MaterialTheme.typography.displaySmall) }
        item {
            LiveScannerCard(
                pro = pro,
                hud = state.hud,
                isScanningPhoto = state.isScanningPhoto,
                onFrame = { bmp, dual -> viewModel.onFrame(bmp, dual) },
                onPickPhotoUri = { uri -> viewModel.scanPhotoUri(uri, dualTarget = pro) },
            )
        }
        item { DraftCard(state.draft, state.isSaving, viewModel) }
        item { SectionTitle(stringResource(R.string.scan_section_batch_receipt)) }
        item { BatchCard(pro, tools, toolState, onUnlockPro) }
        item { ReceiptCard(pro, tools, toolState, onUnlockPro) }
        item { SectionTitle(stringResource(R.string.scan_section_demo_bench)) }
        item { DemoBenchCard(viewModel) }
    }
}

@Composable
private fun DemoBenchCard(viewModel: ScanViewModel) {
    var manual by rememberSaveable { mutableStateOf("") }
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.scan_demo_title), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.scan_demo_subtitle),
                style = MaterialTheme.typography.hintItalic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DemoBench.barcodes.forEach { b ->
                    val label =
                        stringResource(
                            R.string.scan_demo_barcode_chip_format,
                            stringResource(b.nameRes),
                            b.code.takeLast(4),
                        )
                    AssistChip(
                        onClick = { viewModel.onBarcode(b.code) },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DemoBench.expirySamples.forEach { s ->
                    AssistChip(
                        onClick = { viewModel.applyExpiryText(s) },
                        label = { Text(s) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = manual,
                    onValueChange = { manual = it },
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.scan_field_barcode_number)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Button(onClick = { viewModel.onBarcode(manual) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.scan_btn_lookup))
                }
            }
        }
    }
}

@Composable
private fun DraftCard(draft: Draft, isSaving: Boolean, viewModel: ScanViewModel) {
    val today = FreshnessCalculator.today()
    val daysLeft = draft.expiresDay - today
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.scan_draft_title), style = MaterialTheme.typography.titleLarge)
            draft.note?.let { Text(it, style = MaterialTheme.typography.hintItalic) }
            OutlinedTextField(
                value = draft.name,
                onValueChange = { viewModel.onNameChanged(it) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.shelf_field_name)) },
                singleLine = true,
            )
            if (draft.suggestions.isNotEmpty()) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    draft.suggestions.forEach { staple ->
                        val chipText =
                            stringResource(
                                R.string.scan_draft_staple_chip_format,
                                staple.name,
                                stringResource(staple.zone.labelRes),
                            )
                        AssistChip(
                            onClick = { viewModel.onNameChanged(staple.name, overrideZone = staple.zone) },
                            label = { Text(chipText) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }
            ZoneChips(draft.zone, { it?.let(viewModel::setZone) })
            DraftExpiryControls(
                today = today,
                expiresDay = draft.expiresDay,
                daysLeft = daysLeft,
                onSetExpiry = viewModel::setExpiryDay,
            )
            DraftQuantityControls(
                quantity = draft.quantity,
                onSetQuantity = viewModel::setQuantity,
            )
            Button(
                onClick = viewModel::save,
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.scan_btn_save_shelf)) }
        }
    }
}

@Composable
private fun DraftExpiryControls(today: Long, expiresDay: Long, daysLeft: Long, onSetExpiry: (Long) -> Unit) {
    val context = LocalContext.current
    val decCd = stringResource(R.string.scan_cd_decrease_expiry)
    val incCd = stringResource(R.string.scan_cd_increase_expiry)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        IconButton(
            onClick = { onSetExpiry(expiresDay - 1) },
            modifier = Modifier.size(48.dp).semantics { contentDescription = decCd },
        ) { Icon(Icons.Filled.Remove, contentDescription = null) }
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.shelf_expires_format, FreshnessCalculator.safeDate(expiresDay).toString()),
                style = MaterialTheme.typography.titleMedium.tabular(),
            )
            Text(
                LocalizedStrings.describeFreshness(context, daysLeft),
                style = MaterialTheme.typography.bodySmall.tabular(),
            )
        }
        IconButton(
            onClick = { onSetExpiry(expiresDay + 1) },
            modifier = Modifier.size(48.dp).semantics { contentDescription = incCd },
        ) { Icon(Icons.Filled.Add, contentDescription = null) }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(3, 7, 14, 30).forEach { offset ->
            AssistChip(
                onClick = { onSetExpiry(today + offset) },
                label = { Text(stringResource(R.string.shelf_delta_plus_days_format, offset)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@Composable
private fun DraftQuantityControls(quantity: Int, onSetQuantity: (Int) -> Unit) {
    val decCd = stringResource(R.string.shelf_cd_decrease_qty)
    val incCd = stringResource(R.string.shelf_cd_increase_qty)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.shelf_quantity_format, quantity),
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge.tabular(),
        )
        OutlinedButton(
            onClick = { onSetQuantity(quantity - 1) },
            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = decCd },
        ) { Icon(Icons.Filled.Remove, contentDescription = null) }
        OutlinedButton(
            onClick = { onSetQuantity(quantity + 1) },
            modifier =
            Modifier
                .padding(start = 8.dp)
                .heightIn(min = 48.dp)
                .semantics { contentDescription = incCd },
        ) { Icon(Icons.Filled.Add, contentDescription = null) }
    }
}

@Composable
private fun BatchCard(pro: Boolean, tools: ProToolsViewModel, state: ProToolsUiState, onUnlock: () -> Unit) {
    if (!pro) {
        ProLockedCard(
            title = stringResource(R.string.scan_batch_title),
            body = stringResource(R.string.scan_batch_locked_body),
            onUnlock = onUnlock,
        )
        return
    }
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let { tools.scanPhoto(it, ProPhotoTarget.BATCH) }
        }
    val selectedCount = state.batchPreview.count { it.selected }
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.scan_batch_title), style = MaterialTheme.typography.titleLarge)
            if (state.isScanningPhoto) LinearProgressIndicator(Modifier.fillMaxWidth())
            ZoneChips(state.batchZone, { it?.let { z -> tools.previewBatch(state.batchText, z) } })
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DemoBench.haulPresets.forEach { (label, preset) ->
                    val labelText = DemoBench.haulPresetLabelRes(label)?.let { stringResource(it) } ?: label
                    AssistChip(
                        onClick = { tools.previewBatch(preset, state.batchZone) },
                        label = { Text(labelText) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            OutlinedTextField(
                value = state.batchText,
                onValueChange = { tools.previewBatch(it, state.batchZone) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.scan_batch_field_items)) },
                minLines = 2,
            )
            if (state.batchPreview.isNotEmpty()) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.batchPreview.forEachIndexed { idx, candidate ->
                        FilterChip(
                            selected = candidate.selected,
                            onClick = { tools.toggleBatchCandidate(idx) },
                            label = {
                                Text(
                                    stringResource(
                                        R.string.scan_batch_chip_format,
                                        candidate.name,
                                        candidate.shelfLifeDays,
                                    ),
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { picker.launch("image/*") },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.PhotoLibrary, null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.scan_btn_scan_photo))
                }
                Button(
                    onClick = { tools.addBatch() },
                    enabled = selectedCount > 0 && !state.isSavingBatch,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.scan_btn_add_items_format, selectedCount)) }
            }
        }
    }
}

@Composable
private fun ReceiptCard(pro: Boolean, tools: ProToolsViewModel, state: ProToolsUiState, onUnlock: () -> Unit) {
    if (!pro) {
        ProLockedCard(
            title = stringResource(R.string.scan_receipt_locked_title),
            body = stringResource(R.string.scan_receipt_locked_body),
            onUnlock = onUnlock,
        )
        return
    }
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let { tools.scanPhoto(it, ProPhotoTarget.RECEIPT) }
        }
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.scan_receipt_title), style = MaterialTheme.typography.titleLarge)
            if (state.isScanningPhoto) LinearProgressIndicator(Modifier.fillMaxWidth())
            OutlinedTextField(
                value = state.receiptRawText,
                onValueChange = { tools.previewReceipt(it) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.scan_receipt_field_text)) },
                minLines = 3,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { tools.previewReceipt(DemoBench.demoReceipt) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.scan_btn_demo_receipt)) }
                OutlinedButton(
                    onClick = { picker.launch("image/*") },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.PhotoLibrary, null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.scan_btn_scan_photo))
                }
            }
            state.receiptPreview.forEachIndexed { idx, line ->
                ReceiptLineRow(
                    line = line,
                    onCycleZone = { tools.editReceiptLine(idx, cycleZone = true) },
                    onRemove = { tools.editReceiptLine(idx, remove = true) },
                )
            }
            Button(
                onClick = { tools.importReceipt() },
                enabled = state.receiptPreview.isNotEmpty() && !state.isImportingReceipt,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.scan_btn_import_items_format, state.receiptPreview.size))
            }
        }
    }
}

@Composable
private fun ReceiptLineRow(line: ReceiptParser.ReceiptLine, onCycleZone: () -> Unit, onRemove: () -> Unit) {
    val removeCd = stringResource(R.string.scan_cd_remove_item_format, line.name)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.scan_receipt_line_format, line.name, line.shelfLifeDays),
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall.tabular(),
        )
        AssistChip(
            onClick = onCycleZone,
            label = { Text(stringResource(line.zone.labelRes)) },
            modifier = Modifier.heightIn(min = 48.dp),
        )
        IconButton(
            onClick = onRemove,
            modifier = Modifier.size(48.dp).semantics { contentDescription = removeCd },
        ) {
            Icon(Icons.Filled.Close, null)
        }
    }
}
