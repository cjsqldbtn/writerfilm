package com.ha.writerfilm.chapter;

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

    void deleteChapter(Long memberId, Long chapterId);

    List<ChapterSummaryDto> reorder(Long memberId, Long novelId, List<Long> chapterIds);
}
