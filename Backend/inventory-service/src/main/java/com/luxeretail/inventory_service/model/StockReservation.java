package com.luxeretail.inventory_service.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "stock_reservations",
        uniqueConstraints = @UniqueConstraint(name = "uk_reservation_order", columnNames = "order_id"))
public class StockReservation {

    @Id
    private UUID id;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    // Sorted "productId:quantity" pairs, used to detect an order ID reused with different items
    @Column(name = "items_fingerprint", nullable = false, length = 2000)
    private String itemsFingerprint;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected StockReservation() {
    }

    public StockReservation(UUID id, UUID orderId, String itemsFingerprint) {
        this.id = id;
        this.orderId = orderId;
        this.itemsFingerprint = itemsFingerprint;
        this.status = "RESERVED";
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public String getItemsFingerprint() {
        return itemsFingerprint;
    }

    public String getStatus() {
        return status;
    }
}