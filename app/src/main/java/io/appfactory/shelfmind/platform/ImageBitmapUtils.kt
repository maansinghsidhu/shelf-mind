package io.appfactory.shelfmind.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.YuvImage
import android.net.Uri
import androidx.camera.core.ImageProxy
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer

internal data class YuvPlaneData(val buffer: ByteBuffer, val rowStride: Int, val pixelStride: Int)

private data class ChromaTarget(val uvWidth: Int, val uvHeight: Int, val nv21: ByteArray, val offset: Int)

private const val MAX_DECODE_DIM = 1440
private const val MAX_URI_BYTES = 24 * 1024 * 1024
private const val PREVIEW_MAX_DIM = 640

object ImageBitmapUtils {
    suspend fun decodeUprightBitmapFromUri(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val encoded = readUriBytesBounded(context, uri)
            encoded?.let { decodeSampledUpright(it) }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: RuntimeException) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    fun createPreviewThumbnail(source: Bitmap, maxDim: Int = PREVIEW_MAX_DIM): Bitmap? {
        if (!source.hasValidDimensions() || maxDim <= 0) return null
        val largest = maxOf(source.width, source.height)
        val scale = if (largest > maxDim) maxDim.toFloat() / largest.toFloat() else 1f
        val targetW = (source.width * scale).toInt().coerceAtLeast(1)
        val targetH = (source.height * scale).toInt().coerceAtLeast(1)
        return try {
            if (targetW == source.width && targetH == source.height) {
                source.copy(source.config ?: Bitmap.Config.ARGB_8888, false)
            } else {
                Bitmap.createScaledBitmap(source, targetW, targetH, true)
            }
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    /**
     * Produces a high-contrast grayscale bitmap to sharpen faint dot-matrix or stamped expiry ink
     * on cartons, foil lids, and cans for offline OCR.
     */
    fun enhanceDotMatrixContrast(source: Bitmap): Bitmap? {
        if (!source.hasValidDimensions()) return null
        return try {
            val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val grayscale = ColorMatrix().apply { setSaturation(0f) }
            val contrast = 1.75f
            val shift = (-0.5f * contrast + 0.5f) * 255f
            val boost =
                ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, shift,
                        0f, contrast, 0f, 0f, shift,
                        0f, 0f, contrast, 0f, shift,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                )
            grayscale.postConcat(boost)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(grayscale)
            }
            canvas.drawBitmap(source, 0f, 0f, paint)
            out
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
        val hasSize = image.width > 0 && image.height > 0
        val rotation = image.imageInfo.rotationDegrees.toFloat()
        val raw =
            if (!hasSize) {
                null
            } else {
                when (image.format) {
                    ImageFormat.YUV_420_888 -> yuvToBitmap(image) ?: runCatching { image.toBitmap() }.getOrNull()
                    ImageFormat.JPEG -> decodeJpegPlane(image)
                    else -> runCatching { image.toBitmap() }.getOrNull()
                }
            }
        return raw?.let { if (rotation == 0f) it else rotateBitmap(it, rotation) }
    }

    internal fun convertYuv420PlanesToNv21(
        width: Int,
        height: Int,
        y: YuvPlaneData,
        u: YuvPlaneData,
        v: YuvPlaneData,
    ): ByteArray? {
        val validDims = width > 0 && height > 0
        val validRowStrides = y.rowStride > 0 && u.rowStride > 0 && v.rowStride > 0
        val validPixelStrides = y.pixelStride > 0 && u.pixelStride > 0 && v.pixelStride > 0
        if (!validDims || !validRowStrides || !validPixelStrides) return null
        val uvWidth = (width + 1) / 2
        val uvHeight = (height + 1) / 2
        val ySize = width * height
        val nv21 = ByteArray(ySize + uvWidth * uvHeight * 2)
        val copiedY = copyYPlane(y, width, height, nv21)
        val target = ChromaTarget(uvWidth = uvWidth, uvHeight = uvHeight, nv21 = nv21, offset = ySize)
        val copiedUv = copyChromaInterleavedNv21(target, u, v)
        return if (copiedY && copiedUv) nv21 else null
    }
}

private fun Bitmap.hasValidDimensions(): Boolean = !isRecycled && width > 0 && height > 0

private fun decodeSampledUpright(encoded: ByteArray): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(encoded, 0, encoded.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (bounds.outWidth / sampleSize > MAX_DECODE_DIM ||
        bounds.outHeight / sampleSize > MAX_DECODE_DIM
    ) {
        sampleSize *= 2
    }
    val decodeOpts =
        BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
    val rawBitmap = BitmapFactory.decodeByteArray(encoded, 0, encoded.size, decodeOpts)
    val rotationDegrees = readExifRotationDegrees(encoded)
    return rawBitmap?.let { if (rotationDegrees == 0) it else rotateBitmap(it, rotationDegrees.toFloat()) }
}

private fun decodeJpegPlane(image: ImageProxy): Bitmap? {
    if (image.planes.isEmpty()) return null
    val buffer = image.planes[0].buffer.duplicate().apply { rewind() }
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
}

private fun yuvToBitmap(image: ImageProxy): Bitmap? {
    val nv21 =
        if (image.planes.size < 3) {
            null
        } else {
            ImageBitmapUtils.convertYuv420PlanesToNv21(
                width = image.width,
                height = image.height,
                y = YuvPlaneData(image.planes[0].buffer, image.planes[0].rowStride, image.planes[0].pixelStride),
                u = YuvPlaneData(image.planes[1].buffer, image.planes[1].rowStride, image.planes[1].pixelStride),
                v = YuvPlaneData(image.planes[2].buffer, image.planes[2].rowStride, image.planes[2].pixelStride),
            )
        }
    val out = ByteArrayOutputStream()
    val compressed =
        nv21 != null &&
            YuvImage(nv21, ImageFormat.NV21, image.width, image.height, null)
                .compressToJpeg(Rect(0, 0, image.width, image.height), 90, out)
    return if (compressed) {
        val bytes = out.toByteArray()
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } else {
        null
    }
}

private fun copyYPlane(y: YuvPlaneData, width: Int, height: Int, nv21: ByteArray): Boolean {
    val buf = y.buffer.duplicate().apply { rewind() }
    val limit = buf.limit()
    var ok = true
    var row = 0
    while (row < height && ok) {
        val rowStart = row * y.rowStride
        val rowLastIdx = rowStart + (width - 1) * y.pixelStride
        if (!isRowInRange(rowStart, rowLastIdx, limit)) {
            ok = false
        } else {
            copyYRow(buf, y, row, width, nv21)
            row++
        }
    }
    return ok
}

private fun copyYRow(buf: ByteBuffer, y: YuvPlaneData, row: Int, width: Int, nv21: ByteArray) {
    val rowStart = row * y.rowStride
    val destRow = row * width
    if (y.pixelStride == 1) {
        buf.position(rowStart)
        buf.get(nv21, destRow, width)
    } else {
        for (col in 0 until width) {
            nv21[destRow + col] = buf.get(rowStart + col * y.pixelStride)
        }
    }
}

private fun copyChromaInterleavedNv21(target: ChromaTarget, u: YuvPlaneData, v: YuvPlaneData): Boolean {
    val uBuf = u.buffer.duplicate().apply { rewind() }
    val vBuf = v.buffer.duplicate().apply { rewind() }
    var outPos = target.offset
    var ok = true
    var row = 0
    while (row < target.uvHeight && ok) {
        val uRow = row * u.rowStride
        val vRow = row * v.rowStride
        val uMax = uRow + (target.uvWidth - 1) * u.pixelStride
        val vMax = vRow + (target.uvWidth - 1) * v.pixelStride
        if (!isRowInRange(uRow, uMax, uBuf.limit()) || !isRowInRange(vRow, vMax, vBuf.limit())) {
            ok = false
        } else {
            for (col in 0 until target.uvWidth) {
                target.nv21[outPos++] = vBuf.get(vRow + col * v.pixelStride)
                target.nv21[outPos++] = uBuf.get(uRow + col * u.pixelStride)
            }
            row++
        }
    }
    return ok
}

private fun isRowInRange(start: Int, end: Int, limit: Int): Boolean = start >= 0 && end < limit

private fun readUriBytesBounded(context: Context, uri: Uri): ByteArray? =
    context.contentResolver.openInputStream(uri)?.use { stream ->
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        var exceeded = false
        var read = stream.read(buf)
        while (read > 0 && !exceeded) {
            total += read
            if (total > MAX_URI_BYTES) {
                exceeded = true
            } else {
                out.write(buf, 0, read)
                read = stream.read(buf)
            }
        }
        if (exceeded) null else out.toByteArray()
    }

private fun readExifRotationDegrees(encodedBytes: ByteArray): Int = try {
    ByteArrayInputStream(encodedBytes).use { stream ->
        val exif = ExifInterface(stream)
        when (
            exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        ) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    }
} catch (_: IOException) {
    0
} catch (_: RuntimeException) {
    0
}

private fun rotateBitmap(source: Bitmap, degrees: Float): Bitmap {
    if (!source.hasValidDimensions()) return source
    val matrix = Matrix().apply { postRotate(degrees) }
    val rotated = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    if (rotated !== source) source.recycle()
    return rotated
}
