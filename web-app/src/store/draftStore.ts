import type {
  ActiveSlotTarget,
  DraftOrderMode,
  HeroPoolProfile,
  SlotZone
} from './types';

const POOL_STORAGE_KEY = 'mlbb_hero_pool_v1';
const THEME_STORAGE_KEY = 'mlbb_theme_mode_v1';

export const ALL_LANES = ['Roam', 'Mid', 'EXP', 'Gold', 'Jungle'] as const;

export interface DraftState {
  orderMode: DraftOrderMode;
  bans: (number | null)[];
  allies: (number | null)[];
  enemies: (number | null)[];
  activeTarget: ActiveSlotTarget;
  searchQuery: string;
  roleFilter: string;
  isDarkTheme: boolean;
  pool: HeroPoolProfile;
  poolModalOpen: boolean;
  lastCaptureSummary: string;
  lastCaptureDataUrl: string | null;
}

export function loadPoolProfile(): HeroPoolProfile {
  try {
    const raw = localStorage.getItem(POOL_STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw) as Partial<HeroPoolProfile>;
      return {
        favoriteIds: Array.isArray(parsed.favoriteIds) ? parsed.favoriteIds : [102, 92, 48],
        preferredLanes: Array.isArray(parsed.preferredLanes) ? parsed.preferredLanes : [],
        prioritizePool: Boolean(parsed.prioritizePool ?? true)
      };
    }
  } catch {
    // Ignore storage read errors
  }
  return {
    favoriteIds: [102, 92, 48],
    preferredLanes: [],
    prioritizePool: true
  };
}

export function savePoolProfile(pool: HeroPoolProfile): void {
  try {
    localStorage.setItem(POOL_STORAGE_KEY, JSON.stringify(pool));
  } catch {
    // Ignore quota errors
  }
}

export function loadDarkTheme(): boolean {
  try {
    const raw = localStorage.getItem(THEME_STORAGE_KEY);
    return raw !== 'light';
  } catch {
    return true;
  }
}

export function saveDarkTheme(isDark: boolean): void {
  try {
    localStorage.setItem(THEME_STORAGE_KEY, isDark ? 'dark' : 'light');
  } catch {
    // Ignore
  }
}

export function createInitialDraftState(): DraftState {
  return {
    orderMode: 'FirstPick',
    bans: Array<number | null>(10).fill(null),
    allies: Array<number | null>(5).fill(null),
    enemies: Array<number | null>(5).fill(null),
    activeTarget: { zone: 'ally', index: 0 },
    searchQuery: '',
    roleFilter: 'ALL',
    isDarkTheme: loadDarkTheme(),
    pool: loadPoolProfile(),
    poolModalOpen: false,
    lastCaptureSummary: 'Ready for Ctrl+V screenshot paste or screen capture',
    lastCaptureDataUrl: null
  };
}

export function findNextOpenTarget(state: DraftState): ActiveSlotTarget {
  const order: ActiveSlotTarget[] =
    state.orderMode === 'FirstPick'
      ? [
          { zone: 'ally', index: 0 },
          { zone: 'enemy', index: 0 },
          { zone: 'enemy', index: 1 },
          { zone: 'ally', index: 1 },
          { zone: 'ally', index: 2 },
          { zone: 'enemy', index: 2 },
          { zone: 'enemy', index: 3 },
          { zone: 'ally', index: 3 },
          { zone: 'ally', index: 4 },
          { zone: 'enemy', index: 4 }
        ]
      : [
          { zone: 'enemy', index: 0 },
          { zone: 'ally', index: 0 },
          { zone: 'ally', index: 1 },
          { zone: 'enemy', index: 1 },
          { zone: 'enemy', index: 2 },
          { zone: 'ally', index: 2 },
          { zone: 'ally', index: 3 },
          { zone: 'enemy', index: 3 },
          { zone: 'enemy', index: 4 },
          { zone: 'ally', index: 4 }
        ];

  for (const step of order) {
    const list = step.zone === 'ally' ? state.allies : state.enemies;
    if (list[step.index] === null) {
      return step;
    }
  }
  const openBan = state.bans.findIndex((id) => id === null);
  if (openBan !== -1) {
    return { zone: 'ban', index: openBan };
  }
  return state.activeTarget;
}

export function getSlotValue(state: DraftState, zone: SlotZone, index: number): number | null {
  if (zone === 'ban') return state.bans[index] ?? null;
  if (zone === 'ally') return state.allies[index] ?? null;
  return state.enemies[index] ?? null;
}

export function assignHeroToTarget(state: DraftState, heroId: number): DraftState {
  const { zone, index } = state.activeTarget;
  const clearDuplicate = (arr: (number | null)[]): (number | null)[] =>
    arr.map((id) => (id === heroId ? null : id));

  const next: DraftState = {
    ...state,
    bans: clearDuplicate(state.bans),
    allies: clearDuplicate(state.allies),
    enemies: clearDuplicate(state.enemies)
  };

  if (zone === 'ban') next.bans[index] = heroId;
  else if (zone === 'ally') next.allies[index] = heroId;
  else next.enemies[index] = heroId;

  next.activeTarget = findNextOpenTarget(next);
  return next;
}
