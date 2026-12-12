package com.example.order_service.service;

import com.example.order_service.dto.OrderResponse;
import com.example.order_service.repository.OrderRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class OrderQueryService {

    private final OrderRepository orderRepository;

    public OrderQueryService(
            OrderRepository orderRepository
    ) {
        this.orderRepository = orderRepository;
    }

    public OrderResponse getOrderForUser(
            String userId,
            UUID orderId
    ) {
        return orderRepository
                .findByIdAndUserId(orderId, userId)
                .map(OrderResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"
                ));
    }

    public Page<OrderResponse> listOrdersForUser(
            String userId,
            int page,
            int size
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "page must be nonnegative and size must be between 1 and 100"
            );
        }

        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );

        return orderRepository
                .findByUserId(userId, pageable)
                .map(OrderResponse::from);
    }
}