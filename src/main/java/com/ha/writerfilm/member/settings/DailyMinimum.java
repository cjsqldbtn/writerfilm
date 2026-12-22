package com.ha.writerfilm.member.settings;

import java.time.LocalDate;
import java.util.Map;

/**
 * 날짜별 스트릭 집필일 기준량 (설계서 5.7, v4.3).
 * 지난 날짜는 설정을 바꾸기 직전에 고정한 스냅샷 값(WRITING_DAY_SNAPSHOT.MIN_DAILY_COUNT)을, 스냅샷이 없는 날짜와
 * 오늘 이후는 현재 설정값을 쓴다. 그래서 하루 최소 글자 수를 바꿔도 종료된 기간의 스트릭과 집필일 수는 바뀌지 않는다.
 *
 * @param current 현재 설정값 (MEMBER.MIN_DAILY_COUNT)
 * @param past    날짜별 고정값 (스냅샷이 있는 지난 날짜만)
 */
public record DailyMinimum(int current, Map<LocalDate, Integer> past) {

    public DailyMinimum {
        past = past == null ? Map.of() : Map.copyOf(past);
    }

    /** 모든 날짜에 같은 기준량 */
    public static DailyMinimum constant(int value) {
        return new DailyMinimum(value, Map.of());
    }

    /** 해당 날짜의 기준량 */
    public int on(LocalDate date) {
        Integer fixed = past.get(date);
        return fixed == null ? current : fixed;
    }
}
