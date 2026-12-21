package com.practice.demo.dto;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long productId,
        String productName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal) {

	public Long productId() {
		return productId;
	}

	public String productName() {
		return productName;
	}

	public int quantity() {
		return quantity;
	}

	public BigDecimal unitPrice() {
		return unitPrice;
	}

	public BigDecimal lineTotal() {
		return lineTotal;
	}
}