package com.ninjarpg.service;

import com.ninjarpg.domain.model.Clan;
import com.ninjarpg.domain.model.ClanMember;
import com.ninjarpg.exception.ApiException;
import com.ninjarpg.repository.ClanMemberRepository;
import com.ninjarpg.repository.ClanRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Clãs: criação, entrada e papéis LEADER / OFFICER / MEMBER. */
@Service
public class ClanService {
    private final ClanRepository clans;
    private final ClanMemberRepository members;

    public ClanService(ClanRepository clans, ClanMemberRepository members) { this.clans = clans; this.members = members; }

    @Transactional
    public Clan create(Long userId, String name, String description) {
        if (members.findByUserId(userId).isPresent()) throw new ApiException("JA_TEM_CLA", "Você já está em um clã");
        Clan clan = clans.save(Clan.builder().name(name).leaderId(userId).level(1).description(description).build());
        members.save(ClanMember.builder().clanId(clan.getId()).userId(userId).role("LEADER").build());
        return clan;
    }

    @Transactional
    public void join(Long userId, Long clanId) {
        if (members.findByUserId(userId).isPresent()) throw new ApiException("JA_TEM_CLA", "Você já está em um clã");
        clans.findById(clanId).orElseThrow(() -> new ApiException("CLA_NAO_ENCONTRADO", "Clã não encontrado"));
        members.save(ClanMember.builder().clanId(clanId).userId(userId).role("MEMBER").build());
    }

    public List<ClanMember> listMembers(Long clanId) { return members.findByClanId(clanId); }
    public List<Clan> listAll() { return clans.findAll(); }
}
