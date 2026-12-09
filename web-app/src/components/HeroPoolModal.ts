import { ALL_LANES, type DraftState } from '../store/draftStore';
import type { HeroSummary } from '../store/types';

export function renderHeroPoolModalHtml(state: DraftState, heroes: HeroSummary[]): string {
  if (!state.poolModalOpen) return '';

  const laneChips = ALL_LANES.map((lane) => {
    const active = state.pool.preferredLanes.includes(lane);
    return `
      <button
        type="button"
        data-toggle-lane="${lane}"
        class="px-2.5 py-1 font-mono text-xs font-bold rounded-sm border ${
          active
            ? 'bg-tactical-blue text-white border-tactical-blue'
            : 'border-slate-300 dark:border-tactical-border text-slate-600 dark:text-tactical-textMuted'
        }"
      >${lane}</button>
    `;
  }).join('');

  const heroChips = heroes
    .slice(0, 48)
    .map((h) => {
      const active = state.pool.favoriteIds.includes(h.id);
      return `
        <button
          type="button"
          data-toggle-fav="${h.id}"
          class="px-2 py-1 text-left font-mono text-[11px] rounded-sm border truncate ${
            active
              ? 'bg-tactical-synergy/20 border-tactical-synergy text-tactical-synergy font-bold'
              : 'border-slate-300 dark:border-tactical-border text-slate-600 dark:text-tactical-textMuted'
          }"
        >${active ? '★ ' : ''}${h.name}</button>
      `;
    })
    .join('');

  return `
    <div class="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4">
      <div class="w-full max-w-2xl bg-tactical-lightPanel dark:bg-tactical-panel border border-tactical-lightBorder dark:border-tactical-border p-5 rounded-md max-h-[85vh] overflow-y-auto">
        <div class="flex items-center justify-between mb-4">
          <h2 class="text-base font-bold">Personal Hero Pool Profile (localStorage)</h2>
          <button type="button" id="close-pool-modal" class="px-3 py-1 font-mono text-xs bg-tactical-crimson text-white rounded-sm">CLOSE</button>
        </div>

        <label class="flex items-center justify-between p-3 mb-4 rounded-sm border border-slate-300 dark:border-tactical-border bg-white dark:bg-tactical-surface cursor-pointer">
          <span class="text-xs font-semibold">Prioritize My Main Heroes & Preferred Lanes in Scoring</span>
          <input id="prioritize-pool-toggle" type="checkbox" ${state.pool.prioritizePool ? 'checked' : ''} class="h-4 w-4 accent-tactical-blue" />
        </label>

        <div class="mb-4">
          <div class="font-mono text-[10px] uppercase text-slate-500 dark:text-tactical-textMuted mb-2">Preferred Lanes</div>
          <div class="flex flex-wrap gap-2">${laneChips}</div>
        </div>

        <div>
          <div class="font-mono text-[10px] uppercase text-slate-500 dark:text-tactical-textMuted mb-2">
            Main Heroes (${state.pool.favoriteIds.length} selected)
          </div>
          <div class="grid grid-cols-2 sm:grid-cols-4 gap-1.5">${heroChips}</div>
        </div>
      </div>
    </div>
  `;
}

export function renderCaptureHookHtml(state: DraftState): string {
  return `
    <section class="bg-tactical-lightPanel dark:bg-tactical-panel border border-tactical-lightBorder dark:border-tactical-border p-4 rounded-md">
      <div class="flex flex-wrap items-center justify-between gap-2 mb-2">
        <span class="font-mono text-[11px] font-bold uppercase tracking-wider text-slate-500 dark:text-tactical-textMuted">
          Screenshot Paste (Ctrl+V) & Live Capture Hook
        </span>
        <button
          type="button"
          id="btn-screen-capture"
          class="px-3 py-1 font-mono text-[10px] font-bold bg-tactical-blue text-white rounded-sm hover:bg-tactical-blueBright"
        >CAPTURE SCREEN</button>
      </div>

      <p class="font-mono text-[11px] text-slate-600 dark:text-tactical-textMuted">
        ${state.lastCaptureSummary}
      </p>

      <div class="mt-2.5 flex flex-wrap gap-2">
        <input
          id="ocr-test-input"
          type="text"
          placeholder="Test WASM Fuzzy Matcher (e.g. Khufr4, บอลเด้ง)..."
          class="flex-1 min-w-[200px] px-2.5 py-1.5 text-xs font-mono rounded-sm border border-slate-300 dark:border-tactical-border bg-white dark:bg-tactical-surface"
        />
        <button
          type="button"
          id="btn-ocr-match"
          class="px-3 py-1.5 font-mono text-[10px] font-bold bg-tactical-synergy text-white rounded-sm"
        >MATCH & ASSIGN</button>
      </div>

      ${
        state.lastCaptureDataUrl
          ? `<img src="${state.lastCaptureDataUrl}" alt="Captured frame" class="mt-3 max-h-36 rounded-sm border border-tactical-border object-contain" />`
          : ''
      }
    </section>
  `;
}
