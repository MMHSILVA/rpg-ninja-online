package com.ninjarpg.repository;

import com.ninjarpg.domain.model.PlayerEquipment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PlayerEquipmentRepository extends JpaRepository<PlayerEquipment, Long> {
    java.util.List<PlayerEquipment> findByUserId(Long userId);
    java.util.List<PlayerEquipment> findByPlayerCharacterId(Long playerCharacterId);
}
