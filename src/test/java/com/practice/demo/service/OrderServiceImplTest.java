package com.practice.demo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.practice.demo.dto.OrderItemRequest;
import com.practice.demo.dto.OrderResponse;
import com.practice.demo.dto.PlaceOrderRequest;
import com.practice.demo.dto.ProductResponse;
import com.practice.demo.dto.StockItem;
import com.practice.demo.entity.Order;
import com.practice.demo.entity.OrderItem;
import com.practice.demo.entity.OrderStatus;
import com.practice.demo.exception.ConflictException;
import com.practice.demo.exception.InsufficientStockException;
import com.practice.demo.exception.InvalidOrderStateException;
import com.practice.demo.mapper.OrderMapper;
import com.practice.demo.repository.OrderRepository;
import com.practice.demo.serviceImpl.OrderServiceImpl;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductService productService;

    @Mock
    private InventoryService inventoryService;

    @Captor
    private ArgumentCaptor<List<StockItem>> stockCaptor;

    private OrderServiceImpl orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderServiceImpl(orderRepository, productService, inventoryService, new OrderMapper());
    }

    private ProductResponse product(Long id, String name, String price, boolean active) {
        return new ProductResponse(id, name, "desc", new BigDecimal(price), active, null, null);
    }

    @Test
    void place_calculatesTotalOnServerAndReservesStock() {
        when(productService.getById(1L)).thenReturn(product(1L, "Laptop", "999.99", true));
        when(productService.getById(2L)).thenReturn(product(2L, "Mouse", "25.50", true));
        when(orderRepository.saveAndFlush(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = orderService.place(new PlaceOrderRequest("Anuj",
                List.of(new OrderItemRequest(1L, 2), new OrderItemRequest(2L, 1))));

        assertThat(response.status()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(response.totalAmount()).isEqualByComparingTo("2025.48");   // 2 x 999.99 + 25.50
        assertThat(response.items()).hasSize(2);
        verify(inventoryService).reserve(anyList());
    }

    @Test
    void place_whenSameProductTwice_mergesIntoOneLine() {
        when(productService.getById(1L)).thenReturn(product(1L, "Laptop", "100.00", true));
        when(orderRepository.saveAndFlush(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = orderService.place(new PlaceOrderRequest("Anuj",
                List.of(new OrderItemRequest(1L, 1), new OrderItemRequest(1L, 2))));

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).quantity()).isEqualTo(3);
        assertThat(response.totalAmount()).isEqualByComparingTo("300.00");
    }

    @Test
    void place_whenProductInactive_throwsConflictAndDoesNotTouchStock() {
        when(productService.getById(1L)).thenReturn(product(1L, "Laptop", "999.99", false));

        assertThatThrownBy(() -> orderService.place(new PlaceOrderRequest("Anuj",
                List.of(new OrderItemRequest(1L, 1)))))
                .isInstanceOf(ConflictException.class);

        verifyNoInteractions(inventoryService);
        verify(orderRepository, never()).saveAndFlush(any(Order.class));
    }

    @Test
    void place_whenStockIsLow_doesNotSaveOrder() {
        when(productService.getById(1L)).thenReturn(product(1L, "Laptop", "999.99", true));
        doThrow(new InsufficientStockException(1L, 5)).when(inventoryService).reserve(anyList());

        assertThatThrownBy(() -> orderService.place(new PlaceOrderRequest("Anuj",
                List.of(new OrderItemRequest(1L, 5)))))
                .isInstanceOf(InsufficientStockException.class);

        verify(orderRepository, never()).saveAndFlush(any(Order.class));
    }

    @Test
    void cancel_setsCancelledAndReleasesStock() {
        Order order = new Order("Anuj");
        order.addItem(new OrderItem(1L, "Laptop", 2, new BigDecimal("999.99")));
        when(orderRepository.findById(5L)).thenReturn(Optional.of(order));

        OrderResponse response = orderService.cancel(5L);

        assertThat(response.status()).isEqualTo(OrderStatus.CANCELLED);
        verify(inventoryService).release(stockCaptor.capture());
        assertThat(stockCaptor.getValue()).hasSize(1);
        assertThat(stockCaptor.getValue().get(0).quantity()).isEqualTo(2);
    }

    @Test
    void cancel_whenAlreadyCancelled_throwsConflictAndDoesNotReleaseAgain() {
        Order order = new Order("Anuj");
        order.addItem(new OrderItem(1L, "Laptop", 2, new BigDecimal("999.99")));
        order.cancel();
        when(orderRepository.findById(5L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.cancel(5L))
                .isInstanceOf(InvalidOrderStateException.class);

        verify(inventoryService, never()).release(anyList());
    }
}