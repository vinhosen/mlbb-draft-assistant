use crate::models::{HeroMetaEntry, HeroStats, ScoreDelta};
use std::collections::HashMap;

struct SeedHero {
    id: u32,
    name: &'static str,
    aliases: &'static [&'static str],
    roles: &'static [&'static str],
    lanes: &'static [&'static str],
    damage_type: &'static str,
    power_spike: &'static str,
    win_rate: f64,
    pick_rate: f64,
    ban_rate: f64,
    tags: &'static [&'static str],
}

const BASELINE_HEROES: &[SeedHero] = &[
    SeedHero { id: 1, name: "Miya", aliases: &["miya", "มิย่า"], roles: &["Marksman"], lanes: &["Gold"], damage_type: "Physical", power_spike: "Late", win_rate: 0.495, pick_rate: 0.048, ban_rate: 0.012, tags: &["hyper_carry"] },
    SeedHero { id: 2, name: "Balmond", aliases: &["balmond", "บัลมอนด์"], roles: &["Fighter"], lanes: &["Jungle", "EXP"], damage_type: "Physical", power_spike: "Early", win_rate: 0.491, pick_rate: 0.031, ban_rate: 0.008, tags: &["sustain_lifesteal", "frontline_tank"] },
    SeedHero { id: 3, name: "Saber", aliases: &["saber", "เซเบอร์"], roles: &["Assassin"], lanes: &["Jungle", "Roam"], damage_type: "Physical", power_spike: "Early", win_rate: 0.504, pick_rate: 0.042, ban_rate: 0.095, tags: &["pick_off", "burst_single", "anti_dash"] },
    SeedHero { id: 4, name: "Alice", aliases: &["alice", "อลิซ"], roles: &["Mage", "Tank"], lanes: &["EXP", "Mid"], damage_type: "Magic", power_spike: "Late", win_rate: 0.511, pick_rate: 0.018, ban_rate: 0.025, tags: &["sustain_lifesteal", "burst_aoe"] },
    SeedHero { id: 5, name: "Nana", aliases: &["nana", "นานะ"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.502, pick_rate: 0.064, ban_rate: 0.045, tags: &["burst_aoe", "hard_cc"] },
    SeedHero { id: 6, name: "Tigreal", aliases: &["tigreal", "tig", "ไทเกรียล"], roles: &["Tank"], lanes: &["Roam"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.514, pick_rate: 0.069, ban_rate: 0.094, tags: &["aoe_setter", "frontline_tank", "hard_cc"] },
    SeedHero { id: 7, name: "Alucard", aliases: &["alucard", "alu", "อลูคาร์ด"], roles: &["Fighter", "Assassin"], lanes: &["Jungle"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.492, pick_rate: 0.036, ban_rate: 0.007, tags: &["sustain_lifesteal", "dash_heavy"] },
    SeedHero { id: 8, name: "Karina", aliases: &["karina", "คาริน่า"], roles: &["Assassin"], lanes: &["Jungle"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.499, pick_rate: 0.029, ban_rate: 0.018, tags: &["burst_single"] },
    SeedHero { id: 9, name: "Akai", aliases: &["akai", "อาไค", "แพนด้า"], roles: &["Tank"], lanes: &["Roam", "Jungle"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.508, pick_rate: 0.027, ban_rate: 0.021, tags: &["frontline_tank", "hard_cc", "anti_setter"] },
    SeedHero { id: 10, name: "Franco", aliases: &["franco", "แฟรงโก้", "ฮุค"], roles: &["Tank"], lanes: &["Roam"], damage_type: "Physical", power_spike: "Early", win_rate: 0.499, pick_rate: 0.072, ban_rate: 0.051, tags: &["suppress_cc", "frontline_tank", "pick_off", "hard_cc"] },
    SeedHero { id: 11, name: "Bane", aliases: &["bane", "เบน"], roles: &["Fighter", "Mage"], lanes: &["Jungle", "EXP"], damage_type: "Hybrid", power_spike: "Late", win_rate: 0.505, pick_rate: 0.021, ban_rate: 0.006, tags: &["burst_aoe", "sustain_lifesteal"] },
    SeedHero { id: 12, name: "Bruno", aliases: &["bruno", "บรูโน่"], roles: &["Marksman"], lanes: &["Gold"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.521, pick_rate: 0.055, ban_rate: 0.140, tags: &["hyper_carry"] },
    SeedHero { id: 13, name: "Clint", aliases: &["clint", "คลินท์"], roles: &["Marksman"], lanes: &["Gold"], damage_type: "Physical", power_spike: "Early", win_rate: 0.512, pick_rate: 0.049, ban_rate: 0.015, tags: &["poke_artillery", "burst_single"] },
    SeedHero { id: 14, name: "Rafaela", aliases: &["rafaela", "ราฟาเอลา"], roles: &["Support"], lanes: &["Roam"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.517, pick_rate: 0.024, ban_rate: 0.014, tags: &["sustain_lifesteal"] },
    SeedHero { id: 15, name: "Eudora", aliases: &["eudora", "ยูโดร่า"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Early", win_rate: 0.494, pick_rate: 0.032, ban_rate: 0.019, tags: &["burst_single", "hard_cc", "pick_off"] },
    SeedHero { id: 16, name: "Zilong", aliases: &["zilong", "ซิลอง"], roles: &["Fighter", "Assassin"], lanes: &["EXP"], damage_type: "Physical", power_spike: "Late", win_rate: 0.483, pick_rate: 0.033, ban_rate: 0.004, tags: &["pick_off", "burst_single"] },
    SeedHero { id: 17, name: "Fanny", aliases: &["fanny", "แฟนนี่", "สลิง"], roles: &["Assassin"], lanes: &["Jungle"], damage_type: "Physical", power_spike: "Early", win_rate: 0.506, pick_rate: 0.029, ban_rate: 0.412, tags: &["dash_heavy", "burst_single", "hyper_carry"] },
    SeedHero { id: 18, name: "Layla", aliases: &["layla", "เลย์ล่า"], roles: &["Marksman"], lanes: &["Gold"], damage_type: "Physical", power_spike: "Late", win_rate: 0.497, pick_rate: 0.062, ban_rate: 0.011, tags: &["hyper_carry", "poke_artillery"] },
    SeedHero { id: 19, name: "Minotaur", aliases: &["minotaur", "mino", "มิโนทอร์"], roles: &["Tank", "Support"], lanes: &["Roam"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.525, pick_rate: 0.039, ban_rate: 0.074, tags: &["aoe_setter", "frontline_tank", "hard_cc", "sustain_lifesteal"] },
    SeedHero { id: 20, name: "Lolita", aliases: &["lolita", "โลลิต้า"], roles: &["Support", "Tank"], lanes: &["Roam"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.538, pick_rate: 0.019, ban_rate: 0.031, tags: &["aoe_setter", "frontline_tank", "hard_cc"] },
    SeedHero { id: 21, name: "Hayabusa", aliases: &["hayabusa", "haya", "ฮายาบูสะ"], roles: &["Assassin"], lanes: &["Jungle"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.524, pick_rate: 0.044, ban_rate: 0.345, tags: &["dash_heavy", "burst_single", "pick_off"] },
    SeedHero { id: 22, name: "Freya", aliases: &["freya", "เฟรย่า"], roles: &["Fighter"], lanes: &["EXP", "Jungle"], damage_type: "Physical", power_spike: "Early", win_rate: 0.519, pick_rate: 0.017, ban_rate: 0.022, tags: &["sustain_lifesteal", "burst_single"] },
    SeedHero { id: 23, name: "Gord", aliases: &["gord", "กอร์ด"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.501, pick_rate: 0.026, ban_rate: 0.008, tags: &["poke_artillery", "hp_shred", "burst_aoe"] },
    SeedHero { id: 24, name: "Natalia", aliases: &["natalia", "นาตาเลีย"], roles: &["Assassin"], lanes: &["Roam", "Jungle"], damage_type: "Physical", power_spike: "Early", win_rate: 0.507, pick_rate: 0.016, ban_rate: 0.042, tags: &["pick_off", "burst_single"] },
    SeedHero { id: 25, name: "Kagura", aliases: &["kagura", "คากุระ"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.513, pick_rate: 0.034, ban_rate: 0.021, tags: &["burst_aoe", "cc_cleanse"] },
    SeedHero { id: 26, name: "Chou", aliases: &["chou", "โจว"], roles: &["Fighter", "Tank"], lanes: &["EXP", "Roam"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.505, pick_rate: 0.058, ban_rate: 0.048, tags: &["pick_off", "hard_cc", "dash_heavy"] },
    SeedHero { id: 27, name: "Sun", aliases: &["sun", "ซุนหงอคง"], roles: &["Fighter"], lanes: &["EXP", "Jungle"], damage_type: "Physical", power_spike: "Late", win_rate: 0.508, pick_rate: 0.025, ban_rate: 0.011, tags: &["hyper_carry"] },
    SeedHero { id: 28, name: "Alpha", aliases: &["alpha", "อัลฟ่า"], roles: &["Fighter"], lanes: &["Jungle", "EXP"], damage_type: "True", power_spike: "Early", win_rate: 0.518, pick_rate: 0.047, ban_rate: 0.088, tags: &["sustain_lifesteal", "hp_shred", "hard_cc"] },
    SeedHero { id: 29, name: "Ruby", aliases: &["ruby", "รูบี้"], roles: &["Fighter", "Tank"], lanes: &["EXP", "Roam"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.522, pick_rate: 0.045, ban_rate: 0.065, tags: &["sustain_lifesteal", "aoe_setter", "hard_cc"] },
    SeedHero { id: 30, name: "Yi Sun-shin", aliases: &["yss", "yi sun shin", "ยีซุนชิน"], roles: &["Assassin", "Marksman"], lanes: &["Jungle"], damage_type: "Physical", power_spike: "Late", win_rate: 0.510, pick_rate: 0.019, ban_rate: 0.017, tags: &["hyper_carry"] },
    SeedHero { id: 31, name: "Moskov", aliases: &["moskov", "มอสคอฟ"], roles: &["Marksman"], lanes: &["Gold"], damage_type: "Physical", power_spike: "Late", win_rate: 0.516, pick_rate: 0.052, ban_rate: 0.081, tags: &["hyper_carry", "dash_heavy"] },
    SeedHero { id: 32, name: "Johnson", aliases: &["johnson", "js", "จอห์นสัน"], roles: &["Tank"], lanes: &["Roam"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.504, pick_rate: 0.038, ban_rate: 0.041, tags: &["frontline_tank", "aoe_setter", "hard_cc"] },
    SeedHero { id: 33, name: "Cyclops", aliases: &["cyclops", "ไซคลอปส์"], roles: &["Mage"], lanes: &["Mid", "Jungle"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.506, pick_rate: 0.022, ban_rate: 0.007, tags: &["burst_single", "pick_off"] },
    SeedHero { id: 34, name: "Estes", aliases: &["estes", "เอสเตส"], roles: &["Support"], lanes: &["Roam"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.515, pick_rate: 0.031, ban_rate: 0.210, tags: &["sustain_lifesteal"] },
    SeedHero { id: 35, name: "Hilda", aliases: &["hilda", "ฮิลด้า"], roles: &["Fighter", "Tank"], lanes: &["Roam", "EXP"], damage_type: "Physical", power_spike: "Early", win_rate: 0.519, pick_rate: 0.029, ban_rate: 0.056, tags: &["frontline_tank", "sustain_lifesteal"] },
    SeedHero { id: 36, name: "Aurora", aliases: &["aurora", "ออโรร่า"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.526, pick_rate: 0.041, ban_rate: 0.118, tags: &["burst_aoe", "hard_cc"] },
    SeedHero { id: 37, name: "Lapu-Lapu", aliases: &["lapu", "lapu-lapu", "ลาปู"], roles: &["Fighter"], lanes: &["EXP"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.507, pick_rate: 0.022, ban_rate: 0.012, tags: &["frontline_tank", "burst_aoe"] },
    SeedHero { id: 38, name: "Vexana", aliases: &["vexana", "เว็กซาน่า"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.523, pick_rate: 0.051, ban_rate: 0.132, tags: &["burst_aoe", "hard_cc"] },
    SeedHero { id: 39, name: "Roger", aliases: &["roger", "โรเจอร์"], roles: &["Fighter", "Marksman"], lanes: &["Jungle", "Gold"], damage_type: "Physical", power_spike: "Early", win_rate: 0.517, pick_rate: 0.035, ban_rate: 0.089, tags: &["dash_heavy", "hyper_carry"] },
    SeedHero { id: 40, name: "Karrie", aliases: &["karrie", "แคร์รี่"], roles: &["Marksman"], lanes: &["Gold"], damage_type: "True", power_spike: "Mid", win_rate: 0.520, pick_rate: 0.037, ban_rate: 0.075, tags: &["hp_shred", "hyper_carry"] },
    SeedHero { id: 41, name: "Gatotkaca", aliases: &["gatot", "gatotkaca", "กาตอต"], roles: &["Tank", "Fighter"], lanes: &["EXP", "Roam"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.529, pick_rate: 0.046, ban_rate: 0.165, tags: &["frontline_tank", "aoe_setter", "hard_cc"] },
    SeedHero { id: 42, name: "Harley", aliases: &["harley", "ฮาร์ลีย์"], roles: &["Assassin", "Mage"], lanes: &["Jungle", "Mid"], damage_type: "Magic", power_spike: "Early", win_rate: 0.504, pick_rate: 0.028, ban_rate: 0.062, tags: &["pick_off", "burst_single", "dash_heavy"] },
    SeedHero { id: 43, name: "Irithel", aliases: &["irithel", "อิริเทล"], roles: &["Marksman"], lanes: &["Gold"], damage_type: "Physical", power_spike: "Late", win_rate: 0.511, pick_rate: 0.023, ban_rate: 0.011, tags: &["hyper_carry"] },
    SeedHero { id: 44, name: "Grock", aliases: &["grock", "กร็อค"], roles: &["Tank"], lanes: &["Roam"], damage_type: "Physical", power_spike: "Early", win_rate: 0.506, pick_rate: 0.015, ban_rate: 0.019, tags: &["frontline_tank", "aoe_setter", "cc_cleanse"] },
    SeedHero { id: 45, name: "Argus", aliases: &["argus", "อาร์กัส"], roles: &["Fighter"], lanes: &["EXP"], damage_type: "Physical", power_spike: "Late", win_rate: 0.509, pick_rate: 0.024, ban_rate: 0.018, tags: &["hyper_carry"] },
    SeedHero { id: 46, name: "Odette", aliases: &["odette", "โอเด็ตต์"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.508, pick_rate: 0.027, ban_rate: 0.016, tags: &["burst_aoe"] },
    SeedHero { id: 47, name: "Lancelot", aliases: &["lancelot", "lance", "แลนซ์"], roles: &["Assassin"], lanes: &["Jungle"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.502, pick_rate: 0.038, ban_rate: 0.055, tags: &["dash_heavy", "burst_single"] },
    SeedHero { id: 48, name: "Diggie", aliases: &["diggie", "ดิกกี้", "นก"], roles: &["Support"], lanes: &["Roam"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.531, pick_rate: 0.022, ban_rate: 0.184, tags: &["cc_cleanse", "anti_setter"] },
    SeedHero { id: 49, name: "Hylos", aliases: &["hylos", "ไฮลอส"], roles: &["Tank"], lanes: &["Roam", "EXP"], damage_type: "Magic", power_spike: "Early", win_rate: 0.536, pick_rate: 0.044, ban_rate: 0.245, tags: &["frontline_tank", "hard_cc"] },
    SeedHero { id: 50, name: "Zhask", aliases: &["zhask", "ซาสก์"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.521, pick_rate: 0.032, ban_rate: 0.115, tags: &["poke_artillery", "burst_single"] },
    SeedHero { id: 51, name: "Helcurt", aliases: &["helcurt", "เฮลเคิร์ต"], roles: &["Assassin"], lanes: &["Roam", "Jungle"], damage_type: "Physical", power_spike: "Early", win_rate: 0.514, pick_rate: 0.027, ban_rate: 0.145, tags: &["pick_off", "burst_single"] },
    SeedHero { id: 52, name: "Pharsa", aliases: &["pharsa", "ฟาร์ซ่า"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.512, pick_rate: 0.025, ban_rate: 0.023, tags: &["poke_artillery", "burst_aoe"] },
    SeedHero { id: 53, name: "Lesley", aliases: &["lesley", "เลสลีย์"], roles: &["Marksman"], lanes: &["Gold"], damage_type: "True", power_spike: "Late", win_rate: 0.503, pick_rate: 0.047, ban_rate: 0.027, tags: &["hp_shred", "poke_artillery"] },
    SeedHero { id: 54, name: "Jawhead", aliases: &["jawhead", "jh", "จอว์เฮด"], roles: &["Fighter"], lanes: &["Roam", "EXP"], damage_type: "Physical", power_spike: "Early", win_rate: 0.505, pick_rate: 0.019, ban_rate: 0.014, tags: &["pick_off", "hard_cc"] },
    SeedHero { id: 55, name: "Angela", aliases: &["angela", "แองเจล่า"], roles: &["Support"], lanes: &["Roam"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.522, pick_rate: 0.056, ban_rate: 0.220, tags: &["sustain_lifesteal"] },
    SeedHero { id: 56, name: "Gusion", aliases: &["gusion", "gs", "กูเซียน"], roles: &["Assassin"], lanes: &["Jungle", "Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.496, pick_rate: 0.044, ban_rate: 0.032, tags: &["dash_heavy", "burst_single"] },
    SeedHero { id: 57, name: "Valir", aliases: &["valir", "วาลีร์"], roles: &["Mage"], lanes: &["Mid", "Roam"], damage_type: "Magic", power_spike: "Early", win_rate: 0.518, pick_rate: 0.031, ban_rate: 0.044, tags: &["anti_setter", "cc_cleanse", "poke_artillery"] },
    SeedHero { id: 58, name: "Martis", aliases: &["martis", "มาร์ติส"], roles: &["Fighter"], lanes: &["Jungle", "EXP"], damage_type: "Physical", power_spike: "Early", win_rate: 0.511, pick_rate: 0.037, ban_rate: 0.092, tags: &["cc_cleanse", "hard_cc"] },
    SeedHero { id: 59, name: "Uranus", aliases: &["uranus", "ยูเรนัส"], roles: &["Tank"], lanes: &["EXP"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.509, pick_rate: 0.018, ban_rate: 0.015, tags: &["sustain_lifesteal", "frontline_tank"] },
    SeedHero { id: 60, name: "Hanabi", aliases: &["hanabi", "ฮานาบิ"], roles: &["Marksman"], lanes: &["Gold"], damage_type: "Physical", power_spike: "Late", win_rate: 0.494, pick_rate: 0.054, ban_rate: 0.019, tags: &["cc_cleanse", "hyper_carry"] },
    SeedHero { id: 61, name: "Chang'e", aliases: &["change", "chang'e", "ฉางเอ๋อ"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.510, pick_rate: 0.034, ban_rate: 0.018, tags: &["poke_artillery"] },
    SeedHero { id: 62, name: "Kaja", aliases: &["kaja", "คาจา"], roles: &["Support", "Fighter"], lanes: &["Roam"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.515, pick_rate: 0.013, ban_rate: 0.021, tags: &["suppress_cc", "pick_off", "hard_cc"] },
    SeedHero { id: 63, name: "Selena", aliases: &["selena", "เซเลน่า"], roles: &["Assassin", "Mage"], lanes: &["Roam", "Mid"], damage_type: "Magic", power_spike: "Early", win_rate: 0.498, pick_rate: 0.021, ban_rate: 0.029, tags: &["pick_off", "hard_cc"] },
    SeedHero { id: 64, name: "Harith", aliases: &["harith", "ฮาริธ"], roles: &["Mage"], lanes: &["Gold", "Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.527, pick_rate: 0.033, ban_rate: 0.195, tags: &["dash_heavy", "hyper_carry"] },
    SeedHero { id: 65, name: "Claude", aliases: &["claude", "คลอด"], roles: &["Marksman"], lanes: &["Gold"], damage_type: "Physical", power_spike: "Late", win_rate: 0.513, pick_rate: 0.039, ban_rate: 0.052, tags: &["dash_heavy", "burst_aoe", "hyper_carry"] },
    SeedHero { id: 66, name: "Aldous", aliases: &["aldous", "อัลดัส"], roles: &["Fighter"], lanes: &["EXP"], damage_type: "Physical", power_spike: "Late", win_rate: 0.489, pick_rate: 0.022, ban_rate: 0.011, tags: &["burst_single", "pick_off"] },
    SeedHero { id: 67, name: "Thamuz", aliases: &["thamuz", "ทามุซ"], roles: &["Fighter"], lanes: &["EXP", "Jungle"], damage_type: "True", power_spike: "Early", win_rate: 0.516, pick_rate: 0.025, ban_rate: 0.024, tags: &["sustain_lifesteal", "hp_shred"] },
    SeedHero { id: 68, name: "Lunox", aliases: &["lunox", "ลูน็อกซ์"], roles: &["Mage"], lanes: &["Mid", "Jungle"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.518, pick_rate: 0.028, ban_rate: 0.048, tags: &["hp_shred", "burst_single"] },
    SeedHero { id: 69, name: "Kimmy", aliases: &["kimmy", "คิมมี่"], roles: &["Marksman", "Mage"], lanes: &["Gold", "Mid"], damage_type: "Magic", power_spike: "Early", win_rate: 0.495, pick_rate: 0.011, ban_rate: 0.005, tags: &["poke_artillery"] },
    SeedHero { id: 70, name: "Belerick", aliases: &["belerick", "เบเลอริค"], roles: &["Tank"], lanes: &["Roam", "EXP"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.533, pick_rate: 0.036, ban_rate: 0.112, tags: &["frontline_tank", "aoe_setter", "hard_cc"] },
    SeedHero { id: 71, name: "Hanzo", aliases: &["hanzo", "ฮันโซ"], roles: &["Assassin"], lanes: &["Jungle"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.507, pick_rate: 0.019, ban_rate: 0.088, tags: &["poke_artillery", "burst_single"] },
    SeedHero { id: 72, name: "Badang", aliases: &["badang", "บาดาง"], roles: &["Fighter"], lanes: &["EXP", "Roam"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.506, pick_rate: 0.021, ban_rate: 0.016, tags: &["aoe_setter", "hard_cc"] },
    SeedHero { id: 73, name: "Vale", aliases: &["vale", "เวล"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.509, pick_rate: 0.029, ban_rate: 0.022, tags: &["burst_aoe", "hard_cc"] },
    SeedHero { id: 74, name: "Faramis", aliases: &["faramis", "ฟารามิส"], roles: &["Support", "Mage"], lanes: &["Mid", "Roam"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.514, pick_rate: 0.016, ban_rate: 0.034, tags: &["anti_setter", "burst_aoe"] },
    SeedHero { id: 75, name: "Minsitthar", aliases: &["minsitthar", "minsi", "มินซิทาร์"], roles: &["Fighter"], lanes: &["EXP", "Roam"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.520, pick_rate: 0.024, ban_rate: 0.064, tags: &["anti_dash", "frontline_tank", "hard_cc", "pick_off"] },
    SeedHero { id: 76, name: "Kadita", aliases: &["kadita", "คาดิต้า"], roles: &["Mage", "Assassin"], lanes: &["Mid", "Roam"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.515, pick_rate: 0.023, ban_rate: 0.029, tags: &["burst_aoe", "dash_heavy", "pick_off"] },
    SeedHero { id: 77, name: "Guinevere", aliases: &["guinevere", "guin", "กวินิเวียร์"], roles: &["Fighter"], lanes: &["EXP", "Jungle"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.517, pick_rate: 0.033, ban_rate: 0.058, tags: &["aoe_setter", "hard_cc", "dash_heavy"] },
    SeedHero { id: 78, name: "Esmeralda", aliases: &["esmeralda", "esme", "เอสเมอรัลดา"], roles: &["Tank", "Mage"], lanes: &["EXP"], damage_type: "Hybrid", power_spike: "Mid", win_rate: 0.508, pick_rate: 0.022, ban_rate: 0.019, tags: &["sustain_lifesteal", "frontline_tank"] },
    SeedHero { id: 79, name: "Granger", aliases: &["granger", "เกรนเจอร์"], roles: &["Marksman"], lanes: &["Gold", "Jungle"], damage_type: "Physical", power_spike: "Early", win_rate: 0.522, pick_rate: 0.059, ban_rate: 0.175, tags: &["poke_artillery", "burst_single"] },
    SeedHero { id: 80, name: "Terizla", aliases: &["terizla", "เทริซล่า"], roles: &["Fighter", "Tank"], lanes: &["EXP"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.526, pick_rate: 0.044, ban_rate: 0.095, tags: &["frontline_tank", "aoe_setter", "hard_cc"] },
    SeedHero { id: 81, name: "X.Borg", aliases: &["xborg", "x.borg", "เอ็กซ์บอร์ก"], roles: &["Fighter"], lanes: &["EXP", "Jungle"], damage_type: "True", power_spike: "Mid", win_rate: 0.516, pick_rate: 0.028, ban_rate: 0.037, tags: &["hp_shred", "sustain_lifesteal"] },
    SeedHero { id: 82, name: "Dyrroth", aliases: &["dyrroth", "ไดรอธ"], roles: &["Fighter"], lanes: &["EXP", "Jungle"], damage_type: "Physical", power_spike: "Early", win_rate: 0.505, pick_rate: 0.045, ban_rate: 0.041, tags: &["hp_shred", "burst_single"] },
    SeedHero { id: 83, name: "Lylia", aliases: &["lylia", "ไลเลีย"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Early", win_rate: 0.518, pick_rate: 0.021, ban_rate: 0.024, tags: &["burst_aoe", "anti_setter"] },
    SeedHero { id: 84, name: "Ling", aliases: &["ling", "หลิง"], roles: &["Assassin"], lanes: &["Jungle"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.519, pick_rate: 0.037, ban_rate: 0.295, tags: &["dash_heavy", "burst_single", "hyper_carry"] },
    SeedHero { id: 85, name: "Atlas", aliases: &["atlas", "แอตลาส"], roles: &["Tank"], lanes: &["Roam"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.511, pick_rate: 0.027, ban_rate: 0.068, tags: &["aoe_setter", "frontline_tank", "hard_cc"] },
    SeedHero { id: 86, name: "Baxia", aliases: &["baxia", "บาเซีย"], roles: &["Tank"], lanes: &["Jungle", "Roam"], damage_type: "Magic", power_spike: "Early", win_rate: 0.514, pick_rate: 0.017, ban_rate: 0.029, tags: &["anti_heal", "frontline_tank", "hard_cc"] },
    SeedHero { id: 87, name: "Masha", aliases: &["masha", "มาชา"], roles: &["Fighter", "Tank"], lanes: &["EXP", "Roam"], damage_type: "Physical", power_spike: "Late", win_rate: 0.513, pick_rate: 0.015, ban_rate: 0.028, tags: &["hp_shred", "pick_off"] },
    SeedHero { id: 88, name: "Wanwan", aliases: &["wanwan", "วันวัน"], roles: &["Marksman"], lanes: &["Gold"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.504, pick_rate: 0.029, ban_rate: 0.082, tags: &["dash_heavy", "cc_cleanse", "hyper_carry"] },
    SeedHero { id: 89, name: "Silvanna", aliases: &["silvanna", "ซิลแวนน่า"], roles: &["Fighter"], lanes: &["EXP", "Roam"], damage_type: "Magic", power_spike: "Early", win_rate: 0.501, pick_rate: 0.016, ban_rate: 0.009, tags: &["pick_off", "hard_cc"] },
    SeedHero { id: 90, name: "Cecilion", aliases: &["cecilion", "ceci", "เซซิเลียน"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Late", win_rate: 0.528, pick_rate: 0.052, ban_rate: 0.145, tags: &["burst_aoe", "poke_artillery"] },
    SeedHero { id: 91, name: "Carmilla", aliases: &["carmilla", "คาร์มิลลา"], roles: &["Support", "Tank"], lanes: &["Roam"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.530, pick_rate: 0.022, ban_rate: 0.059, tags: &["aoe_setter", "frontline_tank", "sustain_lifesteal"] },
    SeedHero { id: 92, name: "Valentina", aliases: &["valentina", "val", "วาเลนตินา"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.518, pick_rate: 0.041, ban_rate: 0.160, tags: &["burst_aoe", "dash_heavy"] },
    SeedHero { id: 93, name: "Popol and Kupa", aliases: &["popol", "kupa", "โพลโปล"], roles: &["Marksman"], lanes: &["Gold", "Roam"], damage_type: "Physical", power_spike: "Early", win_rate: 0.521, pick_rate: 0.025, ban_rate: 0.044, tags: &["pick_off", "hard_cc"] },
    SeedHero { id: 94, name: "Yu Zhong", aliases: &["yz", "yu zhong", "หยูจง"], roles: &["Fighter"], lanes: &["EXP"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.516, pick_rate: 0.036, ban_rate: 0.068, tags: &["sustain_lifesteal", "frontline_tank", "aoe_setter"] },
    SeedHero { id: 95, name: "Luo Yi", aliases: &["luo yi", "ลั่วอี"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.524, pick_rate: 0.026, ban_rate: 0.072, tags: &["burst_aoe", "hard_cc"] },
    SeedHero { id: 96, name: "Benedetta", aliases: &["benedetta", "bene", "เบเนเดตต้า"], roles: &["Assassin", "Fighter"], lanes: &["EXP", "Jungle"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.514, pick_rate: 0.021, ban_rate: 0.048, tags: &["dash_heavy", "cc_cleanse"] },
    SeedHero { id: 97, name: "Barats", aliases: &["barats", "บารัทส์"], roles: &["Tank", "Fighter"], lanes: &["Jungle", "EXP"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.521, pick_rate: 0.026, ban_rate: 0.065, tags: &["frontline_tank", "suppress_cc", "hard_cc"] },
    SeedHero { id: 98, name: "Fredrinn", aliases: &["fredrinn", "fred", "เฟรดรินน์"], roles: &["Fighter", "Tank"], lanes: &["Jungle", "EXP"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.519, pick_rate: 0.043, ban_rate: 0.095, tags: &["frontline_tank", "hard_cc", "sustain_lifesteal"] },
    SeedHero { id: 99, name: "Brody", aliases: &["brody", "โบรดี้"], roles: &["Marksman"], lanes: &["Gold"], damage_type: "Physical", power_spike: "Early", win_rate: 0.515, pick_rate: 0.036, ban_rate: 0.038, tags: &["burst_single", "pick_off"] },
    SeedHero { id: 100, name: "Yve", aliases: &["yve", "อีฟ"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.513, pick_rate: 0.015, ban_rate: 0.022, tags: &["poke_artillery", "burst_aoe"] },
    SeedHero { id: 101, name: "Mathilda", aliases: &["mathilda", "มาทิลด้า"], roles: &["Support", "Assassin"], lanes: &["Roam"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.529, pick_rate: 0.034, ban_rate: 0.240, tags: &["dash_heavy", "pick_off"] },
    SeedHero { id: 102, name: "Khufra", aliases: &["khufra", "kufra", "khuf", "คูฟร่า", "บอลเด้ง"], roles: &["Tank", "Support"], lanes: &["Roam"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.528, pick_rate: 0.041, ban_rate: 0.089, tags: &["anti_dash", "aoe_setter", "frontline_tank", "hard_cc"] },
    SeedHero { id: 103, name: "Paquito", aliases: &["paquito", "ปาควิโต้"], roles: &["Fighter", "Assassin"], lanes: &["EXP", "Jungle"], damage_type: "Physical", power_spike: "Early", win_rate: 0.506, pick_rate: 0.024, ban_rate: 0.021, tags: &["dash_heavy", "burst_single"] },
    SeedHero { id: 104, name: "Phoveus", aliases: &["phoveus", "โฟเวียส"], roles: &["Fighter"], lanes: &["EXP"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.525, pick_rate: 0.031, ban_rate: 0.140, tags: &["anti_dash", "frontline_tank", "sustain_lifesteal"] },
    SeedHero { id: 105, name: "Beatrix", aliases: &["beatrix", "bea", "เบียทริกซ์"], roles: &["Marksman"], lanes: &["Gold"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.514, pick_rate: 0.042, ban_rate: 0.035, tags: &["burst_aoe", "hyper_carry"] },
    SeedHero { id: 106, name: "Gloo", aliases: &["gloo", "กลู"], roles: &["Tank"], lanes: &["EXP", "Roam"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.518, pick_rate: 0.017, ban_rate: 0.038, tags: &["frontline_tank", "sustain_lifesteal", "pick_off"] },
    SeedHero { id: 107, name: "Natan", aliases: &["natan", "นาทาน"], roles: &["Marksman"], lanes: &["Gold"], damage_type: "Magic", power_spike: "Late", win_rate: 0.523, pick_rate: 0.032, ban_rate: 0.074, tags: &["hyper_carry", "burst_aoe"] },
    SeedHero { id: 108, name: "Xavier", aliases: &["xavier", "เซเวียร์"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Late", win_rate: 0.519, pick_rate: 0.038, ban_rate: 0.049, tags: &["poke_artillery", "burst_aoe", "hard_cc"] },
    SeedHero { id: 109, name: "Aulus", aliases: &["aulus", "อูลัส"], roles: &["Fighter"], lanes: &["Jungle"], damage_type: "Physical", power_spike: "Late", win_rate: 0.504, pick_rate: 0.012, ban_rate: 0.005, tags: &["hyper_carry"] },
    SeedHero { id: 110, name: "Joy", aliases: &["joy", "จอย"], roles: &["Assassin"], lanes: &["Jungle", "Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.527, pick_rate: 0.031, ban_rate: 0.285, tags: &["dash_heavy", "burst_aoe"] },
    SeedHero { id: 111, name: "Aamon", aliases: &["aamon", "อาม่อน"], roles: &["Assassin"], lanes: &["Jungle"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.512, pick_rate: 0.035, ban_rate: 0.044, tags: &["burst_single", "pick_off"] },
    SeedHero { id: 112, name: "Arlott", aliases: &["arlott", "อาร์ล็อตต์"], roles: &["Fighter", "Assassin"], lanes: &["EXP", "Roam"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.520, pick_rate: 0.039, ban_rate: 0.135, tags: &["dash_heavy", "aoe_setter", "hard_cc"] },
    SeedHero { id: 113, name: "Melissa", aliases: &["melissa", "เมลิสสา"], roles: &["Marksman"], lanes: &["Gold"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.517, pick_rate: 0.033, ban_rate: 0.041, tags: &["anti_dash", "hyper_carry"] },
    SeedHero { id: 114, name: "Novaria", aliases: &["novaria", "โนวาเรีย"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.516, pick_rate: 0.028, ban_rate: 0.088, tags: &["poke_artillery", "burst_single"] },
    SeedHero { id: 115, name: "Julian", aliases: &["julian", "จูเลียน"], roles: &["Fighter", "Mage"], lanes: &["Jungle", "EXP", "Mid"], damage_type: "Magic", power_spike: "Early", win_rate: 0.526, pick_rate: 0.044, ban_rate: 0.215, tags: &["sustain_lifesteal", "burst_single", "hard_cc"] },
    SeedHero { id: 116, name: "Nolan", aliases: &["nolan", "โนแลน"], roles: &["Assassin"], lanes: &["Jungle"], damage_type: "Physical", power_spike: "Early", win_rate: 0.514, pick_rate: 0.031, ban_rate: 0.175, tags: &["dash_heavy", "cc_cleanse", "burst_single"] },
    SeedHero { id: 117, name: "Ixia", aliases: &["ixia", "อิคเซีย"], roles: &["Marksman"], lanes: &["Gold"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.519, pick_rate: 0.027, ban_rate: 0.034, tags: &["burst_aoe", "hyper_carry"] },
    SeedHero { id: 118, name: "Cici", aliases: &["cici", "ซิซิ"], roles: &["Fighter"], lanes: &["EXP"], damage_type: "Physical", power_spike: "Early", win_rate: 0.521, pick_rate: 0.036, ban_rate: 0.062, tags: &["hp_shred", "dash_heavy", "sustain_lifesteal"] },
    SeedHero { id: 119, name: "Chip", aliases: &["chip", "ชิป"], roles: &["Support", "Tank"], lanes: &["Roam"], damage_type: "Magic", power_spike: "Early", win_rate: 0.532, pick_rate: 0.024, ban_rate: 0.295, tags: &["frontline_tank", "pick_off", "hard_cc"] },
    SeedHero { id: 120, name: "Zhuxin", aliases: &["zhuxin", "จูซิน"], roles: &["Mage"], lanes: &["Mid"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.535, pick_rate: 0.041, ban_rate: 0.440, tags: &["aoe_setter", "hard_cc", "poke_artillery"] },
    SeedHero { id: 121, name: "Suyou", aliases: &["suyou", "ซูโหย่ว"], roles: &["Assassin", "Fighter"], lanes: &["Jungle", "EXP"], damage_type: "Physical", power_spike: "Early", win_rate: 0.528, pick_rate: 0.048, ban_rate: 0.365, tags: &["dash_heavy", "burst_single", "sustain_lifesteal"] },
    SeedHero { id: 122, name: "Lukas", aliases: &["lukas", "ลูคัส"], roles: &["Fighter"], lanes: &["EXP", "Jungle"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.524, pick_rate: 0.042, ban_rate: 0.275, tags: &["frontline_tank", "sustain_lifesteal", "hard_cc"] },
    SeedHero { id: 123, name: "Edith", aliases: &["edith", "อีดิธ"], roles: &["Tank", "Marksman"], lanes: &["EXP", "Roam"], damage_type: "Magic", power_spike: "Mid", win_rate: 0.525, pick_rate: 0.035, ban_rate: 0.072, tags: &["frontline_tank", "hard_cc", "hp_shred"] },
    SeedHero { id: 124, name: "Floryn", aliases: &["floryn", "ฟลอริน"], roles: &["Support"], lanes: &["Roam"], damage_type: "Magic", power_spike: "Late", win_rate: 0.527, pick_rate: 0.032, ban_rate: 0.145, tags: &["sustain_lifesteal"] },
    SeedHero { id: 125, name: "Yin", aliases: &["yin", "หยิน"], roles: &["Fighter", "Assassin"], lanes: &["Jungle", "EXP"], damage_type: "Physical", power_spike: "Mid", win_rate: 0.498, pick_rate: 0.039, ban_rate: 0.125, tags: &["pick_off", "burst_single", "hard_cc"] }
];

pub fn build_baseline_heroes() -> Vec<HeroMetaEntry> {
    let mut entries: Vec<HeroMetaEntry> = BASELINE_HEROES
        .iter()
        .map(|h| HeroMetaEntry {
            id: h.id,
            name: h.name.to_string(),
            aliases: h.aliases.iter().map(|s| (*s).to_string()).collect(),
            roles: h.roles.iter().map(|s| (*s).to_string()).collect(),
            lanes: h.lanes.iter().map(|s| (*s).to_string()).collect(),
            damage_type: h.damage_type.to_string(),
            power_spike: h.power_spike.to_string(),
            stats: HeroStats {
                win_rate: h.win_rate,
                pick_rate: h.pick_rate,
                ban_rate: h.ban_rate,
            },
            counters: Vec::new(),
            countered_by: Vec::new(),
            synergies: Vec::new(),
            mechanic_tags: h.tags.iter().map(|s| (*s).to_string()).collect(),
        })
        .collect();

    let id_by_name: HashMap<String, u32> = entries
        .iter()
        .map(|h| (h.name.to_lowercase(), h.id))
        .collect();

    let counter_pairs: &[(&str, &str, f64)] = &[
        ("Khufra", "Fanny", 0.16),
        ("Khufra", "Ling", 0.14),
        ("Khufra", "Lancelot", 0.12),
        ("Khufra", "Joy", 0.13),
        ("Khufra", "Harith", 0.12),
        ("Franco", "Fanny", 0.14),
        ("Franco", "Ling", 0.13),
        ("Franco", "Lancelot", 0.11),
        ("Kaja", "Fanny", 0.15),
        ("Kaja", "Ling", 0.14),
        ("Phoveus", "Wanwan", 0.16),
        ("Phoveus", "Harith", 0.14),
        ("Phoveus", "Arlott", 0.13),
        ("Phoveus", "Joy", 0.14),
        ("Minsitthar", "Fanny", 0.15),
        ("Minsitthar", "Ling", 0.14),
        ("Minsitthar", "Harith", 0.12),
        ("Diggie", "Tigreal", 0.16),
        ("Diggie", "Atlas", 0.17),
        ("Diggie", "Khufra", 0.11),
        ("Diggie", "Guinevere", 0.14),
        ("Karrie", "Tigreal", 0.12),
        ("Karrie", "Hylos", 0.14),
        ("Karrie", "Fredrinn", 0.13),
        ("Karrie", "Belerick", 0.14),
        ("Lunox", "Hylos", 0.13),
        ("Lunox", "Fredrinn", 0.12),
        ("Baxia", "Estes", 0.15),
        ("Baxia", "Uranus", 0.14),
        ("Baxia", "Ruby", 0.12),
        ("Baxia", "Yu Zhong", 0.11),
        ("Lolita", "Change", 0.14),
        ("Lolita", "Granger", 0.11),
        ("Valentina", "Tigreal", 0.11),
        ("Valentina", "Atlas", 0.12),
        ("Valentina", "Estes", 0.12),
        ("Melissa", "Fanny", 0.10),
        ("Melissa", "Alucard", 0.12),
    ];

    let synergy_pairs: &[(&str, &str, f64)] = &[
        ("Tigreal", "Xavier", 0.11),
        ("Tigreal", "Pharsa", 0.10),
        ("Tigreal", "Vexana", 0.10),
        ("Atlas", "Odette", 0.12),
        ("Atlas", "Xavier", 0.11),
        ("Atlas", "Luo Yi", 0.10),
        ("Khufra", "Valentina", 0.09),
        ("Khufra", "Xavier", 0.09),
        ("Angela", "Ling", 0.13),
        ("Angela", "Fanny", 0.12),
        ("Angela", "Suyou", 0.11),
        ("Mathilda", "Fredrinn", 0.11),
        ("Mathilda", "Karrie", 0.10),
        ("Diggie", "Fanny", 0.09),
        ("Diggie", "Ling", 0.08),
        ("Carmilla", "Cecilion", 0.12),
        ("Chip", "Fredrinn", 0.11),
        ("Zhuxin", "Suyou", 0.10),
    ];

    let mut counters_map: HashMap<u32, Vec<ScoreDelta>> = HashMap::new();
    let mut countered_by_map: HashMap<u32, Vec<ScoreDelta>> = HashMap::new();
    for (winner, loser, delta) in counter_pairs {
        if let (Some(&win_id), Some(&lose_id)) = (
            id_by_name.get(&winner.to_lowercase()),
            id_by_name.get(&loser.to_lowercase()),
        ) {
            counters_map.entry(win_id).or_default().push(ScoreDelta {
                hero_id: lose_id,
                score_delta: *delta,
            });
            countered_by_map.entry(lose_id).or_default().push(ScoreDelta {
                hero_id: win_id,
                score_delta: -*delta,
            });
        }
    }

    let mut synergy_map: HashMap<u32, Vec<ScoreDelta>> = HashMap::new();
    for (a, b, delta) in synergy_pairs {
        if let (Some(&id_a), Some(&id_b)) = (
            id_by_name.get(&a.to_lowercase()),
            id_by_name.get(&b.to_lowercase()),
        ) {
            synergy_map.entry(id_a).or_default().push(ScoreDelta {
                hero_id: id_b,
                score_delta: *delta,
            });
            synergy_map.entry(id_b).or_default().push(ScoreDelta {
                hero_id: id_a,
                score_delta: *delta,
            });
        }
    }

    for entry in &mut entries {
        if let Some(c) = counters_map.remove(&entry.id) {
            entry.counters = c;
        }
        if let Some(cb) = countered_by_map.remove(&entry.id) {
            entry.countered_by = cb;
        }
        if let Some(syn) = synergy_map.remove(&entry.id) {
            entry.synergies = syn;
        }
    }

    entries
}
