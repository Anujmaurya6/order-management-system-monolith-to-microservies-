package com.practice.demo.mapper;

import org.springframework.stereotype.Component;

import com.practice.demo.dto.CreateProductRequest;
import com.practice.demo.dto.ProductResponse;
import com.practice.demo.entity.Product;

@Component
public class ProductMapper {

    public Product toEntity(CreateProductRequest request) {
        return new Product(request.name().trim(), request.description(), request.price());
    }

    public ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.isActive(),
                product.getCreatedAt(),
                product.getUpdatedAt());
    }
}