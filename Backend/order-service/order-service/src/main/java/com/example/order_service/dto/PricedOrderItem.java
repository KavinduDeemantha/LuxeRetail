package com.example.order_service.dto;

import java.math.BigDecimal;

public record PricedOrderItem(
        Long productId,
        String productName,
        BigDecimal unitPrice,
        int quantity
) {
}