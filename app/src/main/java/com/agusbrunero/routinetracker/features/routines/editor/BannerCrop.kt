package com.agusbrunero.routinetracker.features.routines.editor

import kotlin.math.roundToInt

/** Source pixel coordinates keep the selection stable across resizing and rotation. */
data class BannerCrop(
    val sourceWidth: Int,
    val sourceHeight: Int,
    val zoom: Float = 1f,
    val centerX: Float = sourceWidth / 2f,
    val centerY: Float = sourceHeight / 2f
) {
    private val baseWidth = minOf(sourceWidth, sourceHeight * ASPECT).toFloat()
    val width get() = baseWidth / zoom
    val height get() = width / ASPECT

    // All gesture distances are fractions of the frame width, including vertical ones.
    // Keep the source point under the fingers stationary when pinching off-center.
    fun transform(
        targetZoom: Float,
        panX: Float = 0f,
        panY: Float = 0f,
        pivotX: Float = 0f,
        pivotY: Float = 0f
    ): BannerCrop {
        val nextZoom = targetZoom.coerceIn(1f, MAX_ZOOM)
        val nextWidth = baseWidth / nextZoom
        val halfWidth = nextWidth / 2f
        val halfHeight = halfWidth / ASPECT
        return copy(
            zoom = nextZoom,
            centerX = (centerX + pivotX * (width - nextWidth) - panX * nextWidth)
                .coerceIn(halfWidth, sourceWidth - halfWidth),
            centerY = (centerY + pivotY * (width - nextWidth) - panY * nextWidth)
                .coerceIn(halfHeight, sourceHeight - halfHeight)
        )
    }

    val pixelWidth get() = width.roundToInt().coerceAtLeast(1)
    val pixelHeight get() = height.roundToInt().coerceAtLeast(1)
    val left get() = (centerX - width / 2f).roundToInt().coerceIn(0, sourceWidth - pixelWidth)
    val top get() = (centerY - height / 2f).roundToInt().coerceIn(0, sourceHeight - pixelHeight)

    companion object {
        const val ASPECT = 3
        const val MAX_ZOOM = 5f
    }
}
