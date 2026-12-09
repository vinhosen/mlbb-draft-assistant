pub mod models;

pub use models::{DraftStatus, ScanState, TeamSide};

#[cfg(not(target_arch = "wasm32"))]
uniffi::setup_scaffolding!();

/// Returns the current engine version string for cross-platform smoke checks.
#[cfg_attr(not(target_arch = "wasm32"), uniffi::export)]
#[cfg_attr(target_arch = "wasm32", wasm_bindgen::prelude::wasm_bindgen)]
pub fn get_engine_version() -> String {
    "0.1.0-alpha".to_string()
}

/// Returns the initial empty draft status struct.
#[cfg_attr(not(target_arch = "wasm32"), uniffi::export)]
pub fn get_initial_draft_status() -> DraftStatus {
    DraftStatus {
        active: false,
        slots_filled: 0,
    }
}

/// Returns the initial draft status serialized as JSON for WebAssembly consumers.
#[cfg(target_arch = "wasm32")]
#[wasm_bindgen::prelude::wasm_bindgen]
pub fn get_initial_draft_status_json() -> String {
    let status = get_initial_draft_status();
    serde_json::to_string(&status).unwrap_or_else(|_| r#"{"active":false,"slots_filled":0}"#.to_string())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn engine_version_matches_phase0_contract() {
        assert_eq!(get_engine_version(), "0.1.0-alpha");
    }

    #[test]
    fn initial_draft_status_starts_empty_and_inactive() {
        let status = get_initial_draft_status();
        assert!(!status.active);
        assert_eq!(status.slots_filled, 0);
    }

    #[test]
    fn draft_status_json_roundtrip_succeeds() {
        let original = DraftStatus {
            active: true,
            slots_filled: 4,
        };
        let encoded = serde_json::to_string(&original).expect("serialize DraftStatus");
        let decoded: DraftStatus = serde_json::from_str(&encoded).expect("deserialize DraftStatus");
        assert_eq!(decoded, original);
    }

    #[test]
    fn scan_state_and_team_side_serialize_cleanly() {
        let state = ScanState::Idle;
        let side = TeamSide::Ally;
        assert_eq!(serde_json::to_string(&state).unwrap(), "\"Idle\"");
        assert_eq!(serde_json::to_string(&side).unwrap(), "\"Ally\"");
    }
}
