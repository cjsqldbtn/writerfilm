package com.ha.writerfilm.chapter.dto;

import java.time.LocalDateTime;

/** 자동 저장 결과. updatedAt은 다음 저장 요청의 baseUpdatedAt으로 그대로 사용한다. */
public record ChapterSaveResult(Long chapterId, Integer wordCount, LocalDateTime updatedAt) {
}
