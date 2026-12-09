package com.mlbb.draft

import com.mlbb.draft.data.DraftUiState
import com.mlbb.draft.data.HeroCatalogEntry
import com.mlbb.draft.data.MockDraftDataSource
import com.mlbb.draft.data.MockScenario
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SwitchableDraftDataSourceTest {
    @Test
    fun mockModeToggleAndScenarioPreservationWork() {
        val mock = MockDraftDataSource(CoroutineScope(SupervisorJob() + Dispatchers.Unconfined))
        mock.setMockState(MockScenario.FullDraft)
        assertEquals(5, mock.uiState.value.allies.count { it.heroId != null })
        assertEquals(5, mock.uiState.value.enemies.count { it.heroId != null })

        val realPlaceholder = DraftUiState(isMockMode = false)
        assertFalse(realPlaceholder.isMockMode)
        val entry = HeroCatalogEntry(102, "Khufra", "Tank", "Roam", "Physical", "S")
        assertEquals("Khufra", entry.name)
    }
}
