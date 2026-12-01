package ru.miit.servicedesk.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

class PageablePolicyTest {

    @Test
    void appendsStableIdSortWhenCallerDidNotSupplyIt() {
        Pageable normalized = PageablePolicy.normalize(
                PageRequest.of(0, 20, Sort.by(Sort.Order.desc("createdAt"))),
                Set.of("createdAt", "id")
        );

        assertThat(normalized.getSort().toList()).containsExactly(
                Sort.Order.desc("createdAt"),
                Sort.Order.asc("id")
        );
    }

    @Test
    void doesNotDuplicateExplicitIdSort() {
        Pageable normalized = PageablePolicy.normalize(
                PageRequest.of(2, 10, Sort.by(Sort.Order.desc("id"))),
                Set.of("id")
        );

        assertThat(normalized.getPageNumber()).isEqualTo(2);
        assertThat(normalized.getPageSize()).isEqualTo(10);
        assertThat(normalized.getSort().toList()).containsExactly(Sort.Order.desc("id"));
    }

    @Test
    void rejectsPageSizesAboveOneHundred() {
        assertThatThrownBy(() -> PageablePolicy.normalize(PageRequest.of(0, 101), Set.of("id")))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Page size must be between 1 and 100");
    }

    @Test
    void rejectsUnknownSortProperties() {
        assertThatThrownBy(() -> PageablePolicy.normalize(
                PageRequest.of(0, 20, Sort.by("passwordHash")), Set.of("name", "id")))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Unsupported sort field: passwordHash");
    }
}
