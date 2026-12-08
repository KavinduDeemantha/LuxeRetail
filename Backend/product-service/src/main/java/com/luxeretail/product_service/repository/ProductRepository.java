package com.luxeretail.product_service.repository;

import com.luxeretail.product_service.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Page<Product> findByNameContainingIgnoreCase(String q, Pageable pageable);

    Page<Product> findByCategoryId(Long categoryId, Pageable pageable);

    @Query("select p from Product p where p.flashSale = true and p.saleStart <= :now and p.saleEnd >= :now")
    Page<Product> findActiveFlashSale(@Param("now") Instant now, Pageable pageable);
}