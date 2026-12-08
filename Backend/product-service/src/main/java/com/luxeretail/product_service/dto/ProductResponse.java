package com.luxeretail.product_service.dto;

import java.math.BigDecimal;

public record ProductResponse(
        Long id,
        
        String name,
        
        String description,
        
        BigDecimal price,
        
        Long categoryId,
        
        String categoryName,
        
        String imageUrl,
        
        boolean flashSaleActive,
        
        BigDecimal salePrice,
        
        BigDecimal effectivePrice) {
}