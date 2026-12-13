package com.luxeretail.inventory_service.controller;

import com.luxeretail.inventory_service.dto.InventoryDtos;
import com.luxeretail.inventory_service.service.InventoryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @PostMapping("/reservations")
    public ResponseEntity<InventoryDtos.ReservationResponse> reserve(
            @RequestBody InventoryDtos.ReservationRequest request) {
        InventoryService.Outcome outcome = service.reserve(request);
        InventoryDtos.ReservationResponse body = new InventoryDtos.ReservationResponse(
                outcome.reservation().getId(),
                outcome.reservation().getOrderId(),
                outcome.reservation().getStatus());
        return ResponseEntity.status(outcome.created() ? HttpStatus.CREATED : HttpStatus.OK).body(body);
    }

    @GetMapping("/{productId}")  
    public Map<String, Object> stock(@PathVariable Long productId) {
        return Map.of("productId", productId, "availableStock", service.availableStock(productId));
    }

    @PutMapping("/{productId}")  
    public Map<String, Object> setStock(@PathVariable Long productId,
                                        @RequestBody InventoryDtos.StockUpdate update) {
        return Map.of("productId", productId, "availableStock",
                service.setStock(productId, update.availableStock()));
    }
}