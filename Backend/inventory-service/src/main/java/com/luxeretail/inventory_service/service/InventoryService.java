package com.luxeretail.inventory_service.service;

import com.luxeretail.inventory_service.dto.InventoryDtos;
import com.luxeretail.inventory_service.model.InventoryItem;
import com.luxeretail.inventory_service.model.StockReservation;
import com.luxeretail.inventory_service.repository.InventoryItemRepository;
import com.luxeretail.inventory_service.repository.StockReservationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class InventoryService {

    private static final int MAX_ITEMS = 50;
    private static final int MAX_QUANTITY = 1000;

    private final InventoryItemRepository inventory;
    private final StockReservationRepository reservations;

    public InventoryService(InventoryItemRepository inventory, StockReservationRepository reservations) {
        this.inventory = inventory;
        this.reservations = reservations;
    }

    public record Outcome(StockReservation reservation, boolean created) {
    }

    @Transactional
    public Outcome reserve(InventoryDtos.ReservationRequest request) {
        if (request == null || request.orderId() == null || request.items() == null
                || request.items().isEmpty() || request.items().size() > MAX_ITEMS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid order ID and items are required");
        }

        // Merge duplicate products and sort by product ID so concurrent orders lock rows in the same order
        Map<Long, Integer> wanted = new TreeMap<>();
        for (InventoryDtos.ReservationLine line : request.items()) {
            if (line == null || line.productId() == null || line.quantity() < 1 || line.quantity() > MAX_QUANTITY) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Each item needs a product ID and a quantity from 1 to " + MAX_QUANTITY);
            }
            wanted.merge(line.productId(), line.quantity(), Integer::sum);
        }

        String fingerprint = wanted.entrySet().stream()
                .map(e -> e.getKey() + ":" + e.getValue())
                .collect(Collectors.joining(","));

        // Same order ID again means a retry: return the original reservation
        Optional<StockReservation> existing = reservations.findByOrderId(request.orderId());
        if (existing.isPresent()) {
            if (!existing.get().getItemsFingerprint().equals(fingerprint)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order ID was reused with different items");
            }
            return new Outcome(existing.get(), false);
        }

        // Any failure below rolls back the whole transaction, so partial reservations never stay
        for (Map.Entry<Long, Integer> entry : wanted.entrySet()) {
            if (!inventory.existsById(entry.getKey())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No stock record for product " + entry.getKey());
            }
            if (inventory.reserve(entry.getKey(), entry.getValue()) == 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Insufficient stock for product " + entry.getKey());
            }
        }

        StockReservation saved = reservations.save(
                new StockReservation(UUID.randomUUID(), request.orderId(), fingerprint));
        return new Outcome(saved, true);
    }

    @Transactional(readOnly = true)
    public int availableStock(Long productId) {
        return inventory.findById(productId)
                .map(InventoryItem::getAvailableStock)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No stock record for product " + productId));
    }

    @Transactional
    public int setStock(Long productId, int availableStock) {
        if (availableStock < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Stock cannot be negative");
        }
        InventoryItem item = inventory.findById(productId)
                .orElseGet(() -> new InventoryItem(productId, 0));
        item.setAvailableStock(availableStock);
        inventory.save(item);
        return availableStock;
    }
}