package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import com.example.model.Profession
import com.example.model.ProfessionCatalog
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.math.max

private const val TAG = "PortraitRepository"
private const val IMAGE_MODEL_NAME = "gemini-nano-banana-2.1"
private const val MAX_INPUT_DIMENSION_PX = 1024
private const val IMAGE_GEN_TIMEOUT_MS = 65_000L

class PortraitRepository {

    // Lazily instantiated so Firebase.ai is only evaluated after App Check is initialized.
    private val imageModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL_NAME,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    suspend fun decodeAndNormalizeBitmap(context: Context, uri: Uri): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                // First pass: measure bounds without allocating pixels.
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                } ?: return@withContext null

                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    return@withContext null
                }

                var sampleSize = 1
                while (
                    bounds.outWidth / sampleSize > MAX_INPUT_DIMENSION_PX * 2 ||
                    bounds.outHeight / sampleSize > MAX_INPUT_DIMENSION_PX * 2
                ) {
                    sampleSize *= 2
                }

                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                } ?: return@withContext null

                // Apply EXIF rotation so selfies from camera/gallery are upright for Gemini.
                val rotationDegrees = context.contentResolver.openInputStream(uri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    when (
                        exif.getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    ) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f

                val maxSide = max(rawBitmap.width, rawBitmap.height)
                val scale = if (maxSide > MAX_INPUT_DIMENSION_PX) {
                    MAX_INPUT_DIMENSION_PX.toFloat() / maxSide.toFloat()
                } else {
                    1f
                }

                if (rotationDegrees == 0f && scale == 1f) {
                    return@withContext rawBitmap
                }

                val matrix = Matrix().apply {
                    if (scale != 1f) postScale(scale, scale)
                    if (rotationDegrees != 0f) postRotate(rotationDegrees)
                }

                val transformed = Bitmap.createBitmap(
                    rawBitmap,
                    0,
                    0,
                    rawBitmap.width,
                    rawBitmap.height,
                    matrix,
                    true
                )
                if (transformed != rawBitmap) {
                    rawBitmap.recycle()
                }
                transformed
            } catch (e: Exception) {
                Log.e(TAG, "Failed to decode source image", e)
                null
            }
        }

    suspend fun transformToProfession(
        sourceBitmap: Bitmap,
        profession: Profession,
    ): Result<Bitmap> = try {
        val promptText = ProfessionCatalog.buildRealisticPrompt(profession)
        val bitmap = withTimeout(IMAGE_GEN_TIMEOUT_MS) {
            val response = imageModel.generateContent(
                content {
                    image(sourceBitmap)
                    text(promptText)
                }
            )
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
        }

        if (bitmap != null) {
            Result.success(bitmap)
        } else {
            Result.failure(IllegalStateException("No portrait image returned for ${profession.title}."))
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Timed out generating ${profession.title}", e)
        Result.failure(IllegalStateException("Timed out creating ${profession.title}. Tap Retry."))
    } catch (e: QuotaExceededException) {
        Log.e(TAG, "Quota exceeded generating ${profession.title}", e)
        Result.failure(IllegalStateException("Rate limit reached. Wait a moment and tap Retry."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Generation failed for ${profession.title}", e)
        Result.failure(
            IllegalStateException(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not generate ${profession.title}."
            )
        )
    }
}
