use serde::{Deserialize, Serialize};
use thiserror::Error;

/// Minimal status payload preserved from Phase 0 contract.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[cfg_attr(not(target_arch = "wasm32"), derive(uniffi::Record))]
pub struct DraftStatus {
    pub active: bool,
    pub slots_filled: u8,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[cfg_attr(not(target_arch = "wasm32"), derive(uniffi::Enum))]
#[repr(u8)]
pub enum ScanState {
    Idle = 0,
    Scanning = 1,
    Detected = 2,
    Review = 3,
    Failed = 4,
    Paused = 5,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[cfg_attr(not(target_arch = "wasm32"), derive(uniffi::Enum))]
pub enum TeamSide {
    Ally,
    Enemy,
    Ban,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[cfg_attr(not(target_arch = "wasm32"), derive(uniffi::Enum))]
pub enum DraftPhase {
    BanPhase,
    EarlyPick,
    MidPick,
    LatePick,
    Complete,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[cfg_attr(not(target_arch = "wasm32"), derive(uniffi::Record))]
pub struct CalibrationRoi {
    pub left: f32,
    pub top: f32,
    pub right: f32,
    pub bottom: f32,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[cfg_attr(not(target_arch = "wasm32"), derive(uniffi::Record))]
pub struct DraftRequest {
    pub allies: Vec<u32>,
    pub enemies: Vec<u32>,
    pub bans: Vec<u32>,
    pub favorite_hero_ids: Vec<u32>,
    pub preferred_lanes: Vec<String>,
    pub prioritize_pool: bool,
    pub top_n: u32,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[cfg_attr(not(target_arch = "wasm32"), derive(uniffi::Record))]
pub struct DraftRecommendation {
    pub hero_id: u32,
    pub hero_name: String,
    pub role: String,
    pub lane: String,
    pub damage_type: String,
    pub tier: String,
    pub total_score: f32,
    pub counter_score: f32,
    pub synergy_score: f32,
    pub comp_balance_score: f32,
    pub meta_score: f32,
    pub pool_score: f32,
    pub lookahead_risk: f32,
    pub reason_tags: Vec<String>,
    pub counters_targets: Vec<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[cfg_attr(not(target_arch = "wasm32"), derive(uniffi::Record))]
pub struct DraftEvaluation {
    pub draft_phase: DraftPhase,
    pub recommendations: Vec<DraftRecommendation>,
    pub team_warnings: Vec<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[cfg_attr(not(target_arch = "wasm32"), derive(uniffi::Record))]
pub struct MatchResult {
    pub hero_id: Option<u32>,
    pub hero_name: Option<String>,
    pub raw_text: String,
    pub confidence: f32,
    pub is_uncertain: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[cfg_attr(not(target_arch = "wasm32"), derive(uniffi::Record))]
pub struct HeroSummary {
    pub id: u32,
    pub name: String,
    pub aliases: Vec<String>,
    pub roles: Vec<String>,
    pub lanes: Vec<String>,
    pub damage_type: String,
    pub power_spike: String,
    pub win_rate: f32,
    pub pick_rate: f32,
    pub ban_rate: f32,
    pub tier: String,
    pub mechanic_tags: Vec<String>,
}

#[derive(Debug, Error)]
#[cfg_attr(not(target_arch = "wasm32"), derive(uniffi::Error))]
pub enum EngineError {
    #[error("Invalid meta JSON: {reason}")]
    InvalidMetaJson { reason: String },
}

#[derive(Debug, Clone, Deserialize, Serialize)]
pub struct ScoreDelta {
    pub hero_id: u32,
    pub score_delta: f32,
}

#[derive(Debug, Clone, Deserialize, Serialize)]
pub struct HeroStats {
    pub win_rate: f32,
    pub pick_rate: f32,
    pub ban_rate: f32,
}

#[derive(Debug, Clone, Deserialize, Serialize)]
pub struct HeroMetaEntry {
    pub id: u32,
    pub name: String,
    #[serde(default)]
    pub aliases: Vec<String>,
    pub roles: Vec<String>,
    pub lanes: Vec<String>,
    pub damage_type: String,
    pub power_spike: String,
    pub stats: HeroStats,
    #[serde(default)]
    pub counters: Vec<ScoreDelta>,
    #[serde(default)]
    pub countered_by: Vec<ScoreDelta>,
    #[serde(default)]
    pub synergies: Vec<ScoreDelta>,
    #[serde(default)]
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

pub fn compute_tier(win_rate: f32, ban_rate: f32) -> &'static str {
    let meta_power = (win_rate - 0.45) * 4.0 + ban_rate * 0.8;
    if meta_power >= 0.42 || ban_rate >= 0.20 {
        "S"
    } else if meta_power >= 0.25 {
        "A"
    } else {
        "B"
    }
}
