package com.practice.demo.exception;

import com.practice.demo.entity.OrderStatus;

public class InvalidOrderStateException extends ConflictException {

    public InvalidOrderStateException(Long orderId, OrderStatus status) {
        super("INVALID_ORDER_STATE",
                "Order " + orderId + " is already " + status + " and cannot be cancelled again");
    }
}