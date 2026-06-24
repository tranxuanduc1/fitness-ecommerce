package com.duc.commerce_core_service.product.service;

import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.common.pagination.PaginationProperties;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.enums.CurrencyCode;
import com.duc.commerce_core_service.product.enums.SkuStatus;
import com.duc.commerce_core_service.product.mapper.SkuMapper;
import com.duc.commerce_core_service.product.repository.ProductCommercialRepository;
import com.duc.commerce_core_service.product.repository.SkuRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class SkuServiceTest {

    @Mock
    private SkuRepository repository;

    @Mock
    private ProductCommercialRepository productRepository;

    @Mock
    private SkuMapper mapper;

    private SkuService service;

    @BeforeEach
    void setUp() {
        service = new SkuService(
                repository,
                productRepository,
                mapper,
                new PaginationHelper(new PaginationProperties(20, 100))
        );
    }

    @Test
    void getCurrentSalePriceReturnsSalePriceWhenEffective() {
        Sku sku = sku(BigDecimal.valueOf(100));
        sku.setSalePrice(BigDecimal.valueOf(90));
        sku.setEffectiveFrom(OffsetDateTime.now().minusHours(1));
        sku.setEffectiveTo(OffsetDateTime.now().plusHours(1));

        assertThat(service.getCurrentSalePrice(sku)).isEqualByComparingTo(BigDecimal.valueOf(90));
        assertThat(service.getCurrentSellPrice(sku)).isEqualByComparingTo(BigDecimal.valueOf(90));
    }

    @Test
    void getCurrentSalePriceReturnsNullWhenSaleExpiredAndSellPriceFallsBackToBasePrice() {
        Sku sku = sku(BigDecimal.valueOf(100));
        sku.setSalePrice(BigDecimal.valueOf(90));
        sku.setEffectiveFrom(OffsetDateTime.now().minusDays(2));
        sku.setEffectiveTo(OffsetDateTime.now().minusDays(1));

        assertThat(service.getCurrentSalePrice(sku)).isNull();
        assertThat(service.getCurrentSellPrice(sku)).isEqualByComparingTo(BigDecimal.valueOf(100));
    }

    @Test
    void getCurrentSellPriceBySkuThrowsWhenBasePriceIsMissing() {
        Sku sku = sku(null);
        when(repository.findByIdAndDeletedAtIsNull(sku.getId())).thenReturn(Optional.of(sku));

        assertThatThrownBy(() -> service.getCurrentSellPrice(sku.getId()))
                .isInstanceOfSatisfying(ResourceNotFoundException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.PRICE_NOT_FOUND));
    }

    @Test
    void updateStatusRejectsTransitionFromDeleted() {
        Sku sku = sku(BigDecimal.valueOf(100));
        sku.setStatus(SkuStatus.DELETED);
        when(repository.findByIdAndDeletedAtIsNull(sku.getId())).thenReturn(Optional.of(sku));

        assertThatThrownBy(() -> service.updateStatus(sku.getId(), SkuStatus.ACTIVE))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));

        verify(repository, never()).save(sku);
    }

    @Test
    void deleteRejectsAlreadyDeletedStatus() {
        Sku sku = sku(BigDecimal.valueOf(100));
        sku.setStatus(SkuStatus.DELETED);
        when(repository.findByIdAndDeletedAtIsNull(sku.getId())).thenReturn(Optional.of(sku));

        assertThatThrownBy(() -> service.delete(sku.getId()))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));

        verify(repository, never()).save(sku);
    }

    private Sku sku(BigDecimal basePrice) {
        ProductCommercial product = new ProductCommercial();
        product.setId(UUID.randomUUID());

        Sku sku = new Sku();
        sku.setId(UUID.randomUUID());
        sku.setProduct(product);
        sku.setSkuCode("SKU-1");
        sku.setName("SKU 1");
        sku.setStatus(SkuStatus.ACTIVE);
        sku.setSellable(true);
        sku.setCurrency(CurrencyCode.VND);
        sku.setBasePrice(basePrice);
        return sku;
    }
}
