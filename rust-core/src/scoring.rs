use crate::models::{
    compute_tier, DraftEvaluation, DraftPhase, DraftRecommendation, DraftRequest, HeroMetaEntry,
};
#[cfg(not(target_arch = "wasm32"))]
use rayon::prelude::*;
use std::collections::{HashMap, HashSet};

#[derive(Debug, Clone, Copy)]
struct PhaseWeights {
    counter: f32,
    synergy: f32,
    comp_balance: f32,
    meta: f32,
    pool: f32,
    lookahead_risk: f32,
}

fn weights_for_phase(phase: DraftPhase) -> PhaseWeights {
    match phase {
        DraftPhase::BanPhase | DraftPhase::EarlyPick => PhaseWeights {
            counter: 0.10,
            synergy: 0.15,
            comp_balance: 0.15,
            meta: 0.35,
            pool: 0.10,
            lookahead_risk: 0.30,
        },
        DraftPhase::MidPick => PhaseWeights {
            counter: 0.25,
            synergy: 0.25,
            comp_balance: 0.20,
            meta: 0.15,
            pool: 0.10,
            lookahead_risk: 0.15,
        },
        DraftPhase::LatePick | DraftPhase::Complete => PhaseWeights {
            counter: 0.40,
            synergy: 0.25,
            comp_balance: 0.25,
            meta: 0.05,
            pool: 0.10,
            lookahead_risk: 0.05,
        },
    }
}

pub fn infer_phase(allies_count: usize, enemies_count: usize, bans_count: usize) -> DraftPhase {
    let total = allies_count + enemies_count;
    if total == 0 && bans_count == 0 {
        DraftPhase::BanPhase
    } else if total >= 10 {
        DraftPhase::Complete
    } else if allies_count < 2 {
        DraftPhase::EarlyPick
    } else if allies_count == 2 {
        DraftPhase::MidPick
    } else {
        DraftPhase::LatePick
    }
}

pub fn evaluate_draft(
    heroes: &[HeroMetaEntry],
    hero_by_id: &HashMap<u32, usize>,
    request: &DraftRequest,
) -> DraftEvaluation {
    let phase = infer_phase(request.allies.len(), request.enemies.len(), request.bans.len());
    let weights = weights_for_phase(phase);

    let taken: HashSet<u32> = request
        .allies
        .iter()
        .chain(request.enemies.iter())
        .chain(request.bans.iter())
        .copied()
        .collect();

    let ally_heroes: Vec<&HeroMetaEntry> = request
        .allies
        .iter()
        .filter_map(|id| hero_by_id.get(id).map(|&idx| &heroes[idx]))
        .collect();
    let enemy_heroes: Vec<&HeroMetaEntry> = request
        .enemies
        .iter()
        .filter_map(|id| hero_by_id.get(id).map(|&idx| &heroes[idx]))
        .collect();

    let fav_set: HashSet<u32> = request.favorite_hero_ids.iter().copied().collect();
    let preferred_lanes: HashSet<String> = request
        .preferred_lanes
        .iter()
        .map(|s| s.to_lowercase())
        .collect();

    let team_warnings = compute_team_warnings(&ally_heroes);
    let enemy_remaining_picks = 5usize.saturating_sub(request.enemies.len());

    let ctx = ScoringContext {
        heroes,
        hero_by_id,
        taken: &taken,
        ally_heroes: &ally_heroes,
        enemy_heroes: &enemy_heroes,
        fav_set: &fav_set,
        preferred_lanes: &preferred_lanes,
        prioritize_pool: request.prioritize_pool,
        enemy_remaining_picks,
        weights,
    };

    #[cfg(not(target_arch = "wasm32"))]
    let mut scored: Vec<DraftRecommendation> = heroes
        .par_iter()
        .filter(|h| !ctx.taken.contains(&h.id))
        .map(|h| score_candidate(h, &ctx))
        .collect();

    #[cfg(target_arch = "wasm32")]
    let mut scored: Vec<DraftRecommendation> = heroes
        .iter()
        .filter(|h| !ctx.taken.contains(&h.id))
        .map(|h| score_candidate(h, &ctx))
        .collect();

    scored.sort_by(|a, b| {
        b.total_score
            .partial_cmp(&a.total_score)
            .unwrap_or(std::cmp::Ordering::Equal)
            .then_with(|| a.hero_name.cmp(&b.hero_name))
    });

    let limit = if request.top_n == 0 {
        5
    } else {
        request.top_n as usize
    };
    scored.truncate(limit);

    DraftEvaluation {
        draft_phase: phase,
        recommendations: scored,
        team_warnings,
    }
}

struct ScoringContext<'a> {
    heroes: &'a [HeroMetaEntry],
    hero_by_id: &'a HashMap<u32, usize>,
    taken: &'a HashSet<u32>,
    ally_heroes: &'a [&'a HeroMetaEntry],
    enemy_heroes: &'a [&'a HeroMetaEntry],
    fav_set: &'a HashSet<u32>,
    preferred_lanes: &'a HashSet<String>,
    prioritize_pool: bool,
    enemy_remaining_picks: usize,
    weights: PhaseWeights,
}

