package com.example.order_service.dto;

import com.example.order_service.entity.Order;
import com.example.order_service.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
    UUID id,
    OrderStatus status,
    BigDecimal totalAmount,
    String currency,
    UUID reservationId,
    String failureReason,
    Instant createdAt,
    Instant updatedAt,
    List<OrderItemResponse> items
) {

    public static OrderResponse from(Order order) {
        List<OrderItemResponse> itemResponses =
            order.getItems()
                .stream()
                .map(OrderItemResponse::from)
                .toList();

        return new OrderResponse(
            order.getId(),
            order.getStatus(),
            order.getTotalAmount(),
            order.getCurrency(),
            order.getReservationId(),
            order.getFailureReason(),
            order.getCreatedAt(),
            order.getUpdatedAt(),
            itemResponses
        );
    }
}