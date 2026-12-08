package com.luxeretail.product_service.service;

import com.luxeretail.product_service.dto.ProductRequest;
import com.luxeretail.product_service.dto.ProductResponse;
import com.luxeretail.product_service.exception.ResourceNotFoundException;
import com.luxeretail.product_service.model.Category;
import com.luxeretail.product_service.model.Product;
import com.luxeretail.product_service.repository.CategoryRepository;
import com.luxeretail.product_service.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Service
public class ProductService {

    private final ProductRepository products;
    private final CategoryRepository categories;

    public ProductService(ProductRepository products, CategoryRepository categories) {
        this.products = products;
        this.categories = categories;
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> list(Long categoryId, Pageable pageable) {
        Page<Product> page = categoryId == null
                ? products.findAll(pageable)
                : products.findByCategoryId(categoryId, pageable);
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ProductResponse get(Long id) {
        return toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> search(String q, Pageable pageable) {
        return products.findByNameContainingIgnoreCase(q, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> flashSale(Pageable pageable) {
        return products.findActiveFlashSale(Instant.now(), pageable).map(this::toResponse);
    }

    @Transactional
    public ProductResponse create(ProductRequest r) {
        Product p = new Product();
        apply(p, r);
        return toResponse(products.save(p));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest r) {
        Product p = find(id);
        apply(p, r);
        return toResponse(products.save(p));
    }

    @Transactional
    public void delete(Long id) {
        products.delete(find(id));
    }

    private Product find(Long id) {
        return products.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product " + id + " not found"));
    }

    private void apply(Product p, ProductRequest r) {
        p.setName(r.name());
        p.setDescription(r.description());
        p.setPrice(r.price());
        p.setImageUrl(r.imageUrl());
        p.setFlashSale(Boolean.TRUE.equals(r.flashSale()));
        p.setSalePrice(r.salePrice());
        p.setSaleStart(r.saleStart());
        p.setSaleEnd(r.saleEnd());
        if (r.categoryId() == null) {
            p.setCategory(null);
        } else {
            p.setCategory(categories.findById(r.categoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category " + r.categoryId() + " not found")));
        }
    }

    private ProductResponse toResponse(Product p) {
        Instant now = Instant.now();
        boolean active = p.isFlashSale()
                && p.getSalePrice() != null
                && p.getSaleStart() != null
                && p.getSaleEnd() != null
                && !now.isBefore(p.getSaleStart())
                && !now.isAfter(p.getSaleEnd());
        BigDecimal effective = active ? p.getSalePrice() : p.getPrice();
        Category c = p.getCategory();
        return new ProductResponse(
                p.getId(), p.getName(), p.getDescription(), p.getPrice(),
                c == null ? null : c.getId(),
                c == null ? null : c.getName(),
                p.getImageUrl(), active, p.getSalePrice(), effective);
    }
}