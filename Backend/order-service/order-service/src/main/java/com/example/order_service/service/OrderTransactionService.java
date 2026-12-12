package com.example.order_service.service;

import com.example.order_service.dto.OrderResponse;
import com.example.order_service.dto.PricedOrderItem;
import com.example.order_service.entity.Order;
import com.example.order_service.entity.OrderStatus;
import com.example.order_service.entity.OutboxEvent;
import com.example.order_service.event.OrderCreatedEvent;
import com.example.order_service.repository.OrderRepository;
import com.example.order_service.repository.OutboxEventRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class OrderTransactionService {

    private final OrderRepository orderRepository;
    private final OutboxEventRepository outboxRepository;
    private final JsonMapper jsonMapper;

    public OrderTransactionService(
            OrderRepository orderRepository,
            OutboxEventRepository outboxRepository,
            JsonMapper jsonMapper
    ) {
        this.orderRepository = orderRepository;
        this.outboxRepository = outboxRepository;
        this.jsonMapper = jsonMapper;
    }

    @Transactional(readOnly = true)
    public Optional<OrderResponse> findExisting(
            String userId,
            String idempotencyKey,
            String requestHash
    ) {
        return orderRepository
                .findByUserIdAndIdempotencyKey(userId, idempotencyKey)
                .map(order -> {
                    if (!order.getRequestHash().equals(requestHash)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Idempotency-Key was already used for different items"
                        );
                    }

                    return OrderResponse.from(order);
                });
    }

    @Transactional
    public UUID createOrder(
            String userId,
            String currency,
            String idempotencyKey,
            String requestHash,
            List<PricedOrderItem> items
    ) {
        Order order = new Order(
                userId,
                currency,
                idempotencyKey,
                requestHash
        );

        for (PricedOrderItem item : items) {
            order.addItem(
                    item.productId(),
                    item.productName(),
                    item.unitPrice(),
                    item.quantity()
            );
        }

        if (order.getTotalAmount().precision() > 19) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Order total exceeds the supported amount"
            );
        }

        return orderRepository.saveAndFlush(order).getId();
    }

    @Transactional(readOnly = true)
    public OrderResponse getSnapshot(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"
                ));

        return OrderResponse.from(order);
    }

    @Transactional
    public void markReserved(
            UUID orderId,
            UUID reservationId
    ) {
        Order order = orderRepository.lockById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"
                ));

        // Another request may already have completed this transition.
        if (order.getStatus() != OrderStatus.RESERVING_STOCK) {
            return;
        }

        order.markPendingPayment(reservationId);

        UUID eventId = UUID.randomUUID();

        OrderCreatedEvent event = new OrderCreatedEvent(
                eventId,
                "OrderCreated",
                1,
                Instant.now(),
                order.getId(),
                order.getUserId(),
                reservationId,
                order.getTotalAmount().toPlainString(),
                order.getCurrency()
        );

        String payload = jsonMapper.writeValueAsString(event);

        OutboxEvent outboxEvent = new OutboxEvent(
                eventId,
                order.getId(),
                "OrderCreated",
                payload
        );

        outboxRepository.save(outboxEvent);

        // JPA saves the changed order when this transaction commits.
        // The order update and outbox insert commit together.
    }

    @Transactional
    public void markStockUnavailable(UUID orderId) {
        Order order = orderRepository.lockById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"
                ));

        if (order.getStatus() == OrderStatus.RESERVING_STOCK) {
            order.cancel("Insufficient stock");
        }
    }
}