package io.appfactory.shelfmind.platform

import android.content.Context
import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.googlecode.tesseract.android.TessBaseAPI
import io.appfactory.shelfmind.domain.model.NormalizedBoundingBox
import io.appfactory.shelfmind.domain.model.OcrTokenBox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * 100% open-source FOSS OCR + Barcode engine powered by Apache-2.0 Tesseract4Android
 * and Apache-2.0 ZXing Core. Zero proprietary Google blobs.
 */
class FossVisionEngine(private val context: Context) : VisionEngine {
    override val engineDisplayName: String = "Tesseract 5 + ZXing (FOSS)"

    private val initMutex = Mutex()
    private val tessLock = Any()
    private val barcodeLock = Any()
    private var tessApi: TessBaseAPI? = null
    private var initAttempted: Boolean = false

    @Volatile
    private var isClosing: Boolean = false
    private var barcodePixelBuffer: IntArray = IntArray(0)

    private val barcodeReader =
        MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.TRY_HARDER to true,
                    DecodeHintType.POSSIBLE_FORMATS to
                        listOf(
                            BarcodeFormat.EAN_13,
                            BarcodeFormat.EAN_8,
                            BarcodeFormat.UPC_A,
                            BarcodeFormat.UPC_E,
                            BarcodeFormat.CODE_128,
                            BarcodeFormat.CODE_39,
                            BarcodeFormat.QR_CODE,
                        ),
                ),
            )
        }

    override suspend fun analyzeBitmap(bitmap: Bitmap, withText: Boolean): VisionScanOutput =
        withContext(Dispatchers.Default) {
            val barcode = decodeBarcodeZxing(bitmap)
            val ocrResult = if (withText) runTesseractOcr(bitmap) else "" to emptyList()
            VisionScanOutput(
                ocrEngineName = engineDisplayName,
                rawText = ocrResult.first,
                tokens = ocrResult.second,
                barcode = barcode,
            )
        }

    override fun close() {
        isClosing = true
        synchronized(tessLock) {
            runCatching { tessApi?.recycle() }
            tessApi = null
            initAttempted = false
        }
        synchronized(barcodeLock) {
            barcodePixelBuffer = IntArray(0)
        }
    }

    private suspend fun ensureTesseract(): TessBaseAPI? {
        synchronized(tessLock) {
            if (isClosing) return null
            if (initAttempted) return tessApi
        }
        return initMutex.withLock {
            synchronized(tessLock) {
                if (isClosing) return@withLock null
                if (initAttempted) return@withLock tessApi
            }
            val loaded =
                withContext(Dispatchers.IO) {
                    loadTesseractApi()
                }
            synchronized(tessLock) {
                if (isClosing) {
                    runCatching { loaded?.recycle() }
                    null
                } else {
                    initAttempted = true
                    tessApi = loaded
                    loaded
                }
            }
        }
    }

    private fun loadTesseractApi(): TessBaseAPI? = try {
        val tessDir = File(context.filesDir, "tesseract")
        val tessDataDir = File(tessDir, "tessdata").apply { mkdirs() }
        val trainedFile = File(tessDataDir, "eng.traineddata")
        if (!trainedFile.exists() || trainedFile.length() == 0L) {
            context.assets.open("tessdata/eng.traineddata").use { input ->
                FileOutputStream(trainedFile).use { output ->
                    input.copyTo(output)
                }
            }
        }
        TessBaseAPI().apply {
            val ok = init(tessDir.absolutePath, "eng")
            if (!ok) {
                recycle()
                return null
            }
            pageSegMode = TessBaseAPI.PageSegMode.PSM_AUTO
        }
    } catch (_: IOException) {
        null
    } catch (_: IllegalStateException) {
        null
    } catch (_: UnsatisfiedLinkError) {
        null
    } catch (_: NoClassDefFoundError) {
        null
    }

    private suspend fun runTesseractOcr(bitmap: Bitmap): Pair<String, List<OcrTokenBox>> {
        val valid = !bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0
        val ready = valid && ensureTesseract() != null
        return if (!ready) {
            "" to emptyList()
        } else {
            val firstPass = recognizeBitmap(bitmap)
            if (firstPass.first.isNotBlank() && firstPass.second.size >= 2) {
                firstPass
            } else {
                val boosted = ImageBitmapUtils.enhanceDotMatrixContrast(bitmap)
                if (boosted == null) {
                    firstPass
                } else {
                    try {
                        val secondPass = recognizeBitmap(boosted)
                        if (secondPass.first.length > firstPass.first.length) secondPass else firstPass
                    } finally {
                        if (!boosted.isRecycled) boosted.recycle()
                    }
                }
            }
        }
    }

    private fun recognizeBitmap(bitmap: Bitmap): Pair<String, List<OcrTokenBox>> {
        val width = bitmap.width.coerceAtLeast(1)
        val height = bitmap.height.coerceAtLeast(1)
        return try {
            synchronized(tessLock) {
                val api = tessApi ?: return@synchronized "" to emptyList()
                api.setImage(bitmap)
                val fullText = api.utF8Text.orEmpty().trim()
                val tokens = collectOcrTokens(api, width, height)
                fullText to tokens
            }
        } catch (_: IllegalStateException) {
            "" to emptyList()
        } catch (_: UnsatisfiedLinkError) {
            "" to emptyList()
        }
    }

    private fun collectOcrTokens(api: TessBaseAPI, width: Int, height: Int): List<OcrTokenBox> {
        val iterator = api.resultIterator ?: return emptyList()
        val tokens = mutableListOf<OcrTokenBox>()
        try {
            iterator.begin()
            var lineIdx = 0
            do {
                val word = iterator.getUTF8Text(TessBaseAPI.PageIteratorLevel.RIL_WORD).orEmpty().trim()
                val rect = iterator.getBoundingRect(TessBaseAPI.PageIteratorLevel.RIL_WORD)
                val conf = iterator.confidence(TessBaseAPI.PageIteratorLevel.RIL_WORD) / 100f
                if (word.isNotEmpty() && rect != null) {
                    tokens +=
                        OcrTokenBox(
                            text = word,
                            box =
                            NormalizedBoundingBox(
                                left = (rect.left.toFloat() / width).coerceIn(0f, 1f),
                                top = (rect.top.toFloat() / height).coerceIn(0f, 1f),
                                right = (rect.right.toFloat() / width).coerceIn(0f, 1f),
                                bottom = (rect.bottom.toFloat() / height).coerceIn(0f, 1f),
                            ),
                            lineIndex = lineIdx,
                            confidence = conf.coerceIn(0f, 1f),
                        )
                }
                if (iterator.isAtFinalElement(
                        TessBaseAPI.PageIteratorLevel.RIL_TEXTLINE,
                        TessBaseAPI.PageIteratorLevel.RIL_WORD,
                    )
                ) {
                    lineIdx++
                }
            } while (iterator.next(TessBaseAPI.PageIteratorLevel.RIL_WORD))
        } finally {
            runCatching { iterator.delete() }
        }
        return tokens
    }

    private fun decodeBarcodeZxing(bitmap: Bitmap): String? {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return null
        val w = bitmap.width
        val h = bitmap.height
        return synchronized(barcodeLock) {
            try {
                val needed = w * h
                if (needed > MAX_BARCODE_PIXELS) return@synchronized null
                if (barcodePixelBuffer.size != needed) {
                    barcodePixelBuffer = IntArray(needed)
                }
                bitmap.getPixels(barcodePixelBuffer, 0, w, 0, 0, w, h)
                val source = RGBLuminanceSource(w, h, barcodePixelBuffer)
                val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
                barcodeReader.decodeWithState(binaryBitmap).text
            } catch (_: NotFoundException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            } catch (_: IllegalStateException) {
                null
            } catch (_: OutOfMemoryError) {
                barcodePixelBuffer = IntArray(0)
                null
            } finally {
                barcodeReader.reset()
                if (barcodePixelBuffer.size > RETAINED_PIXEL_BUFFER_LIMIT) {
                    barcodePixelBuffer = IntArray(0)
                }
            }
        }
    }

    private companion object {
        const val MAX_BARCODE_PIXELS = 4_000_000
        const val RETAINED_PIXEL_BUFFER_LIMIT = 1_500_000
    }
}
