-- V2: seed do catálogo original do continente de Kairen.
-- Vilas (6), personagens (12), jutsus (36), equipamentos (9), fases (8), banners, missões, itens, loja e evento.
-- IDs explícitos: o cadastro usa os personagens 1, 3, 5 e 7 como time inicial.

INSERT INTO villages (id, name, description) VALUES
(1, 'Vila da Brasa Ardente', 'Vila forjada nas encostas de um vulcão adormecido; seus ninjas dominam o Fogo.'),
(2, 'Vila da Maré Serena', 'Vila portuária entre canais e névoa; seus ninjas dominam a Água.'),
(3, 'Vila do Pico do Trovão', 'Vila no alto da montanha mais alta de Kairen; seus ninjas dominam o Raio.'),
(4, 'Vila da Rocha Silenciosa', 'Vila escavada na montanha; seus ninjas dominam a Terra.'),
(5, 'Vila do Vento Cortante', 'Vila nas planícies varridas pelo vento; seus ninjas dominam o Vento.'),
(6, 'Vila do Véu Sombrio', 'Vila oculta atrás de um véu de névoa escura; seus ninjas dominam a Sombra.');

INSERT INTO characters (id, name, village_id, element, rarity, base_hp, base_chakra, base_attack, base_defense, base_speed, description) VALUES
(1, 'Ren Kagura', 1, 'FOGO', 'EPICA', 520, 130, 70, 44, 64, 'Espadachim da Brasa, personagem principal de Kairen.'),
(2, 'Ayla Hoshimi', 1, 'FOGO', 'RARA', 470, 110, 62, 48, 58, 'Guardiã das chamas da Vila da Brasa.'),
(3, 'Mira Sazanami', 2, 'AGUA', 'EPICA', 480, 150, 55, 52, 60, 'Curandeira das marés, mestra das águas calmas.'),
(4, 'Kaito Umihara', 2, 'AGUA', 'COMUM', 500, 120, 58, 55, 50, 'Pescador-ninja que luta com a força do mar.'),
(5, 'Sora Inazuma', 3, 'RAIO', 'EPICA', 450, 140, 74, 40, 78, 'O relâmpago vivo do Pico do Trovão.'),
(6, 'Riku Hayate', 3, 'RAIO', 'RARA', 430, 120, 66, 42, 72, 'Mensageiro veloz que carrega a tempestade.'),
(7, 'Dain Kurogane', 4, 'TERRA', 'EPICA', 620, 100, 60, 70, 44, 'Muralha viva da Rocha Silenciosa.'),
(8, 'Hana Ishida', 4, 'TERRA', 'COMUM', 540, 110, 55, 62, 48, 'Artesã que molda pedra como argila.'),
(9, 'Kaze Shiratori', 5, 'VENTO', 'EPICA', 460, 130, 68, 42, 80, 'O vento que ninguém vê chegar.'),
(10, 'Aiko Tsubasa', 5, 'VENTO', 'RARA', 440, 120, 60, 46, 74, 'Arqueira das correntes de ar.'),
(11, 'Kuro Yamikage', 6, 'SOMBRA', 'LENDARIA', 500, 160, 76, 48, 70, 'O senhor do Véu, lenda viva de Kairen.'),
(12, 'Luna Umbra', 6, 'SOMBRA', 'RARA', 470, 150, 64, 46, 66, 'Sacerdotisa das sombras que curam.');

