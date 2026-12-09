package com.mlbb.draft

import com.mlbb.draft.data.DraftPhase
import com.mlbb.draft.data.MockDraftDataSource
import com.mlbb.draft.data.MockScenario
import com.mlbb.draft.data.ScanState
import com.mlbb.draft.data.TeamSide
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MockDraftDataSourceTest {

    private fun createSource(): MockDraftDataSource =
        MockDraftDataSource(CoroutineScope(SupervisorJob() + Dispatchers.Unconfined))

    @Test
    fun allEightMockScenariosSwitchCleanly() {
        val source = createSource()
        MockScenario.entries.forEach { scenario ->
            source.setMockState(scenario)
            assertEquals(scenario, source.uiState.value.activeScenario)
        }
    }

    @Test
    fun uncertainDetectionPopulatesReviewAndConfirmClearsIt() {
        val source = createSource()
        source.setMockState(MockScenario.UncertainDetection)

        val reviewState = source.uiState.value
        assertEquals(ScanState.Review, reviewState.scanState)
        assertNotNull(reviewState.pendingReview)
        assertEquals(1, reviewState.pendingReview?.slotIndex)

        source.confirmScanReview(slotIndex = 1, heroId = 84)
        val confirmed = source.uiState.value
        assertEquals(ScanState.Detected, confirmed.scanState)
        assertNull(confirmed.pendingReview)
        assertEquals("Ling", confirmed.enemies[1].heroName)
        assertTrue(confirmed.enemies[1].isManualOverride)
    }

    @Test
    fun overrideSlotUpdatesTeamAndPhase() {
        val source = createSource()
        source.setMockState(MockScenario.EmptyDraft)
        assertEquals(DraftPhase.BanPhase, source.uiState.value.draftPhase)

        source.overrideSlot(TeamSide.Ally, 0, 102)
        val updated = source.uiState.value
        assertEquals("Khufra", updated.allies[0].heroName)
        assertEquals(DraftPhase.EarlyPick, updated.draftPhase)
    }
}
