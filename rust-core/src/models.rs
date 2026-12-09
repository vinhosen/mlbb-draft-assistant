use serde::{Deserialize, Serialize};

/// Minimal Phase 0 status payload verifying UniFFI and WASM serialization.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[cfg_attr(not(target_arch = "wasm32"), derive(uniffi::Record))]
pub struct DraftStatus {
    pub active: bool,
    pub slots_filled: u8,
}

/// Placeholder scan lifecycle states aligned with Data Contract spec.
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

/// Draft team side classification aligned with Data Contract spec.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[cfg_attr(not(target_arch = "wasm32"), derive(uniffi::Enum))]
pub enum TeamSide {
    Ally,
    Enemy,
    Ban,
}
