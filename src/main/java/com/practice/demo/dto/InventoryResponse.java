package com.practice.demo.dto;

import java.time.Instant;

public record InventoryResponse(
        Long productId,
        int availableQuantity,
        Instant updatedAt) {
}