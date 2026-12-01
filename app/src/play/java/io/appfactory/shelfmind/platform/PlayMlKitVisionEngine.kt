package io.appfactory.shelfmind.platform

import android.graphics.Bitmap
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import io.appfactory.shelfmind.domain.model.NormalizedBoundingBox
import io.appfactory.shelfmind.domain.model.OcrTokenBox
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Play flavor OCR + Barcode engine powered by bundled Google ML Kit Text Recognition v2
 * and bundled ML Kit Barcode Scanning (100% on-device).
 */
class PlayMlKitVisionEngine : VisionEngine {
    override val engineDisplayName: String = "ML Kit Text v2 + Barcode (Play)"

    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private val barcodeScanner by lazy {
        val options =
            BarcodeScannerOptions
                .Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_EAN_13,
                    Barcode.FORMAT_EAN_8,
                    Barcode.FORMAT_UPC_A,
                    Barcode.FORMAT_UPC_E,
                    Barcode.FORMAT_CODE_128,
                    Barcode.FORMAT_CODE_39,
                    Barcode.FORMAT_QR_CODE,
                ).build()
        BarcodeScanning.getClient(options)
    }

    override suspend fun analyzeBitmap(bitmap: Bitmap, withText: Boolean): VisionScanOutput =
        withContext(Dispatchers.Default) {
            if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
                return@withContext VisionScanOutput(engineDisplayName, "", emptyList(), null)
            }
            val width = bitmap.width.coerceAtLeast(1)
            val height = bitmap.height.coerceAtLeast(1)
            val input = InputImage.fromBitmap(bitmap, 0)

            val rawTextPair = if (withText) runTextRecognition(input, width, height) else "" to emptyList()
            val barcode = runBarcodeDetection(input)

            VisionScanOutput(
                ocrEngineName = engineDisplayName,
                rawText = rawTextPair.first,
                tokens = rawTextPair.second,
                barcode = barcode,
            )
        }

    override fun close() {
        runCatching { textRecognizer.close() }
        runCatching { barcodeScanner.close() }
    }

    private suspend fun runTextRecognition(
        image: InputImage,
        width: Int,
        height: Int,
    ): Pair<String, List<OcrTokenBox>> = try {
        val result = textRecognizer.process(image).await()
        val tokens = mutableListOf<OcrTokenBox>()
        var lineIdx = 0
        for (block in result.textBlocks) {
            for (line in block.lines) {
                val lineBox = line.boundingBox
                if (line.elements.isEmpty() && lineBox != null) {
                    tokens +=
                        OcrTokenBox(
                            text = line.text,
                            box = normalizeRect(lineBox, width, height),
                            lineIndex = lineIdx,
                            confidence = line.confidence ?: 0.9f,
                        )
                } else {
                    for (element in line.elements) {
                        val elBox = element.boundingBox ?: lineBox ?: continue
                        tokens +=
                            OcrTokenBox(
                                text = element.text,
                                box = normalizeRect(elBox, width, height),
                                lineIndex = lineIdx,
                                confidence = element.confidence ?: 0.9f,
                            )
                    }
                }
                lineIdx++
            }
        }
        result.text.trim() to tokens
    } catch (e: CancellationException) {
        throw e
    } catch (_: com.google.mlkit.common.MlKitException) {
        "" to emptyList()
    } catch (_: RuntimeException) {
        "" to emptyList()
    } catch (_: UnsatisfiedLinkError) {
        "" to emptyList()
    }

    private suspend fun runBarcodeDetection(image: InputImage): String? = try {
        val barcodes = barcodeScanner.process(image).await()
        barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
    } catch (e: CancellationException) {
        throw e
    } catch (_: com.google.mlkit.common.MlKitException) {
        null
    } catch (_: RuntimeException) {
        null
    } catch (_: UnsatisfiedLinkError) {
        null
    }

    private fun normalizeRect(rect: android.graphics.Rect, width: Int, height: Int): NormalizedBoundingBox =
        NormalizedBoundingBox(
            left = (rect.left.toFloat() / width).coerceIn(0f, 1f),
            top = (rect.top.toFloat() / height).coerceIn(0f, 1f),
            right = (rect.right.toFloat() / width).coerceIn(0f, 1f),
            bottom = (rect.bottom.toFloat() / height).coerceIn(0f, 1f),
        )
}
