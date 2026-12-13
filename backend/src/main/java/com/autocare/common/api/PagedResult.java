package com.autocare.common.api;

import java.util.List;

public record PagedResult<T>(
        List<T> items,
        int page,
        int size,
        long totalItems,
        int totalPages,
        boolean hasNext
) {
    public static <T> PagedResult<T> slice(List<T> allItems, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(100, size));
        long total = allItems.size();
        int totalPages = (int) Math.ceil((double) total / safeSize);
        int fromIndex = Math.min(safePage * safeSize, allItems.size());
        int toIndex = Math.min(fromIndex + safeSize, allItems.size());
        List<T> slice = allItems.subList(fromIndex, toIndex);
        boolean hasNext = toIndex < allItems.size();
        return new PagedResult<>(slice, safePage, safeSize, total, totalPages, hasNext);
    }
}
