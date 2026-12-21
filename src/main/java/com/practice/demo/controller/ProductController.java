package com.practice.demo.controller;

import java.net.URI;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.practice.demo.dto.CreateProductRequest;
import com.practice.demo.dto.PageResponse;
import com.practice.demo.dto.ProductResponse;
import com.practice.demo.dto.UpdateProductRequest;
import com.practice.demo.service.ProductService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;   // interface inject, Impl nahi

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request) {
        ProductResponse created = productService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public PageResponse<ProductResponse> getActiveProducts(
            @PageableDefault(size = 10, sort = "id") Pageable pageable) {
        return productService.getActiveProducts(pageable);
    }

    @GetMapping("/{productId}")
    public ProductResponse getById(@PathVariable Long productId) {
        return productService.getById(productId);
    }

    @PutMapping("/{productId}")
    public ProductResponse update(@PathVariable Long productId,
                                  @Valid @RequestBody UpdateProductRequest request) {
        return productService.update(productId, request);
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Void> deactivate(@PathVariable Long productId) {
        productService.deactivate(productId);
        return ResponseEntity.noContent().build();
    }
}