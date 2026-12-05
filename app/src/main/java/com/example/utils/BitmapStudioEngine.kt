package com.example.utils

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.DrawableRes
import androidx.core.content.FileProvider
import com.example.data.ColorFilterPreset
import com.example.data.CropAspectPreset
import com.example.data.ExportFormat
import com.example.data.ManualAdjustments
import com.example.data.ShareTarget
import com.example.data.StickerOverlayItem
import com.example.data.StickerType
import com.example.data.StudioFrameStyle
import com.example.data.TextOverlayItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object BitmapStudioEngine {

    suspend fun decodeUriSafely(
        context: Context,
        uri: Uri,
        ecoMemoryMode: Boolean
    ): Bitmap? = withContext(Dispatchers.IO) {
        val maxDim = if (ecoMemoryMode) 1080 else 1920
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@withContext null

        val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDim)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = if (ecoMemoryMode) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
        }
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null

        val argb = if (raw.config != Bitmap.Config.ARGB_8888) {
            raw.copy(Bitmap.Config.ARGB_8888, false).also { raw.recycle() }
        } else {
            raw
        }

        val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val rotated = applyExifOrientation(argb, orientation)
        downscaleIfNeeded(rotated, maxDim)
    }

    suspend fun decodeDrawableSafely(
        context: Context,
        @DrawableRes resId: Int,
        ecoMemoryMode: Boolean
    ): Bitmap? = withContext(Dispatchers.IO) {
        val maxDim = if (ecoMemoryMode) 1080 else 1600
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, boundsOpts)
        val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDim)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bmp = BitmapFactory.decodeResource(context.resources, resId, decodeOpts) ?: return@withContext null
        downscaleIfNeeded(bmp, maxDim)
    }

    fun createCameraCaptureUri(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return uri to file
    }

    suspend fun applyManualAdjustments(
        source: Bitmap,
        adjustments: ManualAdjustments,
        forPreview: Boolean
    ): Bitmap = withContext(Dispatchers.Default) {
        if (adjustments.isDefault) {
            return@withContext if (forPreview) downscaleIfNeeded(source, 960) else source
        }

        var working = if (forPreview) downscaleIfNeeded(source, 960) else source

        // 1. Rotation and flip
        if (adjustments.rotationDegrees != 0 || adjustments.flipHorizontal) {
            val matrix = Matrix().apply {
                if (adjustments.flipHorizontal) postScale(-1f, 1f)
                if (adjustments.rotationDegrees != 0) postRotate(adjustments.rotationDegrees.toFloat())
            }
            val transformed = Bitmap.createBitmap(working, 0, 0, working.width, working.height, matrix, true)
            if (working !== source && working !== transformed) working.recycle()
            working = transformed
        }

        // 2. Crop aspect ratio
        adjustments.cropPreset.ratio?.let { targetRatio ->
            val currentRatio = working.width.toFloat() / working.height.toFloat()
            val (cropW, cropH) = if (currentRatio > targetRatio) {
                (working.height * targetRatio).roundToInt() to working.height
            } else {
                working.width to (working.width / targetRatio).roundToInt()
            }
            val startX = ((working.width - cropW) / 2).coerceAtLeast(0)
            val startY = ((working.height - cropH) / 2).coerceAtLeast(0)
            val cropped = Bitmap.createBitmap(
                working,
                startX,
                startY,
                cropW.coerceAtLeast(1),
                cropH.coerceAtLeast(1)
            )
            if (working !== source && working !== cropped) working.recycle()
            working = cropped
        }

        // 3. ColorMatrix (Brightness, Contrast, Saturation, ColorFilterPreset)
        val cm = buildColorMatrix(adjustments)
        val colorAdjusted = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.ARGB_8888)
        Canvas(colorAdjusted).drawBitmap(
            working,
            0f,
            0f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = ColorMatrixColorFilter(cm) }
        )
        if (working !== source) working.recycle()
        working = colorAdjusted

        // 4. Sharpen convolution (only when sharpness > 0.02f)
        if (adjustments.sharpness > 0.02f) {
            val sharpened = applySharpen(working, adjustments.sharpness)
            working.recycle()
            working = sharpened
        }

        working
    }

    suspend fun renderFinalExportBitmap(
        source: Bitmap,
        adjustments: ManualAdjustments,
        frameStyle: StudioFrameStyle,
        textOverlays: List<TextOverlayItem>,
        stickerOverlays: List<StickerOverlayItem>
    ): Bitmap = withContext(Dispatchers.Default) {
        val base = applyManualAdjustments(source, adjustments, forPreview = false)
        val paddingPx = when (frameStyle) {
            StudioFrameStyle.NONE -> 0
            StudioFrameStyle.POLAROID -> (min(base.width, base.height) * 0.06f).roundToInt()
            StudioFrameStyle.FILM_STRIP -> (min(base.width, base.height) * 0.055f).roundToInt()
            else -> (min(base.width, base.height) * 0.035f).roundToInt()
        }
        val bottomExtra = if (frameStyle == StudioFrameStyle.POLAROID) (paddingPx * 2.1f).roundToInt() else paddingPx

        val outW = base.width + paddingPx * 2
        val outH = base.height + paddingPx + bottomExtra
        val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        // Frame background
        when (frameStyle) {
            StudioFrameStyle.NONE -> Unit
            StudioFrameStyle.OBSIDIAN -> canvas.drawColor(0xFF0D1018.toInt())
            StudioFrameStyle.POLAROID -> canvas.drawColor(0xFFF6F5F0.toInt())
            StudioFrameStyle.NEON_CYAN -> canvas.drawColor(0xFF071A24.toInt())
            StudioFrameStyle.GOLD_EDITORIAL -> canvas.drawColor(0xFF1A140A.toInt())
            StudioFrameStyle.FILM_STRIP -> canvas.drawColor(0xFF0A0A0C.toInt())
        }

        val imageLeft = paddingPx.toFloat()
        val imageTop = paddingPx.toFloat()
        canvas.drawBitmap(base, imageLeft, imageTop, Paint(Paint.ANTI_ALIAS_FLAG))

        // Frame border accents
        if (frameStyle == StudioFrameStyle.NEON_CYAN || frameStyle == StudioFrameStyle.GOLD_EDITORIAL) {
            val accentColor = if (frameStyle == StudioFrameStyle.NEON_CYAN) 0xFF22D3EE.toInt() else 0xFFF59E0B.toInt()
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (paddingPx * 0.25f).coerceAtLeast(4f)
                color = accentColor
            }
            canvas.drawRect(
                imageLeft,
                imageTop,
                imageLeft + base.width,
                imageTop + base.height,
                strokePaint
            )
        } else if (frameStyle == StudioFrameStyle.FILM_STRIP) {
            val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF23262F.toInt() }
            val holeW = paddingPx * 0.45f
            val holeH = paddingPx * 0.65f
            var x = paddingPx * 0.5f
            while (x < outW - paddingPx * 0.5f) {
                canvas.drawRoundRect(
                    RectF(x, paddingPx * 0.18f, x + holeW, paddingPx * 0.18f + holeH),
                    4f,
                    4f,
                    holePaint
                )
                canvas.drawRoundRect(
                    RectF(x, outH - paddingPx * 0.83f, x + holeW, outH - paddingPx * 0.18f),
                    4f,
                    4f,
                    holePaint
                )
                x += holeW * 1.9f
            }
        }

        // Render stickers onto image area
        val scaleBase = min(base.width, base.height) / 1000f
        stickerOverlays.forEach { sticker ->
            val cx = imageLeft + sticker.normX.coerceIn(0.05f, 0.95f) * base.width
            val cy = imageTop + sticker.normY.coerceIn(0.05f, 0.95f) * base.height
            drawStickerOnCanvas(canvas, sticker, cx, cy, 46f * scaleBase * sticker.scale)
        }

        // Render text overlays onto image area
        textOverlays.forEach { item ->
            val cx = imageLeft + item.normX.coerceIn(0.08f, 0.92f) * base.width
            val cy = imageTop + item.normY.coerceIn(0.08f, 0.92f) * base.height
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = item.colorArgb.toInt()
                textSize = item.sizeSp * 2.2f * scaleBase.coerceAtLeast(0.75f)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                setShadowLayer(8f * scaleBase, 0f, 3f * scaleBase, 0xBB000000.toInt())
            }
            canvas.drawText(item.text, cx, cy, textPaint)
        }

        if (base !== source) base.recycle()
        result
    }

    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        format: ExportFormat
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "AI_Photo_Studio_${System.currentTimeMillis()}.${format.extension}"
            val compressFormat = if (format == ExportFormat.PNG) {
                Bitmap.CompressFormat.PNG
            } else {
                Bitmap.CompressFormat.JPEG
            }
            val quality = if (format == ExportFormat.PNG) 100 else 95

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/AI Photo Studio")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create MediaStore image entry.")

            resolver.openOutputStream(uri)?.use { out ->
                if (!bitmap.compress(compressFormat, quality, out)) {
                    throw IllegalStateException("Failed to encode image bitmap.")
                }
            } ?: throw IllegalStateException("Unable to open output stream for image.")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            "Saved $fileName to Pictures/AI Photo Studio"
        }
    }

    suspend fun prepareShareIntent(
        context: Context,
        bitmap: Bitmap,
        format: ExportFormat,
        target: ShareTarget
    ): Result<Pair<Intent, String?>> = withContext(Dispatchers.IO) {
        runCatching {
            val shareDir = File(context.cacheDir, "shared_exports").apply { mkdirs() }
            val file = File(shareDir, "studio_share_${System.currentTimeMillis()}.${format.extension}")
            val compressFormat = if (format == ExportFormat.PNG) {
                Bitmap.CompressFormat.PNG
            } else {
                Bitmap.CompressFormat.JPEG
            }
            FileOutputStream(file).use { out ->
                bitmap.compress(compressFormat, 95, out)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

            val baseIntent = Intent(Intent.ACTION_SEND).apply {
                type = format.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val targetPkg = target.packageName
            if (targetPkg != null) {
                val targeted = Intent(baseIntent).apply { setPackage(targetPkg) }
                if (targeted.resolveActivity(context.packageManager) != null) {
                    return@runCatching targeted to null
                } else {
                    val chooser = Intent.createChooser(baseIntent, "Share via ${target.label}")
                    return@runCatching chooser to "${target.label} is not installed. Opened system share sheet instead."
                }
            }

            Intent.createChooser(baseIntent, "Share Photo") to null
        }
    }

    private fun drawStickerOnCanvas(
        canvas: Canvas,
        sticker: StickerOverlayItem,
        cx: Float,
        cy: Float,
        radius: Float
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xAA0B0E17.toInt()
        }
        val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sticker.colorArgb.toInt()
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sticker.colorArgb.toInt()
            style = Paint.Style.STROKE
            strokeWidth = (radius * 0.1f).coerceAtLeast(2f)
        }

        canvas.drawCircle(cx, cy, radius * 1.15f, bgPaint)
        canvas.drawCircle(cx, cy, radius * 1.15f, borderPaint)

        when (sticker.type) {
            StickerType.SPARKLE -> {
                val path = Path().apply {
                    moveTo(cx, cy - radius * 0.85f)
                    quadTo(cx, cy, cx + radius * 0.85f, cy)
                    quadTo(cx, cy, cx, cy + radius * 0.85f)
                    quadTo(cx, cy, cx - radius * 0.85f, cy)
                    quadTo(cx, cy, cx, cy - radius * 0.85f)
                    close()
                }
                canvas.drawPath(path, fgPaint)
            }
            StickerType.STAR -> {
                val path = Path()
                for (i in 0 until 10) {
                    val angle = Math.toRadians((i * 36 - 90).toDouble())
                    val r = if (i % 2 == 0) radius * 0.8f else radius * 0.36f
                    val px = cx + (r * cos(angle)).toFloat()
                    val py = cy + (r * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                canvas.drawPath(path, fgPaint)
            }
            StickerType.HEART -> {
                val path = Path().apply {
                    moveTo(cx, cy + radius * 0.65f)
                    cubicTo(
                        cx - radius * 1.1f, cy + radius * 0.05f,
                        cx - radius * 0.65f, cy - radius * 0.85f,
                        cx, cy - radius * 0.25f
                    )
                    cubicTo(
                        cx + radius * 0.65f, cy - radius * 0.85f,
                        cx + radius * 1.1f, cy + radius * 0.05f,
                        cx, cy + radius * 0.65f
                    )
                    close()
                }
                canvas.drawPath(path, fgPaint)
            }
            StickerType.CROWN -> {
                val path = Path().apply {
                    moveTo(cx - radius * 0.7f, cy + radius * 0.45f)
                    lineTo(cx - radius * 0.75f, cy - radius * 0.3f)
                    lineTo(cx - radius * 0.3f, cy + radius * 0.05f)
                    lineTo(cx, cy - radius * 0.55f)
                    lineTo(cx + radius * 0.3f, cy + radius * 0.05f)
                    lineTo(cx + radius * 0.75f, cy - radius * 0.3f)
                    lineTo(cx + radius * 0.7f, cy + radius * 0.45f)
                    close()
                }
                canvas.drawPath(path, fgPaint)
            }
            StickerType.LENS, StickerType.VERIFIED -> {
                val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = sticker.colorArgb.toInt()
                    textSize = radius * 0.52f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                val text = if (sticker.type == StickerType.LENS) "35MM" else "AI★"
                canvas.drawText(text, cx, cy + radius * 0.18f, labelPaint)
            }
        }
    }

    private fun buildColorMatrix(adj: ManualAdjustments): ColorMatrix {
        val matrix = ColorMatrix()

        // Preset filter first
        when (adj.filterPreset) {
            ColorFilterPreset.NONE -> Unit
            ColorFilterPreset.VIVID -> {
                val sat = ColorMatrix().apply { setSaturation(1.38f) }
                matrix.postConcat(sat)
            }
            ColorFilterPreset.NOIR -> {
                val bw = ColorMatrix().apply { setSaturation(0f) }
                val contrast = ColorMatrix(
                    floatArrayOf(
                        1.25f, 0f, 0f, 0f, -25f,
                        0f, 1.25f, 0f, 0f, -25f,
                        0f, 0f, 1.25f, 0f, -25f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                matrix.postConcat(bw)
                matrix.postConcat(contrast)
            }
            ColorFilterPreset.WARM -> {
                matrix.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.12f, 0f, 0f, 0f, 10f,
                            0f, 1.03f, 0f, 0f, 4f,
                            0f, 0f, 0.88f, 0f, -6f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            ColorFilterPreset.COOL -> {
                matrix.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            0.90f, 0f, 0f, 0f, -4f,
                            0f, 1.02f, 0f, 0f, 4f,
                            0f, 0f, 1.16f, 0f, 10f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            ColorFilterPreset.VINTAGE -> {
                val sat = ColorMatrix().apply { setSaturation(0.65f) }
                val sepiaTone = ColorMatrix(
                    floatArrayOf(
                        1.08f, 0.12f, 0f, 0f, 12f,
                        0f, 0.98f, 0.05f, 0f, 6f,
                        0f, 0.04f, 0.78f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                matrix.postConcat(sat)
                matrix.postConcat(sepiaTone)
            }
            ColorFilterPreset.FADE -> {
                matrix.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            0.88f, 0f, 0f, 0f, 22f,
                            0f, 0.88f, 0f, 0f, 22f,
                            0f, 0f, 0.92f, 0f, 26f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
        }

        // User Saturation
        if (adj.saturation != 1f) {
            matrix.postConcat(ColorMatrix().apply { setSaturation(adj.saturation) })
        }

        // User Contrast + Brightness
        val c = adj.contrast
        val b = adj.brightness
        val t = (1f - c) * 128f + b
        if (c != 1f || b != 0f) {
            matrix.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        return matrix
    }

    private fun applySharpen(src: Bitmap, amount: Float): Bitmap {
        val w = src.width
        val h = src.height
        if (w < 3 || h < 3) return src.copy(Bitmap.Config.ARGB_8888, false)
        val pixels = IntArray(w * h)
        val out = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val strength = (amount * 1.4f).coerceIn(0f, 1.5f)
        val centerWeight = 1f + 4f * strength
        val edgeWeight = -strength

        System.arraycopy(pixels, 0, out, 0, pixels.size)
        for (y in 1 until h - 1) {
            val rowOffset = y * w
            for (x in 1 until w - 1) {
                val idx = rowOffset + x
                val c = pixels[idx]
                val top = pixels[idx - w]
                val bot = pixels[idx + w]
                val left = pixels[idx - 1]
                val right = pixels[idx + 1]

                val a = (c ushr 24) and 0xFF
                val r = (((c ushr 16) and 0xFF) * centerWeight +
                    (((top ushr 16) and 0xFF) + ((bot ushr 16) and 0xFF) +
                        ((left ushr 16) and 0xFF) + ((right ushr 16) and 0xFF)) * edgeWeight)
                    .toInt().coerceIn(0, 255)
                val g = (((c ushr 8) and 0xFF) * centerWeight +
                    (((top ushr 8) and 0xFF) + ((bot ushr 8) and 0xFF) +
                        ((left ushr 8) and 0xFF) + ((right ushr 8) and 0xFF)) * edgeWeight)
                    .toInt().coerceIn(0, 255)
                val bl = ((c and 0xFF) * centerWeight +
                    ((top and 0xFF) + (bot and 0xFF) + (left and 0xFF) + (right and 0xFF)) * edgeWeight)
                    .toInt().coerceIn(0, 255)

                out[idx] = (a shl 24) or (r shl 16) or (g shl 8) or bl
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        while ((width / inSampleSize) > maxDim * 1.5f || (height / inSampleSize) > maxDim * 1.5f) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun downscaleIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val scale = min(maxDim.toFloat() / w, maxDim.toFloat() / h)
        val nw = (w * scale).roundToInt().coerceAtLeast(1)
        val nh = (h * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, nw, nh, true).also {
            if (it !== bitmap) bitmap.recycle()
        }
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
            if (it !== bitmap) bitmap.recycle()
        }
    }
}
