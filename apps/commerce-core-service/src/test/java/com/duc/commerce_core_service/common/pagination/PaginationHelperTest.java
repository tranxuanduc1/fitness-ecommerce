package com.duc.commerce_core_service.common.pagination;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;

class PaginationHelperTest {

    private final PaginationHelper helper = new PaginationHelper(new PaginationProperties(20, 100));

    @Test
    void pageableUsesFirstPageWhenPageIsNullOrLessThanOne() {
        assertThat(helper.pageable(null, 20, Sort.unsorted()).getPageNumber()).isZero();
        assertThat(helper.pageable(0, 20, Sort.unsorted()).getPageNumber()).isZero();
    }

    @Test
    void pageableConvertsOneBasedApiPageToZeroBasedPageable() {
        assertThat(helper.pageable(3, 20, Sort.unsorted()).getPageNumber()).isEqualTo(2);
    }

    @Test
    void pageableUsesDefaultPageSizeWhenPageSizeIsNullOrLessThanOne() {
        assertThat(helper.pageable(1, null, Sort.unsorted()).getPageSize()).isEqualTo(20);
        assertThat(helper.pageable(1, 0, Sort.unsorted()).getPageSize()).isEqualTo(20);
    }

    @Test
    void pageableCapsPageSizeAtConfiguredMaximum() {
        Pageable pageable = helper.pageable(1, 101, Sort.unsorted());

        assertThat(pageable.getPageSize()).isEqualTo(100);
    }
}
