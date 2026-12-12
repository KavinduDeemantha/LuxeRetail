package com.example.order_service.controller;

import com.example.order_service.dto.InventoryReservationRequest;
import com.example.order_service.dto.InventoryReservationResponse;
import com.example.order_service.dto.OrderItemRequest;
import com.example.order_service.dto.ProductResponse;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@Profile("local-mocks")
@RequestMapping("/local-mocks")
public class LocalDependencyMockController {

    private static final Long PRODUCT_ID = 1L;

    private static final BigDecimal PRICE =
            new BigDecimal("19.99");

    private int availableStock = 10;

    private final Map<UUID, SavedReservation> reservations =
            new HashMap<>();

    @GetMapping("/api/products/{id}")
    public ProductResponse getProduct(
            @PathVariable("id") Long productId
    ) {
        if (!PRODUCT_ID.equals(productId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Local mock contains only product ID 1"
            );
        }

        return new ProductResponse(
                PRODUCT_ID,
                "Demo T-shirt",
                "Product for local order testing",
                PRICE,
                null,
                null,
                null,
                false,
                null,
                PRICE
        );
    }

    @PostMapping("/internal/reservations")
    public synchronized ResponseEntity<InventoryReservationResponse>
    reserveStock(
            @RequestBody InventoryReservationRequest request
    ) {

        if (
                request == null
                        || request.orderId() == null
                        || request.items() == null
                        || request.items().isEmpty()
                        || request.items().size() > 50
        ) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid order ID and items are required"
            );
        }

        int requestedQuantity = 0;

        for (OrderItemRequest item : request.items()) {
            if (
                    item == null
                            || !PRODUCT_ID.equals(item.productId())
                            || item.quantity() < 1
                            || item.quantity() > 1000
            ) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Use product ID 1 with a quantity from 1 to 1000"
                );
            }

            requestedQuantity += item.quantity();

            if (requestedQuantity > 1000) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Maximum combined quantity is 1000"
                );
            }
        }

        SavedReservation existing =
                reservations.get(request.orderId());

        if (existing != null) {
            if (existing.quantity() != requestedQuantity) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Order ID was reused with different items"
                );
            }

            return ResponseEntity.ok(
                    new InventoryReservationResponse(
                            existing.reservationId(),
                            request.orderId(),
                            "RESERVED"
                    )
            );
        }

        if (requestedQuantity > availableStock) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Insufficient local mock stock"
            );
        }

        UUID reservationId = UUID.randomUUID();

        availableStock -= requestedQuantity;

        reservations.put(
                request.orderId(),
                new SavedReservation(
                        reservationId,
                        requestedQuantity
                )
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new InventoryReservationResponse(
                        reservationId,
                        request.orderId(),
                        "RESERVED"
                ));
    }

    @GetMapping("/stock")
    public synchronized Map<String, Object> getStock() {
        return Map.of(
                "productId", PRODUCT_ID,
                "availableStock", availableStock
        );
    }

    private record SavedReservation(
            UUID reservationId,
            int quantity
    ) {
    }
}