package com.practice.demo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "inventory")
public class Inventory extends BaseEntity {

    @Id
    @Column(name = "product_id")
    private Long productId;   // plain Long, Product entity se relation nahi

    @Column(name = "available_quantity", nullable = false)
    private int availableQuantity;

    protected Inventory() {
        // JPA ke liye
    }

    public Inventory(Long productId, int availableQuantity) {
        this.productId = productId;
        this.availableQuantity = availableQuantity;
    }

    public Long getProductId() { return productId; }
    public int getAvailableQuantity() { return availableQuantity; }
}