package com.mlbb.draft.ui.overlay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mlbb.draft.data.DraftRecommendation
import com.mlbb.draft.data.DraftUiState
import com.mlbb.draft.data.HeroCatalogEntry
import com.mlbb.draft.data.HeroSlot
import com.mlbb.draft.data.TeamSide
import kotlin.math.roundToInt

private data class EditingSlotTarget(
    val team: TeamSide,
    val slotIndex: Int
)

@Composable
fun ExpandedOverlay(
    state: DraftUiState,
    heroCatalog: List<HeroCatalogEntry>,
    onOverrideSlot: (team: TeamSide, slotIndex: Int, heroId: Int?) -> Unit,
    onConfirmReview: (slotIndex: Int, heroId: Int) -> Unit,
    onDismissReview: () -> Unit,
    onCollapseCompact: () -> Unit,
    onMinimizeBubble: () -> Unit,
    onOpenSettings: () -> Unit,
    onTriggerScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTacticalPalette.current
    var editingSlot by remember { mutableStateOf<EditingSlotTarget?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TacticalActionButton(
                label = "COMPACT",
                accent = palette.electricBlue,
                onClick = onCollapseCompact,
                modifier = Modifier.weight(1f)
            )
            TacticalActionButton(
                label = "SCAN",
                accent = palette.synergyGreen,
                onClick = onTriggerScan,
                modifier = Modifier.weight(0.9f)
            )
            TacticalActionButton(
                label = "SETTINGS",
                accent = palette.border,
                onClick = onOpenSettings,
                modifier = Modifier.weight(0.9f)
            )
            TacticalActionButton(
                label = "MIN",
                accent = palette.crimson,
                onClick = onMinimizeBubble,
                modifier = Modifier.weight(0.7f)
            )
        }

        state.pendingReview?.let { reviewItem ->
            ScanReviewPanel(
                reviewItem = reviewItem,
                onConfirmCandidate = onConfirmReview,
                onRequestManualChange = {
                    editingSlot = EditingSlotTarget(reviewItem.team, reviewItem.slotIndex)
                },
                onDismiss = onDismissReview
            )
        }

        if (state.teamWarnings.isNotEmpty()) {
            Surface(
                color = palette.warningAmber.copy(alpha = 0.12f),
                shape = TacticalTokens.ShapeSmall,
                border = BorderStroke(1.dp, palette.warningAmber)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "TACTICAL ALERTS",
                        color = palette.warningAmber,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    state.teamWarnings.forEach { warning ->
                        Text(
                            text = "• $warning",
                            color = palette.textHigh,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        Text(
            text = "BAN SLOTS (TAP TO EDIT)",
            color = palette.textMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            state.bans.take(5).forEach { slot ->
                BanMiniSlot(
                    slot = slot,
                    accent = palette.electricBlue,
                    onClick = { editingSlot = EditingSlotTarget(TeamSide.Ban, slot.slotIndex) },
                    modifier = Modifier.weight(1f)
                )
            }
            state.bans.drop(5).take(5).forEach { slot ->
                BanMiniSlot(
                    slot = slot,
                    accent = palette.crimson,
                    onClick = { editingSlot = EditingSlotTarget(TeamSide.Ban, slot.slotIndex) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TeamColumn(
                title = "ALLY TEAM",
                slots = state.allies,
                accent = palette.electricBlue,
                onSlotTap = { idx -> editingSlot = EditingSlotTarget(TeamSide.Ally, idx) },
                modifier = Modifier.weight(1f)
            )
            TeamColumn(
                title = "ENEMY TEAM",
                slots = state.enemies,
                accent = palette.crimson,
                onSlotTap = { idx -> editingSlot = EditingSlotTarget(TeamSide.Enemy, idx) },
                modifier = Modifier.weight(1f)
            )
        }

        editingSlot?.let { target ->
            HeroOverridePicker(
                target = target,
                heroCatalog = heroCatalog,
                onSelectHero = { heroId ->
                    onOverrideSlot(target.team, target.slotIndex, heroId)
                    editingSlot = null
                },
                onClose = { editingSlot = null }
            )
        }

        Text(
            text = "DUAL-AXIS RECOMMENDATIONS",
            color = palette.textMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )

        state.recommendations.forEachIndexed { index, rec ->
            ExpandedRecommendationCard(rank = index + 1, rec = rec)
        }
    }
}

@Composable
private fun BanMiniSlot(
    slot: HeroSlot,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTacticalPalette.current
    Surface(
        modifier = modifier
            .heightIn(min = 36.dp)
            .clickable { onClick() },
        color = palette.surface,
        shape = TacticalTokens.ShapeSmall,
        border = BorderStroke(1.dp, if (slot.heroId != null) accent else palette.border)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 2.dp)) {
            Text(
                text = slot.heroName?.take(4)?.uppercase() ?: "B${slot.slotIndex + 1}",
                color = if (slot.heroId != null) palette.textHigh else palette.textMuted,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TeamColumn(
    title: String,
    slots: List<HeroSlot>,
    accent: Color,
    onSlotTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTacticalPalette.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            color = accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        slots.forEach { slot ->
            val borderColor = when {
                slot.isUncertain -> palette.warningAmber
                slot.heroId != null -> accent
                else -> palette.border
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = TacticalTokens.MinTouchTarget)
                    .clickable { onSlotTap(slot.slotIndex) },
                color = palette.surface,
                shape = TacticalTokens.ShapeSmall,
                border = BorderStroke(1.dp, borderColor)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = slot.heroName ?: "Empty Slot ${slot.slotIndex + 1}",
                            color = if (slot.heroId != null) palette.textHigh else palette.textMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (slot.role != null) {
                            Text(
                                text = slot.role,
                                color = palette.textMuted,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                    if (slot.isManualOverride) {
                        Text(
                            text = "EDIT",
                            color = palette.electricBlueBright,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroOverridePicker(
    target: EditingSlotTarget,
    heroCatalog: List<HeroCatalogEntry>,
    onSelectHero: (Int?) -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalTacticalPalette.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, heroCatalog) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) heroCatalog else heroCatalog.filter {
            it.name.lowercase().contains(q) || it.role.lowercase().contains(q)
        }
    }

    Surface(
        color = palette.panelElevated,
        shape = TacticalTokens.ShapeMedium,
        border = BorderStroke(1.5.dp, palette.electricBlue)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MANUAL OVERRIDE // ${target.team.name.uppercase()} #${target.slotIndex + 1}",
                    color = palette.electricBlueBright,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TacticalActionButton(
                        label = "CLEAR",
                        accent = palette.crimson,
                        onClick = { onSelectHero(null) }
                    )
                    TacticalActionButton(
                        label = "CLOSE",
                        accent = palette.border,
                        onClick = onClose
                    )
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search hero (e.g. Khufra, Ling)...", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { it.id }) { hero ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = TacticalTokens.MinTouchTarget)
                            .clickable { onSelectHero(hero.id) },
                        color = palette.surface,
                        shape = TacticalTokens.ShapeSmall,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${hero.name} (${hero.role})",
                                color = palette.textHigh,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${hero.damageType} · Tier ${hero.tier}",
                                color = palette.textMuted,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedRecommendationCard(rank: Int, rec: DraftRecommendation) {
    val palette = LocalTacticalPalette.current
    Surface(
        color = palette.panelElevated,
        shape = TacticalTokens.ShapeMedium,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "#$rank ${rec.heroName} · ${rec.role}",
                        color = palette.textHigh,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = rec.reasonTags.joinToString(" • "),
                        color = palette.textMuted,
                        fontSize = 10.sp
                    )
                }
                Text(
                    text = "${(rec.totalScore * 100).roundToInt()}%",
                    color = palette.synergyGreen,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
            }

            ScoreBar("COUNTER", rec.counterScore, palette.crimson)
            ScoreBar("SYNERGY", rec.synergyScore, palette.electricBlueBright)
            ScoreBar("BALANCE", rec.compBalanceScore, palette.synergyGreen)
            ScoreBar("1-PLY RISK", rec.lookaheadRisk, palette.warningAmber)

            if (rec.countersTargets.isNotEmpty()) {
                Text(
                    text = "Counters: ${rec.countersTargets.joinToString(", ")}",
                    color = palette.crimson,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun ScoreBar(label: String, value: Float, color: Color) {
    val palette = LocalTacticalPalette.current
    val clamped = value.coerceIn(0f, 1f)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            color = palette.textMuted,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(0.28f)
        )
        Box(
            modifier = Modifier
                .weight(0.57f)
                .height(6.dp)
                .background(palette.surface, TacticalTokens.ShapeSmall)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(6.dp)
                    .background(color, TacticalTokens.ShapeSmall)
            )
        }
        Text(
            text = "${(clamped * 100).roundToInt()}%",
            color = palette.textHigh,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(0.15f)
        )
    }
}
