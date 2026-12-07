package com.ninjarpg.repository;

import com.ninjarpg.domain.model.ClanMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ClanMemberRepository extends JpaRepository<ClanMember, ClanMember.ClanMemberId> {
    java.util.List<ClanMember> findByClanId(Long clanId);
    java.util.Optional<ClanMember> findByUserId(Long userId);
}
