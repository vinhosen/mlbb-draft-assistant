package com.mlbb.draft.ui.overlay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ResizableOverlayController(
    title: String,
    opacity: Float,
    isMockMode: Boolean,
    onMoveDelta: (dx: Float, dy: Float) -> Unit,
    onMoveEnd: () -> Unit,
    onResizeDelta: (dw: Float, dh: Float) -> Unit,
    onCloseAndHide: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = LocalTacticalPalette.current

    Surface(
        modifier = modifier.alpha(opacity.coerceIn(0.3f, 1.0f)),
        color = palette.panel,
        shape = TacticalTokens.ShapeLarge,
        border = BorderStroke(1.5.dp, palette.border),
        shadowElevation = 10.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = TacticalTokens.MinTouchTarget)
                        .background(palette.panelElevated)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = { onMoveEnd() },
                                onDragCancel = { onMoveEnd() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onMoveDelta(dragAmount.x, dragAmount.y)
                                }
                            )
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = ":: $title",
                            color = palette.textHigh,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        )
                        if (isMockMode) {
                            Surface(
                                color = palette.crimson.copy(alpha = 0.2f),
                                shape = TacticalTokens.ShapeSmall,
                                border = BorderStroke(1.dp, palette.crimson)
                            ) {
                                Text(
                                    text = "MOCK",
                                    color = palette.crimson,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    TacticalActionButton(
                        label = "HIDE",
                        accent = palette.crimson,
                        onClick = onCloseAndHide
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    content()
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(28.dp)
                    .background(palette.electricBlue.copy(alpha = 0.35f), TacticalTokens.ShapeSmall)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onResizeDelta(dragAmount.x, dragAmount.y)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "◢",
                    color = palette.textHigh,
                    fontSize = 12.sp
                )
            }
        }
    }
}
