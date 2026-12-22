package com.ha.writerfilm.export;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.export.dto.ExportChapter;

@Mapper
public interface ExportMapper {
    /** 삭제되지 않은 작품의 제목. 없으면 null */
    String findNovelTitle(@Param("novelId") Long novelId);

    /** 작품의 회차 목록 (본문 제외), 회차 번호 순 */
    List<ExportChapter> findChapters(@Param("novelId") Long novelId);

    /** 회차 본문 포함 조회. 작품에 속하지 않거나 삭제되었으면 null */
    ExportChapter findChapterWithContent(@Param("novelId") Long novelId, @Param("chapterId") Long chapterId);
}
