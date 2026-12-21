package com.practice.demo.serviceImpl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.practice.demo.dto.OrderItemRequest;
import com.practice.demo.dto.OrderResponse;
import com.practice.demo.dto.PageResponse;
import com.practice.demo.dto.PlaceOrderRequest;
import com.practice.demo.dto.ProductResponse;
import com.practice.demo.dto.StockItem;
import com.practice.demo.entity.Order;
import com.practice.demo.entity.OrderItem;
import com.practice.demo.exception.ConflictException;
import com.practice.demo.exception.OrderNotFoundException;
import com.practice.demo.mapper.OrderMapper;
import com.practice.demo.repository.OrderRepository;
import com.practice.demo.service.InventoryService;
import com.practice.demo.service.OrderService;
import com.practice.demo.service.ProductService;

@Service
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final ProductService productService;       // doosre module ki sirf service
    private final InventoryService inventoryService;   // repository kabhi nahi
    private final OrderMapper orderMapper;

    public OrderServiceImpl(OrderRepository orderRepository,
                            ProductService productService,
                            InventoryService inventoryService,
                            OrderMapper orderMapper) {
        this.orderRepository = orderRepository;
        this.productService = productService;
        this.inventoryService = inventoryService;
        this.orderMapper = orderMapper;
    }

    @Override
    @Transactional
    public OrderResponse place(PlaceOrderRequest request) {
        // 1. Same product do baar aaye to quantity jod do (ek hi line banegi)
        Map<Long, Integer> quantityByProduct = new LinkedHashMap<>();
        for (OrderItemRequest item : request.items()) {
            quantityByProduct.merge(item.productId(), item.quantity(), Integer::sum);
        }

        // 2. Product check + price DB se (customer ka price kabhi nahi)
        Order order = new Order(request.customerName().trim());
        List<StockItem> stockItems = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : quantityByProduct.entrySet()) {
            ProductResponse product = productService.getById(entry.getKey());   // nahi mila to 404
            if (!product.active()) {
                throw new ConflictException("PRODUCT_NOT_AVAILABLE",
                        "Product is not available for order: " + product.name());
            }
            order.addItem(new OrderItem(product.id(), product.name(), entry.getValue(), product.price()));
            stockItems.add(new StockItem(product.id(), entry.getValue()));
        }

        // 3. Stock reserve. Kam pada to exception aayegi aur poori transaction rollback
        inventoryService.reserve(stockItems);

        // 4. Order save
        Order saved = orderRepository.saveAndFlush(order);
        return orderMapper.toResponse(saved);
    }

    @Override
    public OrderResponse getById(Long orderId) {
        return orderMapper.toResponse(findOrThrow(orderId));
    }

    @Override
    public PageResponse<OrderResponse> list(String customerName, Pageable pageable) {
        Page<Order> page = (customerName == null || customerName.isBlank())
                ? orderRepository.findAll(pageable)
                : orderRepository.findByCustomerNameIgnoreCase(customerName.trim(), pageable);
        return PageResponse.from(page.map(orderMapper::toResponse));
    }

    @Override
    @Transactional
    public OrderResponse cancel(Long orderId) {
        Order order = findOrThrow(orderId);
        order.cancel();   // pehle status badlo. Pehle se CANCELLED hai to yahin 409

        // release se pehle items ki list bana lo (release ke baad session clear ho jaata hai)
        List<StockItem> stockItems = order.getItems().stream()
                .map(item -> new StockItem(item.getProductId(), item.getQuantity()))
                .toList();

        inventoryService.release(stockItems);   // stock wapas shelf par
        return orderMapper.toResponse(order);
    }

    private Order findOrThrow(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
    }
}