-- Jutsus: (character_id, name, type, element, power, chakra_cost, cooldown, target_type, status_type, magnitude, duration)
INSERT INTO jutsus (character_id, name, type, element, power, chakra_cost, cooldown, target_type, status_type, status_magnitude, status_duration) VALUES
(1, 'Labareda Cortante', 'ATTACK', 'FOGO', 55, 12, 1, 'SINGLE', 'NONE', 0, 0),
(1, 'Explosão Ígnea', 'ATTACK', 'FOGO', 80, 22, 3, 'ALL_ENEMIES', 'NONE', 0, 0),
(1, 'Chama Ardente', 'DEBUFF', 'FOGO', 0, 15, 3, 'SINGLE', 'BURN', 12, 3),
(2, 'Punho de Brasa', 'ATTACK', 'FOGO', 45, 10, 1, 'SINGLE', 'NONE', 0, 0),
(2, 'Chuva de Faíscas', 'ATTACK', 'FOGO', 65, 20, 2, 'ALL_ENEMIES', 'NONE', 0, 0),
(2, 'Escudo de Cinzas', 'BUFF', 'FOGO', 0, 14, 3, 'SELF', 'SHIELD', 40, 1),
(3, 'Lâmina d''Água', 'ATTACK', 'AGUA', 50, 12, 1, 'SINGLE', 'NONE', 0, 0),
(3, 'Maré Curativa', 'HEAL', 'AGUA', 60, 18, 2, 'ALLY', 'NONE', 0, 0),
(3, 'Névoa Paralisante', 'DEBUFF', 'AGUA', 0, 16, 3, 'SINGLE', 'STUN', 0, 1),
(4, 'Jato d''Água', 'ATTACK', 'AGUA', 42, 10, 1, 'SINGLE', 'NONE', 0, 0),
(4, 'Onda Crescente', 'ATTACK', 'AGUA', 60, 18, 2, 'ALL_ENEMIES', 'NONE', 0, 0),
(4, 'Correnteza Veloz', 'BUFF', 'AGUA', 0, 12, 2, 'SELF', 'ATK_UP', 10, 2),
(5, 'Relâmpago Cortante', 'ATTACK', 'RAIO', 58, 12, 1, 'SINGLE', 'NONE', 0, 0),
(5, 'Tempestade Elétrica', 'ATTACK', 'RAIO', 85, 24, 3, 'ALL_ENEMIES', 'NONE', 0, 0),
(5, 'Choque Atordoante', 'DEBUFF', 'RAIO', 20, 16, 3, 'SINGLE', 'STUN', 0, 1),
(6, 'Faísca Veloz', 'ATTACK', 'RAIO', 46, 10, 1, 'SINGLE', 'NONE', 0, 0),
(6, 'Corrente Elétrica', 'DEBUFF', 'RAIO', 0, 14, 3, 'SINGLE', 'SPD_DOWN', 8, 2),
(6, 'Punho Trovejante', 'ATTACK', 'RAIO', 70, 20, 2, 'SINGLE', 'NONE', 0, 0),
(7, 'Punho de Rocha', 'ATTACK', 'TERRA', 52, 12, 1, 'SINGLE', 'NONE', 0, 0),
(7, 'Muralha de Pedra', 'BUFF', 'TERRA', 0, 14, 3, 'SELF', 'SHIELD', 60, 1),
(7, 'Terremoto', 'ATTACK', 'TERRA', 78, 22, 3, 'ALL_ENEMIES', 'NONE', 0, 0),
(8, 'Pedra Lançada', 'ATTACK', 'TERRA', 40, 10, 1, 'SINGLE', 'NONE', 0, 0),
(8, 'Armadura de Argila', 'BUFF', 'TERRA', 0, 12, 2, 'SELF', 'SHIELD', 35, 1),
(8, 'Espinhos de Terra', 'DEBUFF', 'TERRA', 0, 14, 3, 'SINGLE', 'SPD_DOWN', 10, 2),
(9, 'Lâmina de Vento', 'ATTACK', 'VENTO', 56, 12, 1, 'SINGLE', 'NONE', 0, 0),
(9, 'Furacão Cortante', 'ATTACK', 'VENTO', 82, 22, 3, 'ALL_ENEMIES', 'NONE', 0, 0),
(9, 'Vendaval Veloz', 'BUFF', 'VENTO', 0, 14, 2, 'SELF', 'ATK_UP', 12, 2),
(10, 'Pena Cortante', 'ATTACK', 'VENTO', 44, 10, 1, 'SINGLE', 'NONE', 0, 0),
(10, 'Redemoinho', 'ATTACK', 'VENTO', 64, 18, 2, 'ALL_ENEMIES', 'NONE', 0, 0),
(10, 'Brisa Restauradora', 'HEAL', 'VENTO', 55, 16, 2, 'ALLY', 'NONE', 0, 0),
(11, 'Garra Sombria', 'ATTACK', 'SOMBRA', 62, 14, 1, 'SINGLE', 'NONE', 0, 0),
(11, 'Véu da Noite', 'DEBUFF', 'SOMBRA', 0, 18, 3, 'SINGLE', 'ATK_DOWN', 12, 2),
(11, 'Devorador de Sombras', 'ATTACK', 'SOMBRA', 95, 26, 4, 'SINGLE', 'NONE', 0, 0),
(12, 'Dardo Umbral', 'ATTACK', 'SOMBRA', 48, 10, 1, 'SINGLE', 'NONE', 0, 0),
(12, 'Abraço Sombrio', 'DEBUFF', 'SOMBRA', 0, 18, 3, 'SINGLE', 'STUN', 0, 1),
(12, 'Sombra Curativa', 'HEAL', 'SOMBRA', 50, 16, 2, 'SELF', 'NONE', 0, 0);

INSERT INTO equipment (id, name, slot, bonus_hp, bonus_attack, bonus_defense, bonus_speed, set_id, price) VALUES
(1, 'Kunai de Aço Negro', 'WEAPON', 0, 12, 0, 4, 'BRASA', 300),
(2, 'Katana da Brasa', 'WEAPON', 10, 18, 0, 2, 'BRASA', 800),
(3, 'Manto do Trovão', 'ARMOR', 40, 0, 10, 6, 'TROVAO', 700),
(4, 'Armadura de Rocha', 'ARMOR', 60, 0, 16, 0, 'ROCHA', 750),
(5, 'Amuleto da Maré', 'ACCESSORY', 20, 4, 4, 8, 'MARE', 500),
(6, 'Anel Sombrio', 'ACCESSORY', 15, 8, 2, 6, 'SOMBRA', 900),
(7, 'Lâmina do Vento', 'WEAPON', 5, 15, 0, 8, 'VENTO', 650),
(8, 'Couraça da Névoa', 'ARMOR', 45, 2, 12, 3, 'MARE', 600),
(9, 'Colar do Guardião', 'ACCESSORY', 30, 0, 8, 2, 'ROCHA', 550);

