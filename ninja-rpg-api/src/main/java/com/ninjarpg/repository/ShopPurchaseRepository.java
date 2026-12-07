package com.ninjarpg.repository;

import com.ninjarpg.domain.model.ShopPurchase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ShopPurchaseRepository extends JpaRepository<ShopPurchase, Long> {
    long countByUserIdAndShopItemIdAndPeriodKey(Long userId, Long shopItemId, String periodKey);
}
