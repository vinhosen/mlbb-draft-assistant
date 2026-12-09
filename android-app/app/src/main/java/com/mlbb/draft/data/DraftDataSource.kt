package com.mlbb.draft.data

import kotlinx.coroutines.flow.StateFlow

interface DraftDataSource {
    val uiState: StateFlow<DraftUiState>
    val heroCatalog: List<HeroCatalogEntry>

    fun triggerManualScan()
    fun confirmScanReview(slotIndex: Int, heroId: Int)
    fun dismissScanReview()
    fun overrideSlot(team: TeamSide, slotIndex: Int, heroId: Int?)
    fun setMockState(state: MockScenario)
    fun setScanMode(mode: ScanMode)
    fun setPaused(paused: Boolean)
}