INSERT INTO campaign_stages (id, chapter, stage_order, name, enemy_team, reward_xp, reward_gold, required_stage_id) VALUES
(1, 1, 1, 'Trilha da Brasa', '[{"characterId":1,"level":1},{"characterId":4,"level":1}]', 60, 80, NULL),
(2, 1, 2, 'Ponte da Névoa', '[{"characterId":3,"level":2},{"characterId":2,"level":1}]', 80, 100, 1),
(3, 1, 3, 'Caverna do Trovão', '[{"characterId":5,"level":2},{"characterId":6,"level":2}]', 100, 120, 2),
(4, 1, 4, 'Guardião da Rocha', '[{"characterId":7,"level":3}]', 140, 160, 3),
(5, 2, 1, 'Ventos da Planície', '[{"characterId":9,"level":3},{"characterId":10,"level":3}]', 160, 180, 4),
(6, 2, 2, 'Véu Sombrio', '[{"characterId":11,"level":4},{"characterId":12,"level":3}]', 200, 220, 5),
(7, 2, 3, 'Arena dos Quatro Ventos', '[{"characterId":1,"level":4},{"characterId":5,"level":4},{"characterId":9,"level":4}]', 240, 260, 6),
(8, 2, 4, 'O Senhor do Véu', '[{"characterId":11,"level":5},{"characterId":12,"level":4},{"characterId":7,"level":4}]', 300, 320, 7);

INSERT INTO summon_banners (id, name, type, cost_currency, cost_amount, rates, start_at, end_at) VALUES
(1, 'Banner Permanente — Heróis de Kairen', 'PERMANENT', 'FREE_GEMS', 100, '{"COMUM":60,"RARA":30,"EPICA":9,"LENDARIA":1}', NULL, NULL),
(2, 'Banner de Evento — Sombras do Véu', 'EVENT', 'FREE_GEMS', 150, '{"COMUM":50,"RARA":35,"EPICA":13,"LENDARIA":2}', '2026-12-07 00:00:00', '2027-01-07 00:00:00');

INSERT INTO missions (id, type, goal_type, target, reward, name) VALUES
(1, 'DAILY', 'WIN_BATTLES', 3, 'GOLD:200', 'Vença 3 batalhas'),
(2, 'DAILY', 'CLEAR_STAGES', 2, 'FREE_GEMS:10', 'Complete 2 fases'),
(3, 'DAILY', 'SUMMONS', 1, 'GOLD:100', 'Faça 1 invocação');

INSERT INTO items (id, type, name, rarity, set_id, max_stack) VALUES
(1, 'MATERIAL', 'Pergaminho de Aprimoramento', 'COMUM', NULL, 99),
(2, 'FRAGMENT', 'Fragmento de Herói', 'RARA', NULL, 99),
(3, 'CONSUMABLE', 'Poção de Chakra', 'COMUM', NULL, 99);

INSERT INTO shop_items (id, item_id, currency, price, limit_per_period, period, stock) VALUES
(1, 1, 'GOLD', 100, 5, 'DAILY', NULL),
(2, 3, 'GOLD', 50, 10, 'DAILY', NULL),
(3, 2, 'FREE_GEMS', 20, 3, 'DAILY', NULL);

INSERT INTO events (id, name, start_at, end_at, config) VALUES
(1, 'Festival da Brasa', '2026-12-07 00:00:00', '2027-01-07 00:00:00', '{"bonus":"dobro de ouro nas fases"}');

SELECT setval('villages_id_seq', (SELECT MAX(id) FROM villages));
SELECT setval('characters_id_seq', (SELECT MAX(id) FROM characters));
SELECT setval('jutsus_id_seq', (SELECT MAX(id) FROM jutsus));
SELECT setval('equipment_id_seq', (SELECT MAX(id) FROM equipment));
SELECT setval('campaign_stages_id_seq', (SELECT MAX(id) FROM campaign_stages));
SELECT setval('summon_banners_id_seq', (SELECT MAX(id) FROM summon_banners));
SELECT setval('missions_id_seq', (SELECT MAX(id) FROM missions));
SELECT setval('items_id_seq', (SELECT MAX(id) FROM items));
SELECT setval('shop_items_id_seq', (SELECT MAX(id) FROM shop_items));
SELECT setval('events_id_seq', (SELECT MAX(id) FROM events));
