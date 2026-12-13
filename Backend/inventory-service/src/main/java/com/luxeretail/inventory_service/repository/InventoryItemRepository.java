package com.luxeretail.inventory_service.repository;

import com.luxeretail.inventory_service.model.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {

    // Atomic decrement. Returns 0 when there is not enough stock, so two buyers can never oversell.
    @Modifying
    @Query("update InventoryItem i set i.availableStock = i.availableStock - :qty "
            + "where i.productId = :productId and i.availableStock >= :qty")
    int reserve(@Param("productId") Long productId, @Param("qty") int qty);
}