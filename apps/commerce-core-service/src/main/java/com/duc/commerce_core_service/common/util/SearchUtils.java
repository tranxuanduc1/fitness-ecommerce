package com.duc.commerce_core_service.common.util;

public final class SearchUtils {

    private SearchUtils() {
    }

    public static String normalize(String value) {
        return value == null ? null : value.trim();
    }
}
