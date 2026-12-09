use crate::models::{HeroMetaEntry, MatchResult};
use strsim::{jaro_winkler, normalized_levenshtein};

const CONFIRMED_THRESHOLD: f32 = 0.88;
const UNCERTAIN_THRESHOLD: f32 = 0.65;

#[derive(Debug, Clone)]
struct SearchTerm {
    hero_id: u32,
    hero_name: String,
    normalized: String,
    is_canonical: bool,
}

#[derive(Debug, Clone)]
pub struct HeroMatcher {
    terms: Vec<SearchTerm>,
}

impl HeroMatcher {
    pub fn from_heroes(heroes: &[HeroMetaEntry]) -> Self {
        let mut terms = Vec::with_capacity(heroes.len() * 3);
        for hero in heroes {
            let norm_name = normalize_ocr(&hero.name);
            if !norm_name.is_empty() {
                terms.push(SearchTerm {
                    hero_id: hero.id,
                    hero_name: hero.name.clone(),
                    normalized: norm_name,
                    is_canonical: true,
                });
            }
            for alias in &hero.aliases {
                let norm_alias = normalize_ocr(alias);
                if !norm_alias.is_empty() {
                    terms.push(SearchTerm {
                        hero_id: hero.id,
                        hero_name: hero.name.clone(),
                        normalized: norm_alias,
                        is_canonical: false,
                    });
                }
            }
        }
        Self { terms }
    }

    pub fn match_name(&self, raw_ocr: &str) -> MatchResult {
        let cleaned = normalize_ocr(raw_ocr);
        if cleaned.len() < 2 {
            return MatchResult {
                hero_id: None,
                hero_name: None,
                raw_text: raw_ocr.to_string(),
                confidence: 0.0,
                is_uncertain: false,
            };
        }

        let ocr_repaired = repair_common_ocr_digits(&cleaned);
        let mut best_score = 0.0f32;
        let mut best_hero_id: Option<u32> = None;
        let mut best_hero_name: Option<String> = None;

        for term in &self.terms {
            let sim_raw = combined_similarity(&cleaned, &term.normalized);
            let sim_rep = if ocr_repaired != cleaned {
                combined_similarity(&ocr_repaired, &term.normalized) * 0.98
            } else {
                0.0
            };
            let mut score = sim_raw.max(sim_rep);
            if !term.is_canonical && score < 0.99 {
                score *= 0.97;
            }
            if score > best_score {
                best_score = score;
                best_hero_id = Some(term.hero_id);
                best_hero_name = Some(term.hero_name.clone());
            }
        }

        let clamped = best_score.clamp(0.0, 1.0);
        if clamped >= CONFIRMED_THRESHOLD {
            MatchResult {
                hero_id: best_hero_id,
                hero_name: best_hero_name,
                raw_text: raw_ocr.to_string(),
                confidence: clamped,
                is_uncertain: false,
            }
        } else if clamped >= UNCERTAIN_THRESHOLD {
            MatchResult {
                hero_id: best_hero_id,
                hero_name: best_hero_name,
                raw_text: raw_ocr.to_string(),
                confidence: clamped,
                is_uncertain: true,
            }
        } else {
            MatchResult {
                hero_id: None,
                hero_name: None,
                raw_text: raw_ocr.to_string(),
                confidence: clamped,
                is_uncertain: false,
            }
        }
    }
}

fn combined_similarity(a: &str, b: &str) -> f32 {
    if a == b {
        return 1.0;
    }
    let jw = jaro_winkler(a, b) as f32;
    let lev = normalized_levenshtein(a, b) as f32;
    (0.65 * jw) + (0.35 * lev)
}

fn normalize_ocr(input: &str) -> String {
    input
        .trim()
        .chars()
        .filter(|c| c.is_alphanumeric() || *c == ' ' || *c == '-' || *c == '\'')
        .flat_map(|c| c.to_lowercase())
        .collect::<String>()
        .split_whitespace()
        .collect::<Vec<_>>()
        .join(" ")
}

fn repair_common_ocr_digits(input: &str) -> String {
    input
        .chars()
        .map(|c| match c {
            '0' => 'o',
            '1' => 'i',
            '3' => 'e',
            '4' => 'a',
            '5' => 's',
            '8' => 'b',
            other => other,
        })
        .collect()
}
