package com.practice.demo.serviceImpl;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.practice.demo.dto.InventoryResponse;
import com.practice.demo.dto.StockItem;
import com.practice.demo.entity.Inventory;
import com.practice.demo.exception.InsufficientStockException;
import com.practice.demo.exception.InventoryNotFoundException;
import com.practice.demo.mapper.InventoryMapper;
import com.practice.demo.repository.InventoryRepository;
import com.practice.demo.service.InventoryService;
import com.practice.demo.service.ProductService;

@Service
@Transactional(readOnly = true)
public class InventoryServiceImpl implements InventoryService {

    private final InventoryRepository inventoryRepository;
    private final ProductService productService;   // doosre module ki sirf service, repository nahi
    private final InventoryMapper inventoryMapper;

    public InventoryServiceImpl(InventoryRepository inventoryRepository,
                                ProductService productService,
                                InventoryMapper inventoryMapper) {
        this.inventoryRepository = inventoryRepository;
        this.productService = productService;
        this.inventoryMapper = inventoryMapper;
    }

    @Override
    public InventoryResponse getStock(Long productId) {
        productService.getById(productId);   // product nahi mila to 404
        return inventoryRepository.findById(productId)
                .map(inventoryMapper::toResponse)
                .orElseGet(() -> inventoryMapper.emptyFor(productId));
    }

    @Override
    @Transactional
    public InventoryResponse addStock(Long productId, int quantity) {
        productService.getById(productId);   // product nahi mila to 404

        if (inventoryRepository.existsById(productId)) {
            inventoryRepository.increase(productId, quantity, Instant.now());
            return inventoryRepository.findById(productId)
                    .map(inventoryMapper::toResponse)
                    .orElseThrow(() -> new InventoryNotFoundException(productId));
        }
        // pehli baar stock aa raha hai: naya row
        Inventory saved = inventoryRepository.saveAndFlush(new Inventory(productId, quantity));
        return inventoryMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void reserve(List<StockItem> items) {
        Instant now = Instant.now();
        // Same product do baar aaye to jod do. TreeMap se order sorted rehta hai (deadlock se bachne ke liye)
        for (Map.Entry<Long, Integer> entry : merge(items).entrySet()) {
            int updated = inventoryRepository.decreaseIfAvailable(entry.getKey(), entry.getValue(), now);
            if (updated == 0) {
                // exception se poori transaction rollback: pehle items ka stock bhi wapas
                throw new InsufficientStockException(entry.getKey(), entry.getValue());
            }
        }
    }

    @Override
    @Transactional
    public void release(List<StockItem> items) {
        Instant now = Instant.now();
        for (Map.Entry<Long, Integer> entry : merge(items).entrySet()) {
            int updated = inventoryRepository.increase(entry.getKey(), entry.getValue(), now);
            if (updated == 0) {
                throw new InventoryNotFoundException(entry.getKey());
            }
        }
    }

    private Map<Long, Integer> merge(List<StockItem> items) {
        Map<Long, Integer> merged = new TreeMap<>();
        for (StockItem item : items) {
            merged.merge(item.productId(), item.quantity(), Integer::sum);
        }
        return merged;
    }
}