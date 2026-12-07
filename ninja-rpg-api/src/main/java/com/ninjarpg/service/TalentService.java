package com.ninjarpg.service;

import com.ninjarpg.domain.model.PlayerTalent;
import com.ninjarpg.domain.model.Talent;
import com.ninjarpg.exception.ApiException;
import com.ninjarpg.repository.PlayerCharacterRepository;
import com.ninjarpg.repository.PlayerTalentRepository;
import com.ninjarpg.repository.TalentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Talentos: 1 ponto por nível do personagem; nó exige o nó pai desbloqueado. */
@Service
public class TalentService {
    private final TalentRepository talents;
    private final PlayerTalentRepository playerTalents;
    private final PlayerCharacterRepository playerCharacters;
    private final WalletService wallet;

    public TalentService(TalentRepository talents, PlayerTalentRepository playerTalents,
                         PlayerCharacterRepository playerCharacters, WalletService wallet) {
        this.talents = talents; this.playerTalents = playerTalents;
        this.playerCharacters = playerCharacters; this.wallet = wallet;
    }

    public List<Talent> listByCharacter(Long characterId) { return talents.findByCharacterIdOrderByIdAsc(characterId); }

    @Transactional
    public void unlock(Long userId, Long playerCharacterId, Long talentId) {
        var pc = playerCharacters.findById(playerCharacterId)
                .orElseThrow(() -> new ApiException("PERSONAGEM_NAO_ENCONTRADO", "Personagem não encontrado"));
        if (!pc.getUser().getId().equals(userId)) throw new ApiException("PERSONAGEM_DE_OUTRO_JOGADOR", "Personagem não é seu");
        Talent talent = talents.findById(talentId)
                .orElseThrow(() -> new ApiException("TALENTO_NAO_ENCONTRADO", "Talento não encontrado"));
        if (!talent.getCharacter().getId().equals(pc.getCharacter().getId()))
            throw new ApiException("TALENTO_DE_OUTRO_PERSONAGEM", "Talento não pertence a este personagem");
        var id = new PlayerTalent.PlayerTalentId(playerCharacterId, talentId);
        if (playerTalents.findById(id).isPresent()) throw new ApiException("TALENTO_JA_DESBLOQUEADO", "Talento já desbloqueado");
        if (talent.getParent() != null && playerTalents.findById(new PlayerTalent.PlayerTalentId(playerCharacterId, talent.getParent().getId())).isEmpty())
            throw new ApiException("TALENTO_PAI_NAO_DESBLOQUEADO", "Desbloqueie o talento anterior primeiro");
        int spent = playerTalents.findByPlayerCharacterId(playerCharacterId).stream()
                .mapToInt(pt -> talents.findById(pt.getTalentId()).map(Talent::getCost).orElse(0)).sum();
        int points = pc.getLevel() - 1; // 1 ponto por nível, a partir do nível 2
        if (spent + talent.getCost() > points) throw new ApiException("PONTOS_INSUFICIENTES", "Pontos de talento insuficientes");
        playerTalents.save(PlayerTalent.builder().playerCharacterId(playerCharacterId).talentId(talentId).build());
    }

    @Transactional
    public void reset(Long userId, Long playerCharacterId) {
        var pc = playerCharacters.findById(playerCharacterId)
                .orElseThrow(() -> new ApiException("PERSONAGEM_NAO_ENCONTRADO", "Personagem não encontrado"));
        if (!pc.getUser().getId().equals(userId)) throw new ApiException("PERSONAGEM_DE_OUTRO_JOGADOR", "Personagem não é seu");
        wallet.spendGold(userId, 200, "Reset de talentos", "talent-reset:" + playerCharacterId + ":" + System.currentTimeMillis());
        playerTalents.findByPlayerCharacterId(playerCharacterId).forEach(playerTalents::delete);
    }
}
