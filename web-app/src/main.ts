import './styles/main.css';
import {
  renderDraftBoardHtml,
  renderHeroGridHtml
} from './components/DraftBoard';
import {
  renderCaptureHookHtml,
  renderHeroPoolModalHtml
} from './components/HeroPoolModal';
import { renderRecommendationPanelHtml } from './components/RecommendationPanel';
import {
  assignHeroToTarget,
  createInitialDraftState,
  saveDarkTheme,
  savePoolProfile,
  type DraftState
} from './store/draftStore';
import { createEngineService, type EngineService } from './store/engine';
import type { HeroSummary, SlotZone } from './store/types';

function applyThemeClass(isDark: boolean): void {
  const root = document.documentElement;
  if (isDark) root.classList.add('dark');
  else root.classList.remove('dark');
}

function registerServiceWorker(): void {
  if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => {
      navigator.serviceWorker
        .register(`${import.meta.env.BASE_URL}sw.js`)
        .catch(() => undefined);
    });
  }
}

async function analyzeImageFrame(
  source: CanvasImageSource,
  width: number,
  height: number,
  engine: EngineService,
  previousFrame: Uint8Array | null
): Promise<{ frameBytes: Uint8Array; changed: boolean; previewUrl: string }> {
  const canvas = document.createElement('canvas');
  canvas.width = 160;
  canvas.height = 90;
  const ctx = canvas.getContext('2d');
  if (!ctx) {
    return { frameBytes: new Uint8Array(0), changed: false, previewUrl: '' };
  }
  ctx.drawImage(source, 0, 0, width, height, 0, 0, canvas.width, canvas.height);
  const rgba = ctx.getImageData(0, 0, canvas.width, canvas.height).data;
  const frameBytes = new Uint8Array(rgba.buffer);
  const changed = previousFrame ? engine.hasFrameChanged(previousFrame, frameBytes) : true;
  return {
    frameBytes,
    changed,
    previewUrl: canvas.toDataURL('image/jpeg', 0.75)
  };
}

