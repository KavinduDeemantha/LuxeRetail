package com.luxeretail.inventory_service;

import com.luxeretail.inventory_service.model.InventoryItem;
import com.luxeretail.inventory_service.repository.InventoryItemRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Gives product IDs 1..N a stock row on first start. This service has no products table,
 * so it relies on the IDs that product-service's seeder creates (12 products).
 */
@Component
public class InventorySeeder implements CommandLineRunner {

    private final InventoryItemRepository inventory;
    private final int initialStock;
    private final int productCount;

    public InventorySeeder(InventoryItemRepository inventory,
                           @Value("${inventory.initial-stock}") int initialStock,
                           @Value("${inventory.seed-product-count}") int productCount) {
        this.inventory = inventory;
        this.initialStock = initialStock;
        this.productCount = productCount;
    }

    @Override
    public void run(String... args) {
        for (long id = 1; id <= productCount; id++) {
            if (!inventory.existsById(id)) {
                inventory.save(new InventoryItem(id, initialStock));
            }
        }
    }
}