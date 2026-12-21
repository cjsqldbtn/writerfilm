package com.ha.writerfilm.novel;

import java.util.List;

import com.ha.writerfilm.novel.dto.NovelDto;
import com.ha.writerfilm.novel.dto.NovelRequest;

public interface NovelService {
    List<NovelDto> getNovels(Long memberId);

    NovelDto getNovel(Long memberId, Long novelId);

    NovelDto createNovel(Long memberId, NovelRequest request);

    NovelDto updateNovel(Long memberId, Long novelId, NovelRequest request);

    void deleteNovel(Long memberId, Long novelId);
}
