package com.mlbb.draft.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MockDraftDataSource(
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) : DraftDataSource {

    override val heroCatalog: List<HeroCatalogEntry> = listOf(
        HeroCatalogEntry(6, "Tigreal", "Tank", "Roam", "Physical", "A"),
        HeroCatalogEntry(10, "Franco", "Tank", "Roam", "Physical", "A"),
        HeroCatalogEntry(17, "Fanny", "Assassin", "Jungle", "Physical", "S"),
        HeroCatalogEntry(26, "Chou", "Fighter", "EXP", "Physical", "A"),
        HeroCatalogEntry(43, "Hayabusa", "Assassin", "Jungle", "Physical", "S"),
        HeroCatalogEntry(48, "Diggie", "Support", "Roam", "Magic", "S"),
        HeroCatalogEntry(64, "Harith", "Mage", "Gold", "Magic", "S"),
        HeroCatalogEntry(84, "Ling", "Assassin", "Jungle", "Physical", "S"),
        HeroCatalogEntry(85, "Atlas", "Tank", "Roam", "Magic", "A"),
        HeroCatalogEntry(92, "Valentina", "Mage", "Mid", "Magic", "S"),
        HeroCatalogEntry(98, "Fredrinn", "Tank/Fighter", "Jungle", "Physical", "S"),
        HeroCatalogEntry(102, "Khufra", "Tank", "Roam", "Physical", "S"),
        HeroCatalogEntry(105, "Beatrix", "Marksman", "Gold", "Physical", "A"),
        HeroCatalogEntry(108, "Xavier", "Mage", "Mid", "Magic", "A"),
        HeroCatalogEntry(110, "Joy", "Assassin", "Jungle", "Magic", "S"),
        HeroCatalogEntry(112, "Arlott", "Fighter", "EXP", "Physical", "S"),
        HeroCatalogEntry(114, "Novaria", "Mage", "Mid", "Magic", "S"),
        HeroCatalogEntry(116, "Nolan", "Assassin", "Jungle", "Physical", "A"),
        HeroCatalogEntry(118, "Cici", "Fighter", "EXP", "Physical", "A"),
        HeroCatalogEntry(120, "Zhuxin", "Mage", "Mid", "Magic", "S")
    )

    private val heroById = heroCatalog.associateBy { it.id }
    private val _uiState = MutableStateFlow(buildScenarioState(MockScenario.PartialDraft))
    override val uiState: StateFlow<DraftUiState> = _uiState.asStateFlow()

    private var scanTransitionJob: Job? = null

    override fun triggerManualScan() {
        scanTransitionJob?.cancel()
        val previous = _uiState.value
        _uiState.value = previous.copy(
            scanState = ScanState.Scanning,
            activeScenario = MockScenario.Scanning,
            statusMessage = "Scanning draft slots...",
            lastUpdatedMs = System.currentTimeMillis()
        )
        scanTransitionJob = scope.launch {
            delay(650L)
            val next = buildScenarioState(MockScenario.PartialDraft).copy(
                scanState = ScanState.Detected,
                statusMessage = "Detected 4 picks & 6 bans",
                lastUpdatedMs = System.currentTimeMillis()
            )
            _uiState.value = next
            delay(450L)
            _uiState.value = _uiState.value.copy(
                scanState = ScanState.Idle,
                statusMessage = null
            )
        }
    }

    override fun confirmScanReview(slotIndex: Int, heroId: Int) {
        val hero = heroById[heroId] ?: return
        val current = _uiState.value
        val updatedEnemies = current.enemies.map { slot ->
            if (slot.slotIndex == slotIndex) {
                slot.copy(
                    heroId = hero.id,
                    heroName = hero.name,
                    role = hero.role,
                    confidence = 1.0f,
                    isUncertain = false,
                    isManualOverride = true
                )
            } else {
                slot
            }
        }
        _uiState.value = current.copy(
            scanState = ScanState.Detected,
            enemies = updatedEnemies,
            pendingReview = null,
            statusMessage = "Confirmed ${hero.name} in Enemy Slot ${slotIndex + 1}",
            recommendations = sampleRecommendationsFor(current.allies, updatedEnemies),
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    override fun dismissScanReview() {
        _uiState.value = _uiState.value.copy(
            scanState = ScanState.Idle,
            pendingReview = null,
            statusMessage = "Scan review dismissed"
        )
    }

    override fun overrideSlot(team: TeamSide, slotIndex: Int, heroId: Int?) {
        val hero = heroId?.let { heroById[it] }
        val current = _uiState.value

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

        val updatedBans = if (team == TeamSide.Ban) updateList(current.bans) else current.bans
        val updatedAllies = if (team == TeamSide.Ally) updateList(current.allies) else current.allies
        val updatedEnemies = if (team == TeamSide.Enemy) updateList(current.enemies) else current.enemies
        val totalPicked = updatedAllies.count { it.heroId != null } + updatedEnemies.count { it.heroId != null }
        val phase = when {
            totalPicked == 0 -> DraftPhase.BanPhase
            totalPicked <= 4 -> DraftPhase.EarlyPick
            totalPicked <= 6 -> DraftPhase.MidPick
            totalPicked < 10 -> DraftPhase.LatePick
            else -> DraftPhase.Complete
        }

        _uiState.value = current.copy(
            draftPhase = phase,
            bans = updatedBans,
            allies = updatedAllies,
            enemies = updatedEnemies,
            recommendations = sampleRecommendationsFor(updatedAllies, updatedEnemies),
            teamWarnings = computeWarnings(updatedAllies),
            pendingReview = if (team == TeamSide.Enemy && current.pendingReview?.slotIndex == slotIndex) {
                null
            } else {
                current.pendingReview
            },
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    override fun setMockState(state: MockScenario) {
        scanTransitionJob?.cancel()
        _uiState.value = buildScenarioState(state)
    }

    override fun setScanMode(mode: ScanMode) {
        if (mode == ScanMode.ManualOnly) {
            _uiState.value = _uiState.value.copy(statusMessage = "Manual scan mode active")
        } else {
            _uiState.value = _uiState.value.copy(statusMessage = "${mode.label} monitoring ready")
        }
    }

    override fun setPaused(paused: Boolean) {
        if (paused) {
            setMockState(MockScenario.MonitoringPaused)
        } else {
            setMockState(MockScenario.PartialDraft)
        }
    }

    private fun slotOf(team: TeamSide, index: Int, heroId: Int? = null): HeroSlot {
        val hero = heroId?.let { heroById[it] }
        return HeroSlot(
            slotIndex = index,
            team = team,
            heroId = hero?.id,
            heroName = hero?.name,
            role = hero?.role
        )
    }

    private fun emptyBans(vararg ids: Int?): List<HeroSlot> =
        (0 until 10).map { idx -> slotOf(TeamSide.Ban, idx, ids.getOrNull(idx)) }

    private fun teamSlots(team: TeamSide, vararg ids: Int?): List<HeroSlot> =
        (0 until 5).map { idx -> slotOf(team, idx, ids.getOrNull(idx)) }

    private fun buildScenarioState(scenario: MockScenario): DraftUiState {
        val now = System.currentTimeMillis()
        return when (scenario) {
            MockScenario.EmptyDraft -> DraftUiState(
                scanState = ScanState.Idle,
                draftPhase = DraftPhase.BanPhase,
                bans = emptyBans(),
                allies = teamSlots(TeamSide.Ally),
                enemies = teamSlots(TeamSide.Enemy),
                recommendations = listOf(
                    rec(92, "Valentina", "Mage", 0.91f, 0.70f, 0.78f, 0.85f, 0.94f, 0.90f, 0.12f, listOf("Safe Blind Pick", "S-Tier Meta"), emptyList()),
                    rec(98, "Fredrinn", "Tank/Fighter", 0.88f, 0.68f, 0.82f, 0.89f, 0.90f, 0.80f, 0.14f, listOf("Flex Jungle/EXP", "Frontline"), emptyList()),
                    rec(114, "Novaria", "Mage", 0.85f, 0.66f, 0.74f, 0.80f, 0.89f, 0.75f, 0.18f, listOf("Long-Range Poke", "Vision Control"), emptyList())
                ),
                teamWarnings = listOf("Ban phase active — prioritize denying S-tier assassins"),
                activeScenario = scenario,
                lastUpdatedMs = now
            )

            MockScenario.PartialDraft -> {
                val allies = teamSlots(TeamSide.Ally, 92, 98)
                val enemies = teamSlots(TeamSide.Enemy, 17, 105)
                DraftUiState(
                    scanState = ScanState.Idle,
                    draftPhase = DraftPhase.MidPick,
                    bans = emptyBans(48, 84, 110, 120, 112, 114),
                    allies = allies,
                    enemies = enemies,
                    recommendations = sampleRecommendationsFor(allies, enemies),
                    teamWarnings = computeWarnings(allies),
                    activeScenario = scenario,
                    lastUpdatedMs = now
                )
            }

            MockScenario.FullDraft -> {
                val allies = teamSlots(TeamSide.Ally, 102, 92, 98, 105, 26)
                val enemies = teamSlots(TeamSide.Enemy, 6, 17, 108, 64, 112)
                DraftUiState(
                    scanState = ScanState.Detected,
                    draftPhase = DraftPhase.Complete,
                    bans = emptyBans(48, 84, 110, 120, 114, 116, 43, 118, 10, 85),
                    allies = allies,
                    enemies = enemies,
                    recommendations = sampleRecommendationsFor(allies, enemies),
                    teamWarnings = listOf("Balanced Physical/Magic profile", "Khufra counters Fanny dive"),
                    statusMessage = "All 10 draft picks locked",
                    activeScenario = scenario,
                    lastUpdatedMs = now
                )
            }

            MockScenario.Scanning -> DraftUiState(
                scanState = ScanState.Scanning,
                draftPhase = DraftPhase.EarlyPick,
                bans = emptyBans(48, 84, 110, 120),
                allies = teamSlots(TeamSide.Ally, 92),
                enemies = teamSlots(TeamSide.Enemy, 17),
                recommendations = sampleRecommendationsFor(
                    teamSlots(TeamSide.Ally, 92),
                    teamSlots(TeamSide.Enemy, 17)
                ),
                statusMessage = "Capturing screen ROIs...",
                activeScenario = scenario,
                lastUpdatedMs = now
            )

            MockScenario.UncertainDetection -> {
                val allies = teamSlots(TeamSide.Ally, 92, 98)
                val enemies = teamSlots(TeamSide.Enemy, 17).map { slot ->
                    if (slot.slotIndex == 1) {
                        slot.copy(
                            heroId = 84,
                            heroName = "Ling?",
                            role = "Assassin",
                            detectedRawText = "L1ng_",
                            confidence = 0.72f,
                            isUncertain = true
                        )
                    } else {
                        slot
                    }
                }
                DraftUiState(
                    scanState = ScanState.Review,
                    draftPhase = DraftPhase.MidPick,
                    bans = emptyBans(48, 110, 120, 114),
                    allies = allies,
                    enemies = enemies,
                    recommendations = sampleRecommendationsFor(allies, enemies),
                    pendingReview = ScanReviewItem(
                        team = TeamSide.Enemy,
                        slotIndex = 1,
                        rawOcrText = "L1ng_",
                        confidence = 0.72f,
                        candidates = listOfNotNull(heroById[84], heroById[110], heroById[43])
                    ),
                    statusMessage = "Low OCR confidence (72%) on Enemy Slot 2",
                    activeScenario = scenario,
                    lastUpdatedMs = now
                )
            }

            MockScenario.ScanReview -> {
                val allies = teamSlots(TeamSide.Ally, 102, 92)
                val enemies = teamSlots(TeamSide.Enemy, 17, 105).map { slot ->
                    if (slot.slotIndex == 2) {
                        slot.copy(
                            heroId = 64,
                            heroName = "Harith?",
                            role = "Mage",
                            detectedRawText = "Har1lh",
                            confidence = 0.68f,
                            isUncertain = true
                        )
                    } else {
                        slot
                    }
                }
                DraftUiState(
                    scanState = ScanState.Review,
                    draftPhase = DraftPhase.LatePick,
                    bans = emptyBans(48, 84, 110, 120, 112, 114),
                    allies = allies,
                    enemies = enemies,
                    recommendations = sampleRecommendationsFor(allies, enemies),
                    pendingReview = ScanReviewItem(
                        team = TeamSide.Enemy,
                        slotIndex = 2,
                        rawOcrText = "Har1lh",
                        confidence = 0.68f,
                        candidates = listOfNotNull(heroById[64], heroById[108], heroById[114])
                    ),
                    statusMessage = "Confirm candidate for Enemy Slot 3",
                    activeScenario = scenario,
                    lastUpdatedMs = now
                )
            }

            MockScenario.ScanFailed -> DraftUiState(
                scanState = ScanState.Failed,
                draftPhase = DraftPhase.MidPick,
                bans = emptyBans(48, 84, 110, 120),
                allies = teamSlots(TeamSide.Ally, 92, 98),
                enemies = teamSlots(TeamSide.Enemy, 17),
                recommendations = sampleRecommendationsFor(
                    teamSlots(TeamSide.Ally, 92, 98),
                    teamSlots(TeamSide.Enemy, 17)
                ),
                teamWarnings = listOf("Screen obscured or display timeout — tap Retry or override manually"),
                statusMessage = "Capture blocked or ROI unreadable",
                activeScenario = scenario,
                lastUpdatedMs = now
            )

            MockScenario.MonitoringPaused -> DraftUiState(
                scanState = ScanState.Paused,
                draftPhase = DraftPhase.MidPick,
                bans = emptyBans(48, 84, 110, 120),
                allies = teamSlots(TeamSide.Ally, 92, 98),
                enemies = teamSlots(TeamSide.Enemy, 17, 105),
                recommendations = sampleRecommendationsFor(
                    teamSlots(TeamSide.Ally, 92, 98),
                    teamSlots(TeamSide.Enemy, 17, 105)
                ),
                statusMessage = "Auto-monitoring paused to save battery",
                activeScenario = scenario,
                lastUpdatedMs = now
            )
        }
    }

    private fun computeWarnings(allies: List<HeroSlot>): List<String> {
        val picked = allies.mapNotNull { it.heroId?.let(heroById::get) }
        val warnings = mutableListOf<String>()
        if (picked.none { it.role.contains("Tank") || it.role.contains("Support") }) {
            warnings += "Missing frontline Tank / Roam initiation"
        }
        val physicalCount = picked.count { it.damageType == "Physical" }
        if (physicalCount >= 3 && picked.none { it.damageType == "Magic" }) {
            warnings += "Heavy Physical profile — add Magic damage"
        }
        if (picked.none { it.lane == "Gold" }) {
            warnings += "Need Gold Lane scaling carry"
        }
        return warnings
    }

    private fun sampleRecommendationsFor(
        allies: List<HeroSlot>,
        enemies: List<HeroSlot>
    ): List<DraftRecommendation> {
        val takenIds = (allies + enemies).mapNotNull { it.heroId }.toSet()
        val pool = listOf(
            rec(102, "Khufra", "Tank", 0.94f, 0.96f, 0.85f, 0.91f, 0.88f, 1.0f, 0.14f, listOf("Anti-Dash", "AOE Setter", "My Pool"), listOf("Fanny", "Ling")),
            rec(10, "Franco", "Tank", 0.87f, 0.91f, 0.72f, 0.82f, 0.76f, 0.45f, 0.18f, listOf("Suppress CC", "Pick-Off"), listOf("Fanny", "Harith")),
            rec(64, "Harith", "Mage/Gold", 0.86f, 0.79f, 0.84f, 0.90f, 0.92f, 0.60f, 0.22f, listOf("Magic Balance", "High Mobility"), listOf("Tigreal")),
            rec(48, "Diggie", "Support", 0.84f, 0.89f, 0.76f, 0.74f, 0.93f, 0.95f, 0.10f, listOf("CC Cleanse", "Anti-Setter"), listOf("Tigreal", "Atlas")),
            rec(105, "Beatrix", "Marksman", 0.81f, 0.74f, 0.80f, 0.88f, 0.83f, 0.55f, 0.20f, listOf("Gold Carry", "Wave Clear"), emptyList())
        )
        return pool.filterNot { it.heroId in takenIds }.take(4)
    }

    private fun rec(
        heroId: Int,
        name: String,
        role: String,
        total: Float,
        counter: Float,
        synergy: Float,
        balance: Float,
        meta: Float,
        pool: Float,
        risk: Float,
        tags: List<String>,
        counters: List<String>
    ): DraftRecommendation = DraftRecommendation(
        heroId = heroId,
        heroName = name,
        role = role,
        totalScore = total,
        counterScore = counter,
        synergyScore = synergy,
        compBalanceScore = balance,
        metaScore = meta,
        poolScore = pool,
        lookaheadRisk = risk,
        reasonTags = tags,
        countersTargets = counters
    )
}
