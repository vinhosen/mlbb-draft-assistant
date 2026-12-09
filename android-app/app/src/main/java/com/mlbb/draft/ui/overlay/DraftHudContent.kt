package com.mlbb.draft.ui.overlay

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mlbb.draft.data.DraftDataSource
import com.mlbb.draft.data.DraftUiState
import com.mlbb.draft.data.OverlayPreferences
import com.mlbb.draft.data.OverlayViewMode

@Composable
fun DraftHudContent(
    viewMode: OverlayViewMode,
    state: DraftUiState,
    preferences: OverlayPreferences,
    dataSource: DraftDataSource,
    onChangeViewMode: (OverlayViewMode) -> Unit,
    onUpdatePreferences: ((OverlayPreferences) -> OverlayPreferences) -> Unit,
    onMoveDelta: (dx: Float, dy: Float) -> Unit,
    onMoveEnd: () -> Unit,
    onResizeDelta: (dw: Float, dh: Float) -> Unit,
    onCloseAndHide: () -> Unit,
    onCalibrateRoi: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    TacticalOverlayTheme(isDarkTheme = preferences.isDarkTheme) {
        val picksCount = state.allies.count { it.heroId != null } + state.enemies.count { it.heroId != null }
        when (viewMode) {
            OverlayViewMode.Bubble -> {
                FloatingBubble(
                    scanState = state.scanState,
                    picksCount = picksCount,
                    opacity = preferences.opacity,
                    onTapOpenCompact = { onChangeViewMode(OverlayViewMode.Compact) },
                    onLongPressSettings = { onChangeViewMode(OverlayViewMode.Settings) },
                    onDragDelta = onMoveDelta,
                    onDragEnd = onMoveEnd,
                    modifier = modifier
                )
            }

            OverlayViewMode.Compact -> {
                ResizableOverlayController(
                    title = "MLBB HUD · COMPACT",
                    opacity = preferences.opacity,
                    isMockMode = state.isMockMode,
                    onMoveDelta = onMoveDelta,
                    onMoveEnd = onMoveEnd,
                    onResizeDelta = onResizeDelta,
                    onCloseAndHide = onCloseAndHide,
                    modifier = modifier
                ) {
                    CompactOverlay(
                        state = state,
                        onExpand = { onChangeViewMode(OverlayViewMode.Expanded) },
                        onScanNow = { dataSource.triggerManualScan() },
                        onOpenSettings = { onChangeViewMode(OverlayViewMode.Settings) },
                        onMinimize = { onChangeViewMode(OverlayViewMode.Bubble) },
                        onOpenReview = { onChangeViewMode(OverlayViewMode.Expanded) }
                    )
                }
            }

            OverlayViewMode.Expanded -> {
                ResizableOverlayController(
                    title = "TACTICAL DRAFT CONSOLE",
                    opacity = preferences.opacity,
                    isMockMode = state.isMockMode,
                    onMoveDelta = onMoveDelta,
                    onMoveEnd = onMoveEnd,
                    onResizeDelta = onResizeDelta,
                    onCloseAndHide = onCloseAndHide,
                    modifier = modifier
                ) {
                    ExpandedOverlay(
                        state = state,
                        heroCatalog = dataSource.heroCatalog,
                        onOverrideSlot = { team, idx, heroId -> dataSource.overrideSlot(team, idx, heroId) },
                        onConfirmReview = { idx, heroId -> dataSource.confirmScanReview(idx, heroId) },
                        onDismissReview = { dataSource.dismissScanReview() },
                        onCollapseCompact = { onChangeViewMode(OverlayViewMode.Compact) },
                        onMinimizeBubble = { onChangeViewMode(OverlayViewMode.Bubble) },
                        onOpenSettings = { onChangeViewMode(OverlayViewMode.Settings) },
                        onTriggerScan = { dataSource.triggerManualScan() }
                    )
                }
            }

            OverlayViewMode.Settings -> {
                ResizableOverlayController(
                    title = "HUD SETTINGS",
                    opacity = preferences.opacity,
                    isMockMode = state.isMockMode,
                    onMoveDelta = onMoveDelta,
                    onMoveEnd = onMoveEnd,
                    onResizeDelta = onResizeDelta,
                    onCloseAndHide = onCloseAndHide,
                    modifier = modifier
                ) {
                    OverlaySettingsPanel(
                        preferences = preferences,
                        activeScenario = state.activeScenario,
                        heroCatalog = dataSource.heroCatalog,
                        onUpdatePreferences = onUpdatePreferences,
                        onSelectMockScenario = { scenario -> dataSource.setMockState(scenario) },
                        onSelectScanMode = { mode -> dataSource.setScanMode(mode) },
                        onBack = { onChangeViewMode(OverlayViewMode.Compact) },
                        onCalibrateRoi = onCalibrateRoi
                    )
                }
            }

            OverlayViewMode.Hidden -> Unit
        }
    }
}
