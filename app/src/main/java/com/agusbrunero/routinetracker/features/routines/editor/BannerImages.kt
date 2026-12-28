package com.agusbrunero.routinetracker.features.routines.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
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

class BannerImages @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val dispatcher: CoroutineDispatcher
) {
    suspend fun restore(jpeg: ByteArray): BannerPhoto? = withContext(dispatcher) {
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)?.let { BannerPhoto(it.asImageBitmap()) }
    }

    // Decode at a bounded size and re-encode only the visible area, without URI or EXIF metadata.
    suspend fun fromPicker(uri: Uri): BannerPhoto? = withContext(dispatcher) {
        try {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val size = info.size
                val scale = minOf(1f, MAX_EDGE.toFloat() / maxOf(size.width, size.height))
                val w = (size.width * scale).roundToInt().coerceAtLeast(1)
                val h = (size.height * scale).roundToInt().coerceAtLeast(1)
                decoder.setTargetSize(w, h)
                val width = minOf(w, h * ASPECT)
                val height = minOf(h, (width / ASPECT).coerceAtLeast(1))
                val x = (w - width) / 2
                val y = (h - height) / 2
                decoder.crop = Rect(x, y, x + width, y + height)
            }
            val output = ByteArrayOutputStream()
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)) return@withContext null
            BannerPhoto(bitmap.asImageBitmap(), output.toByteArray())
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    companion object {
        const val ASPECT = 3
        private const val MAX_EDGE = 1440
    }
}
