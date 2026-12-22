package com.ha.writerfilm.chapter;

import java.time.LocalDateTime;
import java.util.List;

import com.ha.writerfilm.chapter.dto.ChapterContentRequest;
import com.ha.writerfilm.chapter.dto.ChapterCreateRequest;
import com.ha.writerfilm.chapter.dto.ChapterDetailDto;
import com.ha.writerfilm.chapter.dto.ChapterSaveResult;
import com.ha.writerfilm.chapter.dto.ChapterSummaryDto;

public interface ChapterService {
    List<ChapterSummaryDto> getChapters(Long memberId, Long novelId);

    ChapterDetailDto createChapter(Long memberId, Long novelId, ChapterCreateRequest request);

    ChapterDetailDto getChapter(Long memberId, Long chapterId);

    ChapterSummaryDto updateTitle(Long memberId, Long chapterId, String title);

    ChapterSaveResult saveContent(Long memberId, Long chapterId, ChapterContentRequest request);

    /**
     * 수정 토큰(baseUpdatedAt)을 확인한 뒤 본문을 교체하고 집필 로그를 기록한다. 자동 버전은 만들지 않는다.
     * 버전 복원처럼 자동 저장 외의 경로에서 같은 충돌 검사·글자 수·집필 로그 규칙을 쓰기 위한 메서드다.
     * 토큰이 다르면 {@link ChapterConflictException}(409).
     */
    ContentReplacement replaceContent(Long memberId, Long chapterId, String newContent, LocalDateTime baseUpdatedAt);

    void deleteChapter(Long memberId, Long chapterId);

    List<ChapterSummaryDto> reorder(Long memberId, Long novelId, List<Long> chapterIds);
}
