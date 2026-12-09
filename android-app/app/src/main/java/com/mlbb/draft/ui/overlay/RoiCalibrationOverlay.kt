package com.mlbb.draft.ui.overlay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mlbb.draft.capture.CalibrationRoiDefaults
import com.mlbb.draft.capture.RoiBox
import com.mlbb.draft.data.TeamSide
import kotlin.math.roundToInt

@Composable
fun RoiCalibrationOverlay(
    initialBoxes: List<RoiBox>,
    onSave: (List<RoiBox>) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTacticalPalette.current
    var boxes by remember { mutableStateOf(initialBoxes) }
    var selectedKey by remember { mutableStateOf(initialBoxes.firstOrNull()?.key) }
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
    ) {
        val totalWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val totalHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        boxes.forEach { box ->
            val selected = box.key == selectedKey
            val color = when (box.team) {
                TeamSide.Ally -> palette.electricBlueBright
                TeamSide.Enemy -> palette.crimson
                TeamSide.Ban -> palette.warningAmber
            }
            val xPx = (box.left * totalWidthPx).roundToInt()
            val yPx = (box.top * totalHeightPx).roundToInt()
            val wDp = with(density) { ((box.right - box.left) * totalWidthPx).toDp() }
            val hDp = with(density) { ((box.bottom - box.top) * totalHeightPx).toDp() }

            Box(
                modifier = Modifier
                    .offset { IntOffset(xPx, yPx) }
                    .size(width = wDp, height = hDp)
                    .background(color.copy(alpha = if (selected) 0.35f else 0.16f))
                    .border(if (selected) 2.dp else 1.dp, color)
                    .clickable { selectedKey = box.key }
                    .pointerInput(box.key, totalWidthPx, totalHeightPx) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            selectedKey = box.key
                            val dxRatio = dragAmount.x / totalWidthPx
                            val dyRatio = dragAmount.y / totalHeightPx
                            boxes = boxes.map { item ->
                                if (item.key == box.key) {
                                    val w = item.right - item.left
                                    val h = item.bottom - item.top
                                    val newL = (item.left + dxRatio).coerceIn(0f, 1f - w)
                                    val newT = (item.top + dyRatio).coerceIn(0f, 1f - h)
                                    item.copy(
                                        left = newL,
                                        top = newT,
                                        right = newL + w,
                                        bottom = newT + h
                                    ).clamped()
                                } else {
                                    item
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = box.key,
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(14.dp),
            color = palette.panel,
            shape = TacticalTokens.ShapeMedium,
            border = BorderStroke(1.5.dp, palette.electricBlue)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "RELATIVE ROI CALIBRATION (0.0–1.0) · DRAG BOXES TO ALIGN MLBB DRAFT SLOTS",
                    color = palette.textHigh,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TacticalActionButton(
                        label = "SAVE ROI",
                        accent = palette.synergyGreen,
                        onClick = { onSave(boxes) },
                        modifier = Modifier.weight(1.2f)
                    )
                    TacticalActionButton(
                        label = "RESET DEFAULTS",
                        accent = palette.warningAmber,
                        onClick = { boxes = CalibrationRoiDefaults.defaultBoxes() },
                        modifier = Modifier.weight(1f)
                    )
                    TacticalActionButton(
                        label = "CANCEL",
                        accent = palette.crimson,
                        onClick = onCancel,
                        modifier = Modifier.weight(0.8f)
                    )
                }
            }
        }
    }
}
