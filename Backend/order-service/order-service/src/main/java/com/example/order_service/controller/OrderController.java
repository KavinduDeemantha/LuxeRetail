package com.example.order_service.controller;

import com.example.order_service.dto.CreateOrderRequest;
import com.example.order_service.dto.OrderPageResponse;
import com.example.order_service.dto.OrderResponse;
import com.example.order_service.entity.OrderStatus;
import com.example.order_service.service.CheckoutService;
import com.example.order_service.service.OrderQueryService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final CheckoutService checkoutService;
    private final OrderQueryService queryService;

    public OrderController(
            CheckoutService checkoutService,
            OrderQueryService queryService
    ) {
        this.checkoutService = checkoutService;
        this.queryService = queryService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request
    ) {
        OrderResponse order = checkoutService.checkout(
                jwt.getSubject(),
                idempotencyKey,
                request
        );

        HttpStatus status =
                order.status() == OrderStatus.CANCELLED
                        ? HttpStatus.CONFLICT
                        : HttpStatus.ACCEPTED;

        return ResponseEntity.status(status)
                .location(URI.create("/api/orders/" + order.id()))
                .body(order);
    }

    @GetMapping("/{id}")
    public OrderResponse getOrder(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") UUID orderId
    ) {
        return queryService.getOrderForUser(
                jwt.getSubject(),
                orderId
        );
    }

    @GetMapping
    public OrderPageResponse listOrders(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return OrderPageResponse.from(
                queryService.listOrdersForUser(
                        jwt.getSubject(),
                        page,
                        size
                )
        );
    }
}