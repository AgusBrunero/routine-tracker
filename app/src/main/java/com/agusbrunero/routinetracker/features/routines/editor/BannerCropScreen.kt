package com.agusbrunero.routinetracker.features.routines.editor

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.agusbrunero.routinetracker.R
import com.agusbrunero.routinetracker.core.ui.Dimensions
import com.agusbrunero.routinetracker.ui.theme.OnBluePrimary
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BannerCropScreen(
    draft: BannerDraft,
    applying: Boolean,
    onCancel: () -> Unit,
    onApply: (BannerCrop) -> Unit,
    modifier: Modifier = Modifier
) {
    val saver = remember(draft) {
        listSaver<BannerCrop, Float>(
            save = { listOf(it.zoom, it.centerX, it.centerY) },
            restore = { draft.initialCrop.copy(zoom = it[0], centerX = it[1], centerY = it[2]) }
        )
    }
    var crop by rememberSaveable(draft, stateSaver = saver) { mutableStateOf(draft.initialCrop) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.crop_title)) },
                navigationIcon = {
                    IconButton(enabled = !applying, onClick = onCancel) {
                        Icon(Icons.Default.Close, stringResource(R.string.action_cancel))
                    }
                },
                actions = {
                    TextButton(enabled = !applying, onClick = { onApply(crop) }) {
                        Text(stringResource(R.string.crop_apply))
                    }
                }
            )
        }
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            val frame: @Composable (Modifier) -> Unit = { area ->
                CropFrame(draft.source, crop, !applying, { change -> crop = change(crop) }, area)
            }
            val controls: @Composable (Modifier) -> Unit = { area ->
                CropControls(crop.zoom, !applying, { crop = crop.transform(it) }, { crop = draft.initialCrop }, area)
            }
            if (maxWidth > maxHeight) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    frame(Modifier.weight(1.5f).fillMaxHeight())
                    controls(Modifier.weight(1f))
                }
            } else {
                val controlsHeight = maxHeight / 2
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    frame(Modifier.weight(1f).fillMaxWidth())
                    controls(Modifier.heightIn(max = controlsHeight).widthIn(max = Dimensions.bannerMaxWidth))
                }
            }
            if (applying) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun CropControls(
    zoom: Float,
    enabled: Boolean,
    onZoom: (Float) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier
) {
    val label = stringResource(R.string.crop_zoom)
    Column(modifier.verticalScroll(rememberScrollState()).padding(Dimensions.medium)) {
        Text(stringResource(R.string.crop_hint), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(Dimensions.small))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.crop_percent, (zoom * 100).roundToInt()),
                style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = onReset, enabled = enabled) { Text(stringResource(R.string.crop_reset)) }
        }
        Slider(value = zoom, onValueChange = onZoom, valueRange = 1f..BannerCrop.MAX_ZOOM,
            enabled = enabled, modifier = Modifier.semantics { contentDescription = label })
    }
}

@Composable
private fun CropFrame(
    image: ImageBitmap,
    crop: BannerCrop,
    enabled: Boolean,
    onChange: ((BannerCrop) -> BannerCrop) -> Unit,
    modifier: Modifier
) {
    val label = stringResource(R.string.crop_frame)
    val scrim = MaterialTheme.colorScheme.scrim
    val change by rememberUpdatedState(onChange)
    Canvas(
        modifier.background(scrim).semantics { contentDescription = label }
            .pointerInput(image, enabled) {
                if (!enabled) return@pointerInput
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val width = frameWidth(size.width.toFloat(), size.height.toFloat())
                    change { current ->
                        current.transform(
                            targetZoom = current.zoom * zoom,
                            panX = pan.x / width,
                            panY = pan.y / width,
                            pivotX = (centroid.x - size.width / 2f) / width,
                            pivotY = (centroid.y - size.height / 2f) / width
                        )
                    }
                }
            }
    ) {
        val width = frameWidth(size.width, size.height)
        val height = width / BannerCrop.ASPECT
        val left = center.x - width / 2
        val top = center.y - height / 2
        val scale = width / crop.width
        clipRect {
            withTransform({
                translate(center.x - crop.centerX * scale, center.y - crop.centerY * scale)
                scale(scale, scale, Offset.Zero)
            }) { drawImage(image) }
            val shade = scrim.copy(alpha = 0.68f)
            drawRect(shade, size = Size(size.width, top))
            drawRect(shade, Offset(0f, top + height), Size(size.width, top))
            drawRect(shade, Offset(0f, top), Size(left, height))
            drawRect(shade, Offset(left + width, top), Size(left, height))
            val line = Dimensions.thinBorder.toPx()
            val guide = OnBluePrimary.copy(alpha = 0.4f)
            for (i in 1..2) {
                val x = left + i * width / 3
                val y = top + i * height / 3
                drawLine(guide, Offset(x, top), Offset(x, top + height), line)
                drawLine(guide, Offset(left, y), Offset(left + width, y), line)
            }
            drawRect(OnBluePrimary, Offset(left, top), Size(width, height), style = Stroke(line))
        }
    }
}

private fun frameWidth(width: Float, height: Float) = minOf(width, height * BannerCrop.ASPECT) * 0.92f

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BannerCropPreview() {
    val context = LocalContext.current
    val draft = remember(context) {
        val drawable = requireNotNull(ContextCompat.getDrawable(context, R.drawable.banner_park_ride))
        BannerDraft(drawable.toBitmap().asImageBitmap())
    }
    RoutineTrackerTheme { BannerCropScreen(draft, false, {}, {}) }
}
