package com.luxeretail.inventory_service.dto;

import java.util.List;
import java.util.UUID;

public final class InventoryDtos {

    private InventoryDtos() {
    }

    public record ReservationLine(Long productId, int quantity) {
    }

    public record ReservationRequest(UUID orderId, List<ReservationLine> items) {
    }

    public record ReservationResponse(UUID reservationId, UUID orderId, String status) {
    }

    public record StockUpdate(int availableStock) {
    }
}