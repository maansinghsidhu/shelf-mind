package io.appfactory.shelfmind.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.shelfmind.AppContainer
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.data.BarcodeLookup
import io.appfactory.shelfmind.data.BarcodeSource
import io.appfactory.shelfmind.domain.DemoBench
import io.appfactory.shelfmind.domain.ExpiryDateParser
import io.appfactory.shelfmind.domain.FreshnessCalculator
import io.appfactory.shelfmind.domain.ParsedExpiry
import io.appfactory.shelfmind.domain.model.BarcodeMemory
import io.appfactory.shelfmind.domain.model.OcrTokenBox
import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.domain.model.StapleEntry
import io.appfactory.shelfmind.domain.model.StorageZone
import io.appfactory.shelfmind.platform.ImageBitmapUtils
import io.appfactory.shelfmind.platform.LocalizedStrings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class Draft(
    val name: String = "",
    val barcode: String? = null,
    val zone: StorageZone = StorageZone.FRIDGE,
    val expiresDay: Long = FreshnessCalculator.today() + StorageZone.FRIDGE.defaultShelfLifeDays,
    val quantity: Int = 1,
    val category: String = "General",
    val expiryManual: Boolean = false,
    val zoneManual: Boolean = false,
    val note: String? = null,
    val suggestions: List<StapleEntry> = emptyList(),
)

data class HudState(
    val barcode: String? = null,
    val parsed: ParsedExpiry? = null,
    val tokens: List<OcrTokenBox> = emptyList(),
    val engineName: String = "",
    val frames: Int = 0,
    val rawPreview: String = "",
) {
    val locked: Boolean get() = barcode != null && parsed != null
}

data class ScanUiState(
    val draft: Draft = Draft(),
    val hud: HudState = HudState(),
    val message: String? = null,
    val savedCount: Int = 0,
    val isSaving: Boolean = false,
    val isScanningPhoto: Boolean = false,
)

