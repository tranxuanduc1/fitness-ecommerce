package com.duc.commerce_core_service.product.controller;

import com.duc.commerce_core_service.product.controller.admin.AdminProductCommercialController;
import com.duc.commerce_core_service.product.dto.request.CreateProductCommercialRequest;
import com.duc.commerce_core_service.product.dto.request.ProductCommercialSearchRequest;
import com.duc.commerce_core_service.product.dto.request.UpdateProductCommercialRequest;
import com.duc.commerce_core_service.product.dto.response.ProductCommercialResponse;
import com.duc.commerce_core_service.product.dto.response.ProductDetailResponse;
import com.duc.commerce_core_service.product.dto.response.ProductListResponse;
import com.duc.commerce_core_service.product.enums.ProductCommercialSource;
import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;
import com.duc.commerce_core_service.product.service.ProductCommercialService;
import com.duc.commerce_core_service.auth.service.JwtService;
import com.duc.commerce_core_service.auth.security.RestAccessDeniedHandler;
import com.duc.commerce_core_service.auth.security.RestAuthenticationEntryPoint;
import com.duc.commerce_core_service.auth.security.SecurityConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminProductCommercialController.class)
@Import(SecurityConfig.class)
class ProductCommercialControllerTest {

    private static final String BASE_URL = "/api/v1/admin/commerce/products-commercial";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductCommercialService service;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private RestAuthenticationEntryPoint restAuthenticationEntryPoint;

    @MockBean
    private RestAccessDeniedHandler restAccessDeniedHandler;

