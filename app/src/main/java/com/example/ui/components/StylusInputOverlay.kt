package com.example.ui.components

import android.content.Context
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.RequestDisallowInterceptTouchEvent
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Raw MotionEvent hover/generic-motion view guaranteeing full access to Wacom EMR Hover
 * (ACTION_HOVER_ENTER/MOVE/EXIT), AXIS_DISTANCE, AXIS_TILT, AXIS_ORIENTATION,
 * and stylus side button generic events on API 24-36.
 * Touch events are handled directly in Compose via pointerInteropFilter so finger, hand,
 * and multi-touch gestures work reliably inside scrollable containers and never get dropped.
 */
private class RawStylusHoverView(
    context: Context,
    var onHoverOrButtonCallback: (MotionEvent) -> Unit
) : View(context) {

    init {
        isFocusable = false
        isFocusableInTouchMode = false
        isClickable = false
        setWillNotDraw(true)
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        // Leave touch handling to the parent Compose pointerInteropFilter so all
        // finger/hand/stylus touches are captured consistently without double-firing.
        return false
    }

    override fun onHoverEvent(event: MotionEvent): Boolean {
        onHoverOrButtonCallback(event)
        return true
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        val masked = event.actionMasked
        if (masked == MotionEvent.ACTION_HOVER_ENTER ||
            masked == MotionEvent.ACTION_HOVER_MOVE ||
            masked == MotionEvent.ACTION_HOVER_EXIT ||
            masked == MotionEvent.ACTION_BUTTON_PRESS ||
            masked == MotionEvent.ACTION_BUTTON_RELEASE
        ) {
            onHoverOrButtonCallback(event)
            return true
        }
        return super.onGenericMotionEvent(event)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun RawStylusCaptureOverlay(
    modifier: Modifier = Modifier,
    onMotionEvent: (MotionEvent) -> Unit
) {
    val currentCallback by rememberUpdatedState(onMotionEvent)
    val disallowIntercept = remember { RequestDisallowInterceptTouchEvent() }

    Box(
        modifier = modifier.pointerInteropFilter(
            requestDisallowInterceptTouchEvent = disallowIntercept
        ) { event ->
            val masked = event.actionMasked
            val isHover = masked == MotionEvent.ACTION_HOVER_ENTER ||
                masked == MotionEvent.ACTION_HOVER_MOVE ||
                masked == MotionEvent.ACTION_HOVER_EXIT
            if (isHover) {
                return@pointerInteropFilter false
            }
            when (masked) {
                MotionEvent.ACTION_DOWN,
                MotionEvent.ACTION_POINTER_DOWN -> disallowIntercept(true)
                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> disallowIntercept(false)
            }
            currentCallback(event)
            true
        }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                RawStylusHoverView(ctx) { ev -> currentCallback(ev) }
            },
            update = { view ->
                view.onHoverOrButtonCallback = { ev -> currentCallback(ev) }
            }
        )
    }
}