class ScanViewModel(
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val repo = container.repository
    private val barcodeRepo = container.barcodeRepository
    private val catalog = container.catalog
    private val _state = MutableStateFlow(ScanUiState(draft = restoreDraft(savedStateHandle, catalog)))
    val state: StateFlow<ScanUiState> = _state

    fun onBarcode(code: String) {
        val clean = code.trim()
        if (clean.isEmpty()) return
        val nameAtStart = _state.value.draft.name
        viewModelScope.launch {
            val found = barcodeRepo.lookup(clean)
            _state.updateDraft(savedStateHandle) { s ->
                val userTypedWhilePending = s.draft.name != nameAtStart && s.draft.name.isNotBlank()
                val keepCurrentName = found.source == BarcodeSource.UNKNOWN || userTypedWhilePending
                val nextName =
                    if (keepCurrentName) {
                        s.draft.name
                    } else {
                        resolveBarcodeName(container.appContext, clean, found, s.draft.name)
                    }
                val zone = found.zone ?: s.draft.zone
                val days = found.shelfLifeDays ?: catalog.estimateDays(nextName, zone)
                val note =
                    when (found.source) {
                        BarcodeSource.PERSONAL_MEMORY ->
                            LocalizedStrings.get(container.appContext, R.string.scan_note_personal_memory)
                        BarcodeSource.DEMO_BENCH ->
                            LocalizedStrings.get(container.appContext, R.string.scan_note_staples_dict)
                        BarcodeSource.UNKNOWN ->
                            LocalizedStrings.get(container.appContext, R.string.scan_note_unknown_barcode)
                    }
                val newExpiry =
                    if (s.draft.expiryManual) s.draft.expiresDay else FreshnessCalculator.today() + days
                s.copy(
                    draft =
                    s.draft.copy(
                        barcode = clean,
                        name = nextName,
                        zone = zone,
                        category = found.category ?: s.draft.category,
                        expiresDay = newExpiry,
                        note = note,
                        suggestions = emptyList(),
                    ),
                    hud = s.hud.copy(barcode = clean),
                )
            }
        }
    }

    fun onNameChanged(name: String, overrideZone: StorageZone? = null) = _state.updateDraft(savedStateHandle) { s ->
        val d = s.draft
        val nextZone = overrideZone ?: d.zone
        val staple = catalog.lookup(name)
        val suggestions =
            if (overrideZone != null) emptyList() else catalog.suggestMatches(name)
        val estimated = FreshnessCalculator.today() + catalog.estimateDays(name, nextZone)
        s.copy(
            draft =
            d.copy(
                name = name,
                zone = nextZone,
                category = staple?.category ?: d.category,
                expiresDay = if (d.expiryManual) d.expiresDay else estimated,
                suggestions = suggestions,
            ),
        )
    }

    fun setZone(zone: StorageZone) = _state.updateDraft(savedStateHandle) { s ->
        val d = s.draft
        val estimated = FreshnessCalculator.today() + catalog.estimateDays(d.name, zone)
        s.copy(
            draft =
            d.copy(
                zone = zone,
                zoneManual = true,
                expiresDay = if (d.expiryManual) d.expiresDay else estimated,
            ),
        )
    }

    init {
        if (savedStateHandle.get<String>(KEY_DRAFT_ZONE) == null) {
            viewModelScope.launch {
                val defaultZone =
                    runCatching { container.settings.snapshot().defaultZone }
                        .getOrDefault(StorageZone.FRIDGE)
                _state.updateDraft(savedStateHandle) { s ->
                    val d = s.draft
                    if (!d.canApplyDefaultZone(defaultZone)) {
                        s
                    } else {
                        val est = FreshnessCalculator.today() + catalog.estimateDays(d.name, defaultZone)
                        s.copy(
                            draft =
                            d.copy(
                                zone = defaultZone,
                                expiresDay = if (d.expiryManual) d.expiresDay else est,
                            ),
                        )
                    }
                }
            }
        }
    }

    fun setExpiryDay(epochDay: Long) = _state.updateDraft(savedStateHandle) { s ->
        val safeDay =
            epochDay.coerceIn(
                FreshnessCalculator.MIN_SAFE_EPOCH_DAY,
                FreshnessCalculator.MAX_SAFE_EPOCH_DAY,
            )
        s.copy(draft = s.draft.copy(expiresDay = safeDay, expiryManual = true))
    }

    fun setQuantity(quantity: Int) = _state.updateDraft(savedStateHandle) { s ->
        s.copy(draft = s.draft.copy(quantity = quantity.coerceIn(1, MAX_QUANTITY)))
    }

    /** Feeds stamped/dot-matrix text (live OCR or the Demo Expiry Bench) into the draft. */
    fun applyExpiryText(text: String): Boolean {
        val parsed = ExpiryDateParser.parse(text) ?: return false
        val keyword =
            parsed.keyword ?: LocalizedStrings.get(
                container.appContext,
                R.string.scan_note_parsed_date_default_keyword,
            )
        val note =
            LocalizedStrings.get(
                container.appContext,
                R.string.scan_note_parsed_date_format,
                keyword,
                parsed.rawMatch,
            )
        _state.updateDraft(savedStateHandle) { s ->
            s.copy(
                draft =
                s.draft.copy(
                    expiresDay = parsed.date.toEpochDay(),
                    expiryManual = true,
                    note = note,
                ),
                hud = s.hud.copy(parsed = parsed),
            )
        }
        return true
    }

    @Suppress("TooGenericExceptionCaught")
    suspend fun onFrame(bitmap: Bitmap, dualTarget: Boolean) {
        val out =
            try {
                container.visionEngine.analyzeBitmap(bitmap, withText = dualTarget)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                return
            }
        _state.update { s ->
            s.copy(
                hud =
                s.hud.copy(
                    engineName = out.ocrEngineName,
                    tokens = out.tokens,
                    frames = s.hud.frames + 1,
                    rawPreview = out.rawText.take(PREVIEW),
                ),
            )
        }
        out.barcode?.let { code -> if (code != _state.value.draft.barcode) onBarcode(code) }
        if (dualTarget && out.rawText.isNotBlank()) applyExpiryText(out.rawText)
    }

    @Suppress("TooGenericExceptionCaught")
    fun scanPhotoUri(uri: Uri, dualTarget: Boolean) {
        if (_state.value.isScanningPhoto) return
        _state.update { it.copy(isScanningPhoto = true) }
        viewModelScope.launch {
            var bitmap: Bitmap? = null
            try {
                bitmap = withContext(Dispatchers.IO) {
                    ImageBitmapUtils.decodeUprightBitmapFromUri(container.appContext, uri)
                }
                if (bitmap == null) {
                    val msg = LocalizedStrings.get(container.appContext, R.string.scan_msg_open_image_failed)
                    _state.update { it.copy(message = msg) }
                } else {
                    onFrame(bitmap, dualTarget)
                    val hud = _state.value.hud
                    val foundAny = hud.barcode != null || hud.parsed != null || hud.rawPreview.isNotBlank()
                    if (!foundAny) {
                        val msg = LocalizedStrings.get(container.appContext, R.string.scan_msg_no_barcode_or_date)
                        _state.update { it.copy(message = msg) }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                val msg = LocalizedStrings.get(container.appContext, R.string.scan_msg_open_image_failed)
                _state.update { it.copy(message = msg) }
            } finally {
                if (bitmap != null && !bitmap.isRecycled) bitmap.recycle()
                _state.update { it.copy(isScanningPhoto = false) }
            }
        }
    }

    @Suppress("TooGenericExceptionCaught")
    fun save() {
        val current = _state.value
        val d = current.draft
        if (current.isSaving) return
        if (d.name.isBlank()) {
            _state.update {
                it.copy(message = LocalizedStrings.get(container.appContext, R.string.scan_msg_name_required))
            }
            return
        }
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                val today = FreshnessCalculator.today()
                val cleanName = d.name.trim()
                withContext(Dispatchers.IO) {
                    repo.addItem(
                        PantryItem(
                            name = cleanName,
                            barcode = d.barcode,
                            zone = d.zone,
                            quantity = d.quantity,
                            addedDay = today,
                            expiresDay = d.expiresDay,
                            category = d.category,
                        ),
                    )
                    d.barcode?.let { code ->
                        val shelfDays = (d.expiresDay - today).coerceIn(1L, MAX_LEARNED_SHELF_DAYS).toInt()
                        barcodeRepo.learn(BarcodeMemory(code, cleanName, d.zone, shelfDays, d.category))
                    }
                }
                val resetZone =
                    runCatching { container.settings.snapshot().defaultZone }
                        .getOrDefault(StorageZone.FRIDGE)
                val zoneLabel = LocalizedStrings.get(container.appContext, d.zone.labelRes)
                val savedMsg =
                    LocalizedStrings.get(container.appContext, R.string.scan_msg_saved_format, cleanName, zoneLabel)
                _state.updateDraft(savedStateHandle) { s ->
                    s.copy(
                        draft =
                        Draft(
                            zone = resetZone,
                            expiresDay = today + resetZone.defaultShelfLifeDays,
                        ),
                        hud = HudState(engineName = s.hud.engineName),
                        message = savedMsg,
                        savedCount = s.savedCount + 1,
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Exception) {
                val fallback = LocalizedStrings.get(container.appContext, R.string.scan_msg_save_failed)
                _state.update { it.copy(message = err.message ?: fallback) }
            } finally {
                _state.update { it.copy(isSaving = false) }
            }
        }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    private companion object {
        const val MAX_QUANTITY = 99
        const val PREVIEW = 80
        const val MAX_LEARNED_SHELF_DAYS = 3_650L
    }
}

private const val KEY_DRAFT_NAME = "draft_name"
private const val KEY_DRAFT_BARCODE = "draft_barcode"
private const val KEY_DRAFT_ZONE = "draft_zone"
private const val KEY_DRAFT_EXPIRES = "draft_expires"
private const val KEY_DRAFT_QTY = "draft_qty"
private const val KEY_DRAFT_CAT = "draft_category"
private const val KEY_DRAFT_MANUAL = "draft_manual"
private const val KEY_DRAFT_ZONE_MANUAL = "draft_zone_manual"
private const val KEY_DRAFT_NOTE = "draft_note"

private inline fun MutableStateFlow<ScanUiState>.updateDraft(
    handle: SavedStateHandle,
    crossinline transform: (ScanUiState) -> ScanUiState,
) {
    update { current ->
        val next = transform(current)
        val d = next.draft
        handle[KEY_DRAFT_NAME] = d.name
        handle[KEY_DRAFT_BARCODE] = d.barcode
        handle[KEY_DRAFT_ZONE] = d.zone.name
        handle[KEY_DRAFT_EXPIRES] = d.expiresDay
        handle[KEY_DRAFT_QTY] = d.quantity
        handle[KEY_DRAFT_CAT] = d.category
        handle[KEY_DRAFT_MANUAL] = d.expiryManual
        handle[KEY_DRAFT_ZONE_MANUAL] = d.zoneManual
        handle[KEY_DRAFT_NOTE] = d.note
        next
    }
}

private fun restoreDraft(handle: SavedStateHandle, catalog: io.appfactory.shelfmind.domain.StaplesCatalog): Draft {
    val name = handle.get<String>(KEY_DRAFT_NAME).orEmpty()
    val zoneName = handle.get<String>(KEY_DRAFT_ZONE)
    val zone = zoneName?.let { raw -> StorageZone.entries.firstOrNull { it.name == raw } } ?: StorageZone.FRIDGE
    val defaultExpiry = FreshnessCalculator.today() + zone.defaultShelfLifeDays
    return Draft(
        name = name,
        barcode = handle.get<String?>(KEY_DRAFT_BARCODE),
        zone = zone,
        expiresDay = handle.get<Long>(KEY_DRAFT_EXPIRES) ?: defaultExpiry,
        quantity = (handle.get<Int>(KEY_DRAFT_QTY) ?: 1).coerceIn(1, 99),
        category = handle.get<String>(KEY_DRAFT_CAT) ?: "General",
        expiryManual = handle.get<Boolean>(KEY_DRAFT_MANUAL) ?: false,
        zoneManual = handle.get<Boolean>(KEY_DRAFT_ZONE_MANUAL) ?: false,
        note = handle.get<String?>(KEY_DRAFT_NOTE),
        suggestions = if (name.isBlank()) emptyList() else catalog.suggestMatches(name),
    )
}

private fun resolveBarcodeName(context: Context, clean: String, found: BarcodeLookup, fallbackName: String): String {
    val localizedDemo =
        if (found.source == BarcodeSource.DEMO_BENCH) {
            DemoBench.lookupBarcode(clean)?.nameRes?.let { LocalizedStrings.get(context, it) }
        } else {
            null
        }
    return localizedDemo ?: found.name ?: fallbackName
}

private fun Draft.canApplyDefaultZone(defaultZone: StorageZone): Boolean = if (zoneManual || zone == defaultZone) {
    false
} else {
    name.isBlank() && barcode == null
}
