package com.practice.demo.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.practice.demo.entity.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {

    // Order ke saath uske items bhi ek hi query mein aa jaayein
    @Override
    @EntityGraph(attributePaths = "items")
    Optional<Order> findById(Long id);

    Page<Order> findByCustomerNameIgnoreCase(String customerName, Pageable pageable);
}