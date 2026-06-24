package com.duc.commerce_core_service.product;

import com.duc.commerce_core_service.product.repository.ProductCommercialRepository;
import com.duc.commerce_core_service.support.PostgresContainerTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ProductCommercialApiIT extends PostgresContainerTest {

    private static final String BASE_URL = "/api/v1/admin/commerce/products-commercial";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductCommercialRepository repository;

    @BeforeEach
    void cleanDatabase() {
        repository.deleteAll();
    }

    @Test
    void productCommercialApiFlow() throws Exception {
        UUID categoryId = UUID.randomUUID();
        String createBody = objectMapper.writeValueAsString(Map.of(
                "productCode", "KS-GM-G99",
                "brand", "Kingsport",
                "categoryId", categoryId
        ));

        String createResponse = mockMvc.perform(post(BASE_URL)
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.productCode").value("KS-GM-G99"))
                .andExpect(jsonPath("$.data.brand").value("Kingsport"))
                .andExpect(jsonPath("$.data.categoryId").value(categoryId.toString()))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.source").value("MANUAL"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode data = objectMapper.readTree(createResponse).path("data");
        UUID id = UUID.fromString(data.path("id").asText());

        mockMvc.perform(post(BASE_URL)
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("PRODUCT_CODE_ALREADY_EXISTS"));

        mockMvc.perform(get(BASE_URL + "/{id}", id).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productCode").value("KS-GM-G99"));

        mockMvc.perform(get(BASE_URL + "/code/{productCode}", "KS-GM-G99").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id.toString()));

        mockMvc.perform(get(BASE_URL)
                        .with(admin())
                        .param("keyword", "ks-gm")
                        .param("page", "1")
                        .param("page_size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].id").value(id.toString()))
                .andExpect(jsonPath("$.data.totalItems").value(1));

        UUID updatedCategoryId = UUID.randomUUID();
        String updateBody = objectMapper.writeValueAsString(Map.of(
                "brand", "New Brand",
                "categoryId", updatedCategoryId
        ));

        mockMvc.perform(patch(BASE_URL + "/{id}", id)
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productCode").value("KS-GM-G99"))
                .andExpect(jsonPath("$.data.brand").value("New Brand"))
                .andExpect(jsonPath("$.data.categoryId").value(updatedCategoryId.toString()));

        mockMvc.perform(patch(BASE_URL + "/{id}/deactivate", id).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));

        mockMvc.perform(patch(BASE_URL + "/{id}/activate", id).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        mockMvc.perform(delete(BASE_URL + "/{id}", id).with(admin()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(BASE_URL + "/{id}", id).with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(get(BASE_URL).with(admin()).param("keyword", "KS-GM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(0));
    }

    @Test
    void createReturnsValidationErrorForInvalidRequest() throws Exception {
        String requestBody = objectMapper.writeValueAsString(Map.of(
                "productCode", "",
                "brand", "Kingsport"
        ));

        mockMvc.perform(post(BASE_URL)
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.error.details[0].field").value("productCode"));
    }

    private org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor admin() {
        return user("admin@example.com").authorities(
                () -> "PRODUCT_COMMERCIAL_CREATE",
                () -> "PRODUCT_COMMERCIAL_READ",
                () -> "PRODUCT_COMMERCIAL_UPDATE",
                () -> "PRODUCT_COMMERCIAL_DELETE"
        );
    }
}
