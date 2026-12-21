package com.practice.demo.repository;

import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.practice.demo.entity.Inventory;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    // Atomic: "kam kar, sirf agar kaafi ho". Return 1 = hua, 0 = stock kam tha ya row nahi hai
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Inventory i
               set i.availableQuantity = i.availableQuantity - :qty,
                   i.updatedAt = :now
             where i.productId = :productId
               and i.availableQuantity >= :qty
            """)
    int decreaseIfAvailable(@Param("productId") Long productId,
                            @Param("qty") int qty,
                            @Param("now") Instant now);

    // Stock badhana. Return 0 = is product ka inventory row hi nahi hai
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Inventory i
               set i.availableQuantity = i.availableQuantity + :qty,
                   i.updatedAt = :now
             where i.productId = :productId
            """)
    int increase(@Param("productId") Long productId,
                 @Param("qty") int qty,
                 @Param("now") Instant now);
}