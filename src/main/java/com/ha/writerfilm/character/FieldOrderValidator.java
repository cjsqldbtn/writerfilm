package com.ha.writerfilm.character;

import java.util.Collection;
import java.util.List;

import com.ha.writerfilm.common.order.OrderListValidator;

/** 속성 순서 변경 요청 검증: 요청 목록이 작품의 속성 전체 집합과 정확히 일치해야 한다. */
public final class FieldOrderValidator {

    private FieldOrderValidator() {
    }

    public static void validate(List<Long> requested, Collection<Long> existing) {
        OrderListValidator.validate(requested, existing, "fieldIds", "해당 작품의 전체 속성 목록");
    }
}
