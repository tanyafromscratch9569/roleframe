package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val TAG = "MediaExportHelper"

object MediaExportHelper {

    fun createTempCameraUri(context: Context): Uri {
        val dir = File(context.cacheDir, "shared_portraits").apply { mkdirs() }
        val photoFile = File(dir, "camera_capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
    }

    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        displayName: String,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val safeName = displayName
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "portrait" }
            val fileName = "RoleFrame_${safeName}_${System.currentTimeMillis()}.jpg"

            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/RoleFrame"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }

            val uri = resolver.insert(collection, contentValues)
                ?: return@withContext Result.failure(IllegalStateException("Gallery storage unavailable."))

            resolver.openOutputStream(uri)?.use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, stream)) {
                    throw IllegalStateException("JPEG compression failed.")
                }
            } ?: return@withContext Result.failure(IllegalStateException("Could not open gallery stream."))

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
            }

            Result.success(uri)
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving bitmap to gallery", e)
            Result.failure(e)
        }
    }

    suspend fun shareBitmap(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        caption: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cacheFolder = File(context.cacheDir, "shared_portraits").apply { mkdirs() }
            val safeName = fileName
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "portrait" }
            val outFile = File(cacheFolder, "RoleFrame_${safeName}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 94, stream)
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )

            withContext(Dispatchers.Main) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, caption)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(shareIntent, "Share Portrait").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed sharing bitmap", e)
            Result.failure(e)
        }
    }

    /**
     * Composes up to 5 generated profession portraits into a magazine-grade 1080x1350
     * darkroom poster collage (top row: 2 featured squares, bottom row: 3 squares).
     */
    suspend fun buildFivePackCollage(
        context: Context,
        portraits: List<Pair<String, Bitmap>>,
    ): Bitmap = withContext(Dispatchers.Default) {
        val width = 1080
        val height = 1350
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        // Subtle vertical editorial darkroom backdrop
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                Color.parseColor("#161920"),
                Color.parseColor("#0D0F13"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val serifTypeface = try {
            ResourcesCompat.getFont(context, R.font.playfair_display) ?: Typeface.SERIF
        } catch (_: Exception) {
            Typeface.SERIF
        }
        val sansTypeface = try {
            ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        } catch (_: Exception) {
            Typeface.SANS_SERIF
        }

        val goldColor = Color.parseColor("#D9B36C")
        val ivoryColor = Color.parseColor("#F5F1EA")
        val mutedColor = Color.parseColor("#A7A29A")
        val hairlineColor = Color.parseColor("#2D323C")

        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            textSize = 22f
            letterSpacing = 0.22f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(sansTypeface, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ivoryColor
            textSize = 66f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(serifTypeface, Typeface.BOLD)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            strokeWidth = 2f
            alpha = 140
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ivoryColor
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(serifTypeface, Typeface.NORMAL)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 21f
            letterSpacing = 0.16f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
        }
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = hairlineColor
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }

        canvas.drawText("ROLEFRAME STUDIO", width / 2f, 92f, eyebrowPaint)
        canvas.drawText("Five Lives", width / 2f, 168f, titlePaint)
        canvas.drawLine(width / 2f - 70f, 198f, width / 2f + 70f, 198f, linePaint)

        val items = portraits.take(5)
        val topRow = items.take(2)
        val bottomRow = items.drop(2)

        val sidePadding = 54f
        val innerWidth = width - sidePadding * 2f

        // Top row: 2 large portraits
        val topGap = 28f
        val topSize = (innerWidth - topGap) / 2f
        val topY = 248f
        topRow.forEachIndexed { index, (label, bmp) ->
            val x = sidePadding + index * (topSize + topGap)
            drawRoundedPortrait(
                canvas = canvas,
                bitmap = bmp,
                rect = RectF(x, topY, x + topSize, topY + topSize),
                radius = 22f,
                framePaint = framePaint
            )
            canvas.drawText(label, x + topSize / 2f, topY + topSize + 44f, labelPaint)
        }

        // Bottom row: up to 3 portraits
        if (bottomRow.isNotEmpty()) {
            val botGap = 22f
            val count = bottomRow.size
            val botSize = if (count == 3) (innerWidth - botGap * 2f) / 3f else (innerWidth - botGap) / 2f
            val totalRowWidth = count * botSize + (count - 1) * botGap
            val startX = (width - totalRowWidth) / 2f
            val botY = topY + topSize + 92f
            bottomRow.forEachIndexed { index, (label, bmp) ->
                val x = startX + index * (botSize + botGap)
                drawRoundedPortrait(
                    canvas = canvas,
                    bitmap = bmp,
                    rect = RectF(x, botY, x + botSize, botY + botSize),
                    radius = 18f,
                    framePaint = framePaint
                )
                labelPaint.textSize = 23f
                canvas.drawText(label, x + botSize / 2f, botY + botSize + 40f, labelPaint)
            }
        }

        canvas.drawText("ONE PHOTO  •  FIVE PROFESSIONS", width / 2f, height - 64f, footerPaint)
        output
    }

    private fun drawRoundedPortrait(
        canvas: Canvas,
        bitmap: Bitmap,
        rect: RectF,
        radius: Float,
        framePaint: Paint,
    ) {
        val targetW = rect.width().toInt().coerceAtLeast(1)
        val targetH = rect.height().toInt().coerceAtLeast(1)
        val cropped = centerCropBitmap(bitmap, targetW, targetH)
        val shader = BitmapShader(cropped, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val matrix = android.graphics.Matrix().apply {
            setTranslate(rect.left, rect.top)
        }
        shader.setLocalMatrix(matrix)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
        canvas.drawRoundRect(rect, radius, radius, paint)
        canvas.drawRoundRect(rect, radius, radius, framePaint)
        if (cropped != bitmap) {
            cropped.recycle()
        }
    }

    private fun centerCropBitmap(source: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val srcRatio = source.width.toFloat() / source.height.toFloat()
        val dstRatio = targetW.toFloat() / targetH.toFloat()
        val cropW: Int
        val cropH: Int
        val startX: Int
        val startY: Int
        if (srcRatio > dstRatio) {
            cropH = source.height
            cropW = (cropH * dstRatio).toInt()
            startX = (source.width - cropW) / 2
            startY = 0
        } else {
            cropW = source.width
            cropH = (cropW / dstRatio).toInt()
            startX = 0
            startY = ((source.height - cropH) * 0.25f).toInt().coerceAtLeast(0)
        }
        val intermediate = Bitmap.createBitmap(source, startX, startY, cropW, cropH)
        val scaled = Bitmap.createScaledBitmap(intermediate, targetW, targetH, true)
        if (intermediate != source && intermediate != scaled) {
            intermediate.recycle()
        }
        return scaled
    }
}
