package com.practice.demo.client;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.practice.demo.dto.CreateProductRequest;
import com.practice.demo.dto.PageResponse;
import com.practice.demo.dto.ProductResponse;
import com.practice.demo.dto.UpdateProductRequest;
import com.practice.demo.exception.ApiError;
import com.practice.demo.exception.BusinessException;
import com.practice.demo.exception.ConflictException;
import com.practice.demo.exception.ResourceNotFoundException;
import com.practice.demo.exception.ServiceUnavailableException;
import com.practice.demo.service.ProductService;

@Service
@Primary   // ProductServiceImpl ki jagah ab ye use hoga
public class RestProductService implements ProductService {

    private static final String PRODUCTS = "/api/v1/products";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public RestProductService(RestClient.Builder builder,
                              ObjectMapper objectMapper,
                              @Value("${product.service.url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);   // 2 sec mein connect na ho to fail
        factory.setReadTimeout(3000);      // 3 sec mein jawab na aaye to fail
        this.restClient = builder.baseUrl(baseUrl).requestFactory(factory).build();
        this.objectMapper = objectMapper;
    }

    @Override
    public ProductResponse create(CreateProductRequest request) {
        return restClient.post().uri(PRODUCTS)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleError)
                .body(ProductResponse.class);
    }

    @Override
    public ProductResponse getById(Long productId) {
        return restClient.get().uri(PRODUCTS + "/{id}", productId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleError)
                .body(ProductResponse.class);
    }

    @Override
    public PageResponse<ProductResponse> getActiveProducts(Pageable pageable) {
        return restClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path(PRODUCTS)
                            .queryParam("page", pageable.getPageNumber())
                            .queryParam("size", pageable.getPageSize());
                    pageable.getSort().forEach(order -> uriBuilder.queryParam("sort",
                            order.getProperty() + "," + order.getDirection().name().toLowerCase()));
                    return uriBuilder.build();
                })
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleError)
                .body(new ParameterizedTypeReference<PageResponse<ProductResponse>>() { });
    }

    @Override
    public ProductResponse update(Long productId, UpdateProductRequest request) {
        return restClient.put().uri(PRODUCTS + "/{id}", productId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleError)
                .body(ProductResponse.class);
    }

    @Override
    public void deactivate(Long productId) {
        restClient.delete().uri(PRODUCTS + "/{id}", productId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleError)
                .toBodilessEntity();
    }

    // Product-service ke error ko monolith ki apni exception mein badalta hai
    private void handleError(HttpRequest request, ClientHttpResponse response) throws IOException {
        ApiError error = null;
        try {
            error = objectMapper.readValue(response.getBody(), ApiError.class);
        } catch (Exception ignored) {
            // body JSON nahi tha, neeche default message chalega
        }
        String code = (error != null && error.code() != null) ? error.code() : "PRODUCT_SERVICE_ERROR";
        String message = (error != null && error.message() != null) ? error.message() : "Product service error";
        int status = response.getStatusCode().value();

        if (status == 404) {
            throw new ResourceNotFoundException(code, message);
        }
        if (status == 409) {
            throw new ConflictException(code, message);
        }
        if (status >= 400 && status < 500) {
            throw new BusinessException(code, message);
        }
        throw new ServiceUnavailableException("PRODUCT_SERVICE_UNAVAILABLE",
                "Product service failed, please try again later");
    }
}