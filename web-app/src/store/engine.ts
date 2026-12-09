import init, {
  WasmDraftEngine,
  get_engine_version
} from '../wasm/mlbb_core';
import type {
  DraftEvaluation,
  DraftRequest,
  HeroSummary,
  MatchResult
} from './types';

const META_CACHE_KEY = 'mlbb_heroes_meta_cache_v1';

export interface EngineService {
  version: string;
  patchVersion: string;
  heroes: HeroSummary[];
  evaluateDraft(request: DraftRequest): { evalResult: DraftEvaluation; elapsedMs: number };
  matchHeroName(rawText: string): MatchResult;
  hasFrameChanged(prev: Uint8Array, curr: Uint8Array): boolean;
}

async function fetchMetaJsonWithCache(): Promise<{ rawJson: string; patchVersion: string }> {
  const metaUrl = `${import.meta.env.BASE_URL}data/heroes_meta.json`;
  try {
    const response = await fetch(metaUrl, { cache: 'no-cache' });
    if (response.ok) {
      const rawJson = await response.text();
      localStorage.setItem(META_CACHE_KEY, rawJson);
      const parsed = JSON.parse(rawJson) as { patch_version?: string };
      return { rawJson, patchVersion: parsed.patch_version ?? '1.9.32' };
    }
  } catch {
    // Offline fallback handled below
  }

  const cached = localStorage.getItem(META_CACHE_KEY);
  if (cached) {
    const parsed = JSON.parse(cached) as { patch_version?: string };
    return { rawJson: cached, patchVersion: parsed.patch_version ?? 'cached' };
  }

  throw new Error('Unable to load heroes_meta.json from network or offline cache.');
}

export async function createEngineService(): Promise<EngineService> {
  await init();
  const version = get_engine_version();
  const { rawJson, patchVersion } = await fetchMetaJsonWithCache();
  const engine = new WasmDraftEngine(rawJson);
  const heroes = JSON.parse(engine.get_heroes_json()) as HeroSummary[];

  return {
    version,
    patchVersion,
    heroes,
    evaluateDraft(request: DraftRequest) {
      const t0 = performance.now();
      const raw = engine.evaluate_draft_json(JSON.stringify(request));
      const elapsedMs = performance.now() - t0;
      return {
        evalResult: JSON.parse(raw) as DraftEvaluation,
        elapsedMs
      };
    },
    matchHeroName(rawText: string) {
      const raw = engine.match_hero_name_json(rawText);
      return JSON.parse(raw) as MatchResult;
    },
    hasFrameChanged(prev: Uint8Array, curr: Uint8Array) {
      return engine.has_frame_changed(prev, curr);
    }
  };
}