async function bootstrap(): Promise<void> {
  registerServiceWorker();
  const app = document.querySelector<HTMLDivElement>('#app');
  if (!app) return;

  let state: DraftState = createInitialDraftState();
  applyThemeClass(state.isDarkTheme);

  app.innerHTML = `
    <main class="min-h-screen flex items-center justify-center p-6 font-mono text-xs text-tactical-blueBright">
      Loading Rust WebAssembly Core & MLBB Meta Dataset...
    </main>
  `;

  let engine: EngineService;
  try {
    engine = await createEngineService();
  } catch (err) {
    const msg = err instanceof Error ? err.message : String(err);
    app.innerHTML = `
      <main class="min-h-screen flex items-center justify-center p-6">
        <div class="max-w-md bg-tactical-panel border border-tactical-crimson p-5 rounded-md font-mono text-xs text-tactical-crimson">
          Failed to initialize WASM Draft Engine: ${msg}
        </div>
      </main>
    `;
    return;
  }

  const heroById = new Map<number, HeroSummary>(engine.heroes.map((h) => [h.id, h]));
  let lastFrameBytes: Uint8Array | null = null;

  const render = (): void => {
    const takenIds = new Set<number>(
      [...state.bans, ...state.allies, ...state.enemies].filter(
        (id): id is number => id !== null
      )
    );

    const { evalResult, elapsedMs } = engine.evaluateDraft({
      allies: state.allies.filter((id): id is number => id !== null),
      enemies: state.enemies.filter((id): id is number => id !== null),
      bans: state.bans.filter((id): id is number => id !== null),
      favorite_hero_ids: state.pool.favoriteIds,
      preferred_lanes: state.pool.preferredLanes,
      prioritize_pool: state.pool.prioritizePool,
      top_n: 5
    });

    app.innerHTML = `
      <div class="max-w-7xl mx-auto p-4 sm:p-6 space-y-4">
        <header class="bg-tactical-lightPanel dark:bg-tactical-panel border border-tactical-lightBorder dark:border-tactical-border px-4 py-3 rounded-md flex flex-wrap items-center justify-between gap-3">
          <div class="flex items-center gap-3">
            <span class="px-2 py-1 text-[10px] font-mono font-bold uppercase bg-tactical-crimson text-white rounded-sm">
              TACTICAL PWA
            </span>
            <div>
              <h1 class="text-base font-extrabold tracking-tight">MLBB Draft Assistant</h1>
              <p class="font-mono text-[10px] text-slate-500 dark:text-tactical-textMuted">
                Core v${engine.version} · Patch ${engine.patchVersion} · ${engine.heroes.length} Heroes
              </p>
            </div>
          </div>

          <div class="flex flex-wrap items-center gap-2 font-mono text-[11px]">
            <button type="button" id="btn-open-pool" class="px-3 py-1.5 rounded-sm border border-tactical-synergy text-tactical-synergy font-bold">
              MY POOL (${state.pool.favoriteIds.length})
            </button>
            <button type="button" id="btn-toggle-theme" class="px-3 py-1.5 rounded-sm border border-slate-300 dark:border-tactical-border">
              ${state.isDarkTheme ? 'LIGHT MODE' : 'DARK MODE'}
            </button>
            <button type="button" id="btn-reset-draft" class="px-3 py-1.5 rounded-sm bg-tactical-crimson text-white font-bold">
              RESET DRAFT
            </button>
          </div>
        </header>

        <div class="grid grid-cols-1 lg:grid-cols-12 gap-4 items-start">
          <div class="lg:col-span-7 space-y-4">
            ${renderDraftBoardHtml(state, heroById)}
            ${renderHeroGridHtml(engine.heroes, state, takenIds)}
          </div>
          <div class="lg:col-span-5 space-y-4">
            ${renderRecommendationPanelHtml(evalResult, elapsedMs)}
            ${renderCaptureHookHtml(state)}
          </div>
        </div>

        ${renderHeroPoolModalHtml(state, engine.heroes)}
      </div>
    `;

    bindEvents();
  };

  const bindEvents = (): void => {
    app.querySelectorAll<HTMLElement>('[data-clear-zone]').forEach((el) => {
      el.addEventListener('click', (e) => {
        e.stopPropagation();
        const zone = el.dataset.clearZone as SlotZone;
        const idx = Number(el.dataset.clearIndex);
        if (zone === 'ban') state.bans[idx] = null;
        else if (zone === 'ally') state.allies[idx] = null;
        else state.enemies[idx] = null;
        state.activeTarget = { zone, index: idx };
        render();
      });
    });

    app.querySelectorAll<HTMLElement>('[data-slot-zone]').forEach((el) => {
      el.addEventListener('click', () => {
        const zone = el.dataset.slotZone as SlotZone;
        const index = Number(el.dataset.slotIndex);
        state.activeTarget = { zone, index };
        render();
      });
    });

    app.querySelectorAll<HTMLElement>('[data-order-mode]').forEach((el) => {
      el.addEventListener('click', () => {
        state.orderMode = el.dataset.orderMode === 'SecondPick' ? 'SecondPick' : 'FirstPick';
        render();
      });
    });

    app.querySelectorAll<HTMLElement>('[data-pick-hero]').forEach((el) => {
      el.addEventListener('click', () => {
        const heroId = Number(el.dataset.pickHero);
        state = assignHeroToTarget(state, heroId);
        render();
      });
    });

    app.querySelectorAll<HTMLElement>('[data-role-filter]').forEach((el) => {
      el.addEventListener('click', () => {
        state.roleFilter = el.dataset.roleFilter ?? 'ALL';
        render();
      });
    });

    const searchInput = app.querySelector<HTMLInputElement>('#hero-search-input');
    if (searchInput) {
      searchInput.addEventListener('input', () => {
        const cursor = searchInput.selectionStart ?? searchInput.value.length;
        state.searchQuery = searchInput.value;
        render();
        const nextInput = app.querySelector<HTMLInputElement>('#hero-search-input');
        if (nextInput) {
          nextInput.focus();
          nextInput.setSelectionRange(cursor, cursor);
        }
      });
    }

    app.querySelector('#btn-toggle-theme')?.addEventListener('click', () => {
      state.isDarkTheme = !state.isDarkTheme;
      applyThemeClass(state.isDarkTheme);
      saveDarkTheme(state.isDarkTheme);
      render();
    });

    app.querySelector('#btn-reset-draft')?.addEventListener('click', () => {
      const preservedPool = state.pool;
      const preservedDark = state.isDarkTheme;
      state = createInitialDraftState();
      state.pool = preservedPool;
      state.isDarkTheme = preservedDark;
      render();
    });

    app.querySelector('#btn-open-pool')?.addEventListener('click', () => {
      state.poolModalOpen = true;
      render();
    });

    app.querySelector('#close-pool-modal')?.addEventListener('click', () => {
      state.poolModalOpen = false;
      render();
    });

    app.querySelector<HTMLInputElement>('#prioritize-pool-toggle')?.addEventListener('change', (e) => {
      state.pool.prioritizePool = (e.target as HTMLInputElement).checked;
      savePoolProfile(state.pool);
      render();
    });

    app.querySelectorAll<HTMLElement>('[data-toggle-lane]').forEach((el) => {
      el.addEventListener('click', () => {
        const lane = el.dataset.toggleLane ?? '';
        const exists = state.pool.preferredLanes.includes(lane);
        state.pool.preferredLanes = exists
          ? state.pool.preferredLanes.filter((l) => l !== lane)
          : [...state.pool.preferredLanes, lane];
        savePoolProfile(state.pool);
        render();
      });
    });

    app.querySelectorAll<HTMLElement>('[data-toggle-fav]').forEach((el) => {
      el.addEventListener('click', () => {
        const id = Number(el.dataset.toggleFav);
        const exists = state.pool.favoriteIds.includes(id);
        state.pool.favoriteIds = exists
          ? state.pool.favoriteIds.filter((x) => x !== id)
          : [...state.pool.favoriteIds, id];
        savePoolProfile(state.pool);
        render();
      });
    });

    app.querySelector('#btn-ocr-match')?.addEventListener('click', () => {
      const input = app.querySelector<HTMLInputElement>('#ocr-test-input');
      const raw = input?.value.trim() ?? '';
      if (!raw) return;
      const matched = engine.matchHeroName(raw);
      if (matched.hero_id !== null) {
        state = assignHeroToTarget(state, matched.hero_id);
        state.lastCaptureSummary = `Matched "${raw}" -> ${matched.hero_name} (${Math.round(matched.confidence * 100)}%)`;
      } else {
        state.lastCaptureSummary = `No hero match for "${raw}" (${Math.round(matched.confidence * 100)}%)`;
      }
      render();
    });

    app.querySelector('#btn-screen-capture')?.addEventListener('click', async () => {
      if (!navigator.mediaDevices?.getDisplayMedia) {
        state.lastCaptureSummary = 'Screen capture API unavailable on this browser; use Ctrl+V screenshot paste.';
        render();
        return;
      }
      try {
        const stream = await navigator.mediaDevices.getDisplayMedia({ video: true });
        const video = document.createElement('video');
        video.srcObject = stream;
        await video.play();
        const result = await analyzeImageFrame(
          video,
          video.videoWidth || 1280,
          video.videoHeight || 720,
          engine,
          lastFrameBytes
        );
        stream.getTracks().forEach((t) => t.stop());
        lastFrameBytes = result.frameBytes;
        state.lastCaptureDataUrl = result.previewUrl;
        state.lastCaptureSummary = `Screen captured (${result.changed ? 'Frame CHANGED' : 'Frame STATIC'}) via WASM frame_diff`;
        render();
      } catch {
        state.lastCaptureSummary = 'Screen capture cancelled or denied.';
        render();
      }
    });
  };

  window.addEventListener('keydown', (e) => {
    if (e.key === '/' && document.activeElement?.tagName !== 'INPUT') {
      e.preventDefault();
      app.querySelector<HTMLInputElement>('#hero-search-input')?.focus();
    }
  });

  window.addEventListener('paste', async (e) => {
    const items = e.clipboardData?.items;
    if (!items) return;
    for (const item of items) {
      if (item.type.startsWith('image/')) {
        const blob = item.getAsFile();
        if (!blob) continue;
        const bitmap = await createImageBitmap(blob);
        const result = await analyzeImageFrame(
          bitmap,
          bitmap.width,
          bitmap.height,
          engine,
          lastFrameBytes
        );
        lastFrameBytes = result.frameBytes;
        state.lastCaptureDataUrl = result.previewUrl;
        state.lastCaptureSummary = `Screenshot pasted (${bitmap.width}x${bitmap.height}) — WASM frame_diff: ${
          result.changed ? 'CHANGED' : 'STATIC'
        }`;
        render();
        break;
      }
    }
  });

  render();
}

void bootstrap();
