package com.threads.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "product_variants",
    uniqueConstraints = {
        @UniqueConstraint(
            columnNames = {"product_id", "size"}
        ),
        @UniqueConstraint(
            columnNames = {"sku"}
        )
    }
)
public class ProductVariantEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private ProductEntity product;

    // Text size: S, XL, 32, ONE SIZE ...
    @Column(nullable = false, length = 10)
    private String size;

    @Column(nullable = false, unique = true, length = 50)
    private String sku;

    @Column(nullable = false)
    private boolean active = true;

    @OneToOne(mappedBy = "variant", fetch = FetchType.LAZY)
    private InventoryEntity inventory;

    public ProductVariantEntity() {
    }

    public ProductVariantEntity(
            ProductEntity product,
            String size,
            String sku
    ) {
        this.product = product;
        this.size = size;
        this.sku = sku;
        this.active = true;
    }

    public Long getId() {
        return id;
    }

    public ProductEntity getProduct() {
        return product;
    }

    public void setProduct(ProductEntity product) {
        this.product = product;
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public boolean isActive() {
        return active;
    }

    public InventoryEntity getInventory() { return inventory; }

    public void setActive(boolean active) {
        this.active = active;
    }
}
