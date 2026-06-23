package com.duc.commerce_core_service.common.pagination;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
public class PaginationHelper {

    private final PaginationProperties properties;

    public PaginationHelper(PaginationProperties properties) {
        this.properties = properties;
    }

    public Pageable pageable(Integer page, Integer pageSize, Sort sort) {
        int safePage = page == null || page < 1 ? 0 : page - 1;
        int safeSize = pageSize == null || pageSize < 1
                ? properties.defaultPageSize()
                : Math.min(pageSize, properties.maxPageSize());

        return PageRequest.of(safePage, safeSize, sort);
    }
}
