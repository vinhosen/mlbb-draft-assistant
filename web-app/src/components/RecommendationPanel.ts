import type { DraftEvaluation, DraftRecommendation } from '../store/types';

function escapeHtml(text: string): string {
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
}

function renderScoreBar(label: string, value: number, barClass: string): string {
  const pct = Math.round(Math.max(0, Math.min(1, value)) * 100);
  return `
    <div class="grid grid-cols-12 items-center gap-2 font-mono text-[10px]">
      <span class="col-span-4 text-slate-500 dark:text-tactical-textMuted">${label}</span>
      <div class="col-span-6 h-1.5 bg-slate-200 dark:bg-tactical-surface rounded-sm overflow-hidden">
        <div class="h-full ${barClass}" style="width: ${pct}%"></div>
      </div>
      <span class="col-span-2 text-right font-semibold">${pct}%</span>
    </div>
  `;
}

function renderRecommendationCard(rec: DraftRecommendation, rank: number): string {
  const totalPct = Math.round(rec.total_score * 100);
  const tagsHtml = rec.reason_tags
    .slice(0, 3)
    .map(
      (tag) =>
        `<span class="px-1.5 py-0.5 text-[10px] font-mono rounded-sm bg-slate-200 dark:bg-tactical-surface text-slate-700 dark:text-tactical-textMuted">${escapeHtml(tag)}</span>`
    )
    .join('');

  return `
    <article class="bg-white dark:bg-tactical-panelElevated border border-slate-300 dark:border-tactical-border p-3 rounded-sm">
      <div class="flex items-start justify-between gap-2">
        <div>
          <div class="flex items-center gap-2">
            <span class="font-mono text-xs font-bold text-tactical-synergy">#${rank}</span>
            <h3 class="text-sm font-bold">${escapeHtml(rec.hero_name)}</h3>
            <span class="px-1.5 py-0.5 font-mono text-[9px] font-bold rounded-sm bg-tactical-blue/20 text-tactical-blueBright">${escapeHtml(rec.tier)}</span>
          </div>
          <div class="font-mono text-[10px] text-slate-500 dark:text-tactical-textMuted mt-0.5">
            ${escapeHtml(rec.role)} · ${escapeHtml(rec.lane)} · ${escapeHtml(rec.damage_type)}
          </div>
        </div>

        <div class="flex items-center gap-2">
          <span class="font-mono text-base font-extrabold text-tactical-synergy">${totalPct}%</span>
          <button
            type="button"
            data-pick-hero="${rec.hero_id}"
            class="px-2.5 py-1 font-mono text-[10px] font-bold bg-tactical-blue text-white rounded-sm hover:bg-tactical-blueBright"
          >PICK</button>
        </div>
      </div>

      <div class="mt-2.5 space-y-1">
        ${renderScoreBar('COUNTER', rec.counter_score, 'bg-tactical-crimson')}
        ${renderScoreBar('SYNERGY', rec.synergy_score, 'bg-tactical-blueBright')}
        ${renderScoreBar('BALANCE', rec.comp_balance_score, 'bg-tactical-synergy')}
        ${renderScoreBar('META', rec.meta_score, 'bg-indigo-500')}
        ${renderScoreBar('1-PLY RISK', rec.lookahead_risk, 'bg-tactical-warning')}
      </div>

      <div class="mt-2.5 flex flex-wrap items-center gap-1.5">
        ${tagsHtml}
        ${
          rec.counters_targets.length > 0
            ? `<span class="font-mono text-[10px] text-tactical-crimson">Counters: ${escapeHtml(rec.counters_targets.join(', '))}</span>`
            : ''
        }
      </div>
    </article>
  `;
}

export function renderRecommendationPanelHtml(
  evaluation: DraftEvaluation,
  elapsedMs: number
): string {
  const warningsHtml =
    evaluation.team_warnings.length > 0
      ? `
      <div class="mb-3 p-2.5 rounded-sm border border-tactical-warning bg-tactical-warning/10">
        <div class="font-mono text-[10px] font-bold uppercase text-tactical-warning">Team Composition Warnings</div>
        <ul class="mt-1 space-y-0.5 text-xs">
          ${evaluation.team_warnings.map((w) => `<li>• ${escapeHtml(w)}</li>`).join('')}
        </ul>
      </div>
    `
      : '';

  return `
    <section class="bg-tactical-lightPanel dark:bg-tactical-panel border border-tactical-lightBorder dark:border-tactical-border p-4 rounded-md">
      <div class="flex items-center justify-between gap-2 mb-3">
        <div>
          <span class="font-mono text-[11px] font-bold uppercase tracking-wider text-slate-500 dark:text-tactical-textMuted">
            Dual-Axis Tactical Recommendations
          </span>
          <div class="font-mono text-[10px] text-tactical-blueBright mt-0.5">
            PHASE: ${evaluation.draft_phase.toUpperCase()}
          </div>
        </div>
        <span class="px-2 py-0.5 font-mono text-[10px] rounded-sm bg-tactical-synergy/15 text-tactical-synergy">
          WASM ${elapsedMs.toFixed(2)} ms
        </span>
      </div>

      ${warningsHtml}

      <div class="space-y-2.5">
        ${evaluation.recommendations.map((rec, idx) => renderRecommendationCard(rec, idx + 1)).join('')}
      </div>
    </section>
  `;
}
