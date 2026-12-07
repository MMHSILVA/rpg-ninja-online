package com.ninjarpg.repository;

import com.ninjarpg.domain.model.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {
    java.util.List<Message> findByClanIdOrderByCreatedAtAsc(Long clanId);
    java.util.List<Message> findBySenderIdAndRecipientIdOrSenderIdAndRecipientIdOrderByCreatedAtAsc(Long s1, Long r1, Long s2, Long r2);
}
