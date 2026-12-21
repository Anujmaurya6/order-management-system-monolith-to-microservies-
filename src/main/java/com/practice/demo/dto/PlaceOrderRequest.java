package com.practice.demo.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public record PlaceOrderRequest(
        @NotBlank(message = "customerName is required")
        @Size(max = 100, message = "customerName must be at most 100 characters")
        String customerName,

        @NotEmpty(message = "items must not be empty")
        @Size(max = 50, message = "an order can have at most 50 items")
        List<@Valid OrderItemRequest> items) {

	public String customerName() {
		return customerName;
	}

	public List<OrderItemRequest> items() {
		return items;
	}
}