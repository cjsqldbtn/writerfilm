package com.ha.writerfilm.chapter.dto;

import java.time.LocalDateTime;

/** 409 충돌 응답: 서버의 현재 수정 토큰과 글자 수를 함께 내려 클라이언트가 충돌을 해결할 수 있게 한다. */
public record ChapterConflictResponse(int status, String message, Long chapterId, LocalDateTime currentUpdatedAt,
        Integer currentWordCount) {
}
