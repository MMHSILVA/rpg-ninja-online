package com.ninjarpg.service;

import com.ninjarpg.domain.model.GameCharacter;
import com.ninjarpg.domain.model.PlayerCharacter;
import com.ninjarpg.domain.model.PlayerEquipment;
import com.ninjarpg.domain.model.PlayerTalent;
import com.ninjarpg.dto.CharacterDto;
import com.ninjarpg.dto.JutsuDto;
import com.ninjarpg.repository.PlayerEquipmentRepository;
import com.ninjarpg.repository.PlayerJutsuRepository;
import com.ninjarpg.repository.PlayerTalentRepository;
import com.ninjarpg.repository.TalentRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Atributos finais = base + nível + equipamentos + talentos. Nunca gravados em coluna.
 * Crescimento por nível: HP +28, chakra +6, ataque +4, defesa +3, velocidade +2.
 * XP para o próximo nível: 100 × nível atual. Custo de level-up: 50 × nível em ouro.
 */
@Service
public class ProgressionService {
    public static final int TEAM_SIZE = 4;

    private final PlayerJutsuRepository playerJutsus;
    private final PlayerEquipmentRepository playerEquipment;
    private final PlayerTalentRepository playerTalents;
    private final TalentRepository talents;

    public ProgressionService(PlayerJutsuRepository playerJutsus, PlayerEquipmentRepository playerEquipment,
                              PlayerTalentRepository playerTalents, TalentRepository talents) {
        this.playerJutsus = playerJutsus; this.playerEquipment = playerEquipment;
        this.playerTalents = playerTalents; this.talents = talents;
    }

    public int xpToNext(int level) { return 100 * level; }
    public int levelUpCost(int level) { return 50 * level; }

    public record FinalStats(int hp, int chakra, int attack, int defense, int speed) {}

    public FinalStats finalStats(PlayerCharacter pc) {
        GameCharacter c = pc.getCharacter();
        int lvl = pc.getLevel() - 1;
        int hp = c.getBaseHp() + 28 * lvl;
        int chakra = c.getBaseChakra() + 6 * lvl;
        int attack = c.getBaseAttack() + 4 * lvl;
        int defense = c.getBaseDefense() + 3 * lvl;
        int speed = c.getBaseSpeed() + 2 * lvl;
        // Equipamentos (cada nível de aprimoramento soma +10% do bônus)
        for (PlayerEquipment pe : playerEquipment.findByPlayerCharacterId(pc.getId())) {
            double mult = 1 + 0.10 * pe.getUpgradeLevel();
            hp += (int) (pe.getEquipment().getBonusHp() * mult);
            attack += (int) (pe.getEquipment().getBonusAttack() * mult);
            defense += (int) (pe.getEquipment().getBonusDefense() * mult);
            speed += (int) (pe.getEquipment().getBonusSpeed() * mult);
        }
        // Talentos
        for (PlayerTalent pt : playerTalents.findByPlayerCharacterId(pc.getId())) {
            var t = talents.findById(pt.getTalentId()).orElse(null);
            if (t == null) continue;
            switch (t.getEffectType()) {
                case "HP" -> hp += t.getMagnitude();
                case "ATK" -> attack += t.getMagnitude();
                case "DEF" -> defense += t.getMagnitude();
                case "SPD" -> speed += t.getMagnitude();
                case "CHAKRA" -> chakra += t.getMagnitude();
            }
        }
        // Bônus de conjunto: 2+ peças do mesmo set dão +15 de HP e +5 de ataque
        var equipped = playerEquipment.findByPlayerCharacterId(pc.getId());
        long sets = equipped.stream().map(e -> e.getEquipment().getSetId()).filter(s -> s != null).distinct().count();
        if (equipped.size() >= 2 && sets == 1) { hp += 15; attack += 5; }
        return new FinalStats(hp, chakra, attack, defense, speed);
    }

    public CharacterDto toDto(PlayerCharacter pc) {
        FinalStats s = finalStats(pc);
        var jutsus = playerJutsus.findByPlayerCharacterId(pc.getId()).stream()
                .map(pj -> new JutsuDto(pj.getJutsu().getId(), pj.getJutsu().getName(), pj.getJutsu().getType().name(),
                        pj.getJutsu().getElement().name(), pj.getJutsu().getPower(), pj.getJutsu().getChakraCost(),
                        pj.getJutsu().getCooldown(), pj.getJutsu().getTargetType().name(),
                        pj.getJutsu().getStatusType() == null ? "NONE" : pj.getJutsu().getStatusType().name(),
                        pj.getLevel()))
                .toList();
        return new CharacterDto(pc.getId(), pc.getCharacter().getId(), pc.getCharacter().getName(),
                pc.getCharacter().getVillage() != null ? pc.getCharacter().getVillage().getName() : null,
                pc.getCharacter().getElement().name(), pc.getCharacter().getRarity().name(),
                pc.getLevel(), pc.getXp(), xpToNext(pc.getLevel()), pc.getStarRank(), pc.getTeamSlot(), pc.isMain(),
                s.hp(), s.chakra(), s.attack(), s.defense(), s.speed(), jutsus);
    }

    public List<CharacterDto> toDtoList(List<PlayerCharacter> list) { return list.stream().map(this::toDto).toList(); }
}
