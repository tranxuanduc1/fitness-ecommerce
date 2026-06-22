package com.duc.commerce_core_service.product.service;

import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.product.dto.request.CreateProductCommercialRequest;
import com.duc.commerce_core_service.product.dto.request.ProductCommercialSearchRequest;
import com.duc.commerce_core_service.product.dto.request.UpdateProductCommercialRequest;
import com.duc.commerce_core_service.product.dto.response.ProductCommercialResponse;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.enums.ProductCommercialSource;
import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;
import com.duc.commerce_core_service.product.mapper.ProductCommercialMapper;
import com.duc.commerce_core_service.product.repository.ProductCommercialRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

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
    private ProductCommercialMapper mapper;

    @InjectMocks
    private ProductCommercialService service;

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
    void searchUsesStatusBeforeOtherFilters() {
        ProductCommercialSearchRequest request = new ProductCommercialSearchRequest(
                "KS",
                "Kingsport",
                UUID.randomUUID(),
                ProductCommercialStatus.ACTIVE,
                2,
                10
        );
        ProductCommercial product = product("KS-GM-G99");
        when(repository.findByStatusAndDeletedAtIsNull(any(), any()))
                .thenReturn(new PageImpl<>(List.of(product)));
        when(mapper.toResponse(product)).thenReturn(response(product));

        service.search(request);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findByStatusAndDeletedAtIsNull(eq(ProductCommercialStatus.ACTIVE), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageNumber()).isEqualTo(1);
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(10);
        assertThat(pageableCaptor.getValue().getSort().getOrderFor("createdAt").getDirection().isDescending())
                .isTrue();
        verify(repository, never()).findByBrandContainingIgnoreCaseAndDeletedAtIsNull(any(), any());
        verify(repository, never()).findByProductCodeContainingIgnoreCaseAndDeletedAtIsNull(any(), any());
    }

    @Test
    void searchUsesBrandWhenStatusIsNotProvided() {
        ProductCommercialSearchRequest request = new ProductCommercialSearchRequest(
                "KS",
                "Kingsport",
                null,
                null,
                1,
                20
        );
        when(repository.findByBrandContainingIgnoreCaseAndDeletedAtIsNull(any(), any()))
                .thenReturn(new PageImpl<>(List.of()));

        service.search(request);

        verify(repository).findByBrandContainingIgnoreCaseAndDeletedAtIsNull(
                eq("Kingsport"),
                any()
        );
    }

    @Test
    void searchUsesKeywordWhenStatusAndBrandAreBlank() {
        ProductCommercialSearchRequest request = new ProductCommercialSearchRequest(
                "KS-GM",
                " ",
                null,
                null,
                1,
                20
        );
        when(repository.findByProductCodeContainingIgnoreCaseAndDeletedAtIsNull(any(), any()))
                .thenReturn(new PageImpl<>(List.of()));

        service.search(request);

        verify(repository).findByProductCodeContainingIgnoreCaseAndDeletedAtIsNull(
                eq("KS-GM"),
                any()
        );
    }

    @Test
    void searchUsesAllActiveProductsWhenNoFilterIsProvided() {
        ProductCommercialSearchRequest request = new ProductCommercialSearchRequest(
                null,
                null,
                null,
                null,
                null,
                null
        );
        when(repository.findByDeletedAtIsNull(any())).thenReturn(new PageImpl<>(List.of()));

        service.search(request);

        verify(repository).findByDeletedAtIsNull(any());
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
}
