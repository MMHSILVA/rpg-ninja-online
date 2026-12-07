package com.ninjarpg.repository;

import com.ninjarpg.domain.model.Friendship;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FriendshipRepository extends JpaRepository<Friendship, Friendship.FriendshipId> {
    java.util.List<Friendship> findByUserAOrUserB(Long a, Long b);
}
