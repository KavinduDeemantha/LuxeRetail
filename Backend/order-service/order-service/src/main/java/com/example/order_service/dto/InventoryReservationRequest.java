package com.example.order_service.dto;

import java.util.List;
import java.util.UUID;

public record InventoryReservationRequest(
        UUID orderId,
        List<OrderItemRequest> items
) {
}