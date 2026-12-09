import type { DraftState } from '../store/draftStore';
import type { HeroSummary, SlotZone } from '../store/types';

function escapeHtml(text: string): string {
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function renderSlotButton(
  zone: SlotZone,
  index: number,
  hero: HeroSummary | undefined,
  isActive: boolean,
  sideColor: 'blue' | 'crimson'
): string {
  const activeBorder = isActive
    ? sideColor === 'blue'
      ? 'border-tactical-blueBright ring-1 ring-tactical-blueBright'
      : 'border-tactical-crimson ring-1 ring-tactical-crimson'
    : 'border-slate-300 dark:border-tactical-border';

  const label = zone === 'ban' ? `B${index + 1}` : `${zone === 'ally' ? 'A' : 'E'}${index + 1}`;
  const accentText = sideColor === 'blue' ? 'text-tactical-blueBright' : 'text-tactical-crimson';

  return `
    <button
      type="button"
      data-slot-zone="${zone}"
      data-slot-index="${index}"
      class="group relative text-left px-2.5 py-2 rounded-sm border bg-white dark:bg-tactical-surface hover:border-tactical-blueBright transition ${activeBorder}"
      title="${hero ? `Click to select or clear ${escapeHtml(hero.name)}` : `Select slot ${label}`}"
    >
      <div class="flex items-center justify-between gap-1">
        <span class="font-mono text-[10px] font-bold ${accentText}">${label}</span>
        ${
          hero
            ? `<span data-clear-zone="${zone}" data-clear-index="${index}" class="font-mono text-[10px] text-slate-400 hover:text-tactical-crimson px-1">✕</span>`
            : `<span class="font-mono text-[10px] text-slate-400 dark:text-tactical-textMuted">${isActive ? 'ACTIVE' : 'OPEN'}</span>`
        }
      </div>
      <div class="mt-0.5 text-xs font-semibold truncate ${
        hero ? 'text-slate-900 dark:text-tactical-textHigh' : 'text-slate-400 dark:text-tactical-textMuted'
      }">
        ${hero ? escapeHtml(hero.name) : 'Empty Slot'}
      </div>
      ${
        hero
          ? `<div class="font-mono text-[10px] text-slate-500 dark:text-tactical-textMuted truncate">${escapeHtml(hero.roles[0] ?? '')} · ${escapeHtml(hero.damage_type)}</div>`
          : ''
      }
    </button>
  `;
}

export function renderDraftBoardHtml(
  state: DraftState,
  heroById: Map<number, HeroSummary>
): string {
  const banSlots = state.bans
    .map((id, idx) =>
      renderSlotButton(
        'ban',
        idx,
        id !== null ? heroById.get(id) : undefined,
        state.activeTarget.zone === 'ban' && state.activeTarget.index === idx,
        idx < 5 ? 'blue' : 'crimson'
      )
    )
    .join('');

  const allySlots = state.allies
    .map((id, idx) =>
      renderSlotButton(
        'ally',
        idx,
        id !== null ? heroById.get(id) : undefined,
        state.activeTarget.zone === 'ally' && state.activeTarget.index === idx,
        'blue'
      )
    )
    .join('');

  const enemySlots = state.enemies
    .map((id, idx) =>
      renderSlotButton(
        'enemy',
        idx,
        id !== null ? heroById.get(id) : undefined,
        state.activeTarget.zone === 'enemy' && state.activeTarget.index === idx,
        'crimson'
      )
    )
    .join('');

  return `
    <section class="bg-tactical-lightPanel dark:bg-tactical-panel border border-tactical-lightBorder dark:border-tactical-border p-4 rounded-md">
      <div class="flex flex-wrap items-center justify-between gap-2 mb-3">
        <div class="flex items-center gap-2">
          <span class="font-mono text-[11px] font-bold uppercase tracking-wider text-slate-500 dark:text-tactical-textMuted">
            5v5 Draft Board
          </span>
          <span class="px-2 py-0.5 font-mono text-[10px] font-bold rounded-sm ${
            state.activeTarget.zone === 'ally'
              ? 'bg-tactical-blue/20 text-tactical-blueBright'
              : 'bg-tactical-crimson/20 text-tactical-crimson'
          }">
            TARGET: ${state.activeTarget.zone.toUpperCase()} #${state.activeTarget.index + 1}
          </span>
        </div>
        <div class="flex items-center gap-1.5 font-mono text-[11px]">
          <button type="button" data-order-mode="FirstPick" class="px-2.5 py-1 rounded-sm border ${
            state.orderMode === 'FirstPick'
              ? 'bg-tactical-blue text-white border-tactical-blue'
              : 'border-slate-300 dark:border-tactical-border text-slate-600 dark:text-tactical-textMuted'
          }">1st Pick (Blue)</button>
          <button type="button" data-order-mode="SecondPick" class="px-2.5 py-1 rounded-sm border ${
            state.orderMode === 'SecondPick'
              ? 'bg-tactical-crimson text-white border-tactical-crimson'
              : 'border-slate-300 dark:border-tactical-border text-slate-600 dark:text-tactical-textMuted'
          }">2nd Pick (Red)</button>
        </div>
      </div>

      <div class="mb-3">
        <div class="font-mono text-[10px] uppercase text-slate-500 dark:text-tactical-textMuted mb-1.5">Ban Phase (10 Slots)</div>
        <div class="grid grid-cols-2 sm:grid-cols-5 gap-1.5">${banSlots}</div>
      </div>

      <div class="grid grid-cols-1 md:grid-cols-2 gap-3">
        <div>
          <div class="font-mono text-[11px] font-bold text-tactical-blueBright mb-1.5">ALLY TEAM (BLUE)</div>
          <div class="grid grid-cols-1 gap-1.5">${allySlots}</div>
        </div>
        <div>
          <div class="font-mono text-[11px] font-bold text-tactical-crimson mb-1.5">ENEMY TEAM (RED)</div>
          <div class="grid grid-cols-1 gap-1.5">${enemySlots}</div>
        </div>
      </div>
    </section>
  `;
}

export function renderHeroGridHtml(
  heroes: HeroSummary[],
  state: DraftState,
  takenIds: Set<number>
): string {
  const q = state.searchQuery.trim().toLowerCase();
  const filtered = heroes.filter((h) => {
    const matchesRole =
      state.roleFilter === 'ALL' ||
      h.roles.some((r) => r.toLowerCase() === state.roleFilter.toLowerCase());
    if (!matchesRole) return false;
    if (!q) return true;
    return (
      h.name.toLowerCase().includes(q) ||
      h.aliases.some((a) => a.toLowerCase().includes(q)) ||
      h.lanes.some((l) => l.toLowerCase().includes(q)) ||
      h.damage_type.toLowerCase().includes(q)
    );
  });

  const cards = filtered
    .map((hero) => {
      const taken = takenIds.has(hero.id);
      const isFav = state.pool.favoriteIds.includes(hero.id);
      const tierBadge =
        hero.tier === 'S'
          ? 'bg-tactical-crimson text-white'
          : hero.tier === 'A'
            ? 'bg-tactical-blue text-white'
            : 'bg-slate-600 text-white';

      return `
        <button
          type="button"
          data-pick-hero="${hero.id}"
          ${taken ? 'disabled' : ''}
          class="text-left p-2 rounded-sm border transition ${
            taken
              ? 'opacity-35 cursor-not-allowed bg-slate-100 dark:bg-tactical-surface border-slate-200 dark:border-tactical-border'
              : 'bg-white dark:bg-tactical-surface border-slate-300 dark:border-tactical-border hover:border-tactical-blueBright'
          }"
        >
          <div class="flex items-center justify-between gap-1">
            <span class="text-xs font-bold truncate">${escapeHtml(hero.name)}</span>
            <span class="px-1.5 py-0.5 font-mono text-[9px] font-bold rounded-sm ${tierBadge}">${hero.tier}</span>
          </div>
          <div class="mt-0.5 flex items-center justify-between font-mono text-[10px] text-slate-500 dark:text-tactical-textMuted">
            <span class="truncate">${escapeHtml(hero.roles[0] ?? '')} · ${escapeHtml(hero.lanes[0] ?? '')}</span>
            ${isFav ? '<span class="text-tactical-synergy font-bold">★</span>' : ''}
          </div>
        </button>
      `;
    })
    .join('');

  const roles = ['ALL', 'Tank', 'Fighter', 'Assassin', 'Mage', 'Marksman', 'Support'];
  const roleButtons = roles
    .map(
      (role) => `
      <button
        type="button"
        data-role-filter="${role}"
        class="px-2 py-1 font-mono text-[10px] font-bold rounded-sm border ${
          state.roleFilter === role
            ? 'bg-tactical-blue text-white border-tactical-blue'
            : 'border-slate-300 dark:border-tactical-border text-slate-600 dark:text-tactical-textMuted'
        }"
      >${role.toUpperCase()}</button>
    `
    )
    .join('');

  return `
    <section class="bg-tactical-lightPanel dark:bg-tactical-panel border border-tactical-lightBorder dark:border-tactical-border p-4 rounded-md">
      <div class="flex flex-wrap items-center justify-between gap-2 mb-3">
        <span class="font-mono text-[11px] font-bold uppercase tracking-wider text-slate-500 dark:text-tactical-textMuted">
          1-Tap Hero Search (${filtered.length}/${heroes.length})
        </span>
        <span class="font-mono text-[10px] text-slate-500 dark:text-tactical-textMuted">Press / to focus</span>
      </div>

      <input
        id="hero-search-input"
        type="search"
        value="${escapeHtml(state.searchQuery)}"
        placeholder="Type 2+ chars (e.g. ch, khufra, คูฟร่า, magic)..."
        class="w-full px-3 py-2 text-xs font-mono rounded-sm border border-slate-300 dark:border-tactical-border bg-white dark:bg-tactical-surface text-slate-900 dark:text-tactical-textHigh focus:outline-none focus:border-tactical-blueBright"
      />

      <div class="mt-2 flex flex-wrap gap-1.5">${roleButtons}</div>

      <div class="mt-3 grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-2 max-h-72 overflow-y-auto pr-1">
        ${cards}
      </div>
    </section>
  `;
}
