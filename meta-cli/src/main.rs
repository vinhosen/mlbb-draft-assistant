use serde::{Deserialize, Serialize};
use std::collections::HashSet;
use std::env;
use std::fs;
use std::path::PathBuf;
use std::process;

#[derive(Debug, Clone, Deserialize, Serialize)]
pub struct ScoreDelta {
    pub hero_id: u32,
    pub score_delta: f64,
}

#[derive(Debug, Clone, Deserialize, Serialize)]
pub struct HeroStats {
    pub win_rate: f64,
    pub pick_rate: f64,
    pub ban_rate: f64,
}

#[derive(Debug, Clone, Deserialize, Serialize)]
pub struct HeroMetaEntry {
    pub id: u32,
    pub name: String,
    pub aliases: Vec<String>,
    pub roles: Vec<String>,
    pub lanes: Vec<String>,
    pub damage_type: String,
    pub power_spike: String,
    pub stats: HeroStats,
    pub counters: Vec<ScoreDelta>,
    pub countered_by: Vec<ScoreDelta>,
    pub synergies: Vec<ScoreDelta>,
    pub mechanic_tags: Vec<String>,
}

#[derive(Debug, Clone, Deserialize, Serialize)]
pub struct HeroesMeta {
    pub schema_version: String,
    pub updated_at: String,
    pub patch_version: String,
    pub rank_tier: String,
    pub heroes: Vec<HeroMetaEntry>,
}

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

struct CliConfig {
    validate_only: bool,
    input: PathBuf,
    min_heroes: usize,
}

fn parse_args() -> Result<CliConfig, String> {
    let mut validate_only = false;
    let mut input = PathBuf::from("data/heroes_meta.json");
    let mut min_heroes: usize = 1;

    let mut args = env::args().skip(1);
    while let Some(arg) = args.next() {
        match arg.as_str() {
            "--validate-only" => validate_only = true,
            "--input" => {
                let value = args
                    .next()
                    .ok_or_else(|| "--input requires a file path".to_string())?;
                input = PathBuf::from(value);
            }
            "--min-heroes" => {
                let value = args
                    .next()
                    .ok_or_else(|| "--min-heroes requires an integer".to_string())?;
                min_heroes = value
                    .parse::<usize>()
                    .map_err(|_| format!("invalid --min-heroes value: {value}"))?;
            }
            "--help" | "-h" => {
                println!(
                    "Usage: meta-cli [--validate-only] [--input <path>] [--min-heroes <n>]"
                );
                process::exit(0);
            }
            other => return Err(format!("unknown argument: {other}")),
        }
    }

    Ok(CliConfig {
        validate_only,
        input,
        min_heroes,
    })
}

fn main() {
    let config = match parse_args() {
        Ok(cfg) => cfg,
        Err(err) => {
            eprintln!("Argument error: {err}");
            process::exit(2);
        }
    };

    let raw = match fs::read_to_string(&config.input) {
        Ok(content) => content,
        Err(err) => {
            eprintln!("Failed to read {}: {err}", config.input.display());
            process::exit(1);
        }
    };

    let meta: HeroesMeta = match serde_json::from_str(&raw) {
        Ok(parsed) => parsed,
        Err(err) => {
            eprintln!("Invalid JSON schema in {}: {err}", config.input.display());
            process::exit(1);
        }
    };

    if let Err(err) = validate_heroes_meta(&meta, config.min_heroes) {
        eprintln!("Validation failed: {err}");
        process::exit(1);
    }

    let mode = if config.validate_only {
        "validate-only"
    } else {
        "phase0-validate"
    };
    println!(
        "[{mode}] OK: {} heroes validated (patch {}, tier {}).",
        meta.heroes.len(),
        meta.patch_version,
        meta.rank_tier
    );
}

#[cfg(test)]
mod tests {
    use super::*;

    fn sample_meta() -> HeroesMeta {
        let seed = include_str!("../../data/heroes_meta.json");
        serde_json::from_str(seed).expect("seed heroes_meta.json should parse")
    }

    #[test]
    fn seed_heroes_meta_passes_validation() {
        let meta = sample_meta();
        assert!(validate_heroes_meta(&meta, 1).is_ok());
    }

    #[test]
    fn out_of_range_win_rate_fails_validation() {
        let mut meta = sample_meta();
        meta.heroes[0].stats.win_rate = 1.25;
        let err = validate_heroes_meta(&meta, 1).unwrap_err();
        assert!(err.contains("win_rate"));
    }

    #[test]
    fn dangling_counter_hero_id_fails_validation() {
        let mut meta = sample_meta();
        meta.heroes[0].counters.push(ScoreDelta {
            hero_id: 999999,
            score_delta: 0.1,
        });
        let err = validate_heroes_meta(&meta, 1).unwrap_err();
        assert!(err.contains("999999"));
    }

    #[test]
    fn duplicate_hero_id_fails_validation() {
        let mut meta = sample_meta();
        let dup = meta.heroes[0].clone();
        meta.heroes.push(dup);
        let err = validate_heroes_meta(&meta, 1).unwrap_err();
        assert!(err.contains("duplicate hero id"));
    }
}
