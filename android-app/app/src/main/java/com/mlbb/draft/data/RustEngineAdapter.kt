package com.mlbb.draft.data

import com.mlbb.draft.bridge.DraftEngine
import com.mlbb.draft.bridge.DraftPhase as BridgePhase
import com.mlbb.draft.bridge.DraftRequest
import com.mlbb.draft.bridge.MatchResult

class RustEngineAdapter(initialMetaJson: String) {
    @Volatile
    private var engine: DraftEngine? = createEngineSafely(initialMetaJson)

    @Volatile
    var isNativeReady: Boolean = engine != null
        private set

    fun hotReload(metaJson: String): Boolean {
        val next = createEngineSafely(metaJson) ?: return false
        engine?.close()
        engine = next
        isNativeReady = true
        return true
    }

    fun getHeroCatalog(): List<HeroCatalogEntry> {
        val current = engine ?: return emptyList()
        return runCatching {
            current.getHeroes().map { h ->
                HeroCatalogEntry(
                    id = h.id.toInt(),
                    name = h.name,
                    role = h.roles.joinToString("/"),
                    lane = h.lanes.joinToString("/"),
                    damageType = h.damageType,
                    tier = h.tier
                )
            }
        }.getOrDefault(emptyList())
    }

    fun matchHeroName(ocrRaw: String): MatchResult? {
        val current = engine ?: return null
        return runCatching { current.matchHeroName(ocrRaw) }.getOrNull()
    }

    fun hasFrameChanged(prevBuf: ByteArray, currBuf: ByteArray): Boolean {
        val current = engine ?: return true
        return runCatching { current.hasFrameChanged(prevBuf, currBuf) }.getOrDefault(true)
    }

    fun evaluateDraft(
        allies: List<Int>,
        enemies: List<Int>,
        bans: List<Int>,
        favoriteHeroIds: Set<Int>,
        prioritizePool: Boolean = true,
        topN: Int = 5
    ): Pair<DraftPhase, Pair<List<DraftRecommendation>, List<String>>>? {
        val current = engine ?: return null
        return runCatching {
            val request = DraftRequest(
                allies = allies.map { it.toUInt() },
                enemies = enemies.map { it.toUInt() },
                bans = bans.map { it.toUInt() },
                favoriteHeroIds = favoriteHeroIds.map { it.toUInt() },
                preferredLanes = emptyList(),
                prioritizePool = prioritizePool,
                topN = topN.toUInt()
            )
            val eval = current.evaluateDraft(request)
            val phase = when (eval.draftPhase) {
                BridgePhase.BAN_PHASE -> DraftPhase.BanPhase
                BridgePhase.EARLY_PICK -> DraftPhase.EarlyPick
                BridgePhase.MID_PICK -> DraftPhase.MidPick
                BridgePhase.LATE_PICK -> DraftPhase.LatePick
                BridgePhase.COMPLETE -> DraftPhase.Complete
            }
            val recs = eval.recommendations.map { r ->
                DraftRecommendation(
                    heroId = r.heroId.toInt(),
                    heroName = r.heroName,
                    role = r.role,
                    totalScore = r.totalScore,
                    counterScore = r.counterScore,
                    synergyScore = r.synergyScore,
                    compBalanceScore = r.compBalanceScore,
                    metaScore = r.metaScore,
                    poolScore = r.poolScore,
                    lookaheadRisk = r.lookaheadRisk,
                    reasonTags = r.reasonTags,
                    countersTargets = r.countersTargets
                )
            }
            phase to (recs to eval.teamWarnings)
        }.getOrNull()
    }

    private fun createEngineSafely(metaJson: String): DraftEngine? {
        return runCatching { DraftEngine(metaJson) }.getOrNull()
    }
}
