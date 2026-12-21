package com.practice.demo.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.practice.demo.dto.CreateProductRequest;
import com.practice.demo.dto.OrderItemRequest;
import com.practice.demo.dto.OrderResponse;
import com.practice.demo.dto.PlaceOrderRequest;
import com.practice.demo.dto.ProductResponse;
import com.practice.demo.entity.OrderStatus;
import com.practice.demo.exception.InsufficientStockException;
import com.practice.demo.service.InventoryService;
import com.practice.demo.service.OrderService;
import com.practice.demo.service.ProductService;

@SpringBootTest
class OrderIntegrationTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private ProductService productService;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private JdbcTemplate jdbc;   // plain JDBC: ginti aur safai ke liye

    // Har test ka alag customer, taaki safai sirf apna data hataye
    private final String customer = "it-" + UUID.randomUUID();
    private final List<Long> productIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM order_items WHERE order_id IN "
                + "(SELECT id FROM orders WHERE customer_name = ?)", customer);
        jdbc.update("DELETE FROM orders WHERE customer_name = ?", customer);
        for (Long id : productIds) {
            jdbc.update("DELETE FROM inventory WHERE product_id = ?", id);
            jdbc.update("DELETE FROM products WHERE id = ?", id);
        }
    }

    // ---------- Test 1: oversell nahi hona chahiye ----------
    @Test
    void tenParallelOrders_onStockOfFive_exactlyFiveSucceed() throws Exception {
        Long productId = createProduct("conc", 5);
        PlaceOrderRequest request = new PlaceOrderRequest(customer,
                List.of(new OrderItemRequest(productId, 1)));

        List<Throwable> failures = runConcurrently(10, () -> orderService.place(request));

        assertThat(failures).hasSize(5)
                .allSatisfy(t -> assertThat(t).isInstanceOf(InsufficientStockException.class));
        assertThat(stockOf(productId)).isZero();
        assertThat(countOrders()).isEqualTo(5);
    }

    // ---------- Test 2: ek item fail ho to poora order rollback ----------
    @Test
    void multiItemOrder_whenSecondItemFails_firstItemStockIsRestored() {
        Long a = createProduct("A", 10);
        Long b = createProduct("B", 1);

        assertThatThrownBy(() -> orderService.place(new PlaceOrderRequest(customer,
                List.of(new OrderItemRequest(a, 2), new OrderItemRequest(b, 5)))))
                .isInstanceOf(InsufficientStockException.class);

        assertThat(stockOf(a)).isEqualTo(10);   // A ka stock waapas
        assertThat(stockOf(b)).isEqualTo(1);
        assertThat(countOrders()).isZero();     // adha order bhi nahi bana
    }

    // ---------- Test 3: parallel cancel mein stock sirf ek baar wapas ----------
    @Test
    void fiveParallelCancels_restoreStockOnlyOnce() throws Exception {
        Long productId = createProduct("cancel", 10);
        OrderResponse order = orderService.place(new PlaceOrderRequest(customer,
                List.of(new OrderItemRequest(productId, 3))));
        assertThat(stockOf(productId)).isEqualTo(7);

        List<Throwable> failures = runConcurrently(5, () -> orderService.cancel(order.id()));

        assertThat(failures).hasSize(4);                       // sirf ek cancel safal
        assertThat(stockOf(productId)).isEqualTo(10);          // 7 + 3, 13 nahi
        assertThat(orderService.getById(order.id()).status()).isEqualTo(OrderStatus.CANCELLED);
    }

    // ---------- Test 4: normal flow, price server se aata hai ----------
    @Test
    void placeOrder_usesCatalogPriceAndComputesTotal() {
        Long productId = createProduct("flow", 10);

        OrderResponse order = orderService.place(new PlaceOrderRequest(customer,
                List.of(new OrderItemRequest(productId, 3))));

        assertThat(order.totalAmount()).isEqualByComparingTo("30.00");   // 3 x 10.00
        assertThat(order.items().get(0).unitPrice()).isEqualByComparingTo("10.00");
        assertThat(stockOf(productId)).isEqualTo(7);
    }

    // ---------- helpers ----------
    private Long createProduct(String prefix, int stock) {
        ProductResponse product = productService.create(new CreateProductRequest(
                "IT-" + prefix + "-" + UUID.randomUUID(), "integration test", new BigDecimal("10.00")));
        productIds.add(product.id());
        if (stock > 0) {
            inventoryService.addStock(product.id(), stock);
        }
        return product.id();
    }

    private int stockOf(Long productId) {
        return inventoryService.getStock(productId).availableQuantity();
    }

    private int countOrders() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM orders WHERE customer_name = ?",
                Integer.class, customer);
    }

    // Saare threads ek saath start hote hain. Jo fail hue unki list wapas deta hai
    private List<Throwable> runConcurrently(int threads, Runnable task) throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Throwable> failures = Collections.synchronizedList(new ArrayList<>());

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    task.run();
                } catch (Throwable t) {
                    failures.add(t);
                }
            });
        }
        ready.await();
        start.countDown();
        pool.shutdown();
        assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
        return failures;
    }
}