package com.mlbb.draft.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class OcrSlotDetection(
    val team: TeamSide,
    val slotIndex: Int,
    val rawText: String
)

class RealDraftDataSource(
    private val engineAdapter: RustEngineAdapter,
    private val preferencesStore: OverlayPreferencesStore
) : DraftDataSource {

    override val heroCatalog: List<HeroCatalogEntry>
        get() = engineAdapter.getHeroCatalog()

    private val heroById: Map<Int, HeroCatalogEntry>
        get() = heroCatalog.associateBy { it.id }

    private val _uiState = MutableStateFlow(createInitialState())
    override val uiState: StateFlow<DraftUiState> = _uiState.asStateFlow()

    @Volatile
    var manualScanRequestedCallback: (() -> Unit)? = null

    fun refreshAfterMetaReload() {
        val current = _uiState.value
        _uiState.value = recomputeRecommendations(current)
    }

    fun updateScanState(scanState: ScanState, message: String? = null) {
        _uiState.value = _uiState.value.copy(
            scanState = scanState,
            statusMessage = message ?: _uiState.value.statusMessage,
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    fun applyOcrDetections(detections: List<OcrSlotDetection>) {
        if (detections.isEmpty()) {
            updateScanState(ScanState.Idle, "No OCR changes")
            return
        }

        val current = _uiState.value
        val bans = current.bans.toMutableList()
        val allies = current.allies.toMutableList()
        val enemies = current.enemies.toMutableList()
        var pendingReview: ScanReviewItem? = current.pendingReview
        val catalog = heroById

        for (det in detections) {
            val targetList = when (det.team) {
                TeamSide.Ban -> bans
                TeamSide.Ally -> allies
                TeamSide.Enemy -> enemies
            }
            val existing = targetList.getOrNull(det.slotIndex) ?: continue
            if (existing.isManualOverride) continue

            val matched = engineAdapter.matchHeroName(det.rawText) ?: continue
            val matchedId = matched.heroId?.toInt()
            if (matchedId == null) {
                // Keep prior valid slot state on < 0.65 unrecognized noise
                continue
            }

            val hero = catalog[matchedId]
            if (!matched.isUncertain) {
                targetList[det.slotIndex] = existing.copy(
                    heroId = matchedId,
                    heroName = hero?.name ?: matched.heroName,
                    role = hero?.role,
                    detectedRawText = det.rawText,
                    confidence = matched.confidence,
                    isUncertain = false
                )
            } else {
                targetList[det.slotIndex] = existing.copy(
                    heroId = matchedId,
                    heroName = "${hero?.name ?: matched.heroName}?",
                    role = hero?.role,
                    detectedRawText = det.rawText,
                    confidence = matched.confidence,
                    isUncertain = true
                )
                val candidates = listOfNotNull(hero)
                pendingReview = ScanReviewItem(
                    team = det.team,
                    slotIndex = det.slotIndex,
                    rawOcrText = det.rawText,
                    confidence = matched.confidence,
                    candidates = candidates
                )
            }
        }

        val nextState = recomputeRecommendations(
            current.copy(
                scanState = if (pendingReview != null) ScanState.Review else ScanState.Detected,
                bans = bans,
                allies = allies,
                enemies = enemies,
                pendingReview = pendingReview,
                lastUpdatedMs = System.currentTimeMillis()
            )
        )
        _uiState.value = nextState
    }

    override fun triggerManualScan() {
        updateScanState(ScanState.Scanning, "Triggering live scan...")
        manualScanRequestedCallback?.invoke()
    }

    override fun confirmScanReview(slotIndex: Int, heroId: Int) {
        val review = _uiState.value.pendingReview
        val team = review?.team ?: TeamSide.Enemy
        overrideSlot(team, slotIndex, heroId)
    }

    override fun dismissScanReview() {
        _uiState.value = _uiState.value.copy(
            scanState = ScanState.Idle,
            pendingReview = null,
            statusMessage = "Review dismissed"
        )
    }

    override fun overrideSlot(team: TeamSide, slotIndex: Int, heroId: Int?) {
        val current = _uiState.value
        val hero = heroId?.let { heroById[it] }

        fun updateList(list: List<HeroSlot>): List<HeroSlot> = list.map { slot ->
            if (slot.slotIndex == slotIndex) {
                slot.copy(
                    heroId = hero?.id,
                    heroName = hero?.name,
                    role = hero?.role,
                    confidence = 1.0f,
                    isUncertain = false,
                    isManualOverride = true
                )
            } else {
                slot
            }
        }

        val next = recomputeRecommendations(
            current.copy(
                scanState = ScanState.Idle,
                bans = if (team == TeamSide.Ban) updateList(current.bans) else current.bans,
                allies = if (team == TeamSide.Ally) updateList(current.allies) else current.allies,
                enemies = if (team == TeamSide.Enemy) updateList(current.enemies) else current.enemies,
                pendingReview = if (current.pendingReview?.team == team && current.pendingReview?.slotIndex == slotIndex) {
                    null
                } else {
                    current.pendingReview
                },
                lastUpdatedMs = System.currentTimeMillis()
            )
        )
        _uiState.value = next
    }

    override fun setMockState(state: MockScenario) {
        // Handled by SwitchableDraftDataSource when Mock Mode is active
    }

    override fun setScanMode(mode: ScanMode) {
        _uiState.value = _uiState.value.copy(statusMessage = "Live scan mode: ${mode.label}")
    }

    override fun setPaused(paused: Boolean) {
        updateScanState(
            if (paused) ScanState.Paused else ScanState.Idle,
            if (paused) "Capture paused while minimized" else "Live capture ready"
        )
    }

    private fun createInitialState(): DraftUiState {
        val bans = (0 until 10).map { HeroSlot(slotIndex = it, team = TeamSide.Ban) }
        val allies = (0 until 5).map { HeroSlot(slotIndex = it, team = TeamSide.Ally) }
        val enemies = (0 until 5).map { HeroSlot(slotIndex = it, team = TeamSide.Enemy) }
        return recomputeRecommendations(
            DraftUiState(
                scanState = ScanState.Idle,
                draftPhase = DraftPhase.BanPhase,
                bans = bans,
                allies = allies,
                enemies = enemies,
                isMockMode = false
            )
        )
    }

    private fun recomputeRecommendations(state: DraftUiState): DraftUiState {
        val favs = preferencesStore.preferences.value.favoriteHeroIds
        val eval = engineAdapter.evaluateDraft(
            allies = state.allies.mapNotNull { it.heroId },
            enemies = state.enemies.mapNotNull { it.heroId },
            bans = state.bans.mapNotNull { it.heroId },
            favoriteHeroIds = favs
        ) ?: return state

        return state.copy(
            draftPhase = eval.first,
            recommendations = eval.second.first,
            teamWarnings = eval.second.second,
            isMockMode = false
        )
    }
}
