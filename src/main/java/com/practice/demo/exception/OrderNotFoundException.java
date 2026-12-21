package com.practice.demo.exception;

public class OrderNotFoundException extends ResourceNotFoundException {

    public OrderNotFoundException(Long orderId) {
        super("ORDER_NOT_FOUND", "Order not found with id: " + orderId);
    }
}