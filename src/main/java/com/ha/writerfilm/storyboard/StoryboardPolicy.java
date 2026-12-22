package com.ha.writerfilm.storyboard;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.text.ByteLength;

/** 스토리보드 입력 검증 (DB 없이 동작하는 순수 로직) */
public final class StoryboardPolicy {
    /** STORYBOARD_CHAPTER.TITLE, STORYBOARD_ITEM.TITLE VARCHAR2(200) (BYTE 기준) */
    static final int TITLE_MAX_BYTES = 200;

    private StoryboardPolicy() {
    }

    /** 제목: 앞뒤 공백 제거, 비어 있으면 400, 200바이트 초과면 400 */
    public static String title(String value, String label) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            throw ApiException.badRequest(label + "을(를) 입력해 주세요.");
        }
        if (!ByteLength.fits(trimmed, TITLE_MAX_BYTES)) {
            throw ApiException.badRequest(label + "이(가) 너무 깁니다. (최대 200바이트, 한글 약 66자)");
        }
        return trimmed;
    }

    /** 순서 변경 요청 목록이 대상 전체 집합과 정확히 일치해야 한다 (누락·중복·다른 범위 ID 불가) */
    public static void validateOrder(List<Long> requested, Collection<Long> existing, String field) {
        if (requested == null || requested.isEmpty()) {
            if (existing.isEmpty()) {
                return;
            }
            throw ApiException.badRequest(field + "가 필요합니다.");
        }
        Set<Long> unique = new HashSet<>();
        for (Long id : requested) {
            if (id == null) {
                throw ApiException.badRequest(field + "에 빈 값이 있습니다.");
            }
            if (!unique.add(id)) {
                throw ApiException.badRequest(field + "에 중복된 ID가 있습니다: " + id);
            }
        }
        Set<Long> existingSet = new HashSet<>(existing);
        if (unique.size() != existingSet.size() || !existingSet.containsAll(unique)) {
            throw ApiException.badRequest(field + "는 현재 전체 목록과 일치해야 합니다. 새로고침 후 다시 시도해 주세요.");
        }
    }

    /**
     * 항목 간 관계 검증.
     *
     * @param novelId        요청 작품
     * @param sourceNovelId  출발 항목의 작품
     * @param targetNovelId  대상 항목의 작품
     * @param existingBetween 두 항목 사이(방향 무관)에 이미 있는 관계 수
     */
    public static void validateRelation(Long sourceItemId, Long targetItemId, Long novelId, Long sourceNovelId,
            Long targetNovelId, int existingBetween) {
        if (sourceItemId == null || targetItemId == null) {
            throw ApiException.badRequest("출발 항목과 대상 항목을 선택해 주세요.");
        }
        if (sourceItemId.equals(targetItemId)) {
            throw ApiException.badRequest("같은 항목끼리는 관계를 맺을 수 없습니다.");
        }
        if (!Objects.equals(novelId, sourceNovelId) || !Objects.equals(novelId, targetNovelId)) {
            throw ApiException.badRequest("같은 작품의 스토리 항목끼리만 관계를 맺을 수 있습니다.");
        }
        if (existingBetween > 0) {
            throw ApiException.conflict("두 항목 사이에는 이미 관계가 있습니다. 기존 관계를 삭제한 뒤 다시 등록해 주세요.");
        }
    }

    /** 원고 회차 연결 검증: 같은 작품의 회차만, 이미 연결된 회차는 409 */
    public static void validateLink(Long itemNovelId, Long chapterNovelId, boolean alreadyLinked) {
        if (!Objects.equals(itemNovelId, chapterNovelId)) {
            throw ApiException.badRequest("같은 작품의 회차만 연결할 수 있습니다.");
        }
        if (alreadyLinked) {
            throw ApiException.conflict("이미 연결된 회차입니다.");
        }
    }

    /** NUMBER(1) 0/1 플래그 변환 */
    static int toFlag(Boolean value) {
        return Boolean.TRUE.equals(value) ? 1 : 0;
    }
}
