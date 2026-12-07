-- Seed mínimo para o teste de integração (H2). Personagens 1, 3, 5 e 7 = time inicial do cadastro.
INSERT INTO villages (id, name, description, created_at) VALUES (1, 'Vila da Brasa Ardente', 'Teste', CURRENT_TIMESTAMP);
INSERT INTO characters (id, name, village_id, element, rarity, base_hp, base_chakra, base_attack, base_defense, base_speed, description, created_at) VALUES
(1, 'Ren Kagura', 1, 'FOGO', 'EPICA', 520, 130, 70, 44, 64, 'Principal', CURRENT_TIMESTAMP),
(3, 'Mira Sazanami', 1, 'AGUA', 'EPICA', 480, 150, 55, 52, 60, 'Curandeira', CURRENT_TIMESTAMP),
(5, 'Sora Inazuma', 1, 'RAIO', 'EPICA', 450, 140, 74, 40, 78, 'Relâmpago', CURRENT_TIMESTAMP),
(7, 'Dain Kurogane', 1, 'TERRA', 'EPICA', 620, 100, 60, 70, 44, 'Muralha', CURRENT_TIMESTAMP);
INSERT INTO jutsus (id, character_id, name, type, element, power, chakra_cost, cooldown, target_type, status_type, status_magnitude, status_duration, created_at) VALUES
(1, 1, 'Labareda Cortante', 'ATTACK', 'FOGO', 55, 12, 1, 'SINGLE', 'NONE', 0, 0, CURRENT_TIMESTAMP),
(2, 3, 'Lâmina d''Água', 'ATTACK', 'AGUA', 50, 12, 1, 'SINGLE', 'NONE', 0, 0, CURRENT_TIMESTAMP),
(3, 5, 'Relâmpago Cortante', 'ATTACK', 'RAIO', 58, 12, 1, 'SINGLE', 'NONE', 0, 0, CURRENT_TIMESTAMP),
(4, 7, 'Punho de Rocha', 'ATTACK', 'TERRA', 52, 12, 1, 'SINGLE', 'NONE', 0, 0, CURRENT_TIMESTAMP);
INSERT INTO campaign_stages (id, chapter, stage_order, name, enemy_team, reward_xp, reward_gold, required_stage_id, created_at)
VALUES (1, 1, 1, 'Trilha da Brasa', '[{"characterId":1,"level":1}]', 60, 80, NULL, CURRENT_TIMESTAMP);
INSERT INTO summon_banners (id, name, type, cost_currency, cost_amount, rates, created_at)
VALUES (1, 'Banner Permanente', 'PERMANENT', 'FREE_GEMS', 100, '{"COMUM":60,"RARA":30,"EPICA":9,"LENDARIA":1}', CURRENT_TIMESTAMP);
INSERT INTO missions (id, type, goal_type, target, reward, name, created_at)
VALUES (1, 'DAILY', 'WIN_BATTLES', 3, 'GOLD:200', 'Vença 3 batalhas', CURRENT_TIMESTAMP);
