package com.duc.commerce_core_service.product.entity;

import com.duc.commerce_core_service.common.entity.SoftDeletableEntity;
import com.duc.commerce_core_service.product.enums.ProductCommercialSource;
import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;
import com.duc.commerce_core_service.product.enums.ProductType;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "products_commercial")
public class ProductCommercial extends SoftDeletableEntity {

    @Column(name = "product_code", nullable = false, unique = true, length = 100)
    private String productCode;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(name = "brand", length = 100)
    private String brand;

    @Column(name = "category_id")
    private UUID categoryId;

    @Enumerated(EnumType.STRING)
    @Column(name = "product_type", nullable = false, length = 50)
    private ProductType productType = ProductType.SIMPLE;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private ProductCommercialStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 50)
    private ProductCommercialSource source;

    @Column(name = "external_product_id", length = 100)
    private String externalProductId;

    @Column(name = "is_sellable", nullable = false)
    private Boolean sellable = true;

    @PrePersist
    public void prePersist() {
        super.onCreate();

        if (this.name == null || this.name.isBlank()) {
            this.name = this.productCode;
        }

        if (this.status == null) {
            this.status = ProductCommercialStatus.ACTIVE;
        }

        if (this.source == null) {
            this.source = ProductCommercialSource.MANUAL;
        }
    }

    @PreUpdate
    public void preUpdate() {
        super.onUpdate();
    }

    public void softDelete() {
        this.status.ensureCanTransitionTo(ProductCommercialStatus.DELETED, "product " + getId());
        markDeleted();
        this.status = ProductCommercialStatus.DELETED;
    }

    public void activate() {
        this.status.ensureCanTransitionTo(ProductCommercialStatus.ACTIVE, "product " + getId());
        this.status = ProductCommercialStatus.ACTIVE;
    }

    public void deactivate() {
        this.status.ensureCanTransitionTo(ProductCommercialStatus.INACTIVE, "product " + getId());
        this.status = ProductCommercialStatus.INACTIVE;
    }

}
