package com.luxeretail.product_service.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductRequest(
        @NotBlank String name,

        String description,

        @NotNull @DecimalMin("0.01") BigDecimal price,

        Long categoryId,
        
        String imageUrl,
        
        boolean flashSale,
        
        BigDecimal salePrice,
        
        Instant saleStart,
        
        Instant saleEnd) {
}