package com.practice.demo.exception;

public class InsufficientStockException extends ConflictException {

    public InsufficientStockException(Long productId, int requested) {
        super("INSUFFICIENT_STOCK",
                "Insufficient stock for product id " + productId + " (requested: " + requested + ")");
    }
}