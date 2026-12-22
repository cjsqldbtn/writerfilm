package com.ha.writerfilm.version;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.version.dto.LatestVersionInfo;
import com.ha.writerfilm.version.dto.VersionDetailDto;
import com.ha.writerfilm.version.dto.VersionSummaryDto;

/** WRITING_VERSION. 조회는 모두 삭제되지 않은 작품(NOVEL.IS_DELETED = 0)의 회차 버전만 반환한다. */
@Mapper
public interface VersionMapper {
    /** 회차의 버전 목록 (본문 제외, 최신순) */
    List<VersionSummaryDto> findByChapterId(@Param("chapterId") Long chapterId);

    VersionSummaryDto findSummaryById(@Param("versionId") Long versionId);

    VersionDetailDto findDetailById(@Param("versionId") Long versionId);

    /** 회차의 마지막 버전 (유형 무관). 없으면 null */
    LatestVersionInfo findLatest(@Param("chapterId") Long chapterId);

    int insert(VersionInsertParam param);

    int updateMemo(@Param("versionId") Long versionId, @Param("versionMemo") String versionMemo);

    int delete(@Param("versionId") Long versionId);

    /** 글자 수 재계산용: 회차의 모든 버전 ID (작품 삭제 여부 무관) */
    List<Long> findIdsForRecount(@Param("chapterId") Long chapterId);

    /** 글자 수 재계산용: 본문과 현재 글자 수 (작품 삭제 여부 무관) */
    VersionDetailDto findContentForRecount(@Param("versionId") Long versionId);

    /** WORD_COUNT만 갱신 */
    int updateWordCountOnly(@Param("versionId") Long versionId, @Param("wordCount") int wordCount);

    /** 회차가 속한 작품 전체의 자동 버전 중 최근 keep개를 남기고 삭제 */
    int pruneAuto(@Param("chapterId") Long chapterId, @Param("keep") int keep);
}
