package com.example.order_service.service;

import com.example.order_service.client.InventoryClient;
import com.example.order_service.client.ProductClient;

import com.example.order_service.dto.CreateOrderRequest;
import com.example.order_service.dto.OrderItemRequest;
import com.example.order_service.dto.OrderResponse;
import com.example.order_service.dto.PricedOrderItem;
import com.example.order_service.dto.ProductResponse;

import com.example.order_service.entity.OrderStatus;

import com.example.order_service.exception.OutOfStockException;
import com.example.order_service.exception.UpstreamServiceException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Currency;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CheckoutService {

    private static final Logger log =
            LoggerFactory.getLogger(CheckoutService.class);

    private final OrderTransactionService transactions;
    private final ProductClient productClient;
    private final InventoryClient inventoryClient;
    private final String currency;

    public CheckoutService(
            OrderTransactionService transactions,
            ProductClient productClient,
            InventoryClient inventoryClient,
            @Value("${app.currency:USD}") String currency
    ) {
        Currency configuredCurrency = Currency.getInstance(currency);

        if (configuredCurrency.getDefaultFractionDigits() != 2) {
            throw new IllegalArgumentException(
                    "This implementation requires a two-decimal currency"
            );
        }

        this.transactions = transactions;
        this.productClient = productClient;
        this.inventoryClient = inventoryClient;
        this.currency = configuredCurrency.getCurrencyCode();
    }

    public OrderResponse checkout(
            String userId,
            String idempotencyKey,
            CreateOrderRequest request
    ) {
        validateUserAndKey(userId, idempotencyKey);

        List<OrderItemRequest> normalizedItems =
                normalizeItems(request);

        String requestHash = calculateHash(normalizedItems);

        Optional<OrderResponse> existing =
                transactions.findExisting(
                        userId,
                        idempotencyKey,
                        requestHash
                );

        if (existing.isPresent()) {
            return retryReservation(existing.get().id());
        }

        List<PricedOrderItem> pricedItems = normalizedItems
                .stream()
                .map(this::getPricedItem)
                .toList();

        UUID orderId;

        try {
            orderId = transactions.createOrder(
                    userId,
                    currency,
                    idempotencyKey,
                    requestHash,
                    pricedItems
            );

        } catch (DataIntegrityViolationException ex) {
            // A simultaneous request may have created the same order.
            // The failed create transaction has already rolled back.
            Optional<OrderResponse> winner =
                    transactions.findExisting(
                            userId,
                            idempotencyKey,
                            requestHash
                    );

            if (winner.isPresent()) {
                return retryReservation(winner.get().id());
            }

            throw ex;
        }

        return retryReservation(orderId);
    }

    public OrderResponse retryReservation(UUID orderId) {
        OrderResponse order = transactions.getSnapshot(orderId);

        if (order.status() != OrderStatus.RESERVING_STOCK) {
            return order;
        }

        List<OrderItemRequest> stockItems = order.items()
                .stream()
                .map(item -> new OrderItemRequest(
                        item.productId(),
                        item.quantity()
                ))
                .toList();

        try {
            UUID reservationId = inventoryClient.reserveStock(
                    orderId,
                    stockItems
            );

            transactions.markReserved(orderId, reservationId);

        } catch (OutOfStockException ex) {
            transactions.markStockUnavailable(orderId);

        } catch (UpstreamServiceException ex) {
            // The reservation may have succeeded before the timeout.
            // Keep RESERVING_STOCK and retry using the same order ID.
            log.warn(
                    "Reservation outcome for order {} is unknown: {}",
                    orderId,
                    ex.getMessage()
            );
        }

        return transactions.getSnapshot(orderId);
    }

    private PricedOrderItem getPricedItem(
            OrderItemRequest item
    ) {
        ProductResponse product =
                productClient.getProduct(item.productId());

        if (
                product.name() == null
                        || product.name().isBlank()
                        || product.name().length() > 255
        ) {
            throw new UpstreamServiceException(
                    "Product service returned an invalid product name"
            );
        }

        BigDecimal unitPrice;

        try {
            unitPrice = product.effectivePrice()
                    .setScale(2, RoundingMode.UNNECESSARY);

            if (unitPrice.precision() > 19) {
                throw new ArithmeticException(
                        "Price exceeds supported precision"
                );
            }

        } catch (ArithmeticException ex) {
            throw new UpstreamServiceException(
                    "Product price does not fit the supported money format",
                    ex
            );
        }

        return new PricedOrderItem(
                product.id(),
                product.name(),
                unitPrice,
                item.quantity()
        );
    }

    private void validateUserAndKey(
            String userId,
            String idempotencyKey
    ) {
        if (
                userId == null
                        || userId.isBlank()
                        || userId.length() > 255
        ) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "A valid authenticated user is required"
            );
        }

        if (
                idempotencyKey == null
                        || idempotencyKey.isBlank()
                        || idempotencyKey.length() > 100
        ) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Idempotency-Key must contain 1 to 100 characters"
            );
        }
    }

    private List<OrderItemRequest> normalizeItems(
            CreateOrderRequest request
    ) {
        if (
                request == null
                        || request.items() == null
                        || request.items().isEmpty()
                        || request.items().size() > 50
        ) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Supply between 1 and 50 order items"
            );
        }

        Map<Long, Integer> quantities = new TreeMap<>();

        for (OrderItemRequest item : request.items()) {
            if (
                    item == null
                            || item.productId() == null
                            || item.productId() <= 0
                            || item.quantity() < 1
                            || item.quantity() > 1000
            ) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid product ID or quantity"
                );
            }

            int combinedQuantity =
                    quantities.getOrDefault(item.productId(), 0)
                            + item.quantity();

            if (combinedQuantity > 1000) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Maximum quantity per product is 1000"
                );
            }

            quantities.put(
                    item.productId(),
                    combinedQuantity
            );
        }

        return quantities.entrySet()
                .stream()
                .map(entry -> new OrderItemRequest(
                        entry.getKey(),
                        entry.getValue()
                ))
                .toList();
    }

    private String calculateHash(
            List<OrderItemRequest> items
    ) {
        String canonicalRequest = items.stream()
                .map(item ->
                        item.productId() + ":" + item.quantity()
                )
                .collect(Collectors.joining("|"));

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    canonicalRequest.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(
                    "SHA-256 is unavailable",
                    ex
            );
        }
    }
}