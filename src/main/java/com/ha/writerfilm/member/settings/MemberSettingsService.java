package com.ha.writerfilm.member.settings;

/**
 * 회원 집필 설정 조회/변경. 다른 모듈(schedule, goal, habit, chapter)은 이 인터페이스만 사용한다.
 */
public interface MemberSettingsService {

    /** 회원 설정 조회 (회원이 없으면 404) */
    MemberSettings get(Long memberId);

    /** 회원 행을 잠그고(SELECT ... FOR UPDATE) 조회. 설정 변경과 직렬화해야 하는 쓰기 트랜잭션 안에서 호출한다. */
    MemberSettings getForWrite(Long memberId);

    /**
     * 설정 변경. 구현은 다음을 보장해야 한다.
     * - countSpaces가 바뀌면 회원의 모든 회차 WORD_COUNT를 새 기준으로 다시 계산한다.
     * - excludeWeekends가 바뀌면 바꾸기 직전에 지난 날짜 일정 스냅샷을 고정한다(ScheduleService 쪽 API 사용).
     */
    MemberSettings update(Long memberId, MemberSettings settings);
}
