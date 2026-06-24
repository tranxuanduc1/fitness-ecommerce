package com.duc.commerce_core_service.product.service;

import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.common.pagination.PaginationProperties;
import com.duc.commerce_core_service.product.entity.Price;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.enums.CurrencyCode;
import com.duc.commerce_core_service.product.enums.PriceSource;
import com.duc.commerce_core_service.product.enums.SkuStatus;
import com.duc.commerce_core_service.product.mapper.SkuMapper;
import com.duc.commerce_core_service.product.repository.PriceRepository;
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
    private PriceRepository priceRepository;

    @Mock
    private SkuMapper mapper;

    private SkuService service;

    @BeforeEach
    void setUp() {
        service = new SkuService(
                repository,
                productRepository,
                priceRepository,
                mapper,
                new PaginationHelper(new PaginationProperties(20, 100))
        );
    }

    @Test
    void getCurrentSalePriceReturnsSalePriceWhenEffective() {
        Sku sku = sku();
        Price price = price(sku, BigDecimal.valueOf(100), BigDecimal.valueOf(90), OffsetDateTime.now().minusHours(1), OffsetDateTime.now().plusHours(1));
        when(priceRepository.findTopBySkuIdOrderByEffectiveFromDescUpdatedAtDescCreatedAtDesc(sku.getId())).thenReturn(Optional.of(price));

        assertThat(service.getCurrentSalePrice(sku)).isEqualByComparingTo(BigDecimal.valueOf(90));
        assertThat(service.getCurrentSellPrice(sku)).isEqualByComparingTo(BigDecimal.valueOf(90));
    }

    @Test
    void getCurrentSalePriceReturnsNullWhenSaleExpiredAndSellPriceFallsBackToBasePrice() {
        Sku sku = sku();
        Price price = price(sku, BigDecimal.valueOf(100), BigDecimal.valueOf(90), OffsetDateTime.now().minusDays(2), OffsetDateTime.now().minusDays(1));
        when(priceRepository.findTopBySkuIdOrderByEffectiveFromDescUpdatedAtDescCreatedAtDesc(sku.getId())).thenReturn(Optional.of(price));

        assertThat(service.getCurrentSalePrice(sku)).isNull();
        assertThat(service.getCurrentSellPrice(sku)).isEqualByComparingTo(BigDecimal.valueOf(100));
    }

    @Test
    void getCurrentSellPriceBySkuThrowsWhenBasePriceIsMissing() {
        Sku sku = sku();
        when(repository.findByIdAndDeletedAtIsNull(sku.getId())).thenReturn(Optional.of(sku));
        when(priceRepository.findTopBySkuIdOrderByEffectiveFromDescUpdatedAtDescCreatedAtDesc(sku.getId()))
                .thenReturn(Optional.of(price(sku, null, null, OffsetDateTime.now(), null)));

        assertThatThrownBy(() -> service.getCurrentSellPrice(sku.getId()))
                .isInstanceOfSatisfying(ResourceNotFoundException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.PRICE_NOT_FOUND));
    }

    @Test
    void updateStatusRejectsTransitionFromDeleted() {
        Sku sku = sku();
        sku.setStatus(SkuStatus.DELETED);
        when(repository.findByIdAndDeletedAtIsNull(sku.getId())).thenReturn(Optional.of(sku));

        assertThatThrownBy(() -> service.updateStatus(sku.getId(), SkuStatus.ACTIVE))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));

        verify(repository, never()).save(sku);
    }

    @Test
    void deleteRejectsAlreadyDeletedStatus() {
        Sku sku = sku();
        sku.setStatus(SkuStatus.DELETED);
        when(repository.findByIdAndDeletedAtIsNull(sku.getId())).thenReturn(Optional.of(sku));

        assertThatThrownBy(() -> service.delete(sku.getId()))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));

        verify(repository, never()).save(sku);
    }

    private Sku sku() {
        ProductCommercial product = new ProductCommercial();
        product.setId(UUID.randomUUID());

        Sku sku = new Sku();
        sku.setId(UUID.randomUUID());
        sku.setProduct(product);
        sku.setSkuCode("SKU-1");
        sku.setName("SKU 1");
        sku.setStatus(SkuStatus.ACTIVE);
        sku.setSellable(true);
        return sku;
    }

    private Price price(Sku sku, BigDecimal basePrice, BigDecimal salePrice, OffsetDateTime effectiveFrom, OffsetDateTime effectiveTo) {
        Price price = new Price();
        price.setSku(sku);
        price.setCurrency(CurrencyCode.VND);
        price.setBasePrice(basePrice);
        price.setSalePrice(salePrice);
        price.setEffectiveFrom(effectiveFrom);
        price.setEffectiveTo(effectiveTo);
        price.setSource(PriceSource.MANUAL);
        price.setSyncedAt(OffsetDateTime.now());
        return price;
    }
}
