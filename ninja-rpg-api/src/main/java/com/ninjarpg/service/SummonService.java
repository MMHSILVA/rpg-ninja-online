package com.ninjarpg.service;

import com.ninjarpg.domain.model.*;
import com.ninjarpg.dto.SummonResponse;
import com.ninjarpg.exception.ApiException;
import com.ninjarpg.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

/** Invocação: sorteio só no servidor, taxas no banco, pity de 80, duplicata vira estrela. */
@Service
public class SummonService {
    public static final int PITY_LIMIT = 80;
    private final SummonBannerRepository banners;
    private final SummonLogRepository summonLog;
    private final PityCounterRepository pityCounters;
    private final GameCharacterRepository characters;
    private final PlayerCharacterRepository playerCharacters;
    private final JutsuRepository jutsus;
    private final PlayerJutsuRepository playerJutsus;
    private final WalletService wallet;
    private final MissionService missions;
    private final UserRepository userRepository;
    private final SecureRandom random = new SecureRandom();

    public SummonService(SummonBannerRepository banners, SummonLogRepository summonLog,
                         PityCounterRepository pityCounters, GameCharacterRepository characters,
                         PlayerCharacterRepository playerCharacters, JutsuRepository jutsus,
                         PlayerJutsuRepository playerJutsus, WalletService wallet, MissionService missions,
                         UserRepository userRepository) {
        this.banners = banners; this.summonLog = summonLog; this.pityCounters = pityCounters;
        this.characters = characters; this.playerCharacters = playerCharacters; this.jutsus = jutsus;
        this.playerJutsus = playerJutsus; this.wallet = wallet; this.missions = missions;
        this.userRepository = userRepository;
    }

    public List<SummonBanner> listBanners() { return banners.findAll(); }

    @Transactional
    public List<SummonResponse> summon(Long userId, Long bannerId, int times, String idempotencyKey) {
        if (times != 1 && times != 10) throw new ApiException("QUANTIDADE_INVALIDA", "Invoque 1 ou 10 vezes");
        SummonBanner banner = banners.findById(bannerId)
                .orElseThrow(() -> new ApiException("BANNER_NAO_ENCONTRADO", "Banner não encontrado"));
        int totalCost = banner.getCostAmount() * times;
        if (banner.getCostCurrency().equals("FREE_GEMS") || banner.getCostCurrency().equals("GEMS")) {
            wallet.spendGems(userId, totalCost, "Invocação x" + times + " (" + banner.getName() + ")", idempotencyKey);
        } else {
            wallet.spendGold(userId, totalCost, "Invocação x" + times + " (" + banner.getName() + ")", idempotencyKey);
        }
        List<SummonResponse> out = new ArrayList<>();
        for (int i = 0; i < times; i++) out.add(drawOnce(userId, banner));
        missions.recordProgress(userId, "SUMMONS", times);
        return out;
    }

    private SummonResponse drawOnce(Long userId, SummonBanner banner) {
        var pityId = new PityCounter.PityCounterId(userId, banner.getId());
        PityCounter pity = pityCounters.findById(pityId)
                .orElse(PityCounter.builder().userId(userId).bannerId(banner.getId()).counter(0).build());
        String rarity;
        if (pity.getCounter() + 1 >= PITY_LIMIT) {
            rarity = "LENDARIA";
            pity.setCounter(0);
        } else {
            int roll = random.nextInt(100);
            rarity = roll < 60 ? "COMUM" : roll < 90 ? "RARA" : roll < 99 ? "EPICA" : "LENDARIA";
            pity.setCounter(rarity.equals("LENDARIA") ? 0 : pity.getCounter() + 1);
        }
        pityCounters.save(pity);
        List<GameCharacter> pool = characters.findAll().stream()
                .filter(c -> c.getRarity().name().equals(rarity)).toList();
        if (pool.isEmpty()) pool = characters.findAll();
        GameCharacter drawn = pool.get(random.nextInt(pool.size()));
        boolean duplicate = false;
        var existing = playerCharacters.findByUserIdAndCharacterId(userId, drawn.getId());
        if (existing.isPresent()) {
            duplicate = true;
            PlayerCharacter pc = existing.get();
            if (pc.getStarRank() < 5) { pc.setStarRank(pc.getStarRank() + 1); playerCharacters.save(pc); }
        } else {
            PlayerCharacter pc = playerCharacters.save(PlayerCharacter.builder().user(userRepository.getReferenceById(userId))
                    .character(drawn).level(1).xp(0).starRank(1).build());
            for (Jutsu j : jutsus.findByCharacterIdOrderByIdAsc(drawn.getId())) {
                playerJutsus.save(PlayerJutsu.builder().playerCharacter(pc).jutsu(j).level(1).build());
            }
        }
        summonLog.save(SummonLog.builder().userId(userId).bannerId(banner.getId())
                .characterId(drawn.getId()).rarity(rarity).pityCount(pity.getCounter()).build());
        return new SummonResponse(drawn.getId(), drawn.getName(), rarity, duplicate, pity.getCounter());
    }
}
