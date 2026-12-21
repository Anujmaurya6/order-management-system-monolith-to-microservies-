package com.practice.demo.mapper;

import org.springframework.stereotype.Component;

import com.practice.demo.dto.InventoryResponse;
import com.practice.demo.entity.Inventory;

@Component
public class InventoryMapper {

    public InventoryResponse toResponse(Inventory inventory) {
        return new InventoryResponse(
                inventory.getProductId(),
                inventory.getAvailableQuantity(),
                inventory.getUpdatedAt());
    }

    // Product hai par abhi tak stock add hi nahi hua, to 0 dikhao
    public InventoryResponse emptyFor(Long productId) {
        return new InventoryResponse(productId, 0, null);
    }
}