package com.ha.writerfilm.common.security;

import org.springframework.stereotype.Component;

import com.ha.writerfilm.common.exception.ApiException;

/**
 * 작품 단위 데이터 접근 시 소유권을 검증한다. 모든 모듈은 novelId를 받는 API에서 이 컴포넌트를 사용한다.
 */
@Component
public class NovelAccessValidator {
    private final NovelAccessMapper mapper;

    public NovelAccessValidator(NovelAccessMapper mapper) {
        this.mapper = mapper;
    }

    /** 작품이 없으면 404, 다른 회원 작품이면 403 */
    public void checkOwner(Long memberId, Long novelId) {
        if (novelId == null) {
            throw ApiException.badRequest("작품 ID가 필요합니다.");
        }
        if (mapper.existsNovel(novelId) == 0) {
            throw ApiException.notFound("작품을 찾을 수 없습니다.");
        }
        if (mapper.isNovelOwner(memberId, novelId) == 0) {
            throw ApiException.forbidden("해당 작품에 접근할 권한이 없습니다.");
        }
    }

    /** novelId가 NULL(전체 공통 범위)이면 통과, 값이 있으면 소유권 검증 */
    public void checkOwnerIfPresent(Long memberId, Long novelId) {
        if (novelId != null) {
            checkOwner(memberId, novelId);
        }
    }
}
