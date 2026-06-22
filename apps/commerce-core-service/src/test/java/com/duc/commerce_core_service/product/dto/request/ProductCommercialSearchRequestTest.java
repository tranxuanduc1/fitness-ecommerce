package com.duc.commerce_core_service.product.dto.request;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProductCommercialSearchRequestTest {

    @Test
    void getPageOrDefaultReturnsOneWhenPageIsNullOrLessThanOne() {
        assertThat(new ProductCommercialSearchRequest(null, null, null, null, null, 20)
                .getPageOrDefault()).isEqualTo(1);
        assertThat(new ProductCommercialSearchRequest(null, null, null, null, 0, 20)
                .getPageOrDefault()).isEqualTo(1);
    }

    @Test
    void getPageOrDefaultReturnsProvidedValidPage() {
        assertThat(new ProductCommercialSearchRequest(null, null, null, null, 3, 20)
                .getPageOrDefault()).isEqualTo(3);
    }

    @Test
    void getPageSizeOrDefaultReturnsTwentyWhenPageSizeIsNullOrLessThanOne() {
        assertThat(new ProductCommercialSearchRequest(null, null, null, null, 1, null)
                .getPageSizeOrDefault()).isEqualTo(20);
        assertThat(new ProductCommercialSearchRequest(null, null, null, null, 1, 0)
                .getPageSizeOrDefault()).isEqualTo(20);
    }

    @Test
    void getPageSizeOrDefaultCapsAtOneHundred() {
        assertThat(new ProductCommercialSearchRequest(null, null, null, null, 1, 101)
                .getPageSizeOrDefault()).isEqualTo(100);
    }
}
