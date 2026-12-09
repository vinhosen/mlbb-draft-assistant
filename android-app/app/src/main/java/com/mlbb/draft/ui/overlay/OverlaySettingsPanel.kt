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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mlbb.draft.data.HeroCatalogEntry
import com.mlbb.draft.data.MockScenario
import com.mlbb.draft.data.OverlayPreferences
import com.mlbb.draft.data.ScanMode
import kotlin.math.roundToInt

@Composable
fun OverlaySettingsPanel(
    preferences: OverlayPreferences,
    activeScenario: MockScenario,
    heroCatalog: List<HeroCatalogEntry>,
    onUpdatePreferences: ((OverlayPreferences) -> OverlayPreferences) -> Unit,
    onSelectMockScenario: (MockScenario) -> Unit,
    onSelectScanMode: (ScanMode) -> Unit,
    onBack: () -> Unit,
    onCalibrateRoi: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalTacticalPalette.current
    var mockDropdownOpen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "OVERLAY SETTINGS",
                color = palette.electricBlueBright,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace
            )
            TacticalActionButton(
                label = "BACK",
                accent = palette.electricBlue,
                onClick = onBack
            )
        }

        Column {
            Text(
                text = "OPACITY: ${(preferences.opacity * 100).roundToInt()}%",
                color = palette.textHigh,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
            Slider(
                value = preferences.opacity,
                onValueChange = { value ->
                    onUpdatePreferences { it.copy(opacity = value) }
                },
                valueRange = 0.30f..1.00f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.electricBlueBright,
                    activeTrackColor = palette.electricBlue
                )
            )
        }

        Text(
            text = "AUTO-SCAN INTERVAL",
            color = palette.textMuted,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ScanMode.entries.forEach { mode ->
                val selected = preferences.scanMode == mode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = TacticalTokens.MinTouchTarget)
                        .clickable {
                            onUpdatePreferences { it.copy(scanMode = mode) }
                            onSelectScanMode(mode)
                        },
                    color = if (selected) palette.electricBlue.copy(alpha = 0.25f) else palette.surface,
                    shape = TacticalTokens.ShapeSmall,
                    border = BorderStroke(1.dp, if (selected) palette.electricBlueBright else palette.border)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                        Text(
                            text = mode.label.replace("Auto ", ""),
                            color = palette.textHigh,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        SettingToggleRow(
            label = "Dark Tactical Theme",
            checked = preferences.isDarkTheme,
            onCheckedChange = { dark -> onUpdatePreferences { it.copy(isDarkTheme = dark) } }
        )

        SettingToggleRow(
            label = "Magnetic Edge Snap",
            checked = preferences.edgeSnapEnabled,
            onCheckedChange = { snap -> onUpdatePreferences { it.copy(edgeSnapEnabled = snap) } }
        )

        SettingToggleRow(
            label = "Developer Mock Mode",
            checked = preferences.isMockMode,
            onCheckedChange = { mock -> onUpdatePreferences { it.copy(isMockMode = mock) } }
        )

        if (onCalibrateRoi != null) {
            TacticalActionButton(
                label = "CALIBRATE SCREEN ROI BOXES",
                accent = palette.electricBlue,
                onClick = onCalibrateRoi,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (preferences.isMockMode) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "DEVELOPER MOCK SCENARIO SWITCHER",
                    color = palette.crimson,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Box {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = TacticalTokens.MinTouchTarget)
                            .clickable { mockDropdownOpen = true },
                        color = palette.surface,
                        shape = TacticalTokens.ShapeSmall,
                        border = BorderStroke(1.dp, palette.crimson)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeScenario.title,
                                color = palette.textHigh,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "▼",
                                color = palette.crimson,
                                fontSize = 11.sp
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = mockDropdownOpen,
                        onDismissRequest = { mockDropdownOpen = false }
                    ) {
                        MockScenario.entries.forEach { scenario ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(scenario.title, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(scenario.description, fontSize = 10.sp)
                                    }
                                },
                                onClick = {
                                    mockDropdownOpen = false
                                    onSelectMockScenario(scenario)
                                }
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "FAVORITE HERO POOL (${preferences.favoriteHeroIds.size})",
            color = palette.textMuted,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            heroCatalog.take(4).forEach { hero ->
                val active = hero.id in preferences.favoriteHeroIds
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clickable {
                            onUpdatePreferences { prefs ->
                                val next = prefs.favoriteHeroIds.toMutableSet()
                                if (!next.add(hero.id)) next.remove(hero.id)
                                prefs.copy(favoriteHeroIds = next)
                            }
                        },
                    color = if (active) palette.synergyGreen.copy(alpha = 0.2f) else palette.surface,
                    shape = TacticalTokens.ShapeSmall,
                    border = BorderStroke(1.dp, if (active) palette.synergyGreen else palette.border)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                        Text(
                            text = hero.name,
                            color = palette.textHigh,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalTacticalPalette.current
    Surface(
        color = palette.surface,
        shape = TacticalTokens.ShapeSmall,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TacticalTokens.MinTouchTarget)
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, color = palette.textHigh, fontSize = 12.sp)
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
