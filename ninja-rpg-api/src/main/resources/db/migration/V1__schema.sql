-- V1: schema completo do MVP (PDF). Chaves primárias BIGINT (UUID em battles), todas com created_at.
-- Nota: campos JSON (enemy_team, defense_team, rates, config) são guardados como TEXT com JSON válido,
-- para o mesmo schema rodar no Postgres (produção) e no H2 (testes). Em produção podem virar JSONB.

CREATE TABLE IF NOT EXISTS villages (
    id BIGSERIAL PRIMARY KEY, name VARCHAR(80) NOT NULL, description VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS characters (
    id BIGSERIAL PRIMARY KEY, name VARCHAR(80) NOT NULL, village_id BIGINT REFERENCES villages(id),
    element VARCHAR(20) NOT NULL, rarity VARCHAR(20) NOT NULL,
    base_hp INT NOT NULL, base_chakra INT NOT NULL, base_attack INT NOT NULL,
    base_defense INT NOT NULL, base_speed INT NOT NULL, description VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS jutsus (
    id BIGSERIAL PRIMARY KEY, character_id BIGINT NOT NULL REFERENCES characters(id),
    name VARCHAR(80) NOT NULL, type VARCHAR(20) NOT NULL, element VARCHAR(20) NOT NULL,
    power INT NOT NULL, chakra_cost INT NOT NULL, cooldown INT NOT NULL,
    target_type VARCHAR(20) NOT NULL, status_type VARCHAR(20) DEFAULT 'NONE',
    status_magnitude INT NOT NULL DEFAULT 0, status_duration INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS status_effects (
    id BIGSERIAL PRIMARY KEY, type VARCHAR(30) NOT NULL, magnitude INT NOT NULL, duration_turns INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS equipment (
    id BIGSERIAL PRIMARY KEY, name VARCHAR(80) NOT NULL, slot VARCHAR(20) NOT NULL,
    bonus_hp INT NOT NULL DEFAULT 0, bonus_attack INT NOT NULL DEFAULT 0,
    bonus_defense INT NOT NULL DEFAULT 0, bonus_speed INT NOT NULL DEFAULT 0,
    set_id VARCHAR(40), price INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS campaign_stages (
    id BIGSERIAL PRIMARY KEY, chapter INT NOT NULL, stage_order INT NOT NULL,
    name VARCHAR(100) NOT NULL, enemy_team TEXT NOT NULL,
    reward_xp INT NOT NULL, reward_gold INT NOT NULL, required_stage_id BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY, username VARCHAR(50) NOT NULL UNIQUE, email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL, gold BIGINT NOT NULL DEFAULT 500,
    free_gems BIGINT NOT NULL DEFAULT 50, premium_gems BIGINT NOT NULL DEFAULT 0,
    account_level INT NOT NULL DEFAULT 1, version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS player_characters (
    id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES users(id),
    character_id BIGINT NOT NULL REFERENCES characters(id),
    level INT NOT NULL DEFAULT 1, xp INT NOT NULL DEFAULT 0, star_rank INT NOT NULL DEFAULT 1,
    team_slot INT, is_main BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS player_jutsus (
    id BIGSERIAL PRIMARY KEY, player_character_id BIGINT NOT NULL REFERENCES player_characters(id),
    jutsu_id BIGINT NOT NULL REFERENCES jutsus(id), level INT NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS player_equipment (
    id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES users(id),
    equipment_id BIGINT NOT NULL REFERENCES equipment(id),
    player_character_id BIGINT REFERENCES player_characters(id),
    upgrade_level INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS stage_progress (
    user_id BIGINT NOT NULL, stage_id BIGINT NOT NULL, stars INT NOT NULL DEFAULT 0,
    cleared_at TIMESTAMP, created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, stage_id)
);
CREATE TABLE IF NOT EXISTS arena_profiles (
    user_id BIGINT PRIMARY KEY, rating INT NOT NULL DEFAULT 1000,
    wins INT NOT NULL DEFAULT 0, losses INT NOT NULL DEFAULT 0,
    defense_team TEXT, created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS battles (
    id UUID PRIMARY KEY, type VARCHAR(10) NOT NULL, attacker_id BIGINT NOT NULL,
    defender_id BIGINT, stage_id BIGINT, rng_seed BIGINT NOT NULL,
    result VARCHAR(20), log TEXT, state TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS wallet_transactions (
    id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL, currency VARCHAR(20) NOT NULL,
    delta BIGINT NOT NULL, reason VARCHAR(120) NOT NULL, balance_after BIGINT NOT NULL,
    idempotency_key VARCHAR(100) UNIQUE, created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS summon_banners (
    id BIGSERIAL PRIMARY KEY, name VARCHAR(80) NOT NULL, type VARCHAR(20) NOT NULL,
    cost_currency VARCHAR(20) NOT NULL, cost_amount INT NOT NULL, rates TEXT,
    start_at TIMESTAMP, end_at TIMESTAMP, created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS summon_log (
    id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL, banner_id BIGINT NOT NULL,
    character_id BIGINT NOT NULL, rarity VARCHAR(20) NOT NULL, pity_count INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS pity_counters (
    user_id BIGINT NOT NULL, banner_id BIGINT NOT NULL, counter INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(), PRIMARY KEY (user_id, banner_id)
);
CREATE TABLE IF NOT EXISTS passives (
    id BIGSERIAL PRIMARY KEY, character_id BIGINT NOT NULL REFERENCES characters(id),
    name VARCHAR(80) NOT NULL, trigger VARCHAR(20) NOT NULL,
    effect_type VARCHAR(30) NOT NULL, magnitude INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS talents (
    id BIGSERIAL PRIMARY KEY, character_id BIGINT NOT NULL REFERENCES characters(id),
    parent_id BIGINT REFERENCES talents(id), name VARCHAR(80) NOT NULL, cost INT NOT NULL,
    effect_type VARCHAR(30) NOT NULL, magnitude INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS player_talents (
    player_character_id BIGINT NOT NULL, talent_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(), PRIMARY KEY (player_character_id, talent_id)
);
CREATE TABLE IF NOT EXISTS items (
    id BIGSERIAL PRIMARY KEY, type VARCHAR(20) NOT NULL, name VARCHAR(80) NOT NULL,
    rarity VARCHAR(20) NOT NULL, set_id VARCHAR(40), max_stack INT NOT NULL DEFAULT 99,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS inventory_items (
    id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL, item_id BIGINT NOT NULL REFERENCES items(id),
    quantity INT NOT NULL DEFAULT 1, upgrade_level INT NOT NULL DEFAULT 0, equipped_on BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS clans (
    id BIGSERIAL PRIMARY KEY, name VARCHAR(80) NOT NULL, leader_id BIGINT NOT NULL,
    level INT NOT NULL DEFAULT 1, description VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS clan_members (
    clan_id BIGINT NOT NULL, user_id BIGINT NOT NULL, role VARCHAR(20) NOT NULL DEFAULT 'MEMBER',
    joined_at TIMESTAMP NOT NULL DEFAULT NOW(), created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    PRIMARY KEY (clan_id, user_id)
);
CREATE TABLE IF NOT EXISTS friendships (
    user_a BIGINT NOT NULL, user_b BIGINT NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT NOW(), PRIMARY KEY (user_a, user_b)
);
CREATE TABLE IF NOT EXISTS messages (
    id BIGSERIAL PRIMARY KEY, type VARCHAR(20) NOT NULL, sender_id BIGINT NOT NULL,
    recipient_id BIGINT, clan_id BIGINT, body VARCHAR(300) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS missions (
    id BIGSERIAL PRIMARY KEY, type VARCHAR(20) NOT NULL, goal_type VARCHAR(40) NOT NULL,
    target INT NOT NULL, reward VARCHAR(100) NOT NULL, name VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS player_missions (
    user_id BIGINT NOT NULL, mission_id BIGINT NOT NULL, period_key VARCHAR(20) NOT NULL,
    progress INT NOT NULL DEFAULT 0, claimed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, mission_id, period_key)
);
CREATE TABLE IF NOT EXISTS events (
    id BIGSERIAL PRIMARY KEY, name VARCHAR(100) NOT NULL,
    start_at TIMESTAMP NOT NULL, end_at TIMESTAMP NOT NULL, config TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS shop_items (
    id BIGSERIAL PRIMARY KEY, item_id BIGINT REFERENCES items(id), currency VARCHAR(20) NOT NULL,
    price INT NOT NULL, limit_per_period INT, period VARCHAR(20), stock INT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS shop_purchases (
    id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL, shop_item_id BIGINT NOT NULL,
    quantity INT NOT NULL DEFAULT 1, period_key VARCHAR(20),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS idempotency_keys (
    idempotency_key VARCHAR(100) PRIMARY KEY, user_id BIGINT NOT NULL, scope VARCHAR(200), response TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_player_characters_user ON player_characters(user_id);
CREATE INDEX IF NOT EXISTS idx_battles_attacker ON battles(attacker_id);
CREATE INDEX IF NOT EXISTS idx_jutsus_character ON jutsus(character_id);
