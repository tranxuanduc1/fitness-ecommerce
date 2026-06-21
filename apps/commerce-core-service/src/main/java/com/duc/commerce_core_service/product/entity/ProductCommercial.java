package com.duc.commerce_core_service.product.entity;

import com.duc.commerce_core_service.product.enums.ProductCommercialSource;
import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;
import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "products_commercial", schema = "commerce_core")
public class ProductCommercial {

    @Id
    private UUID id;

    @Column(name = "product_code", nullable = false, unique = true, length = 100)
    private String productCode;

    @Column(name = "brand", length = 100)
    private String brand;

    @Column(name = "category_id")
    private UUID categoryId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private ProductCommercialStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 50)
    private ProductCommercialSource source;

    @Column(name = "external_product_id", length = 100)
    private String externalProductId;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    @PrePersist
    public void prePersist() {
        OffsetDateTime now = OffsetDateTime.now();

        if (this.id == null) {
            this.id = UUID.randomUUID();
        }

        if (this.status == null) {
            this.status = ProductCommercialStatus.ACTIVE;
        }

        if (this.source == null) {
            this.source = ProductCommercialSource.MANUAL;
        }

        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }

    public boolean isDeleted() {
        return this.deletedAt != null;
    }

    public void softDelete() {
        this.deletedAt = OffsetDateTime.now();
        this.status = ProductCommercialStatus.DELETED;
    }

    public void activate() {
        this.status = ProductCommercialStatus.ACTIVE;
    }

    public void deactivate() {
        this.status = ProductCommercialStatus.INACTIVE;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getProductCode() {
        return productCode;
    }

    public void setProductCode(String productCode) {
        this.productCode = productCode;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(UUID categoryId) {
        this.categoryId = categoryId;
    }

    public ProductCommercialStatus getStatus() {
        return status;
    }

    public void setStatus(ProductCommercialStatus status) {
        this.status = status;
    }

    public ProductCommercialSource getSource() {
        return source;
    }

    public void setSource(ProductCommercialSource source) {
        this.source = source;
    }

    public String getExternalProductId() {
        return externalProductId;
    }

    public void setExternalProductId(String externalProductId) {
        this.externalProductId = externalProductId;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public OffsetDateTime getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(OffsetDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }
}