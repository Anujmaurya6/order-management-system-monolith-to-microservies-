package com.practice.demo.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.practice.demo.dto.AdjustStockRequest;
import com.practice.demo.dto.InventoryResponse;
import com.practice.demo.dto.StockItemsRequest;
import com.practice.demo.service.InventoryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryService inventoryService;   // interface inject, Impl nahi

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/{productId}")
    public InventoryResponse getStock(@PathVariable Long productId) {
        return inventoryService.getStock(productId);
    }

    @PostMapping("/{productId}/add")
    public InventoryResponse addStock(@PathVariable Long productId,
                                      @Valid @RequestBody AdjustStockRequest request) {
        return inventoryService.addStock(productId, request.quantity());
    }

    // Day 3 mein order isse call karega. Abhi Postman se test karne ke liye khula hai
    @PostMapping("/reserve")
    public ResponseEntity<Void> reserve(@Valid @RequestBody StockItemsRequest request) {
        inventoryService.reserve(request.items());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/release")
    public ResponseEntity<Void> release(@Valid @RequestBody StockItemsRequest request) {
        inventoryService.release(request.items());
        return ResponseEntity.noContent().build();
    }
}