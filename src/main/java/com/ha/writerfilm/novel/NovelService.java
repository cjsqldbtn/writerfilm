package com.ha.writerfilm.novel;

import java.util.List;

import com.ha.writerfilm.novel.dto.NovelDto;
import com.ha.writerfilm.novel.dto.NovelRequest;

public interface NovelService {
    List<NovelDto> getNovels(Long memberId);

    NovelDto getNovel(Long memberId, Long novelId);

    NovelDto createNovel(Long memberId, NovelRequest request);

    NovelDto updateNovel(Long memberId, Long novelId, NovelRequest request);

    /** v4.5: 작품 목록 순서 변경. novelIds는 회원의 (삭제되지 않은) 작품 전체를 원하는 순서로 */
    List<NovelDto> reorderNovels(Long memberId, List<Long> novelIds);

    /**
     * 작품 소프트 삭제 [N4/N5]. 출판 계약이 있는데 confirm=false면 {@link NovelContractsExistException}(409).
     * 계약이 없거나 confirm=true면 삭제한다.
     */
    void deleteNovel(Long memberId, Long novelId, boolean confirm);
}
