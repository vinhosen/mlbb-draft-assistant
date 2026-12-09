use crate::models::LiveStatsPatch;
use reqwest::Client;
use serde_json::Value;
use std::collections::HashMap;
use std::time::Duration;

fn normalize_rate(raw: f64) -> Option<f64> {
    if !raw.is_finite() || raw < 0.0 {
        return None;
    }
    let scaled = if raw > 1.0 && raw <= 100.0 {
        raw / 100.0
    } else {
        raw
    };
    if (0.0..=1.0).contains(&scaled) {
        Some((scaled * 10_000.0).round() / 10_000.0)
    } else {
        None
    }
}

fn parse_percent_field(value: &Value) -> Option<f64> {
    match value {
        Value::Number(num) => num.as_f64().and_then(normalize_rate),
        Value::String(s) => s
            .trim()
            .trim_end_matches('%')
            .parse::<f64>()
            .ok()
            .and_then(normalize_rate),
        _ => None,
    }
}

/// Attempts to fetch live hero stats from Layer 2 community endpoints.
/// Returns an empty map gracefully when offline or rate-limited so Layer 3 baseline keeps working.
pub async fn fetch_live_stats_patches() -> HashMap<String, LiveStatsPatch> {
    let client = match Client::builder()
        .timeout(Duration::from_secs(10))
        .user_agent("mlbb-draft-assistant-meta-cli/0.2")
        .build()
    {
        Ok(c) => c,
        Err(_) => return HashMap::new(),
    };

    let endpoints = [
        "https://mlbb-stats.ridwaanhall.com/api/hero-rank/?days=1&rank=mythic&size=150&index=1&sort_field=win_rate&sort_order=desc",
        "https://apiclay.com/api/mlbbgg/heroes",
    ];

    for url in endpoints {
        if let Ok(resp) = client.get(url).send().await {
            if !resp.status().is_success() {
                continue;
            }
            if let Ok(json) = resp.json::<Value>().await {
                let parsed = extract_patches_from_json(&json);
                if !parsed.is_empty() {
                    println!(
                        "[sources] Fetched {} live hero stat patches from {}",
                        parsed.len(),
                        url
                    );
                    return parsed;
                }
            }
        }
    }

    println!("[sources] Live endpoints unavailable or rate-limited; using curated baseline + Layer 3 rules.");
    HashMap::new()
}

fn extract_patches_from_json(root: &Value) -> HashMap<String, LiveStatsPatch> {
    let mut patches = HashMap::new();
    let candidates = root
        .get("data")
        .and_then(|d| d.get("records").or(Some(d)))
        .or_else(|| root.as_array().map(|_| root));

    let Some(items) = candidates.and_then(|v| v.as_array()) else {
        return patches;
    };

    for item in items {
        let data_obj = item.get("data").unwrap_or(item);
        let name_opt = data_obj
            .get("hero")
            .and_then(|h| h.get("data").unwrap_or(h).get("name"))
            .or_else(|| data_obj.get("name"))
            .or_else(|| data_obj.get("hero_name"))
            .and_then(|v| v.as_str());

        let Some(name) = name_opt else {
            continue;
        };

        let win_rate = data_obj
            .get("main_hero_win_rate")
            .or_else(|| data_obj.get("win_rate"))
            .and_then(parse_percent_field);
        let pick_rate = data_obj
            .get("main_hero_appearance_rate")
            .or_else(|| data_obj.get("pick_rate"))
            .and_then(parse_percent_field);
        let ban_rate = data_obj
            .get("main_hero_ban_rate")
            .or_else(|| data_obj.get("ban_rate"))
            .and_then(parse_percent_field);

        if win_rate.is_some() || pick_rate.is_some() || ban_rate.is_some() {
            patches.insert(
                name.trim().to_lowercase(),
                LiveStatsPatch {
                    win_rate,
                    pick_rate,
                    ban_rate,
                },
            );
        }
    }

    patches
}
