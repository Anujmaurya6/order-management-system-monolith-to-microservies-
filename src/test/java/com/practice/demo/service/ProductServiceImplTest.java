package com.practice.demo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.practice.demo.dto.CreateProductRequest;
import com.practice.demo.dto.ProductResponse;
import com.practice.demo.entity.Product;
import com.practice.demo.exception.ConflictException;
import com.practice.demo.exception.ProductNotFoundException;
import com.practice.demo.mapper.ProductMapper;
import com.practice.demo.repository.ProductRepository;
import com.practice.demo.serviceImpl.ProductServiceImpl;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    private ProductServiceImpl productService;

    @BeforeEach
    void setUp() {
        productService = new ProductServiceImpl(productRepository, new ProductMapper());
    }

    @Test
    void create_whenNameIsNew_savesAndReturnsTrimmedProduct() {
        var request = new CreateProductRequest("  Laptop ", "Gaming", new BigDecimal("999.99"));
        when(productRepository.existsByNameIgnoreCase("Laptop")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductResponse response = productService.create(request);

        assertThat(response.name()).isEqualTo("Laptop");
        assertThat(response.price()).isEqualByComparingTo("999.99");
        assertThat(response.active()).isTrue();
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void create_whenNameExists_throwsConflictAndDoesNotSave() {
        var request = new CreateProductRequest("Laptop", null, new BigDecimal("10.00"));
        when(productRepository.existsByNameIgnoreCase("Laptop")).thenReturn(true);

        assertThatThrownBy(() -> productService.create(request))
                .isInstanceOf(ConflictException.class);
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void getById_whenMissing_throwsProductNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getById(99L))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void deactivate_setsActiveFalse() {
        Product product = new Product("Pen", null, BigDecimal.ONE);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        productService.deactivate(1L);

        assertThat(product.isActive()).isFalse();
    }
}