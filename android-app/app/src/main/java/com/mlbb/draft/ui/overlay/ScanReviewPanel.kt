package com.mlbb.draft.ui.overlay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mlbb.draft.data.ScanReviewItem
import kotlin.math.roundToInt

@Composable
fun ScanReviewPanel(
    reviewItem: ScanReviewItem,
    onConfirmCandidate: (slotIndex: Int, heroId: Int) -> Unit,
    onRequestManualChange: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTacticalPalette.current
    val topCandidate = reviewItem.candidates.firstOrNull()

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palette.panelElevated,
        shape = TacticalTokens.ShapeMedium,
        border = BorderStroke(1.5.dp, palette.warningAmber)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SCAN REVIEW // ${reviewItem.team.name.uppercase()} SLOT ${reviewItem.slotIndex + 1}",
                    color = palette.warningAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "${(reviewItem.confidence * 100).roundToInt()}% CONF",
                    color = palette.crimson,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Surface(
                color = palette.surface,
                shape = TacticalTokens.ShapeSmall,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "RAW OCR TEXT",
                            color = palette.textMuted,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "\"${reviewItem.rawOcrText}\"",
                            color = palette.textHigh,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    if (topCandidate != null) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "BEST MATCH",
                                color = palette.textMuted,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "${topCandidate.name} (${topCandidate.role})",
                                color = palette.synergyGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                reviewItem.candidates.forEach { candidate ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = TacticalTokens.MinTouchTarget)
                            .clickable { onConfirmCandidate(reviewItem.slotIndex, candidate.id) },
                        color = palette.synergyGreen.copy(alpha = 0.16f),
                        shape = TacticalTokens.ShapeSmall,
                        border = BorderStroke(1.dp, palette.synergyGreen)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                            Text(
                                text = candidate.name,
                                color = palette.textHigh,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (topCandidate != null) {
                    TacticalActionButton(
                        label = "CONFIRM ${topCandidate.name.uppercase()}",
                        accent = palette.synergyGreen,
                        onClick = { onConfirmCandidate(reviewItem.slotIndex, topCandidate.id) },
                        modifier = Modifier.weight(1.3f)
                    )
                }
                TacticalActionButton(
                    label = "CHANGE",
                    accent = palette.electricBlue,
                    onClick = onRequestManualChange,
                    modifier = Modifier.weight(1f)
                )
                TacticalActionButton(
                    label = "DISMISS",
                    accent = palette.border,
                    onClick = onDismiss,
                    modifier = Modifier.weight(0.8f)
                )
            }
        }
    }
}
