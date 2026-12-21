package com.practice.demo.serviceImpl;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.practice.demo.dto.CreateProductRequest;
import com.practice.demo.dto.PageResponse;
import com.practice.demo.dto.ProductResponse;
import com.practice.demo.dto.UpdateProductRequest;
import com.practice.demo.entity.Product;
import com.practice.demo.exception.ConflictException;
import com.practice.demo.exception.ProductNotFoundException;
import com.practice.demo.mapper.ProductMapper;
import com.practice.demo.repository.ProductRepository;
import com.practice.demo.service.ProductService;

@Service
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    public ProductServiceImpl(ProductRepository productRepository, ProductMapper productMapper) {
        this.productRepository = productRepository;
        this.productMapper = productMapper;
    }

    @Override
    @Transactional
    public ProductResponse create(CreateProductRequest request) {
        String name = request.name().trim();
        if (productRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("PRODUCT_ALREADY_EXISTS",
                    "Product already exists with name: " + name);
        }
        Product saved = productRepository.save(productMapper.toEntity(request));
        return productMapper.toResponse(saved);
    }

    @Override
    public ProductResponse getById(Long productId) {
        return productMapper.toResponse(findOrThrow(productId));
    }

    @Override
    public PageResponse<ProductResponse> getActiveProducts(Pageable pageable) {
        return PageResponse.from(productRepository.findByActiveTrue(pageable).map(productMapper::toResponse));
    }

    @Override
    @Transactional
    public ProductResponse update(Long productId, UpdateProductRequest request) {
        Product product = findOrThrow(productId);
        String name = request.name().trim();
        if (productRepository.existsByNameIgnoreCaseAndIdNot(name, productId)) {
            throw new ConflictException("PRODUCT_ALREADY_EXISTS",
                    "Another product already exists with name: " + name);
        }
        product.update(name, request.description(), request.price(), request.active());
        // saveAndFlush: response se pehle updatedAt/version fresh ho jaaye
        return productMapper.toResponse(productRepository.saveAndFlush(product));
    }

    @Override
    @Transactional
    public void deactivate(Long productId) {
        findOrThrow(productId).deactivate();
    }

    private Product findOrThrow(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
    }
}