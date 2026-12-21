package com.ha.writerfilm.member.settings;

/**
 * 회원별 집필 설정 (MEMBER 테이블 컬럼, DB변경_v4.2 [N2]).
 *
 * @param minDailyCount      스트릭 집필일 판정 하루 최소 집필량 (MIN_DAILY_COUNT, 기본 100)
 * @param countSpaces        글자 수에 공백 포함 여부 (COUNT_SPACES, 기본 true)
 * @param includeDeadlineDay 마감일 당일을 집필 가능일에 포함 (INCLUDE_DEADLINE_DAY, 기본 true)
 * @param excludeWeekends    토·일을 집필일에서 제외 (EXCLUDE_WEEKENDS, 기본 false) - 설계서 5.3 우선순위 6
 */
public record MemberSettings(int minDailyCount, boolean countSpaces, boolean includeDeadlineDay,
        boolean excludeWeekends) {

    public static final MemberSettings DEFAULT = new MemberSettings(100, true, true, false);
}
