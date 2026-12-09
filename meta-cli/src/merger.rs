use crate::models::{HeroMetaEntry, LiveStatsPatch, MechanicsFile, ScoreDelta};
use std::collections::{HashMap, HashSet};

pub fn merge_dataset(
    mut heroes: Vec<HeroMetaEntry>,
    live_patches: &HashMap<String, LiveStatsPatch>,
    mechanics: Option<&MechanicsFile>,
) -> Vec<HeroMetaEntry> {
    for hero in &mut heroes {
        if let Some(patch) = live_patches.get(&hero.name.to_lowercase()) {
            if let Some(wr) = patch.win_rate {
                hero.stats.win_rate = wr;
            }
            if let Some(pr) = patch.pick_rate {
                hero.stats.pick_rate = pr;
            }
            if let Some(br) = patch.ban_rate {
                hero.stats.ban_rate = br;
            }
        }
    }

    let id_by_name: HashMap<String, u32> = heroes
        .iter()
        .map(|h| (h.name.to_lowercase(), h.id))
        .collect();

    if let Some(mech) = mechanics {
        for hero in &mut heroes {
            if let Some(rule) = mech.heroes.get(&hero.id.to_string()) {
                let mut existing: HashSet<String> = hero.mechanic_tags.iter().cloned().collect();
                for tag in &rule.tags {
                    if existing.insert(tag.clone()) {
                        hero.mechanic_tags.push(tag.clone());
                    }
                }
                for target_name in &rule.hard_counters {
                    if let Some(&target_id) = id_by_name.get(&target_name.to_lowercase()) {
                        if target_id != hero.id
                            && hero.counters.iter().all(|c| c.hero_id != target_id)
                        {
                            hero.counters.push(ScoreDelta {
                                hero_id: target_id,
                                score_delta: 0.12,
                            });
                        }
                    }
                }
            }
        }
    }

    heroes.sort_by_key(|h| h.id);
    heroes
}
