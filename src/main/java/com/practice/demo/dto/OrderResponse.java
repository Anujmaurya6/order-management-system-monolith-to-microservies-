package com.practice.demo.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.practice.demo.entity.OrderStatus;

public record OrderResponse(
        Long id,
        String customerName,
        OrderStatus status,
        BigDecimal totalAmount,
        List<OrderItemResponse> items,
        Instant createdAt,
        Instant updatedAt) {

	public Long id() {
		return id;
	}

	public String customerName() {
		return customerName;
	}

	public OrderStatus status() {
		return status;
	}

	public BigDecimal totalAmount() {
		return totalAmount;
	}

	public List<OrderItemResponse> items() {
		return items;
	}

	public Instant createdAt() {
		return createdAt;
	}

	public Instant updatedAt() {
		return updatedAt;
	}
}