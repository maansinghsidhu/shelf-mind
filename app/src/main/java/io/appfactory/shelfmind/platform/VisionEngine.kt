package io.appfactory.shelfmind.platform

import android.graphics.Bitmap
import io.appfactory.shelfmind.domain.model.OcrTokenBox

data class VisionScanOutput(
    val ocrEngineName: String,
    val rawText: String,
    val tokens: List<OcrTokenBox>,
    val barcode: String? = null,
)

/**
 * Dual-target on-device vision contract (barcode + stamped-date OCR in one pass).
 * - `src/foss/`: Apache-2.0 Tesseract4Android + ZXing (zero Google blobs).
 * - `src/play/`: bundled Google ML Kit Text Recognition v2 + Barcode Scanning.
 */
interface VisionEngine {
    val engineDisplayName: String

    suspend fun analyzeBitmap(bitmap: Bitmap, withText: Boolean = true): VisionScanOutput

    fun close() {}
}
