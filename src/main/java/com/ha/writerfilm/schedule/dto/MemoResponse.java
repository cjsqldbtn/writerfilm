package com.ha.writerfilm.schedule.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ha.writerfilm.schedule.domain.Scope;

public record MemoResponse(Long memoId, Long novelId, Scope scope, LocalDate memoDate, String content,
        LocalDateTime createdAt, LocalDateTime updatedAt) {

    public static MemoResponse from(DayMemoDto m) {
        return new MemoResponse(m.getMemoId(), m.getNovelId(), Scope.of(m.getNovelId()), m.getMemoDate(),
                m.getContent(), m.getCreatedAt(), m.getUpdatedAt());
    }
}
