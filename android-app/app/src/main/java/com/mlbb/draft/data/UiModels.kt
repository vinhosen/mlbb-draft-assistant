package com.mlbb.draft.data

enum class ScanState {
    Idle,
    Scanning,
    Detected,
    Review,
    Failed,
    Paused
}

enum class DraftPhase(val label: String) {
    BanPhase("BAN PHASE"),
    EarlyPick("EARLY PICK (P1-P2)"),
    MidPick("MID PICK (P3)"),
    LatePick("LATE PICK (P4-P5)"),
    Complete("DRAFT COMPLETE")
}

enum class TeamSide {
    Ally,
    Enemy,
    Ban
}

enum class ScanMode(val label: String, val intervalMs: Long) {
    Auto1000ms("Auto 1.0s", 1000L),
    Auto1500ms("Auto 1.5s", 1500L),
    Auto2000ms("Auto 2.0s", 2000L),
    ManualOnly("Manual Only", 0L)
}

enum class OverlayViewMode {
    Bubble,
    Compact,
    Expanded,
    Settings,
    Hidden
}

enum class MockScenario(val title: String, val description: String) {
    EmptyDraft("1. Empty Draft", "Ban Phase 1 — No picks or bans yet"),
    PartialDraft("2. Mid Draft", "Ally 2 picks, Enemy 2 picks locked"),
    FullDraft("3. Full Draft", "All 10 hero picks completed"),
    Scanning("4. Scanning Active", "Live screen scan animation running"),
    UncertainDetection("5. Uncertain Detection", "Low OCR confidence on Enemy Slot 2"),
    ScanReview("6. Scan Review", "Interactive OCR review drawer active"),
    ScanFailed("7. Scan Failed", "Screen obscured or capture error"),
    MonitoringPaused("8. Monitoring Paused", "Auto-scan paused by user or battery saver")
}

data class HeroCatalogEntry(
    val id: Int,
    val name: String,
    val role: String,
    val lane: String,
    val damageType: String,
    val tier: String
)

data class HeroSlot(
    val slotIndex: Int,
    val team: TeamSide,
    val heroId: Int? = null,
    val heroName: String? = null,
    val role: String? = null,
    val detectedRawText: String? = null,
    val confidence: Float = 1.0f,
    val isUncertain: Boolean = false,
    val isManualOverride: Boolean = false
)

data class DraftRecommendation(
    val heroId: Int,
    val heroName: String,
    val role: String,
    val totalScore: Float,
    val counterScore: Float,
    val synergyScore: Float,
    val compBalanceScore: Float,
    val metaScore: Float,
    val poolScore: Float,
    val lookaheadRisk: Float,
    val reasonTags: List<String>,
    val countersTargets: List<String> = emptyList()
)

data class ScanReviewItem(
    val team: TeamSide,
    val slotIndex: Int,
    val rawOcrText: String,
    val confidence: Float,
    val candidates: List<HeroCatalogEntry>
)

data class DraftUiState(
    val scanState: ScanState = ScanState.Idle,
    val draftPhase: DraftPhase = DraftPhase.BanPhase,
    val bans: List<HeroSlot> = emptyList(),
    val allies: List<HeroSlot> = emptyList(),
    val enemies: List<HeroSlot> = emptyList(),
    val recommendations: List<DraftRecommendation> = emptyList(),
    val teamWarnings: List<String> = emptyList(),
    val pendingReview: ScanReviewItem? = null,
    val statusMessage: String? = null,
    val lastUpdatedMs: Long = 0L,
    val isMockMode: Boolean = true,
    val activeScenario: MockScenario = MockScenario.PartialDraft
)

data class OverlayPreferences(
    val xRatio: Float = 0.62f,
    val yRatio: Float = 0.08f,
    val widthDp: Float = 360f,
    val heightDp: Float = 300f,
    val opacity: Float = 0.92f,
    val isDarkTheme: Boolean = true,
    val scanMode: ScanMode = ScanMode.Auto1500ms,
    val edgeSnapEnabled: Boolean = true,
    val isMockMode: Boolean = true,
    val favoriteHeroIds: Set<Int> = setOf(102, 48, 92)
)
