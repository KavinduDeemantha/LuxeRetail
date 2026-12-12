package com.example.order_service.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false, length = 255)
    private String userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private OrderStatus status;

    @Column(
        name = "total_amount",
        nullable = false,
        precision = 19,
        scale = 2
    )
    private BigDecimal totalAmount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "reservation_id")
    private UUID reservationId;

    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;

    @Column(name = "failure_reason", length = 300)
    private String failureReason;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(
        mappedBy = "order",
        cascade = CascadeType.ALL,
        orphanRemoval = true
    )
    @OrderBy("productId ASC")
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {
        // Required by JPA.
    }

    public Order(
        String userId,
        String currency,
        String idempotencyKey,
        String requestHash
    ) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.currency = currency;
        this.idempotencyKey = idempotencyKey;
        this.requestHash = requestHash;
        this.status = OrderStatus.RESERVING_STOCK;
        this.totalAmount = new BigDecimal("0.00");
    }

    public void addItem(
        Long productId,
        String productName,
        BigDecimal unitPrice,
        int quantity
    ) {
        if (status != OrderStatus.RESERVING_STOCK) {
            throw new IllegalStateException(
                "Items cannot be changed after stock reservation"
            );
        }

        if (productId == null || productId <= 0) {
            throw new IllegalArgumentException("Invalid product ID");
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }

        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new IllegalArgumentException("Invalid unit price");
        }

        OrderItem item = new OrderItem(
            this,
            productId,
            productName,
            unitPrice,
            quantity
        );

        items.add(item);

        BigDecimal lineTotal =
            unitPrice.multiply(BigDecimal.valueOf(quantity));

        totalAmount = totalAmount.add(lineTotal);
    }

    public void markPendingPayment(UUID reservationId) {
        if (status != OrderStatus.RESERVING_STOCK) {
            throw new IllegalStateException(
                "Order is not waiting for stock reservation"
            );
        }

        if (reservationId == null) {
            throw new IllegalArgumentException(
                "Reservation ID is required"
            );
        }

        this.reservationId = reservationId;
        this.status = OrderStatus.PENDING_PAYMENT;
    }

    public void confirm() {
        if (status != OrderStatus.PENDING_PAYMENT) {
            throw new IllegalStateException(
                "Only an order awaiting payment can be confirmed"
            );
        }

        this.status = OrderStatus.CONFIRMED;
        this.failureReason = null;
    }

    public void cancel(String reason) {
        if (status == OrderStatus.CONFIRMED) {
            throw new IllegalStateException(
                "A confirmed order requires a separate cancellation flow"
            );
        }

        this.status = OrderStatus.CANCELLED;
        this.failureReason = reason;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getCurrency() {
        return currency;
    }

    public UUID getReservationId() {
        return reservationId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getRequestHash() {
        return requestHash;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<OrderItem> getItems() {
        return List.copyOf(items);
    }
}