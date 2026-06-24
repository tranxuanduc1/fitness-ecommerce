package com.duc.commerce_core_service.product.entity;

import com.duc.commerce_core_service.product.enums.ProductCommercialSource;
import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductCommercialTest {

    @Test
    void prePersistSetsDefaultsAndTimestamps() {
        ProductCommercial product = new ProductCommercial();
        product.setProductCode("KS-GM-G99");

        product.prePersist();

        assertThat(product.getId()).isNotNull();
        assertThat(product.getStatus()).isEqualTo(ProductCommercialStatus.ACTIVE);
        assertThat(product.getSource()).isEqualTo(ProductCommercialSource.MANUAL);
        assertThat(product.getCreatedAt()).isNotNull();
        assertThat(product.getUpdatedAt()).isNotNull();
    }

    @Test
    void preUpdateRefreshesUpdatedAt() {
        ProductCommercial product = new ProductCommercial();
        OffsetDateTime previousUpdatedAt = OffsetDateTime.now().minusDays(1);
        product.setUpdatedAt(previousUpdatedAt);

        product.preUpdate();

        assertThat(product.getUpdatedAt()).isAfter(previousUpdatedAt);
    }

    @Test
    void softDeleteMarksProductDeleted() {
        ProductCommercial product = new ProductCommercial();
        product.setStatus(ProductCommercialStatus.ACTIVE);

        product.softDelete();

        assertThat(product.getDeletedAt()).isNotNull();
        assertThat(product.getStatus()).isEqualTo(ProductCommercialStatus.DELETED);
        assertThat(product.isDeleted()).isTrue();
    }

    @Test
    void activateAndDeactivateChangeStatus() {
        ProductCommercial product = new ProductCommercial();
        product.setStatus(ProductCommercialStatus.ACTIVE);

        product.deactivate();
        assertThat(product.getStatus()).isEqualTo(ProductCommercialStatus.INACTIVE);

        product.activate();
        assertThat(product.getStatus()).isEqualTo(ProductCommercialStatus.ACTIVE);
    }

    @Test
    void activateRejectsDeletedProduct() {
        ProductCommercial product = new ProductCommercial();
        product.setId(java.util.UUID.randomUUID());
        product.setStatus(ProductCommercialStatus.ACTIVE);
        product.softDelete();

        assertThatThrownBy(product::activate)
                .hasMessageContaining("Invalid status transition");
    }
}
