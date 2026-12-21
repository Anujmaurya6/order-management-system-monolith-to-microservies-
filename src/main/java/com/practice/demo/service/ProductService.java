package com.practice.demo.service;


import org.springframework.data.domain.Pageable;

import com.practice.demo.dto.CreateProductRequest;
import com.practice.demo.dto.PageResponse;
import com.practice.demo.dto.ProductResponse;
import com.practice.demo.dto.UpdateProductRequest;

public interface ProductService {

    ProductResponse create(CreateProductRequest request);

    ProductResponse getById(Long productId);

    PageResponse<ProductResponse> getActiveProducts(Pageable pageable);

    ProductResponse update(Long productId, UpdateProductRequest request);

    void deactivate(Long productId);
}