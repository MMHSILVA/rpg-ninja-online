package com.ninjarpg.repository;

import com.ninjarpg.domain.model.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {
    java.util.List<InventoryItem> findByUserId(Long userId);
}
