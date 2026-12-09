use crate::models::{HeroesMeta, ScoreDelta};
use std::collections::HashSet;

fn validate_rate(label: &str, hero_id: u32, value: f64) -> Result<(), String> {
    if !value.is_finite() || !(0.0..=1.0).contains(&value) {
        return Err(format!(
            "hero {hero_id}: {label} ({value}) must be finite and within [0.0, 1.0]"
        ));
    }
    Ok(())
}

fn validate_deltas(
    relation: &str,
    hero_id: u32,
    deltas: &[ScoreDelta],
    known_ids: &HashSet<u32>,
) -> Result<(), String> {
    for delta in deltas {
        if !known_ids.contains(&delta.hero_id) {
            return Err(format!(
                "hero {hero_id}: {relation} references unknown hero_id {}",
                delta.hero_id
            ));
        }
        if !delta.score_delta.is_finite() || !(-1.0..=1.0).contains(&delta.score_delta) {
            return Err(format!(
                "hero {hero_id}: {relation} score_delta ({}) must be finite and within [-1.0, 1.0]",
                delta.score_delta
            ));
        }
    }
    Ok(())
}

pub fn validate_heroes_meta(meta: &HeroesMeta, min_heroes: usize) -> Result<(), String> {
    if meta.schema_version.trim().is_empty() {
        return Err("schema_version must not be empty".to_string());
    }
    if meta.updated_at.trim().is_empty() {
        return Err("updated_at must not be empty".to_string());
    }
    if meta.patch_version.trim().is_empty() {
        return Err("patch_version must not be empty".to_string());
    }
    if meta.rank_tier.trim().is_empty() {
        return Err("rank_tier must not be empty".to_string());
    }
    if meta.heroes.len() < min_heroes {
        return Err(format!(
            "heroes count ({}) is below required minimum ({min_heroes})",
            meta.heroes.len()
        ));
    }

    let mut known_ids = HashSet::with_capacity(meta.heroes.len());
    for hero in &meta.heroes {
        if hero.name.trim().is_empty() {
            return Err(format!("hero {}: name must not be empty", hero.id));
        }
        if hero.roles.is_empty() || hero.lanes.is_empty() {
            return Err(format!(
                "hero {}: roles and lanes must not be empty",
                hero.id
            ));
        }
        if !known_ids.insert(hero.id) {
            return Err(format!("duplicate hero id {}", hero.id));
        }
    }

    for hero in &meta.heroes {
        validate_rate("win_rate", hero.id, hero.stats.win_rate)?;
        validate_rate("pick_rate", hero.id, hero.stats.pick_rate)?;
        validate_rate("ban_rate", hero.id, hero.stats.ban_rate)?;
        validate_deltas("counters", hero.id, &hero.counters, &known_ids)?;
        validate_deltas("countered_by", hero.id, &hero.countered_by, &known_ids)?;
        validate_deltas("synergies", hero.id, &hero.synergies, &known_ids)?;
    }

    Ok(())
}
