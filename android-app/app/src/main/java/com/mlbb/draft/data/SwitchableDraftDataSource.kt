package com.mlbb.draft.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SwitchableDraftDataSource(
    private val preferencesStore: OverlayPreferencesStore,
    private val mockSource: MockDraftDataSource,
    private val realSource: RealDraftDataSource,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) : DraftDataSource {

    private val _uiState = MutableStateFlow(currentActiveSource().uiState.value)
    override val uiState: StateFlow<DraftUiState> = _uiState.asStateFlow()

    override val heroCatalog: List<HeroCatalogEntry>
        get() = currentActiveSource().heroCatalog.ifEmpty { mockSource.heroCatalog }

    init {
        scope.launch {
            preferencesStore.preferences.collect {
                _uiState.value = currentActiveSource().uiState.value
            }
        }
        scope.launch {
            mockSource.uiState.collect { state ->
                if (preferencesStore.preferences.value.isMockMode) {
                    _uiState.value = state
                }
            }
        }
        scope.launch {
            realSource.uiState.collect { state ->
                if (!preferencesStore.preferences.value.isMockMode) {
                    _uiState.value = state
                }
            }
        }
    }

    private fun currentActiveSource(): DraftDataSource =
        if (preferencesStore.preferences.value.isMockMode) mockSource else realSource

    override fun triggerManualScan() = currentActiveSource().triggerManualScan()

    override fun confirmScanReview(slotIndex: Int, heroId: Int) =
        currentActiveSource().confirmScanReview(slotIndex, heroId)

    override fun dismissScanReview() = currentActiveSource().dismissScanReview()

    override fun overrideSlot(team: TeamSide, slotIndex: Int, heroId: Int?) =
        currentActiveSource().overrideSlot(team, slotIndex, heroId)

    override fun setMockState(state: MockScenario) = mockSource.setMockState(state)

    override fun setScanMode(mode: ScanMode) = currentActiveSource().setScanMode(mode)

    override fun setPaused(paused: Boolean) = currentActiveSource().setPaused(paused)
}
