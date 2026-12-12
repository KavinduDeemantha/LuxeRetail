package com.example.order_service.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.order_service.entity.Order;
import com.example.order_service.entity.OrderStatus;

import jakarta.persistence.LockModeType;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    Optional<Order> findByUserIdAndIdempotencyKey(
        String userId,
        String idempotencyKey
    );

    Optional<Order> findByIdAndUserId(UUID id, String userId);

    Page<Order> findByUserId(String userId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> lockById(@Param("id") UUID id);

    List<Order> findTop20ByStatusAndUpdatedAtBeforeOrderByCreatedAtAsc(
        OrderStatus status,
        Instant cutoff
    );
}