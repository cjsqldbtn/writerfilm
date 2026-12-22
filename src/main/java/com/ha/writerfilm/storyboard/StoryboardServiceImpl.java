package com.ha.writerfilm.storyboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.storyboard.dto.ChapterStoryboardItemDto;
import com.ha.writerfilm.storyboard.dto.ItemChapterLinkDto;
import com.ha.writerfilm.storyboard.dto.RelationCreateRequest;
import com.ha.writerfilm.storyboard.dto.SbItemRequest;
import com.ha.writerfilm.storyboard.dto.StoryboardBoardDto;
import com.ha.writerfilm.storyboard.dto.StoryboardChapterDto;
import com.ha.writerfilm.storyboard.dto.StoryboardItemDetailDto;
import com.ha.writerfilm.storyboard.dto.StoryboardItemDto;
import com.ha.writerfilm.storyboard.dto.StoryboardRelationDto;

/**
 * 회차별 스토리보드 (설계서 5.6, 7.4).
 * <p>
 * 모든 행은 소유한(삭제되지 않은) 작품을 거쳐 접근한다: 대상 행의 작품을 찾고(없거나 작품이 삭제되었으면 404)
 * {@link NovelAccessValidator#checkOwner}로 소유권을 확인한다(다른 회원 작품이면 403).
 * 구조를 바꾸는 쓰기(생성·삭제·순서·이동·연결·관계)는 작품 행을 잠가(SELECT ... FOR UPDATE) 직렬화한다.
 */
@Service
public class StoryboardServiceImpl implements StoryboardService {
    private static final String CHAPTER_NOT_FOUND = "스토리보드 챕터를 찾을 수 없습니다.";
    private static final String ITEM_NOT_FOUND = "스토리 항목을 찾을 수 없습니다.";

    private final StoryboardMapper mapper;
    private final NovelAccessValidator accessValidator;

    public StoryboardServiceImpl(StoryboardMapper mapper, NovelAccessValidator accessValidator) {
        this.mapper = mapper;
        this.accessValidator = accessValidator;
    }

    // ===================== 보드 조회 =====================

