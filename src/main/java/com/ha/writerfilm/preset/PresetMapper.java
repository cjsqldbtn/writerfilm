package com.ha.writerfilm.preset;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** MOBILE_PREVIEW_PRESET (모든 조회·변경은 회원 범위로 제한) */
@Mapper
public interface PresetMapper {
    /** 회원 단위 쓰기 직렬화용 행 잠금 (SELECT ... FOR UPDATE, 회원이 없으면 null) */
    Long lockMember(@Param("memberId") Long memberId);

    List<PresetRow> findByMember(@Param("memberId") Long memberId);

    PresetRow findOne(@Param("memberId") Long memberId, @Param("presetId") Long presetId);

    int countByMember(@Param("memberId") Long memberId);

    /** 같은 회원의 같은 플랫폼명(앞뒤 공백 제거, 대소문자 무시) 개수 */
    int countByName(@Param("memberId") Long memberId, @Param("nameKey") String nameKey,
            @Param("excludeId") Long excludeId);

    int insert(PresetRow row);

    /** 설정 값 수정 (IS_DEFAULT는 바꾸지 않는다) */
    int update(PresetRow row);

    int delete(@Param("memberId") Long memberId, @Param("presetId") Long presetId);

    /** presetId만 'Y', 같은 회원의 나머지는 'N' (presetId는 null이 아니어야 한다) */
    int updateDefault(@Param("memberId") Long memberId, @Param("presetId") Long presetId);

    /** 가장 먼저 만든 프리셋 ID (없으면 null) */
    Long findFirstId(@Param("memberId") Long memberId);
}
