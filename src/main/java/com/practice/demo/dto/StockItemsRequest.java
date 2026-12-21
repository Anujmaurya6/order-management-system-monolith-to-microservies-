package com.practice.demo.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

public record StockItemsRequest(
        @NotEmpty(message = "items must not be empty")
        List<@Valid StockItem> items) {
}