fn has_tag(hero: &HeroMetaEntry, tag: &str) -> bool {
    hero.mechanic_tags.iter().any(|t| t == tag)
}

fn score_candidate(candidate: &HeroMetaEntry, ctx: &ScoringContext<'_>) -> DraftRecommendation {
    let mut reason_tags: Vec<String> = Vec::new();
    let mut counters_targets: Vec<String> = Vec::new();

    // 1. Counter Score [0.0, 1.0]
    let mut counter_acc = 0.50f32;
    let enemy_dash_count = ctx.enemy_heroes.iter().filter(|e| has_tag(e, "dash_heavy")).count();
    let enemy_sustain_count = ctx.enemy_heroes.iter().filter(|e| has_tag(e, "sustain_lifesteal")).count();
    let enemy_tank_count = ctx.enemy_heroes.iter().filter(|e| has_tag(e, "frontline_tank")).count();
    let enemy_setter_count = ctx.enemy_heroes.iter().filter(|e| has_tag(e, "aoe_setter")).count();

    for enemy in ctx.enemy_heroes {
        if let Some(edge) = candidate.counters.iter().find(|c| c.hero_id == enemy.id) {
            counter_acc += edge.score_delta * 2.2;
            counters_targets.push(enemy.name.clone());
        }
        if let Some(edge) = candidate.countered_by.iter().find(|c| c.hero_id == enemy.id) {
            counter_acc += edge.score_delta * 1.8;
        }
    }

    if enemy_dash_count >= 1 && (has_tag(candidate, "anti_dash") || has_tag(candidate, "suppress_cc")) {
        counter_acc += 0.14 * (enemy_dash_count as f32).min(2.0);
        reason_tags.push("Anti-Dash".to_string());
    }
    if enemy_sustain_count >= 1 && has_tag(candidate, "anti_heal") {
        counter_acc += 0.18;
        reason_tags.push("Anti-Heal".to_string());
    }
    if enemy_tank_count >= 1 && (has_tag(candidate, "hp_shred") || candidate.damage_type == "True") {
        counter_acc += 0.16;
        reason_tags.push("Tank Shred".to_string());
    }
    if enemy_setter_count >= 1 && (has_tag(candidate, "cc_cleanse") || has_tag(candidate, "anti_setter")) {
        counter_acc += 0.18;
        reason_tags.push("Anti-Setter".to_string());
    }
    let counter_score = counter_acc.clamp(0.0, 1.0);

    // 2. Synergy Score [0.0, 1.0]
    let mut synergy_acc = 0.50f32;
    let ally_has_setter = ctx.ally_heroes.iter().any(|a| has_tag(a, "aoe_setter"));
    let ally_has_frontline = ctx.ally_heroes.iter().any(|a| has_tag(a, "frontline_tank"));

    for ally in ctx.ally_heroes {
        if let Some(edge) = candidate.synergies.iter().find(|s| s.hero_id == ally.id) {
            synergy_acc += edge.score_delta * 2.4;
            if reason_tags.len() < 3 {
                reason_tags.push(format!("Synergy: {}", ally.name));
            }
        }
    }
    if ally_has_setter && has_tag(candidate, "burst_aoe") {
        synergy_acc += 0.18;
        reason_tags.push("AOE Combo".to_string());
    }
    if ally_has_frontline && (has_tag(candidate, "hyper_carry") || has_tag(candidate, "poke_artillery")) {
        synergy_acc += 0.12;
    }
    let synergy_score = synergy_acc.clamp(0.0, 1.0);

    // 3. Comp Balance Score [0.0, 1.0]
    let mut balance_acc = 0.55f32;
    let physical_allies = ctx.ally_heroes.iter().filter(|a| a.damage_type == "Physical").count();
    let magic_allies = ctx.ally_heroes.iter().filter(|a| a.damage_type == "Magic").count();

    if physical_allies >= 3 && magic_allies == 0 {
        if candidate.damage_type == "Magic" || candidate.damage_type == "Hybrid" {
            balance_acc += 0.40;
            reason_tags.push("Magic Balance".to_string());
        } else if candidate.damage_type == "Physical" {
            balance_acc -= 0.35;
        }
    } else if magic_allies >= 3 && physical_allies == 0 {
        if candidate.damage_type == "Physical" {
            balance_acc += 0.38;
            reason_tags.push("Physical Balance".to_string());
        } else if candidate.damage_type == "Magic" {
            balance_acc -= 0.32;
        }
    }

    let ally_has_tank = ctx.ally_heroes.iter().any(|a| has_tag(a, "frontline_tank"));
    if !ally_has_tank && !ctx.ally_heroes.is_empty() && has_tag(candidate, "frontline_tank") {
        balance_acc += 0.22;
        reason_tags.push("Frontline".to_string());
    }

    let covered_lanes: HashSet<String> = ctx
        .ally_heroes
        .iter()
        .filter_map(|a| a.lanes.first())
        .map(|l| l.to_lowercase())
        .collect();
    let fills_open_lane = candidate
        .lanes
        .iter()
        .any(|l| !covered_lanes.contains(&l.to_lowercase()));
    if fills_open_lane {
        balance_acc += 0.12;
    } else if !ctx.ally_heroes.is_empty() {
        balance_acc -= 0.22;
    }
    let comp_balance_score = balance_acc.clamp(0.0, 1.0);

    // 4. Meta Score [0.0, 1.0]
    let win_norm = ((candidate.stats.win_rate - 0.45) / 0.12).clamp(0.0, 1.0);
    let pick_norm = (candidate.stats.pick_rate / 0.08).clamp(0.0, 1.0);
    let ban_norm = (candidate.stats.ban_rate / 0.35).clamp(0.0, 1.0);
    let meta_score = (0.60 * win_norm + 0.20 * pick_norm + 0.20 * ban_norm).clamp(0.0, 1.0);
    let tier = compute_tier(candidate.stats.win_rate, candidate.stats.ban_rate);
    if tier == "S" && reason_tags.len() < 3 {
        reason_tags.push("S-Tier Meta".to_string());
    }

    // 5. Personal Hero Pool Score [0.0, 1.0]
    let is_favorite = ctx.fav_set.contains(&candidate.id);
    let matches_lane = ctx.preferred_lanes.is_empty()
        || candidate
            .lanes
            .iter()
            .any(|l| ctx.preferred_lanes.contains(&l.to_lowercase()));

    let pool_score = match (is_favorite, matches_lane, ctx.prioritize_pool) {
        (true, _, true) => {
            reason_tags.push("My Pool".to_string());
            1.0
        }
        (true, _, false) => {
            reason_tags.push("My Pool".to_string());
            0.85
        }
        (false, true, true) => 0.45,
        (false, true, false) => 0.55,
        (false, false, true) => 0.10,
        (false, false, false) => 0.25,
    };

    // 6. 1-Ply Lookahead Risk [0.0, 1.0]
    let lookahead_risk = if ctx.enemy_remaining_picks == 0 {
        0.0
    } else {
        let mut open_counter_severity = 0.0f32;
        for edge in &candidate.countered_by {
            if !ctx.taken.contains(&edge.hero_id) && ctx.hero_by_id.contains_key(&edge.hero_id) {
                open_counter_severity += edge.score_delta.abs();
            }
        }
        let open_dash_counters = if has_tag(candidate, "dash_heavy") {
            ctx.heroes
                .iter()
                .filter(|h| !ctx.taken.contains(&h.id) && (has_tag(h, "anti_dash") || has_tag(h, "suppress_cc")))
                .count()
                .min(4) as f32
                * 0.06
        } else {
            0.0
        };
        let scale = (ctx.enemy_remaining_picks as f32 / 5.0).clamp(0.2, 1.0);
        ((open_counter_severity * 1.4 + open_dash_counters) * scale).clamp(0.0, 1.0)
    };

    let w = ctx.weights;
    let raw_total = (w.counter * counter_score)
        + (w.synergy * synergy_score)
        + (w.comp_balance * comp_balance_score)
        + (w.meta * meta_score)
        + (w.pool * pool_score)
        - (w.lookahead_risk * lookahead_risk);

    let total_score = raw_total.clamp(0.0, 1.0);

    if reason_tags.is_empty() {
        reason_tags.push(format!("{} Fit", candidate.lanes.first().map(String::as_str).unwrap_or("Flex")));
    }

    DraftRecommendation {
        hero_id: candidate.id,
        hero_name: candidate.name.clone(),
        role: candidate.roles.join("/"),
        lane: candidate.lanes.join("/"),
        damage_type: candidate.damage_type.clone(),
        tier: tier.to_string(),
        total_score,
        counter_score,
        synergy_score,
        comp_balance_score,
        meta_score,
        pool_score,
        lookahead_risk,
        reason_tags,
        counters_targets,
    }
}

fn compute_team_warnings(allies: &[&HeroMetaEntry]) -> Vec<String> {
    if allies.is_empty() {
        return vec!["No allies locked — prioritize safe blind picks".to_string()];
    }
    let mut warnings = Vec::new();
    let physical = allies.iter().filter(|a| a.damage_type == "Physical").count();
    let magic = allies.iter().filter(|a| a.damage_type == "Magic").count();

    if physical >= 3 && magic == 0 {
        warnings.push("heavy_physical_risk: No Magic damage source yet".to_string());
    }
    if magic >= 3 && physical == 0 {
        warnings.push("heavy_magic_risk: No Physical DPS source yet".to_string());
    }
    if allies.iter().all(|a| !has_tag(a, "frontline_tank")) {
        warnings.push("missing_frontline: Need Tank / Roam initiator".to_string());
    }
    if allies.iter().all(|a| !has_tag(a, "hard_cc") && !has_tag(a, "suppress_cc")) {
        warnings.push("missing_hard_cc: Low teamfight crowd control".to_string());
    }
    warnings
}
