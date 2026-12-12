package com.example.order_service.dto;

import java.util.UUID;

public record InventoryReservationResponse(
        UUID reservationId,
        UUID orderId,
        String status
) {
}