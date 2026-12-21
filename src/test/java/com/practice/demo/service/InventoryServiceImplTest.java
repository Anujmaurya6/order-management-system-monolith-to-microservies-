package com.practice.demo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.practice.demo.dto.InventoryResponse;
import com.practice.demo.dto.StockItem;
import com.practice.demo.entity.Inventory;
import com.practice.demo.exception.InsufficientStockException;
import com.practice.demo.exception.InventoryNotFoundException;
import com.practice.demo.mapper.InventoryMapper;
import com.practice.demo.repository.InventoryRepository;
import com.practice.demo.serviceImpl.InventoryServiceImpl;

@ExtendWith(MockitoExtension.class)
class InventoryServiceImplTest {

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private ProductService productService;

    private InventoryServiceImpl inventoryService;

    @BeforeEach
    void setUp() {
        inventoryService = new InventoryServiceImpl(inventoryRepository, productService, new InventoryMapper());
    }

    @Test
    void getStock_whenNoInventoryRow_returnsZero() {
        when(inventoryRepository.findById(1L)).thenReturn(Optional.empty());

        InventoryResponse response = inventoryService.getStock(1L);

        assertThat(response.availableQuantity()).isZero();
        verify(productService).getById(1L);
    }

    @Test
    void addStock_whenFirstTime_createsRow() {
        when(inventoryRepository.existsById(1L)).thenReturn(false);
        when(inventoryRepository.saveAndFlush(any(Inventory.class))).thenAnswer(inv -> inv.getArgument(0));

        InventoryResponse response = inventoryService.addStock(1L, 10);

        assertThat(response.availableQuantity()).isEqualTo(10);
        verify(inventoryRepository, never()).increase(any(), eq(10), any());
    }

    @Test
    void addStock_whenRowExists_increasesAtomically() {
        when(inventoryRepository.existsById(1L)).thenReturn(true);
        when(inventoryRepository.findById(1L)).thenReturn(Optional.of(new Inventory(1L, 15)));

        InventoryResponse response = inventoryService.addStock(1L, 5);

        assertThat(response.availableQuantity()).isEqualTo(15);
        verify(inventoryRepository).increase(eq(1L), eq(5), any(Instant.class));
    }

    @Test
    void reserve_whenStockIsEnough_decreasesStock() {
        when(inventoryRepository.decreaseIfAvailable(eq(1L), eq(4), any(Instant.class))).thenReturn(1);

        inventoryService.reserve(List.of(new StockItem(1L, 4)));

        verify(inventoryRepository).decreaseIfAvailable(eq(1L), eq(4), any(Instant.class));
    }

    @Test
    void reserve_whenStockIsLow_throwsInsufficientStock() {
        when(inventoryRepository.decreaseIfAvailable(eq(1L), eq(100), any(Instant.class))).thenReturn(0);

        assertThatThrownBy(() -> inventoryService.reserve(List.of(new StockItem(1L, 100))))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("1");
    }

    @Test
    void reserve_whenSameProductTwice_mergesQuantities() {
        when(inventoryRepository.decreaseIfAvailable(eq(1L), eq(5), any(Instant.class))).thenReturn(1);

        inventoryService.reserve(List.of(new StockItem(1L, 2), new StockItem(1L, 3)));

        verify(inventoryRepository, times(1)).decreaseIfAvailable(eq(1L), eq(5), any(Instant.class));
    }

    @Test
    void release_whenInventoryMissing_throwsNotFound() {
        when(inventoryRepository.increase(eq(9999L), eq(2), any(Instant.class))).thenReturn(0);

        assertThatThrownBy(() -> inventoryService.release(List.of(new StockItem(9999L, 2))))
                .isInstanceOf(InventoryNotFoundException.class);
    }
}