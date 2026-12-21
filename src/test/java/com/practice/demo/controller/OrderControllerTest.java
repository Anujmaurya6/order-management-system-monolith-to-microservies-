package com.practice.demo.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.practice.demo.dto.OrderItemResponse;
import com.practice.demo.dto.OrderResponse;
import com.practice.demo.dto.PlaceOrderRequest;
import com.practice.demo.entity.OrderStatus;
import com.practice.demo.exception.InsufficientStockException;
import com.practice.demo.exception.InvalidOrderStateException;
import com.practice.demo.exception.OrderNotFoundException;
import com.practice.demo.service.OrderService;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    private static final String VALID_ORDER = """
            {"customerName":"Anuj","items":[{"productId":1,"quantity":2}]}
            """;

    @Test
    void place_withValidBody_returns201() throws Exception {
        OrderItemResponse item = new OrderItemResponse(1L, "Laptop", 2,
                new BigDecimal("999.99"), new BigDecimal("1999.98"));
        when(orderService.place(any(PlaceOrderRequest.class))).thenReturn(
                new OrderResponse(7L, "Anuj", OrderStatus.CONFIRMED, new BigDecimal("1999.98"),
                        List.of(item), Instant.now(), Instant.now()));

        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ORDER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.items[0].productName").value("Laptop"));
    }

    @Test
    void place_withEmptyItems_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerName":"Anuj","items":[]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void place_withZeroQuantity_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerName":"Anuj","items":[{"productId":1,"quantity":0}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void place_whenStockIsLow_returns409() throws Exception {
        when(orderService.place(any(PlaceOrderRequest.class)))
                .thenThrow(new InsufficientStockException(1L, 2));

        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ORDER))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));
    }

    @Test
    void getById_whenMissing_returns404() throws Exception {
        when(orderService.getById(9999L)).thenThrow(new OrderNotFoundException(9999L));

        mockMvc.perform(get("/api/v1/orders/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
    }

    @Test
    void cancel_whenAlreadyCancelled_returns409() throws Exception {
        when(orderService.cancel(1L))
                .thenThrow(new InvalidOrderStateException(1L, OrderStatus.CANCELLED));

        mockMvc.perform(post("/api/v1/orders/1/cancel"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_ORDER_STATE"));
    }
}