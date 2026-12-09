# MLBB Draft Assistant (Phase 0 Scaffold)

Real-time Mobile Legends: Bang Bang (MLBB) Draft Decision Assistant built as a **Hybrid Monorepo** powered by a single Rust core compiled to both **Android Native (`libmlbb_core.so` via UniFFI)** and **WebAssembly (`mlbb_core.wasm` via `wasm-bindgen`)**.

## Monorepo Layout

| Module | Stack | Purpose |
| :--- | :--- | :--- |
| `rust-core/` | Rust (UniFFI 0.28 + wasm-bindgen) | Shared draft scoring, fuzzy hero matching, and frame diffing engine |
| `meta-cli/` | Rust | Daily meta data ingestion, Layer 3 rule merging, and strict JSON schema validation |
| `android-app/` | Kotlin + Jetpack Compose + JNA | Android client & Floating Overlay HUD consuming `libmlbb_core.so` |
| `web-app/` | Vite + TypeScript + Tailwind CSS | Browser Draft Simulator & PWA consuming `mlbb_core.wasm` |
| `design-tokens/` | JSON (`tokens.json`) | Shared Tactical Esports theme tokens |
| `data/` | JSON (`heroes_meta.json`, `mechanics.json`) | Offline meta stats & curated hero mechanics rules |
| `.github/workflows/` | GitHub Actions | `build-apk.yml`, `deploy-web.yml`, `update-meta.yml` |

## Current Status: Phase 0 — Green-Build Gate

Minimal cross-platform scaffold verifying toolchain integration across Rust, Android (arm64-v8a UniFFI), Web (WASM + Vite), `meta-cli`, and GitHub Actions CI/CD.

### Quick Commands

```bash
# Test Rust core
cargo test --manifest-path rust-core/Cargo.toml

# Validate meta JSON
cargo run --manifest-path meta-cli/Cargo.toml -- --validate-only --input data/heroes_meta.json

# Build WebAssembly + Web App (requires wasm-pack & Node 20)
cd web-app && npm install && npm run build:wasm && npm run typecheck && npm run build
```
