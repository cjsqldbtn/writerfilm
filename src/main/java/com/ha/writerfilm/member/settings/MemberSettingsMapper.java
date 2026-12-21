package com.ha.writerfilm.member.settings;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** MEMBER 테이블의 집필 설정 컬럼 (DB변경_v4.2 [N2]) */
@Mapper
public interface MemberSettingsMapper {
    /** 회원 설정 조회 (회원이 없으면 null) */
    MemberSettingsRow findByMemberId(@Param("memberId") Long memberId);

    /** 설정 변경 직렬화용: 회원 행을 잠그고 조회 (SELECT ... FOR UPDATE, 회원이 없으면 null) */
    MemberSettingsRow findByMemberIdForUpdate(@Param("memberId") Long memberId);

    /** 설정 저장. boolean은 1/0으로 저장한다. */
    int update(@Param("memberId") Long memberId, @Param("minDailyCount") int minDailyCount,
            @Param("countSpaces") int countSpaces, @Param("includeDeadlineDay") int includeDeadlineDay,
            @Param("excludeWeekends") int excludeWeekends);
}
