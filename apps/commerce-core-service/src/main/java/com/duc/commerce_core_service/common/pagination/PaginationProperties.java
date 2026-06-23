package com.duc.commerce_core_service.common.pagination;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.pagination")
public record PaginationProperties(
        @Min(1) int defaultPageSize,
        @Min(1) int maxPageSize
) {

    public PaginationProperties {
        if (maxPageSize < defaultPageSize) {
            throw new IllegalArgumentException("maxPageSize must be greater than or equal to defaultPageSize");
        }
    }
}
