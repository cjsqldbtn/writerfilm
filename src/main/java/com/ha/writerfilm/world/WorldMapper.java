package com.ha.writerfilm.world;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.world.dto.WorldCategoryDto;
import com.ha.writerfilm.world.dto.WorldRelationDto;
import com.ha.writerfilm.world.dto.WorldSettingSummaryDto;

/** WORLD_SETTING, WORLD_RELATION */
@Mapper
public interface WorldMapper {
    /**
     * @param category    null이면 전체
     * @param keyword     원문 검색어 (본문 DBMS_LOB.INSTR용, null이면 조건 없음)
     * @param keywordLike LIKE 이스케이프된 검색어 (제목용)
     */
    List<WorldSettingSummaryDto> findSettings(@Param("novelId") Long novelId, @Param("category") String category,
            @Param("keyword") String keyword, @Param("keywordLike") String keywordLike);

    List<WorldCategoryDto> findCategories(@Param("novelId") Long novelId);

    WorldSettingRow findSetting(@Param("settingId") Long settingId);

    /** 관계 추가 직렬화용 설정 행 잠금 */
    Long lockSetting(@Param("settingId") Long settingId);

    int insertSetting(WorldSettingRow row);

    int updateSetting(WorldSettingRow row);

    int deleteSetting(@Param("settingId") Long settingId);

    /** 설정이 출발 또는 대상인 관계 */
    List<WorldRelationDto> findRelations(@Param("settingId") Long settingId);

    WorldRelationDto findRelationDto(@Param("relationId") Long relationId);

    WorldRelationRow findRelation(@Param("relationId") Long relationId);

    /** 같은 출발·대상·관계 유형(대소문자 무시)의 관계 수 */
    int countRelation(@Param("sourceSettingId") Long sourceSettingId, @Param("targetSettingId") Long targetSettingId,
            @Param("relationTypeKey") String relationTypeKey);

    int insertRelation(WorldRelationRow row);

    int deleteRelation(@Param("relationId") Long relationId);
}
