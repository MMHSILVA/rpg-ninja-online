-- V3: passivas (1 por personagem) e talentos (2 nós por personagem, o 2º depende do 1º).
INSERT INTO passives (character_id, name, trigger, effect_type, magnitude) VALUES
(1, 'Coração de Brasa', 'BATTLE_START', 'ATK_UP', 5),
(2, 'Chama Guardiã', 'BATTLE_START', 'SHIELD', 20),
(3, 'Maré Calma', 'TURN_START', 'HEAL', 10),
(4, 'Correnteza Firme', 'BATTLE_START', 'DEF_UP', 5),
(5, 'Pele de Relâmpago', 'ON_HIT', 'SPD_UP', 3),
(6, 'Passo da Tempestade', 'TURN_START', 'SPD_UP', 3),
(7, 'Pele de Pedra', 'BATTLE_START', 'SHIELD', 30),
(8, 'Raízes Profundas', 'TURN_START', 'HEAL', 8),
(9, 'Vento Favorável', 'BATTLE_START', 'SPD_UP', 4),
(10, 'Olho do Falcão', 'ON_HIT', 'ATK_UP', 4),
(11, 'Véu Protetor', 'BATTLE_START', 'SHIELD', 25),
(12, 'Sombra Benigna', 'TURN_START', 'HEAL', 12);

DO $$
DECLARE
    c RECORD;
    parent_id BIGINT;
BEGIN
    FOR c IN SELECT id, name FROM characters ORDER BY id LOOP
        INSERT INTO talents (character_id, parent_id, name, cost, effect_type, magnitude)
        VALUES (c.id, NULL, 'Treino Básico de ' || c.name, 1, 'ATK', 6)
        RETURNING id INTO parent_id;
        INSERT INTO talents (character_id, parent_id, name, cost, effect_type, magnitude)
        VALUES (c.id, parent_id, 'Vigor de ' || c.name, 2, 'HP', 60);
    END LOOP;
END $$;
