package com.ha.writerfilm.chapter;

import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;

import lombok.Getter;

/** 자동 저장 시 수정 토큰(UPDATED_AT) 불일치 */
@Getter
public class ChapterConflictException extends ApiException {
    private final Long chapterId;
    private final LocalDateTime currentUpdatedAt;
    private final Integer currentWordCount;

    public ChapterConflictException(Long chapterId, LocalDateTime currentUpdatedAt, Integer currentWordCount) {
        super(HttpStatus.CONFLICT, "다른 곳에서 원고가 먼저 수정되었습니다. 최신 원고를 확인한 뒤 다시 저장해 주세요.");
        this.chapterId = chapterId;
        this.currentUpdatedAt = currentUpdatedAt;
        this.currentWordCount = currentWordCount;
    }
}
