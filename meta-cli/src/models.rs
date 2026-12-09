use serde::{Deserialize, Serialize};
use std::collections::HashMap;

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

#[derive(Debug, Clone, Deserialize)]
pub struct HeroMechanicOverride {
    #[serde(default)]
    pub tags: Vec<String>,
    #[serde(default)]
    pub hard_counters: Vec<String>,
}

#[derive(Debug, Clone, Deserialize)]
pub struct MechanicsFile {
    #[serde(default)]
    pub heroes: HashMap<String, HeroMechanicOverride>,
}

#[derive(Debug, Clone)]
pub struct LiveStatsPatch {
    pub win_rate: Option<f64>,
    pub pick_rate: Option<f64>,
    pub ban_rate: Option<f64>,
}
