mod baseline;
mod merger;
mod models;
mod sources;
mod validator;

use baseline::build_baseline_heroes;
use chrono::{SecondsFormat, Utc};
use merger::merge_dataset;
use models::{HeroesMeta, MechanicsFile};
use sources::fetch_live_stats_patches;
use std::collections::HashMap;
use std::env;
use std::fs;
use std::path::{Path, PathBuf};
use std::process;
use validator::validate_heroes_meta;

struct CliConfig {
    validate_only: bool,
    offline: bool,
    input: PathBuf,
    mechanics: PathBuf,
    output: PathBuf,
    min_heroes: usize,
}

fn parse_args() -> Result<CliConfig, String> {
    let mut validate_only = false;
    let mut offline = false;
    let mut input = PathBuf::from("data/heroes_meta.json");
    let mut mechanics = PathBuf::from("data/mechanics.json");
    let mut output = PathBuf::from("data/heroes_meta.json");
    let mut min_heroes: usize = 100;

    let mut args = env::args().skip(1);
    while let Some(arg) = args.next() {
        match arg.as_str() {
            "--validate-only" => validate_only = true,
            "--offline" => offline = true,
            "--input" => {
                let value = args
                    .next()
                    .ok_or_else(|| "--input requires a file path".to_string())?;
                input = PathBuf::from(value);
            }
            "--mechanics" => {
                let value = args
                    .next()
                    .ok_or_else(|| "--mechanics requires a file path".to_string())?;
                mechanics = PathBuf::from(value);
            }
            "--output" => {
                let value = args
                    .next()
                    .ok_or_else(|| "--output requires a file path".to_string())?;
                output = PathBuf::from(value);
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
                    "Usage: meta-cli [--validate-only] [--offline] [--input <path>] [--mechanics <path>] [--output <path>] [--min-heroes <n>]"
                );
                process::exit(0);
            }
            other => return Err(format!("unknown argument: {other}")),
        }
    }

    Ok(CliConfig {
        validate_only,
        offline,
        input,
        mechanics,
        output,
        min_heroes,
    })
}

fn write_atomic_validated(path: &Path, meta: &HeroesMeta, min_heroes: usize) -> Result<(), String> {
    let serialized =
        serde_json::to_string_pretty(meta).map_err(|e| format!("JSON serialize error: {e}"))?;
    let mut tmp_name = path.as_os_str().to_os_string();
    tmp_name.push(".tmp");
    let tmp_path = PathBuf::from(tmp_name);

    fs::write(&tmp_path, format!("{serialized}\n"))
        .map_err(|e| format!("Failed writing temp file {}: {e}", tmp_path.display()))?;

    let check_raw = fs::read_to_string(&tmp_path)
        .map_err(|e| format!("Failed re-reading temp file {}: {e}", tmp_path.display()))?;
    let reparsed: HeroesMeta = serde_json::from_str(&check_raw)
        .map_err(|e| format!("Temp JSON re-parse failed: {e}"))?;
    validate_heroes_meta(&reparsed, min_heroes)?;

    fs::rename(&tmp_path, path)
        .map_err(|e| format!("Failed atomic rename to {}: {e}", path.display()))?;
    Ok(())
}

#[tokio::main]
async fn main() {
    let config = match parse_args() {
        Ok(cfg) => cfg,
        Err(err) => {
            eprintln!("Argument error: {err}");
            process::exit(2);
        }
    };

    if config.validate_only {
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
        println!(
            "[validate-only] OK: {} heroes validated (patch {}, tier {}).",
            meta.heroes.len(),
            meta.patch_version,
            meta.rank_tier
        );
        return;
    }

    let mechanics_opt: Option<MechanicsFile> = fs::read_to_string(&config.mechanics)
        .ok()
        .and_then(|raw| serde_json::from_str::<MechanicsFile>(&raw).ok());

    let live_patches = if config.offline {
        HashMap::new()
    } else {
        fetch_live_stats_patches().await
    };

    let merged_heroes = merge_dataset(build_baseline_heroes(), &live_patches, mechanics_opt.as_ref());
    let meta = HeroesMeta {
        schema_version: "1.2.0".to_string(),
        updated_at: Utc::now().to_rfc3339_opts(SecondsFormat::Secs, true),
        patch_version: "1.9.32".to_string(),
        rank_tier: "mythic_plus".to_string(),
        heroes: merged_heroes,
    };

    if let Err(err) = validate_heroes_meta(&meta, config.min_heroes) {
        eprintln!("Generated meta failed validation (aborting without overwrite): {err}");
        process::exit(1);
    }

    if let Err(err) = write_atomic_validated(&config.output, &meta, config.min_heroes) {
        eprintln!("Atomic write failed: {err}");
        process::exit(1);
    }

    println!(
        "[meta-cli] Updated {} with {} validated heroes (patch {}, tier {}).",
        config.output.display(),
        meta.heroes.len(),
        meta.patch_version,
        meta.rank_tier
    );
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::models::ScoreDelta;

    #[test]
    fn baseline_contains_at_least_100_valid_heroes() {
        let mech: MechanicsFile =
            serde_json::from_str(include_str!("../../data/mechanics.json")).expect("mechanics");
        let heroes = merge_dataset(build_baseline_heroes(), &HashMap::new(), Some(&mech));
        let meta = HeroesMeta {
            schema_version: "1.2.0".to_string(),
            updated_at: "2026-12-09T04:00:00Z".to_string(),
            patch_version: "1.9.32".to_string(),
            rank_tier: "mythic_plus".to_string(),
            heroes,
        };
        assert!(meta.heroes.len() >= 100);
        assert!(validate_heroes_meta(&meta, 100).is_ok());
    }

    #[test]
    fn invalid_win_rate_and_dangling_id_are_rejected() {
        let heroes = build_baseline_heroes();
        let mut bad_rate = HeroesMeta {
            schema_version: "1.2.0".to_string(),
            updated_at: "2026-12-09T04:00:00Z".to_string(),
            patch_version: "1.9.32".to_string(),
            rank_tier: "mythic_plus".to_string(),
            heroes: heroes.clone(),
        };
        bad_rate.heroes[0].stats.win_rate = 1.5;
        assert!(validate_heroes_meta(&bad_rate, 100).is_err());

        let mut dangling = HeroesMeta {
            schema_version: "1.2.0".to_string(),
            updated_at: "2026-12-09T04:00:00Z".to_string(),
            patch_version: "1.9.32".to_string(),
            rank_tier: "mythic_plus".to_string(),
            heroes,
        };
        dangling.heroes[0].counters.push(ScoreDelta {
            hero_id: 999999,
            score_delta: 0.1,
        });
        assert!(validate_heroes_meta(&dangling, 100).is_err());
    }
}
