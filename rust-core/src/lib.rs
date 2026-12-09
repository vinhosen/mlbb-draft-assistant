pub mod frame_diff;
pub mod matcher;
pub mod models;
pub mod scoring;

use matcher::HeroMatcher;
use models::{compute_tier, HeroesMeta};
pub use models::{
    CalibrationRoi, DraftEvaluation, DraftPhase, DraftRecommendation, DraftRequest, DraftStatus,
    EngineError, HeroMetaEntry, HeroSummary, MatchResult, ScanState, TeamSide,
};
use std::collections::HashMap;

#[cfg(not(target_arch = "wasm32"))]
uniffi::setup_scaffolding!();

/// Returns the current Rust core engine version string.
#[cfg_attr(not(target_arch = "wasm32"), uniffi::export)]
#[cfg_attr(target_arch = "wasm32", wasm_bindgen::prelude::wasm_bindgen)]
pub fn get_engine_version() -> String {
    "0.2.0-core".to_string()
}

/// Returns the initial empty draft status struct (Phase 0 compatibility export).
#[cfg_attr(not(target_arch = "wasm32"), uniffi::export)]
pub fn get_initial_draft_status() -> DraftStatus {
    DraftStatus {
        active: false,
        slots_filled: 0,
    }
}

#[cfg(target_arch = "wasm32")]
#[wasm_bindgen::prelude::wasm_bindgen]
pub fn get_initial_draft_status_json() -> String {
    let status = get_initial_draft_status();
    serde_json::to_string(&status)
        .unwrap_or_else(|_| r#"{"active":false,"slots_filled":0}"#.to_string())
}

#[cfg_attr(not(target_arch = "wasm32"), derive(uniffi::Object))]
pub struct DraftEngine {
    heroes: Vec<HeroMetaEntry>,
    hero_by_id: HashMap<u32, usize>,
    matcher: HeroMatcher,
}

#[cfg_attr(not(target_arch = "wasm32"), uniffi::export)]
impl DraftEngine {
    #[cfg_attr(not(target_arch = "wasm32"), uniffi::constructor)]
    pub fn new(meta_json: String) -> Result<Self, EngineError> {
        let parsed: HeroesMeta =
            serde_json::from_str(&meta_json).map_err(|e| EngineError::InvalidMetaJson {
                reason: e.to_string(),
            })?;
        if parsed.heroes.is_empty() {
            return Err(EngineError::InvalidMetaJson {
                reason: "heroes array is empty".to_string(),
            });
        }
        let mut hero_by_id = HashMap::with_capacity(parsed.heroes.len());
        for (idx, hero) in parsed.heroes.iter().enumerate() {
            hero_by_id.insert(hero.id, idx);
        }
        let matcher = HeroMatcher::from_heroes(&parsed.heroes);
        Ok(Self {
            heroes: parsed.heroes,
            hero_by_id,
            matcher,
        })
    }

    pub fn get_hero_count(&self) -> u32 {
        self.heroes.len() as u32
    }

    pub fn get_heroes(&self) -> Vec<HeroSummary> {
        self.heroes
            .iter()
            .map(|h| HeroSummary {
                id: h.id,
                name: h.name.clone(),
                aliases: h.aliases.clone(),
                roles: h.roles.clone(),
                lanes: h.lanes.clone(),
                damage_type: h.damage_type.clone(),
                power_spike: h.power_spike.clone(),
                win_rate: h.stats.win_rate,
                pick_rate: h.stats.pick_rate,
                ban_rate: h.stats.ban_rate,
                tier: compute_tier(h.stats.win_rate, h.stats.ban_rate).to_string(),
                mechanic_tags: h.mechanic_tags.clone(),
            })
            .collect()
    }

    pub fn evaluate_draft(&self, request: DraftRequest) -> DraftEvaluation {
        scoring::evaluate_draft(&self.heroes, &self.hero_by_id, &request)
    }

    pub fn match_hero_name(&self, ocr_raw: String) -> MatchResult {
        self.matcher.match_name(&ocr_raw)
    }

    pub fn has_frame_changed(&self, prev_buf: Vec<u8>, curr_buf: Vec<u8>) -> bool {
        frame_diff::has_frame_changed(&prev_buf, &curr_buf)
    }
}

#[cfg(target_arch = "wasm32")]
#[wasm_bindgen::prelude::wasm_bindgen]
pub struct WasmDraftEngine {
    inner: DraftEngine,
}

#[cfg(target_arch = "wasm32")]
#[wasm_bindgen::prelude::wasm_bindgen]
impl WasmDraftEngine {
    #[wasm_bindgen(constructor)]
    pub fn new(meta_json: &str) -> Result<WasmDraftEngine, wasm_bindgen::JsValue> {
        let inner = DraftEngine::new(meta_json.to_string())
            .map_err(|e| wasm_bindgen::JsValue::from_str(&e.to_string()))?;
        Ok(Self { inner })
    }

    pub fn get_hero_count(&self) -> u32 {
        self.inner.get_hero_count()
    }

    pub fn get_heroes_json(&self) -> String {
        serde_json::to_string(&self.inner.get_heroes()).unwrap_or_else(|_| "[]".to_string())
    }

    pub fn evaluate_draft_json(&self, request_json: &str) -> Result<String, wasm_bindgen::JsValue> {
        let request: DraftRequest = serde_json::from_str(request_json)
            .map_err(|e| wasm_bindgen::JsValue::from_str(&format!("Invalid request JSON: {e}")))?;
        let eval = self.inner.evaluate_draft(request);
        serde_json::to_string(&eval)
            .map_err(|e| wasm_bindgen::JsValue::from_str(&format!("Serialize error: {e}")))
    }

    pub fn match_hero_name_json(&self, ocr_raw: &str) -> String {
        let matched = self.inner.match_hero_name(ocr_raw.to_string());
        serde_json::to_string(&matched).unwrap_or_else(|_| "{}".to_string())
    }

    pub fn has_frame_changed(&self, prev_buf: &[u8], curr_buf: &[u8]) -> bool {
        frame_diff::has_frame_changed(prev_buf, curr_buf)
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn load_test_engine() -> DraftEngine {
        let json = include_str!("../../data/heroes_meta.json");
        DraftEngine::new(json.to_string()).expect("seed heroes_meta.json should load")
    }

    #[test]
    fn engine_version_and_hero_count_valid() {
        assert_eq!(get_engine_version(), "0.2.0-core");
        let engine = load_test_engine();
        assert!(engine.get_hero_count() >= 6);
    }

    #[test]
    fn fuzzy_matcher_resolves_noisy_ocr_names() {
        let engine = load_test_engine();
        let exact = engine.match_hero_name("Khufra".to_string());
        assert_eq!(exact.hero_name.as_deref(), Some("Khufra"));
        assert!(!exact.is_uncertain);
        assert!(exact.confidence >= 0.88);

        let noisy = engine.match_hero_name("Khufr4!".to_string());
        assert_eq!(noisy.hero_name.as_deref(), Some("Khufra"));

        let garbage = engine.match_hero_name("zzzzzz123456".to_string());
        assert!(garbage.hero_id.is_none());
    }

    #[test]
    fn late_pick_counters_fanny_and_ling_with_khufra() {
        let engine = load_test_engine();
        let eval = engine.evaluate_draft(DraftRequest {
            allies: vec![92, 98, 105],
            enemies: vec![17, 84], // Fanny + Ling
            bans: vec![48],
            favorite_hero_ids: vec![102],
            preferred_lanes: vec!["Roam".to_string()],
            prioritize_pool: true,
            top_n: 5,
        });

        assert_eq!(eval.draft_phase, DraftPhase::LatePick);
        assert!(!eval.recommendations.is_empty());
        assert_eq!(eval.recommendations[0].hero_name, "Khufra");
    }

    #[test]
    fn four_physical_allies_triggers_magic_balance_warning_and_magic_boost() {
        let engine = load_test_engine();
        // 4 Physical allies if full dataset loaded, or Tigreal+Franco+Fanny+Ling on minimal
        let eval = engine.evaluate_draft(DraftRequest {
            allies: vec![6, 10, 17, 84],
            enemies: vec![102],
            bans: vec![],
            favorite_hero_ids: vec![],
            preferred_lanes: vec![],
            prioritize_pool: false,
            top_n: 5,
        });

        assert!(eval
            .team_warnings
            .iter()
            .any(|w| w.contains("heavy_physical_risk")));
        assert_eq!(eval.recommendations[0].damage_type, "Magic");
    }

    #[test]
    fn frame_diff_skips_identical_buffers_and_detects_changed_buffers() {
        let engine = load_test_engine();
        let a = vec![40u8; 4096];
        let mut b = a.clone();
        assert!(!engine.has_frame_changed(a.clone(), b.clone()));

        for byte in b.iter_mut().take(1024) {
            *byte = 220;
        }
        assert!(engine.has_frame_changed(a, b));
    }
}