    @Override
    @Transactional(readOnly = true)
    public StoryboardBoardDto getBoard(Long memberId, Long novelId, boolean needsCheckOnly) {
        accessValidator.checkOwner(memberId, novelId);
        List<StoryboardItemDto> items = StoryboardAssembler.toItems(
                mapper.findItemsByNovel(novelId, needsCheckOnly), mapper.findLinksByNovel(novelId));

        StoryboardBoardDto board = new StoryboardBoardDto();
        board.setNovelId(novelId);
        board.setNeedsCheckOnly(needsCheckOnly);
        board.setTotalItemCount(mapper.countItemsByNovel(novelId, false));
        board.setNeedsCheckCount(mapper.countItemsByNovel(novelId, true));
        board.setChapters(StoryboardAssembler.fillChapters(mapper.findSbChaptersByNovel(novelId), items));
        return board;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StoryboardItemDto> getNeedsCheckItems(Long memberId, Long novelId) {
        accessValidator.checkOwner(memberId, novelId);
        return StoryboardAssembler.toItems(mapper.findItemsByNovel(novelId, true), mapper.findLinksByNovel(novelId));
    }

    // ===================== 챕터 =====================

    @Override
    @Transactional
    public StoryboardChapterDto createChapter(Long memberId, Long novelId, String title) {
        accessValidator.checkOwner(memberId, novelId);
        String validTitle = StoryboardPolicy.title(title, "챕터 제목");
        lockNovel(novelId);

        SbChapterInsertParam param = new SbChapterInsertParam();
        param.setNovelId(novelId);
        param.setChapterOrder(mapper.nextSbChapterOrder(novelId));
        param.setTitle(validTitle);
        mapper.insertSbChapter(param);
        return mapper.findSbChapter(param.getStoryboardChapterId());
    }

    @Override
    @Transactional
    public StoryboardChapterDto renameChapter(Long memberId, Long storyboardChapterId, String title) {
        ownedNovelOfChapter(memberId, storyboardChapterId);
        mapper.updateSbChapterTitle(storyboardChapterId, StoryboardPolicy.title(title, "챕터 제목"));
        return loadChapter(storyboardChapterId);
    }

    /** 챕터 삭제. 소속 항목과 그 연결·관계는 FK CASCADE로 함께 삭제되고, 뒤 챕터 순서는 1씩 당긴다. */
    @Override
    @Transactional
    public void deleteChapter(Long memberId, Long storyboardChapterId) {
        Long novelId = ownedNovelOfChapter(memberId, storyboardChapterId);
        lockNovel(novelId);
        StoryboardChapterDto locked = loadChapter(storyboardChapterId); // 잠금 이후 최신 순서
        mapper.deleteSbChapter(storyboardChapterId);
        mapper.shiftSbChaptersAfter(novelId, locked.getChapterOrder());
    }

    @Override
    @Transactional
    public List<StoryboardChapterDto> reorderChapters(Long memberId, Long novelId, List<Long> storyboardChapterIds) {
        accessValidator.checkOwner(memberId, novelId);
        lockNovel(novelId);
        StoryboardPolicy.validateOrder(storyboardChapterIds, mapper.findSbChapterIdsByNovel(novelId),
                "storyboardChapterIds");
        // CHAPTER_ORDER에는 UNIQUE 제약이 없으므로 바로 1..n을 다시 부여한다.
        int order = 1;
        for (Long id : storyboardChapterIds) {
            mapper.updateSbChapterOrder(novelId, id, order++);
        }
        return mapper.findSbChaptersByNovel(novelId);
    }

    // ===================== 항목 =====================

    @Override
    @Transactional(readOnly = true)
    public StoryboardItemDetailDto getItem(Long memberId, Long itemId) {
        SbItemRow row = loadOwnedItem(memberId, itemId);
        StoryboardItemDetailDto detail = new StoryboardItemDetailDto();
        StoryboardAssembler.copy(row, detail);
        detail.setLinks(mapper.findLinksByItem(itemId));
        detail.setRelations(StoryboardAssembler.toRelations(mapper.findRelationsByItem(itemId)));
        return detail;
    }

    @Override
    @Transactional
    public StoryboardItemDto createItem(Long memberId, Long storyboardChapterId, SbItemRequest request) {
        Long novelId = ownedNovelOfChapter(memberId, storyboardChapterId);
        SbItemParam param = toParam(request);
        lockNovel(novelId);
        loadChapter(storyboardChapterId); // 잠금 사이 챕터가 삭제되었으면 404

        param.setStoryboardChapterId(storyboardChapterId);
        param.setDisplayOrder(mapper.nextItemOrder(storyboardChapterId));
        mapper.insertItem(param);
        return itemDto(param.getItemId());
    }

    @Override
    @Transactional
    public StoryboardItemDto updateItem(Long memberId, Long itemId, SbItemRequest request) {
        loadOwnedItem(memberId, itemId);
        SbItemParam param = toParam(request);
        param.setItemId(itemId);
        mapper.updateItem(param);
        return itemDto(itemId);
    }

    @Override
    @Transactional
    public StoryboardItemDto setNeedsCheck(Long memberId, Long itemId, boolean needsCheck) {
        loadOwnedItem(memberId, itemId);
        mapper.updateNeedsCheck(itemId, StoryboardPolicy.toFlag(needsCheck));
        return itemDto(itemId);
    }

    /** 다른 챕터(같은 작품)로 이동: 대상 챕터 맨 뒤에 붙이고, 원래 챕터의 뒤 항목 순서를 당긴다. */
    @Override
    @Transactional
    public StoryboardItemDto moveItem(Long memberId, Long itemId, Long targetStoryboardChapterId) {
        SbItemRow item = loadOwnedItem(memberId, itemId);
        Long targetNovelId = mapper.findNovelIdBySbChapter(targetStoryboardChapterId);
        if (targetNovelId == null) {
            throw ApiException.notFound(CHAPTER_NOT_FOUND);
        }
        if (!targetNovelId.equals(item.getNovelId())) {
            throw ApiException.badRequest("같은 작품의 챕터로만 이동할 수 있습니다.");
        }
        lockNovel(item.getNovelId());
        SbItemRow locked = loadItem(itemId);
        loadChapter(targetStoryboardChapterId);
        if (locked.getStoryboardChapterId().equals(targetStoryboardChapterId)) {
            return itemDto(itemId);
        }
        mapper.moveItem(itemId, targetStoryboardChapterId, mapper.nextItemOrder(targetStoryboardChapterId));
        mapper.shiftItemsAfter(locked.getStoryboardChapterId(), locked.getDisplayOrder());
        return itemDto(itemId);
    }

    @Override
    @Transactional
    public void deleteItem(Long memberId, Long itemId) {
        SbItemRow item = loadOwnedItem(memberId, itemId);
        lockNovel(item.getNovelId());
        SbItemRow locked = loadItem(itemId);
        mapper.deleteItem(itemId);
        mapper.shiftItemsAfter(locked.getStoryboardChapterId(), locked.getDisplayOrder());
    }

    @Override
    @Transactional
    public List<StoryboardItemDto> reorderItems(Long memberId, Long storyboardChapterId, List<Long> itemIds) {
        Long novelId = ownedNovelOfChapter(memberId, storyboardChapterId);
        lockNovel(novelId);
        loadChapter(storyboardChapterId);
        StoryboardPolicy.validateOrder(itemIds, mapper.findItemIdsBySbChapter(storyboardChapterId), "itemIds");
        // DISPLAY_ORDER에는 UNIQUE 제약이 없으므로 바로 1..n을 다시 부여한다.
        int order = 1;
        for (Long id : itemIds) {
            mapper.updateItemOrder(storyboardChapterId, id, order++);
        }
        List<StoryboardItemDto> result = new ArrayList<>();
        for (StoryboardItemDto item : StoryboardAssembler.toItems(mapper.findItemsByNovel(novelId, false),
                mapper.findLinksByNovel(novelId))) {
            if (storyboardChapterId.equals(item.getStoryboardChapterId())) {
                result.add(item);
            }
        }
        return result;
    }

    // ===================== 원고 회차 연결 =====================

    @Override
    @Transactional
    public List<ItemChapterLinkDto> linkChapter(Long memberId, Long itemId, Long chapterId, String linkRole) {
        SbItemRow item = loadOwnedItem(memberId, itemId);
        String role = StoryboardLinkRole.parse(linkRole).name();
        Long chapterNovelId = manuscriptChapterNovel(chapterId);
        lockNovel(item.getNovelId());
        StoryboardPolicy.validateLink(item.getNovelId(), chapterNovelId, mapper.existsLink(itemId, chapterId) > 0);

        SbLinkInsertParam param = new SbLinkInsertParam();
        param.setItemId(itemId);
        param.setChapterId(chapterId);
        param.setLinkRole(role);
        mapper.insertLink(param); // UK_SB_ITEM_CHAPTER 위반 시 GlobalExceptionHandler가 409로 응답
        return mapper.findLinksByItem(itemId);
    }

    @Override
    @Transactional
    public List<ItemChapterLinkDto> changeLinkRole(Long memberId, Long itemId, Long chapterId, String linkRole) {
        loadOwnedItem(memberId, itemId);
        String role = StoryboardLinkRole.parse(linkRole).name();
        if (mapper.updateLinkRole(itemId, chapterId, role) == 0) {
            throw ApiException.notFound("연결된 회차를 찾을 수 없습니다.");
        }
        return mapper.findLinksByItem(itemId);
    }

    @Override
    @Transactional
    public List<ItemChapterLinkDto> unlinkChapter(Long memberId, Long itemId, Long chapterId) {
        loadOwnedItem(memberId, itemId);
        if (mapper.deleteLink(itemId, chapterId) == 0) {
            throw ApiException.notFound("연결된 회차를 찾을 수 없습니다.");
        }
        return mapper.findLinksByItem(itemId);
    }

    /** 원고 회차에 연결된 스토리 항목 (확인 필요 항목 먼저). 각 항목의 다른 연결 회차도 함께 반환 */
    @Override
    @Transactional(readOnly = true)
    public List<ChapterStoryboardItemDto> getItemsForChapter(Long memberId, Long chapterId) {
        Long novelId = manuscriptChapterNovel(chapterId);
        accessValidator.checkOwner(memberId, novelId);
        Map<Long, List<ItemChapterLinkDto>> links = StoryboardAssembler
                .groupLinks(mapper.findLinksOfItemsLinkedToChapter(chapterId));
        List<ChapterStoryboardItemDto> result = new ArrayList<>();
        for (SbItemRow row : mapper.findItemsLinkedToChapter(chapterId)) {
            ChapterStoryboardItemDto dto = new ChapterStoryboardItemDto();
            dto.setLinkRole(row.getLinkRole());
            dto.setItem(StoryboardAssembler.toItem(row, links.get(row.getItemId())));
            result.add(dto);
        }
        return result;
    }

    // ===================== 항목 간 관계 =====================

    @Override
    @Transactional(readOnly = true)
    public List<StoryboardRelationDto> getRelations(Long memberId, Long novelId) {
        accessValidator.checkOwner(memberId, novelId);
        return StoryboardAssembler.toRelations(mapper.findRelationsByNovel(novelId));
    }

    @Override
    @Transactional
    public StoryboardRelationDto createRelation(Long memberId, Long novelId, RelationCreateRequest request) {
        accessValidator.checkOwner(memberId, novelId);
        String type = StoryboardRelationType.parse(request.getRelationType()).name();
        Long sourceId = request.getSourceItemId();
        Long targetId = request.getTargetItemId();
        if (sourceId == null || targetId == null) {
            throw ApiException.badRequest("출발 항목과 대상 항목을 선택해 주세요.");
        }
        lockNovel(novelId); // 관계에는 UNIQUE 제약이 없으므로 작품 잠금으로 중복 검사를 직렬화한다
        Long sourceNovelId = mapper.findNovelIdByItem(sourceId);
        Long targetNovelId = mapper.findNovelIdByItem(targetId);
        if (sourceNovelId == null || targetNovelId == null) {
            throw ApiException.notFound(ITEM_NOT_FOUND);
        }
        StoryboardPolicy.validateRelation(sourceId, targetId, novelId, sourceNovelId, targetNovelId,
                sourceId.equals(targetId) ? 0 : mapper.countRelationsBetween(sourceId, targetId));

        SbRelationInsertParam param = new SbRelationInsertParam();
        param.setSourceItemId(sourceId);
        param.setTargetItemId(targetId);
        param.setRelationType(type);
        mapper.insertRelation(param);
        return StoryboardAssembler.toRelation(mapper.findRelation(param.getRelationId()));
    }

    @Override
    @Transactional
    public void deleteRelation(Long memberId, Long relationId) {
        Long novelId = mapper.findNovelIdByRelation(relationId);
        if (novelId == null) {
            throw ApiException.notFound("관계를 찾을 수 없습니다.");
        }
        accessValidator.checkOwner(memberId, novelId);
        mapper.deleteRelation(relationId);
    }

    // ===================== 내부 =====================

    private static SbItemParam toParam(SbItemRequest request) {
        SbItemParam param = new SbItemParam();
        param.setItemType(StoryboardItemType.parse(request.getItemType()).name());
        param.setTitle(StoryboardPolicy.title(request.getTitle(), "항목 제목"));
        param.setContent(request.getContent() == null ? "" : request.getContent());
        param.setStatus(StoryboardItemStatus.parse(request.getStatus()).name());
        param.setNeedsCheck(StoryboardPolicy.toFlag(request.getNeedsCheck()));
        return param;
    }

    private StoryboardItemDto itemDto(Long itemId) {
        return StoryboardAssembler.toItem(loadItem(itemId), mapper.findLinksByItem(itemId));
    }

    private void lockNovel(Long novelId) {
        if (mapper.lockNovel(novelId) == null) {
            throw ApiException.notFound("작품을 찾을 수 없습니다.");
        }
    }

    private Long ownedNovelOfChapter(Long memberId, Long storyboardChapterId) {
        Long novelId = mapper.findNovelIdBySbChapter(storyboardChapterId);
        if (novelId == null) {
            throw ApiException.notFound(CHAPTER_NOT_FOUND);
        }
        accessValidator.checkOwner(memberId, novelId);
        return novelId;
    }

    private StoryboardChapterDto loadChapter(Long storyboardChapterId) {
        StoryboardChapterDto chapter = mapper.findSbChapter(storyboardChapterId);
        if (chapter == null) {
            throw ApiException.notFound(CHAPTER_NOT_FOUND);
        }
        return chapter;
    }

    private SbItemRow loadOwnedItem(Long memberId, Long itemId) {
        SbItemRow row = loadItem(itemId);
        accessValidator.checkOwner(memberId, row.getNovelId());
        return row;
    }

    private SbItemRow loadItem(Long itemId) {
        SbItemRow row = mapper.findItem(itemId);
        if (row == null) {
            throw ApiException.notFound(ITEM_NOT_FOUND);
        }
        return row;
    }

    private Long manuscriptChapterNovel(Long chapterId) {
        Long novelId = mapper.findNovelIdByManuscriptChapter(chapterId);
        if (novelId == null) {
            throw ApiException.notFound("회차를 찾을 수 없습니다.");
        }
        return novelId;
    }
}
