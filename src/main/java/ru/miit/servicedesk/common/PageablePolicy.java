package ru.miit.servicedesk.common;

import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PageablePolicy {
    private PageablePolicy() {
    }

    public static Pageable normalize(Pageable requested, Set<String> allowedSorts) {
        if (requested.getPageSize() < 1 || requested.getPageSize() > 100) {
            throw new InvalidRequestException("INVALID_PAGE", "Page size must be between 1 and 100");
        }

        for (Sort.Order order : requested.getSort()) {
            if (!allowedSorts.contains(order.getProperty())) {
                throw new InvalidRequestException(
                        "INVALID_SORT",
                        "Unsupported sort field: " + order.getProperty()
                );
            }
        }

        Sort sort = requested.getSort();
        if (sort.getOrderFor("id") == null) {
            sort = sort.and(Sort.by(Sort.Order.asc("id")));
        }
        return PageRequest.of(requested.getPageNumber(), requested.getPageSize(), sort);
    }
}
