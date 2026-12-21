package com.ha.writerfilm.chapter.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 자동 저장 요청 (설계서 5.2: 수정 토큰으로 동시 수정 충돌 감지) */
@Getter
@Setter
@NoArgsConstructor
public class ChapterContentRequest {
    /** 리치 텍스트 에디터 HTML (빈 문자열 허용) */
    @NotNull(message = "본문(content)이 필요합니다.")
    private String content;

    /** 클라이언트가 마지막으로 받은 updatedAt (수정 토큰) */
    @NotNull(message = "baseUpdatedAt이 필요합니다.")
    private LocalDateTime baseUpdatedAt;
}
