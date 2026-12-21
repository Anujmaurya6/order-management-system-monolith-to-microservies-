package com.practice.demo.service;

import org.springframework.data.domain.Pageable;

import com.practice.demo.dto.OrderResponse;
import com.practice.demo.dto.PageResponse;
import com.practice.demo.dto.PlaceOrderRequest;

public interface OrderService {

    OrderResponse place(PlaceOrderRequest request);

    OrderResponse getById(Long orderId);

    PageResponse<OrderResponse> list(String customerName, Pageable pageable);

    OrderResponse cancel(Long orderId);
}