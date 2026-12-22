package com.ha.writerfilm.common.order;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.ha.writerfilm.common.exception.ApiException;

/** 순서 변경 요청 검증: 요청 목록이 대상 전체 집합과 중복·누락 없이 정확히 일치해야 한다. */
public final class OrderListValidator {

    private OrderListValidator() {
    }

    /**
     * @param requested 원하는 순서의 ID 목록
     * @param existing 현재 대상 전체 ID
     * @param paramName 요청 필드 이름 (오류 메시지용, 예: fieldIds)
     * @param scope 대상 설명 (오류 메시지용, 예: "해당 작품의 전체 속성 목록")
     */
    public static void validate(List<Long> requested, Collection<Long> existing, String paramName, String scope) {
        if (requested == null) {
            throw ApiException.badRequest(paramName + "가 필요합니다.");
        }
        Set<Long> unique = new HashSet<>();
        for (Long id : requested) {
            if (id == null) {
                throw ApiException.badRequest(paramName + "에 빈 값이 있습니다.");
            }
            if (!unique.add(id)) {
                throw ApiException.badRequest(paramName + "에 중복된 값이 있습니다: " + id);
            }
        }
        Set<Long> existingSet = new HashSet<>(existing);
        if (unique.size() != existingSet.size() || !existingSet.containsAll(unique)) {
            throw ApiException.badRequest(paramName + "는 " + scope + "과 일치해야 합니다.");
        }
    }
}
