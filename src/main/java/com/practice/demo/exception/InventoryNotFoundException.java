package com.practice.demo.exception;

public class InventoryNotFoundException extends ResourceNotFoundException {

    public InventoryNotFoundException(Long productId) {
        super("INVENTORY_NOT_FOUND", "Inventory not found for product id: " + productId);
    }
}