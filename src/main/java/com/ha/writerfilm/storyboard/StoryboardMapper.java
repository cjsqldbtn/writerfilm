package com.ha.writerfilm.storyboard;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.storyboard.dto.ItemChapterLinkDto;
import com.ha.writerfilm.storyboard.dto.StoryboardChapterDto;

/**
 * 스토리보드 매퍼. 모든 조회는 삭제되지 않은 작품(NOVEL.IS_DELETED = 0)을 거쳐서만 행을 반환한다.
 */
@Mapper
public interface StoryboardMapper {

    // ---------- 소유 작품 확인 / 잠금 ----------

    /** 스토리보드 구조 변경을 직렬화하기 위한 작품 행 잠금. 삭제된 작품이면 null */
    Long lockNovel(@Param("novelId") Long novelId);

    Long findNovelIdBySbChapter(@Param("storyboardChapterId") Long storyboardChapterId);

    Long findNovelIdByItem(@Param("itemId") Long itemId);

    Long findNovelIdByRelation(@Param("relationId") Long relationId);

    /** 원고 회차(CHAPTER)의 작품 */
    Long findNovelIdByManuscriptChapter(@Param("chapterId") Long chapterId);

    // ---------- 스토리보드 챕터 ----------

    List<StoryboardChapterDto> findSbChaptersByNovel(@Param("novelId") Long novelId);

    StoryboardChapterDto findSbChapter(@Param("storyboardChapterId") Long storyboardChapterId);

    List<Long> findSbChapterIdsByNovel(@Param("novelId") Long novelId);

    int nextSbChapterOrder(@Param("novelId") Long novelId);

    int insertSbChapter(SbChapterInsertParam param);

    int updateSbChapterTitle(@Param("storyboardChapterId") Long storyboardChapterId, @Param("title") String title);

    int updateSbChapterOrder(@Param("novelId") Long novelId, @Param("storyboardChapterId") Long storyboardChapterId,
            @Param("chapterOrder") int chapterOrder);

    int deleteSbChapter(@Param("storyboardChapterId") Long storyboardChapterId);

    /** 삭제된 챕터 뒤의 순서를 1씩 당긴다 */
    int shiftSbChaptersAfter(@Param("novelId") Long novelId, @Param("chapterOrder") Integer chapterOrder);

    // ---------- 스토리 항목 ----------

    /** 작품 전체 항목 (챕터 순서, 항목 순서). needsCheckOnly=true면 확인 필요 항목만 */
    List<SbItemRow> findItemsByNovel(@Param("novelId") Long novelId, @Param("needsCheckOnly") boolean needsCheckOnly);

    SbItemRow findItem(@Param("itemId") Long itemId);

    List<Long> findItemIdsBySbChapter(@Param("storyboardChapterId") Long storyboardChapterId);

    int nextItemOrder(@Param("storyboardChapterId") Long storyboardChapterId);

    int insertItem(SbItemParam param);

    /** 유형, 제목, 내용, 상태, 확인 필요 갱신 (소속 챕터와 순서는 바꾸지 않음) */
    int updateItem(SbItemParam param);

    int updateNeedsCheck(@Param("itemId") Long itemId, @Param("needsCheck") int needsCheck);

    int updateItemOrder(@Param("storyboardChapterId") Long storyboardChapterId, @Param("itemId") Long itemId,
            @Param("displayOrder") int displayOrder);

    int moveItem(@Param("itemId") Long itemId, @Param("storyboardChapterId") Long storyboardChapterId,
            @Param("displayOrder") int displayOrder);

    int deleteItem(@Param("itemId") Long itemId);

    int shiftItemsAfter(@Param("storyboardChapterId") Long storyboardChapterId,
            @Param("displayOrder") Integer displayOrder);

    int countItemsByNovel(@Param("novelId") Long novelId, @Param("needsCheckOnly") boolean needsCheckOnly);

    // ---------- 항목 - 원고 회차 연결 ----------

    List<ItemChapterLinkDto> findLinksByNovel(@Param("novelId") Long novelId);

    List<ItemChapterLinkDto> findLinksByItem(@Param("itemId") Long itemId);

    int existsLink(@Param("itemId") Long itemId, @Param("chapterId") Long chapterId);

    int insertLink(SbLinkInsertParam param);

    int updateLinkRole(@Param("itemId") Long itemId, @Param("chapterId") Long chapterId,
            @Param("linkRole") String linkRole);

    int deleteLink(@Param("itemId") Long itemId, @Param("chapterId") Long chapterId);

    /** 원고 회차에 연결된 항목 (linkRole 포함) */
    List<SbItemRow> findItemsLinkedToChapter(@Param("chapterId") Long chapterId);

    /** 원고 회차에 연결된 항목들의 다른 연결까지 포함한 연결 목록 */
    List<ItemChapterLinkDto> findLinksOfItemsLinkedToChapter(@Param("chapterId") Long chapterId);

    // ---------- 항목 간 관계 ----------

    List<SbRelationRow> findRelationsByNovel(@Param("novelId") Long novelId);

    List<SbRelationRow> findRelationsByItem(@Param("itemId") Long itemId);

    SbRelationRow findRelation(@Param("relationId") Long relationId);

    /** 두 항목 사이(방향 무관) 관계 수 */
    int countRelationsBetween(@Param("itemA") Long itemA, @Param("itemB") Long itemB);

    int insertRelation(SbRelationInsertParam param);

    int deleteRelation(@Param("relationId") Long relationId);
}
