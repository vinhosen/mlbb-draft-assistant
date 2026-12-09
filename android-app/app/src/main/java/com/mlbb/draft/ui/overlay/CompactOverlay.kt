package com.mlbb.draft.ui.overlay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mlbb.draft.data.DraftRecommendation
import com.mlbb.draft.data.DraftUiState
import com.mlbb.draft.data.HeroSlot
import com.mlbb.draft.data.ScanState
import kotlin.math.roundToInt

@Composable
fun CompactOverlay(
    state: DraftUiState,
    onExpand: () -> Unit,
    onScanNow: () -> Unit,
    onOpenSettings: () -> Unit,
    onMinimize: () -> Unit,
    onOpenReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTacticalPalette.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = palette.electricBlue.copy(alpha = 0.18f),
                shape = TacticalTokens.ShapeSmall,
                border = BorderStroke(1.dp, palette.electricBlue)
            ) {
                Text(
                    text = state.draftPhase.label,
                    color = palette.electricBlueBright,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }

            ScanStateBadge(scanState = state.scanState)
        }

        if (state.pendingReview != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = TacticalTokens.MinTouchTarget)
                    .clickable { onOpenReview() },
                color = palette.warningAmber.copy(alpha = 0.15f),
                shape = TacticalTokens.ShapeSmall,
                border = BorderStroke(1.dp, palette.warningAmber)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "REVIEW: \"${state.pendingReview.rawOcrText}\" (${(state.pendingReview.confidence * 100).roundToInt()}%)",
                        color = palette.warningAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "TAP TO FIX",
                        color = palette.textHigh,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompactTeamStrip(
                title = "ALLY",
                slots = state.allies,
                accentColor = palette.electricBlue,
                modifier = Modifier.weight(1f)
            )
            CompactTeamStrip(
                title = "ENEMY",
                slots = state.enemies,
                accentColor = palette.crimson,
                modifier = Modifier.weight(1f)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "TOP RECOMMENDATIONS",
                color = palette.textMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            state.recommendations.take(3).forEachIndexed { index, rec ->
                CompactRecommendationRow(rank = index + 1, rec = rec)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TacticalActionButton(
                label = "EXPAND",
                accent = palette.electricBlue,
                onClick = onExpand,
                modifier = Modifier.weight(1f)
            )
            TacticalActionButton(
                label = if (state.scanState == ScanState.Scanning) "SCAN..." else "SCAN",
                accent = palette.synergyGreen,
                onClick = onScanNow,
                modifier = Modifier.weight(1f)
            )
            TacticalActionButton(
                label = "CFG",
                accent = palette.border,
                onClick = onOpenSettings,
                modifier = Modifier.weight(0.7f)
            )
            TacticalActionButton(
                label = "MIN",
                accent = palette.crimson,
                onClick = onMinimize,
                modifier = Modifier.weight(0.7f)
            )
        }
    }
}

@Composable
private fun CompactTeamStrip(
    title: String,
    slots: List<HeroSlot>,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalTacticalPalette.current
    Surface(
        modifier = modifier,
        color = palette.surface,
        shape = TacticalTokens.ShapeSmall,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(modifier = Modifier.padding(6.dp)) {
            Text(
                text = "$title (${slots.count { it.heroId != null }}/5)",
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = slots.mapNotNull { it.heroName }.ifEmpty { listOf("Waiting...") }.joinToString(" · "),
                color = palette.textHigh,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactRecommendationRow(rank: Int, rec: DraftRecommendation) {
    val palette = LocalTacticalPalette.current
    Surface(
        color = palette.panelElevated,
        shape = TacticalTokens.ShapeSmall,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "#$rank ${rec.heroName} · ${rec.role}",
                    color = palette.textHigh,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = rec.reasonTags.take(2).joinToString(" • "),
                    color = palette.textMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${(rec.totalScore * 100).roundToInt()}%",
                color = palette.synergyGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun ScanStateBadge(scanState: ScanState) {
    val palette = LocalTacticalPalette.current
    val color = when (scanState) {
        ScanState.Idle -> palette.idleSlate
        ScanState.Scanning -> palette.electricBlueBright
        ScanState.Detected -> palette.synergyGreen
        ScanState.Review -> palette.warningAmber
        ScanState.Failed -> palette.crimson
        ScanState.Paused -> palette.textMuted
    }
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = TacticalTokens.ShapeSmall,
        border = BorderStroke(1.dp, color)
    ) {
        Text(
            text = scanState.name.uppercase(),
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun TacticalActionButton(
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTacticalPalette.current
    Box(
        modifier = modifier
            .heightIn(min = TacticalTokens.MinTouchTarget)
            .background(accent.copy(alpha = 0.18f), TacticalTokens.ShapeSmall)
            .clickable { onClick() }
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = palette.textHigh,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
        )
    }
}
