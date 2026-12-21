package com.ha.writerfilm.chapter;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.chapter.dto.ChapterDetailDto;
import com.ha.writerfilm.chapter.dto.ChapterSummaryDto;

@Mapper
public interface ChapterMapper {
    /** 회차 번호 채번/재정렬을 직렬화하기 위한 작품 행 잠금 (SELECT ... FOR UPDATE). 삭제된 작품이면 null */
    Long lockNovel(@Param("novelId") Long novelId);

    List<ChapterSummaryDto> findByNovelId(@Param("novelId") Long novelId);

    List<Long> findIdsByNovelId(@Param("novelId") Long novelId);

    ChapterSummaryDto findSummaryById(@Param("chapterId") Long chapterId);

    ChapterDetailDto findDetailById(@Param("chapterId") Long chapterId);

    /** 회원의 모든 회차 ID (삭제된 작품 포함) - 글자 수 기준 변경 시 재계산용 */
    List<Long> findAllIdsByMember(@Param("memberId") Long memberId);

    /** 작품 삭제 여부와 상관없이 회차 본문 조회 - 글자 수 재계산용 */
    ChapterDetailDto findContentForRecount(@Param("chapterId") Long chapterId);

    /** WORD_COUNT만 갱신 (UPDATED_AT 수정 토큰은 바꾸지 않음) */
    int updateWordCountOnly(@Param("chapterId") Long chapterId, @Param("wordCount") int wordCount);

    int nextChapterNo(@Param("novelId") Long novelId);

    int insert(ChapterInsertParam param);

    int updateTitle(@Param("chapterId") Long chapterId, @Param("title") String title);

    /** 수정 토큰이 일치할 때만 갱신. 0이면 충돌 */
    int updateContent(@Param("chapterId") Long chapterId, @Param("content") String content,
            @Param("wordCount") int wordCount, @Param("baseUpdatedAt") LocalDateTime baseUpdatedAt);

    int delete(@Param("chapterId") Long chapterId);

    /** 삭제된 회차 뒤의 번호를 1씩 당긴다 */
    int shiftDownAfter(@Param("novelId") Long novelId, @Param("chapterNo") Integer chapterNo);

    /** 순서 변경 1단계: UNIQUE(NOVEL_ID, CHAPTER_NO) 충돌을 피하기 위해 임시로 음수 처리 */
    int negateChapterNos(@Param("novelId") Long novelId);

    int updateChapterNo(@Param("novelId") Long novelId, @Param("chapterId") Long chapterId,
            @Param("chapterNo") int chapterNo);
}
