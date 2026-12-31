package com.agusbrunero.routinetracker.features.routines.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.agusbrunero.routinetracker.core.util.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.inject.Inject
import kotlin.math.roundToInt

class BannerPhoto(val preview: ImageBitmap, internal val newJpeg: ByteArray? = null)

class BannerDraft(val source: ImageBitmap) {
    val initialCrop = BannerCrop(source.width, source.height)
}

class BannerImages @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val dispatcher: CoroutineDispatcher
) {
    suspend fun restore(jpeg: ByteArray): BannerPhoto? = withContext(dispatcher) {
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)?.let { BannerPhoto(it.asImageBitmap()) }
    }

    // Keep the whole photo available for panning, bounded even for large camera images.
    suspend fun fromPicker(uri: Uri): BannerDraft? = withContext(dispatcher) {
        try {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val size = info.size
                val scale = minOf(1f, MAX_EDGE.toFloat() / maxOf(size.width, size.height))
                val w = (size.width * scale).roundToInt().coerceAtLeast(1)
                val h = (size.height * scale).roundToInt().coerceAtLeast(1)
                decoder.setTargetSize(w, h)
            }
            BannerDraft(bitmap.asImageBitmap())
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    // Only the selected region is encoded. Never persist the source, its URI or EXIF data.
    suspend fun render(draft: BannerDraft, crop: BannerCrop): BannerPhoto? = withContext(dispatcher) {
        val width = minOf(MAX_OUTPUT_WIDTH, crop.pixelWidth)
        val height = (width.toFloat() / BannerCrop.ASPECT).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.setHasAlpha(false)
        val source = Rect(crop.left, crop.top, crop.left + crop.pixelWidth, crop.top + crop.pixelHeight)
        Canvas(bitmap).drawBitmap(
            draft.source.asAndroidBitmap(), source, Rect(0, 0, width, height), Paint(Paint.FILTER_BITMAP_FLAG)
        )
        val output = ByteArrayOutputStream()
        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)) return@withContext null
        BannerPhoto(bitmap.asImageBitmap(), output.toByteArray())
    }

    private companion object {
        const val MAX_EDGE = 2160
        const val MAX_OUTPUT_WIDTH = 1440
    }
}
