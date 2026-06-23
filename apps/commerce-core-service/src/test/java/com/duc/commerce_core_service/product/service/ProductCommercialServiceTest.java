package com.duc.commerce_core_service.product.service;

import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.common.pagination.PaginationProperties;
import com.duc.commerce_core_service.product.dto.request.CreateProductCommercialRequest;
import com.duc.commerce_core_service.product.dto.request.ProductCommercialSearchRequest;
import com.duc.commerce_core_service.product.dto.request.UpdateProductCommercialRequest;
import com.duc.commerce_core_service.product.dto.response.PriceSummaryResponse;
import com.duc.commerce_core_service.product.dto.response.ProductCommercialResponse;
import com.duc.commerce_core_service.product.dto.response.ProductListResponse;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.enums.CurrencyCode;
import com.duc.commerce_core_service.product.enums.PriceSource;
import com.duc.commerce_core_service.product.enums.ProductCommercialSource;
import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;
import com.duc.commerce_core_service.product.mapper.ProductCommercialMapper;
import com.duc.commerce_core_service.product.mapper.SkuMapper;
import com.duc.commerce_core_service.product.repository.ProductCommercialRepository;
import com.duc.commerce_core_service.product.repository.SkuRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductCommercialServiceTest {

    @Mock
    private ProductCommercialRepository repository;

    @Mock
    private SkuRepository skuRepository;

    @Mock
    private ProductCommercialMapper mapper;

    @Mock
    private SkuMapper skuMapper;

    @Mock
    private SkuService skuService;

    private ProductCommercialService service;

    @BeforeEach
    void setUp() {
        service = new ProductCommercialService(
                repository,
                skuRepository,
                mapper,
                skuMapper,
                new PaginationHelper(new PaginationProperties(20, 100)),
                skuService
        );
    }

    @Test
    void createSavesProductWhenProductCodeDoesNotExist() {
        CreateProductCommercialRequest request = new CreateProductCommercialRequest(
                "KS-GM-G99",
                "Kingsport",
                UUID.randomUUID()
        );
        ProductCommercial product = product(request.productCode());
        ProductCommercial saved = product(request.productCode());
        ProductCommercialResponse response = response(saved);

        when(repository.existsByProductCodeAndDeletedAtIsNull(request.productCode())).thenReturn(false);
        when(mapper.toEntity(request)).thenReturn(product);
        when(repository.save(product)).thenReturn(saved);
        when(mapper.toResponse(saved)).thenReturn(response);

        ProductCommercialResponse result = service.create(request);

        assertThat(result).isEqualTo(response);
        verify(repository).save(product);
    }

    @Test
    void createThrowsBusinessExceptionWhenProductCodeExists() {
        CreateProductCommercialRequest request = new CreateProductCommercialRequest(
                "KS-GM-G99",
                "Kingsport",
                UUID.randomUUID()
        );
        when(repository.existsByProductCodeAndDeletedAtIsNull(request.productCode())).thenReturn(true);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.PRODUCT_CODE_ALREADY_EXISTS));

        verify(repository, never()).save(any());
    }

    @Test
    void getByIdReturnsMappedResponseForActiveProduct() {
        ProductCommercial product = product("KS-GM-G99");
        ProductCommercialResponse response = response(product);
        when(repository.findByIdAndDeletedAtIsNull(product.getId())).thenReturn(Optional.of(product));
        when(mapper.toResponse(product)).thenReturn(response);

        ProductCommercialResponse result = service.getById(product.getId());

        assertThat(result).isEqualTo(response);
    }

    @Test
    void getByIdThrowsWhenProductIsMissing() {
        UUID id = UUID.randomUUID();
        when(repository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(id))
                .isInstanceOfSatisfying(ResourceNotFoundException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.PRODUCT_NOT_FOUND));
    }

    @Test
    void getByProductCodeReturnsMappedResponse() {
        ProductCommercial product = product("KS-GM-G99");
        ProductCommercialResponse response = response(product);
        when(repository.findByProductCodeAndDeletedAtIsNull(product.getProductCode()))
                .thenReturn(Optional.of(product));
        when(mapper.toResponse(product)).thenReturn(response);

        ProductCommercialResponse result = service.getByProductCode(product.getProductCode());

        assertThat(result).isEqualTo(response);
    }

    @Test
    void searchPassesAllFiltersToRepositorySearch() {
        UUID categoryId = UUID.randomUUID();
        ProductCommercialSearchRequest request = new ProductCommercialSearchRequest(
                "  KS  ",
                "  Kingsport  ",
                categoryId,
                ProductCommercialStatus.ACTIVE,
                2,
                10
        );
        ProductCommercial product = product("KS-GM-G99");
        when(repository.search(any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(product)));
        when(skuService.findPricedActiveSellableByProductId(product.getId())).thenReturn(List.of());
        when(mapper.toListResponse(product, null)).thenReturn(listResponse(product, null));

        ProductListResponse result = service.search(request).getContent().get(0);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).search(
                eq("KS"),
                eq("Kingsport"),
                eq(categoryId),
                eq(ProductCommercialStatus.ACTIVE),
                pageableCaptor.capture()
        );
        assertThat(pageableCaptor.getValue().getPageNumber()).isEqualTo(1);
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(10);
        assertThat(pageableCaptor.getValue().getSort().getOrderFor("createdAt").getDirection().isDescending())
                .isTrue();
        assertThat(result.currentPrice()).isNull();
    }

    @Test
    void searchPassesNullFiltersToRepositorySearch() {
        ProductCommercialSearchRequest request = new ProductCommercialSearchRequest(
                null,
                null,
                null,
                null,
                null,
                null
        );
        when(repository.search(any(), any(), any(), any(), any())).thenReturn(new PageImpl<>(List.of()));

        service.search(request);

        verify(repository).search(eq(null), eq(null), eq(null), eq(null), any());
    }

    @Test
    void searchUsesLowestActiveSellableSkuCurrentPriceAsProductCurrentPrice() {
        ProductCommercial product = product("KS-GM-G99");
        Sku highSku = sku(product, "SKU-HIGH", BigDecimal.valueOf(120));
        Sku lowSku = sku(product, "SKU-LOW", BigDecimal.valueOf(100));
        PriceSummaryResponse lowPriceSummary = new PriceSummaryResponse(
                CurrencyCode.VND,
                lowSku.getBasePrice(),
                null,
                BigDecimal.valueOf(90),
                lowSku.getEffectiveFrom(),
                lowSku.getEffectiveTo(),
                PriceSource.MANUAL
        );

        when(repository.search(any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(product)));
        when(skuService.findPricedActiveSellableByProductId(product.getId())).thenReturn(List.of(highSku, lowSku));
        when(skuService.getCurrentSellPrice(highSku)).thenReturn(BigDecimal.valueOf(120));
        when(skuService.getCurrentSellPrice(lowSku)).thenReturn(BigDecimal.valueOf(90));
        when(skuService.getCurrentSalePrice(lowSku)).thenReturn(null);
        when(skuMapper.toPriceSummaryResponse(lowSku, null, BigDecimal.valueOf(90))).thenReturn(lowPriceSummary);
        when(mapper.toListResponse(product, lowPriceSummary)).thenReturn(listResponse(product, lowPriceSummary));

        ProductListResponse result = service.search(new ProductCommercialSearchRequest(null, null, null, null, 1, 10))
                .getContent()
                .get(0);

        assertThat(result.currentPrice()).isEqualTo(lowPriceSummary);
    }

    @Test
    void updateChangesOnlyMutableFields() {
        ProductCommercial product = product("KS-GM-G99");
        UUID newCategoryId = UUID.randomUUID();
        UpdateProductCommercialRequest request = new UpdateProductCommercialRequest(
                "New Brand",
                newCategoryId
        );
        when(repository.findByIdAndDeletedAtIsNull(product.getId())).thenReturn(Optional.of(product));
        when(repository.save(product)).thenReturn(product);
        when(mapper.toResponse(product)).thenReturn(response(product));

        service.update(product.getId(), request);

        assertThat(product.getProductCode()).isEqualTo("KS-GM-G99");
        assertThat(product.getBrand()).isEqualTo("New Brand");
        assertThat(product.getCategoryId()).isEqualTo(newCategoryId);
    }

    @Test
    void activateDeactivateAndDeletePersistStatusChanges() {
        ProductCommercial activeProduct = product("KS-GM-G99");
        when(repository.findByIdAndDeletedAtIsNull(activeProduct.getId())).thenReturn(Optional.of(activeProduct));
        when(repository.save(activeProduct)).thenReturn(activeProduct);
        when(mapper.toResponse(activeProduct)).thenReturn(response(activeProduct));

        service.deactivate(activeProduct.getId());
        assertThat(activeProduct.getStatus()).isEqualTo(ProductCommercialStatus.INACTIVE);

        service.activate(activeProduct.getId());
        assertThat(activeProduct.getStatus()).isEqualTo(ProductCommercialStatus.ACTIVE);

        service.delete(activeProduct.getId());
        assertThat(activeProduct.getStatus()).isEqualTo(ProductCommercialStatus.DELETED);
        assertThat(activeProduct.getDeletedAt()).isNotNull();
    }

    private ProductCommercial product(String productCode) {
        ProductCommercial product = new ProductCommercial();
        product.setId(UUID.randomUUID());
        product.setProductCode(productCode);
        product.setBrand("Kingsport");
        product.setCategoryId(UUID.randomUUID());
        product.setStatus(ProductCommercialStatus.ACTIVE);
        product.setSource(ProductCommercialSource.MANUAL);
        product.setCreatedAt(OffsetDateTime.now());
        product.setUpdatedAt(OffsetDateTime.now());
        return product;
    }

    private ProductCommercialResponse response(ProductCommercial product) {
        return new ProductCommercialResponse(
                product.getId(),
                product.getProductCode(),
                product.getBrand(),
                product.getCategoryId(),
                product.getStatus(),
                product.getSource(),
                product.getExternalProductId(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }

    private ProductListResponse listResponse(ProductCommercial product, PriceSummaryResponse currentPrice) {
        return new ProductListResponse(
                product.getId(),
                product.getProductCode(),
                product.getBrand(),
                product.getCategoryId(),
                product.getStatus(),
                product.getSource(),
                product.getExternalProductId(),
                currentPrice,
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }

    private Sku sku(ProductCommercial product, String skuCode, BigDecimal basePrice) {
        Sku sku = new Sku();
        sku.setId(UUID.randomUUID());
        sku.setProduct(product);
        sku.setSkuCode(skuCode);
        sku.setName(skuCode);
        sku.setCurrency(CurrencyCode.VND);
        sku.setBasePrice(basePrice);
        sku.setPriceSource(PriceSource.MANUAL);
        sku.setEffectiveFrom(OffsetDateTime.now().minusDays(1));
        sku.setCreatedAt(OffsetDateTime.now());
        sku.setUpdatedAt(OffsetDateTime.now());
        return sku;
    }
}
