package com.suryadeep.openshop.util;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaginationUtilsTest {

    @Test
    void shouldCreatePageRequestForValidArguments() {
        PageRequest request = PaginationUtils.pageRequest(2, 50);
        assertEquals(2, request.getPageNumber());
        assertEquals(50, request.getPageSize());
    }

    @Test
    void shouldRejectInvalidPageAndSize() {
        assertThrows(IllegalArgumentException.class, () -> PaginationUtils.pageRequest(-1, 10));
        assertThrows(IllegalArgumentException.class, () -> PaginationUtils.pageRequest(0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> PaginationUtils.pageRequest(0, PaginationUtils.MAX_PAGE_SIZE + 1));
    }
}
