package com.nik.reduction.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

public final class PaginationSupport {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    private PaginationSupport() {
    }

    public static Pageable create(
            int page,
            int size,
            String sortBy,
            String direction,
            Set<String> allowedSortFields) {
        if (!allowedSortFields.contains(sortBy)) {
            throw new IllegalArgumentException(
                    "Sort must be one of: " + String.join(", ", allowedSortFields.stream().sorted().toList()));
        }
        if (!"asc".equalsIgnoreCase(direction) && !"desc".equalsIgnoreCase(direction)) {
            throw new IllegalArgumentException("Direction must be 'asc' or 'desc'");
        }

        Sort.Direction sortDirection = Sort.Direction.fromString(direction);
        Sort.Order requestedOrder = new Sort.Order(sortDirection, sortBy);
        if ("expirationDate".equals(sortBy)) {
            requestedOrder = requestedOrder.nullsLast();
        }

        Sort sort = Sort.by(requestedOrder).and(Sort.by(Sort.Order.asc("id")));
        return PageRequest.of(page, size, sort);
    }
}
