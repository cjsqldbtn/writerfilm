package com.ha.writerfilm.chapter;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.ha.writerfilm.common.exception.ApiException;

/** 회차 순서 변경 요청 검증: 요청 목록이 해당 작품의 회차 전체 집합과 정확히 일치해야 한다. */
public final class ChapterOrderValidator {

    private ChapterOrderValidator() {
    }

    public static void validate(List<Long> requested, Collection<Long> existing) {
        if (requested == null || requested.isEmpty()) {
            throw ApiException.badRequest("chapterIds가 필요합니다.");
        }
        Set<Long> unique = new HashSet<>();
        for (Long id : requested) {
            if (id == null) {
                throw ApiException.badRequest("chapterIds에 빈 값이 있습니다.");
            }
            if (!unique.add(id)) {
                throw ApiException.badRequest("chapterIds에 중복된 회차가 있습니다: " + id);
            }
        }
        Set<Long> existingSet = new HashSet<>(existing);
        if (unique.size() != existingSet.size() || !existingSet.containsAll(unique)) {
            throw ApiException.badRequest("chapterIds는 해당 작품의 전체 회차 목록과 일치해야 합니다.");
        }
    }
}
