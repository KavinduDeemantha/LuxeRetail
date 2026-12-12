package com.example.order_service.event;

import java.time.Instant;
import java.util.UUID;

public record OrderCreatedEvent(
        UUID eventId,
        String eventType,
        int schemaVersion,
        Instant occurredAt,
        UUID orderId,
        String userId,
        UUID reservationId,
        String amount,
        String currency
) {
}