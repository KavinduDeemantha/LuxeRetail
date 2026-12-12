package com.example.order_service.exception;

public class OutOfStockException extends RuntimeException {

    public OutOfStockException() {
        super("Insufficient stock for one or more order items");
    }
}