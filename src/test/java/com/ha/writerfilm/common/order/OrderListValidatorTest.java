package com.ha.writerfilm.common.order;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.common.exception.ApiException;

class OrderListValidatorTest {

    private static void check(List<Long> requested, List<Long> existing) {
        OrderListValidator.validate(requested, existing, "novelIds", "전체 작품 목록");
    }

    @Test
    void acceptsAnyPermutationOfTheFullSet() {
        assertDoesNotThrow(() -> check(List.of(3L, 1L, 2L), List.of(1L, 2L, 3L)));
        assertDoesNotThrow(() -> check(List.of(), List.of()));
    }

    @Test
    void rejectsMissingExtraDuplicateNullOrAbsentList() {
        assertThrows(ApiException.class, () -> check(List.of(1L, 2L), List.of(1L, 2L, 3L)));
        assertThrows(ApiException.class, () -> check(List.of(1L, 2L, 3L, 4L), List.of(1L, 2L, 3L)));
        assertThrows(ApiException.class, () -> check(List.of(1L, 1L, 2L), List.of(1L, 2L, 3L)));
        assertThrows(ApiException.class, () -> check(Arrays.asList(1L, null, 2L), List.of(1L, 2L, 3L)));
        assertThrows(ApiException.class, () -> check(null, List.of(1L)));
    }
}
