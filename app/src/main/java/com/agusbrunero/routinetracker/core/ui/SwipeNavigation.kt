package com.agusbrunero.routinetracker.core.ui

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity

/** Horizontal drags navigate once on release; vertical scrolling and taps retain their gestures. */
@Composable
fun Modifier.navigateOnHorizontalSwipe(onNext: () -> Unit, onPrevious: () -> Unit): Modifier {
    val next by rememberUpdatedState(onNext)
    val previous by rememberUpdatedState(onPrevious)
    val threshold = with(LocalDensity.current) { Dimensions.navigationSwipeThreshold.toPx() }
    return pointerInput(threshold) {
        var distance = 0f
        detectHorizontalDragGestures(
            onDragStart = { distance = 0f },
            onHorizontalDrag = { change, amount ->
                change.consume()
                distance += amount
            },
            onDragCancel = { distance = 0f },
            onDragEnd = {
                when {
                    distance <= -threshold -> next()
                    distance >= threshold -> previous()
                }
                distance = 0f
            }
        )
    }
}
