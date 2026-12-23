package com.ha.writerfilm.export;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.export.dto.ExportChapter;
import com.ha.writerfilm.export.dto.ExportHistoryItem;

@Mapper
public interface ExportMapper {
    /** 삭제되지 않은 작품의 제목. 없으면 null */
    String findNovelTitle(@Param("novelId") Long novelId);

    /** 작품의 회차 목록 (본문 제외, 본문 글자 수 contentLength 포함), 회차 번호 순 */
    List<ExportChapter> findChapters(@Param("novelId") Long novelId);

    /** 회차 본문 포함 조회. 작품에 속하지 않거나 삭제되었으면 null */
    ExportChapter findChapterWithContent(@Param("novelId") Long novelId, @Param("chapterId") Long chapterId);

    /** 내보내기 이력 한 건 추가 (EXPORT_ID는 SEQ_EXPORT_ID, FILE_PATH는 NULL: 서버에 파일을 저장하지 않음) */
    int insertHistory(@Param("novelId") Long novelId, @Param("fileType") String fileType);

    /** 작품의 최근 내보내기 이력, 최신순 최대 limit건 */
    List<ExportHistoryItem> findRecentHistory(@Param("novelId") Long novelId, @Param("limit") int limit);
}