    @Test
    void createReturnsCreatedProduct() throws Exception {
        CreateProductCommercialRequest request = new CreateProductCommercialRequest(
                "KS-GM-G99",
                "Kingsport",
                UUID.randomUUID()
        );
        ProductCommercialResponse response = response("KS-GM-G99", ProductCommercialStatus.ACTIVE);
        when(service.create(request)).thenReturn(response);

        mockMvc.perform(post(BASE_URL)
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.productCode").value("KS-GM-G99"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }

    @Test
    void createReturnsValidationErrorWhenProductCodeIsBlank() throws Exception {
        CreateProductCommercialRequest request = new CreateProductCommercialRequest(
                "",
                "Kingsport",
                UUID.randomUUID()
        );

        mockMvc.perform(post(BASE_URL)
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.error.details[0].field").value("productCode"));
    }

    @Test
    void searchBindsQueryParametersAndReturnsPageResponse() throws Exception {
        ProductListResponse response = listResponse("KS-GM-G99", ProductCommercialStatus.ACTIVE);
        when(service.search(any())).thenReturn(new PageImpl<>(
                List.of(response),
                PageRequest.of(1, 10),
                21
        ));

        UUID categoryId = UUID.randomUUID();
        mockMvc.perform(get(BASE_URL)
                        .with(admin())
                        .param("keyword", "KS")
                        .param("brand", "Kingsport")
                        .param("categoryId", categoryId.toString())
                        .param("status", "ACTIVE")
                        .param("page", "2")
                        .param("page_size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items[0].productCode").value("KS-GM-G99"))
                .andExpect(jsonPath("$.data.page").value(2))
                .andExpect(jsonPath("$.data.pageSize").value(10))
                .andExpect(jsonPath("$.data.totalItems").value(21))
                .andExpect(jsonPath("$.data.totalPages").value(3));

        ArgumentCaptor<ProductCommercialSearchRequest> captor =
                ArgumentCaptor.forClass(ProductCommercialSearchRequest.class);
        verify(service).search(captor.capture());
        assertThat(captor.getValue().keyword()).isEqualTo("KS");
        assertThat(captor.getValue().brand()).isEqualTo("Kingsport");
        assertThat(captor.getValue().categoryId()).isEqualTo(categoryId);
        assertThat(captor.getValue().status()).isEqualTo(ProductCommercialStatus.ACTIVE);
        assertThat(captor.getValue().page()).isEqualTo(2);
        assertThat(captor.getValue().pageSize()).isEqualTo(10);
    }

    @Test
    void searchReturnsValidationErrorForInvalidPageSize() throws Exception {
        mockMvc.perform(get(BASE_URL)
                        .with(admin())
                        .param("page", "0")
                        .param("page_size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void getByIdReturnsProduct() throws Exception {
        ProductDetailResponse response = detailResponse("KS-GM-G99", ProductCommercialStatus.ACTIVE);
        when(service.getDetailById(response.id())).thenReturn(response);

        mockMvc.perform(get(BASE_URL + "/{id}", response.id()).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(response.id().toString()))
                .andExpect(jsonPath("$.data.productCode").value("KS-GM-G99"))
                .andExpect(jsonPath("$.data.skus").isArray());
    }

    @Test
    void getByProductCodeReturnsProduct() throws Exception {
        ProductCommercialResponse response = response("KS-GM-G99", ProductCommercialStatus.ACTIVE);
        when(service.getByProductCode("KS-GM-G99")).thenReturn(response);

        mockMvc.perform(get(BASE_URL + "/code/{productCode}", "KS-GM-G99").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productCode").value("KS-GM-G99"));
    }

    @Test
    void updateReturnsUpdatedProduct() throws Exception {
        UUID id = UUID.randomUUID();
        UpdateProductCommercialRequest request = new UpdateProductCommercialRequest(
                "New Brand",
                UUID.randomUUID()
        );
        ProductCommercialResponse response = response("KS-GM-G99", ProductCommercialStatus.ACTIVE);
        when(service.update(id, request)).thenReturn(response);

        mockMvc.perform(patch(BASE_URL + "/{id}", id)
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productCode").value("KS-GM-G99"));
    }

    @Test
    void activateAndDeactivateReturnUpdatedStatus() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.activate(id)).thenReturn(response("KS-GM-G99", ProductCommercialStatus.ACTIVE));
        when(service.deactivate(id)).thenReturn(response("KS-GM-G99", ProductCommercialStatus.INACTIVE));

        mockMvc.perform(patch(BASE_URL + "/{id}/activate", id).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        mockMvc.perform(patch(BASE_URL + "/{id}/deactivate", id).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete(BASE_URL + "/{id}", id).with(admin()))
                .andExpect(status().isNoContent());

        verify(service).delete(id);
    }

    private ProductCommercialResponse response(String productCode, ProductCommercialStatus status) {
        return new ProductCommercialResponse(
                UUID.randomUUID(),
                productCode,
                "Kingsport",
                UUID.randomUUID(),
                status,
                ProductCommercialSource.MANUAL,
                null,
                OffsetDateTime.now(),
                OffsetDateTime.now()
        );
    }

    private org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor admin() {
        return user("admin@example.com").authorities(
                () -> "PRODUCT_COMMERCIAL_CREATE",
                () -> "PRODUCT_COMMERCIAL_READ",
                () -> "PRODUCT_COMMERCIAL_UPDATE",
                () -> "PRODUCT_COMMERCIAL_DELETE"
        );
    }

    private ProductListResponse listResponse(String productCode, ProductCommercialStatus status) {
        return new ProductListResponse(
                UUID.randomUUID(),
                productCode,
                "Kingsport",
                UUID.randomUUID(),
                status,
                ProductCommercialSource.MANUAL,
                null,
                null,
                OffsetDateTime.now(),
                OffsetDateTime.now()
        );
    }

    private ProductDetailResponse detailResponse(String productCode, ProductCommercialStatus status) {
        return new ProductDetailResponse(
                UUID.randomUUID(),
                productCode,
                "Kingsport",
                UUID.randomUUID(),
                status,
                ProductCommercialSource.MANUAL,
                null,
                null,
                List.of(),
                OffsetDateTime.now(),
                OffsetDateTime.now()
        );
    }
}
