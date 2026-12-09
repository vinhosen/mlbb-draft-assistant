export type DraftPhase =
  | 'BanPhase'
  | 'EarlyPick'
  | 'MidPick'
  | 'LatePick'
  | 'Complete';

export type SlotZone = 'ban' | 'ally' | 'enemy';

export type DraftOrderMode = 'FirstPick' | 'SecondPick';

export interface HeroSummary {
  id: number;
  name: string;
  aliases: string[];
  roles: string[];
  lanes: string[];
  damage_type: string;
  power_spike: string;
  win_rate: number;
  pick_rate: number;
  ban_rate: number;
  tier: string;
  mechanic_tags: string[];
}

export interface DraftRequest {
  allies: number[];
  enemies: number[];
  bans: number[];
  favorite_hero_ids: number[];
  preferred_lanes: string[];
  prioritize_pool: boolean;
  top_n: number;
}

export interface DraftRecommendation {
  hero_id: number;
  hero_name: string;
  role: string;
  lane: string;
  damage_type: string;
  tier: string;
  total_score: number;
  counter_score: number;
  synergy_score: number;
  comp_balance_score: number;
  meta_score: number;
  pool_score: number;
  lookahead_risk: number;
  reason_tags: string[];
  counters_targets: string[];
}

export interface DraftEvaluation {
  draft_phase: DraftPhase;
  recommendations: DraftRecommendation[];
  team_warnings: string[];
}

export interface MatchResult {
  hero_id: number | null;
  hero_name: string | null;
  raw_text: string;
  confidence: number;
  is_uncertain: boolean;
}

export interface HeroPoolProfile {
  favoriteIds: number[];
  preferredLanes: string[];
  prioritizePool: boolean;
}

export interface ActiveSlotTarget {
  zone: SlotZone;
  index: number;
}
