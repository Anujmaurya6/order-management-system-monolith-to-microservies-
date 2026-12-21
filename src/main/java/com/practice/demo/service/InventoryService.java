package com.practice.demo.service;

import java.util.List;

import com.practice.demo.dto.InventoryResponse;
import com.practice.demo.dto.StockItem;

public interface InventoryService {

    InventoryResponse getStock(Long productId);

    InventoryResponse addStock(Long productId, int quantity);

    // Order place hone par stock kam karna (all-or-nothing)
    void reserve(List<StockItem> items);

    // Order cancel hone par stock wapas
    void release(List<StockItem> items);
} 