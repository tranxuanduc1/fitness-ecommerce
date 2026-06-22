package com.duc.commerce_core_service.customer.dto.request;

import com.duc.commerce_core_service.customer.enums.CustomerStatus;

public record CustomerSearchRequest(
        String keyword,
        CustomerStatus status,
        Integer page,
        Integer pageSize
) {
}
