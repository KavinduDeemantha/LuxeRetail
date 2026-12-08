package com.luxeretail.product_service.controller;

import com.luxeretail.product_service.dto.CategoryRequest;
import com.luxeretail.product_service.dto.CategoryResponse;
import com.luxeretail.product_service.model.Category;
import com.luxeretail.product_service.repository.CategoryRepository;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryRepository categories;

    public CategoryController(CategoryRepository categories) {
        this.categories = categories;
    }

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> list() {
        List<CategoryResponse> body = categories.findAll().stream()
                .map(c -> new CategoryResponse(c.getId(), c.getName()))
                .toList();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(60, TimeUnit.SECONDS).cachePublic())
                .body(body);
    }

    @PostMapping
    public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CategoryRequest r) {
        Category c = new Category();
        c.setName(r.name());
        c = categories.save(c);
        return ResponseEntity.status(201).body(new CategoryResponse(c.getId(), c.getName()));
    }
}