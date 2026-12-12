package com.example.order_service.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateOrderRequest(

    @NotEmpty(message = "Order must contain at least one item")
    @Size(max = 50, message = "Maximum number of items is 50")
    List<@NotNull @Valid OrderItemRequest> items

) {
}