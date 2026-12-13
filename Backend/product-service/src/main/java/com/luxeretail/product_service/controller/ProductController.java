package com.luxeretail.product_service.controller;

import com.luxeretail.product_service.dto.ProductRequest;
import com.luxeretail.product_service.dto.ProductResponse;
import com.luxeretail.product_service.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import com.luxeretail.product_service.client.InventoryClient;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService service;
    private final InventoryClient inventoryClient;

    public ProductController(ProductService service, InventoryClient inventoryClient) {
        this.service = service;
        this.inventoryClient = inventoryClient;
    }

    private <T> ResponseEntity<T> cached(T body) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(30, TimeUnit.SECONDS).cachePublic())
                .body(body);
    }

    @GetMapping
    public ResponseEntity<Page<ProductResponse>> list(
            @RequestParam(required = false) Long categoryId, Pageable pageable) {
        return cached(service.list(categoryId, pageable));
    }

    @GetMapping("/search")
    public ResponseEntity<Page<ProductResponse>> search(@RequestParam String q, Pageable pageable) {
        return cached(service.search(q, pageable));
    }

    @GetMapping("/flash-sale")
    public ResponseEntity<Page<ProductResponse>> flashSale(Pageable pageable) {
        return cached(service.flashSale(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> get(@PathVariable Long id) {
        return cached(service.get(id));
    }

    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest r) {
        return ResponseEntity.status(201).body(service.create(r));
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest r) {
        return service.update(id, r);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/stock")
    public Map<String, Object> stock(@PathVariable Long id) {
        Integer stock = inventoryClient.availableStock(id);
        return Map.of("productId", id, "availableStock", stock == null ? "unknown" : stock);
    }
}