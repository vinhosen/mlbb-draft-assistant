package com.mlbb.draft.ui.overlay

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mlbb.draft.data.ScanState

@Composable
fun FloatingBubble(
    scanState: ScanState,
    picksCount: Int,
    opacity: Float,
    onTapOpenCompact: () -> Unit,
    onLongPressSettings: () -> Unit,
    onDragDelta: (dx: Float, dy: Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTacticalPalette.current
    val pulseTransition = rememberInfiniteTransition(label = "bubble_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val ringColor = when (scanState) {
        ScanState.Idle -> palette.idleSlate
        ScanState.Scanning -> palette.electricBlueBright
        ScanState.Detected -> palette.synergyGreen
        ScanState.Review -> palette.warningAmber
        ScanState.Failed -> palette.crimson
        ScanState.Paused -> palette.textMuted
    }

    val ringAlpha = if (scanState == ScanState.Scanning || scanState == ScanState.Review) {
        pulseAlpha
    } else {
        1.0f
    }

    Surface(
        modifier = modifier
            .size(56.dp)
            .alpha(opacity.coerceIn(0.3f, 1.0f))
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onTapOpenCompact() },
                    onLongPress = { onLongPressSettings() }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount.x, dragAmount.y)
                    }
                )
            },
        shape = CircleShape,
        color = palette.panel,
        border = BorderStroke(2.5.dp, ringColor.copy(alpha = ringAlpha)),
        shadowElevation = 6.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (scanState == ScanState.Paused) "II" else "ML",
                    color = palette.textHigh,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "$picksCount/10",
                    color = ringColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(9.dp)
                    .background(ringColor, CircleShape)
            )
        }
    }
}
