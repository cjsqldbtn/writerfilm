package com.ha.writerfilm.dashboard.habit;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

/**
 * 집필 습관(잔디/스트릭) 통계에 쓰는 휴식일 판정 규칙 (설계서 5.3 #4 작품별 휴식일, 5.7 스트릭 정책).
 *
 * <p>집필일은 회원의 모든 작품 합계로 판정하므로 휴식일도 회원 단위로 정한다.
 * <ul>
 * <li>집필 대상 작품(기획 중/집필 중, 삭제된 작품 제외)이 있으면: 그 모든 작품에서 집필 불가(전체 공통 + 작품 전용 일정 적용 결과)인 날짜만 휴식일.
 * 예) 작품이 하나뿐이고 그 작품 전용으로 휴가를 등록하면 그 기간은 휴식일이 된다.
 * 한 작품이라도 집필 가능일이면(작품 전용 WORK 예외 포함) 휴식일이 아니다.</li>
 * <li>집필 대상 작품이 없으면: 전체 공통 일정 기준.</li>
 * </ul>
 */
public final class HabitRestDays {

    private HabitRestDays() {
    }

    /**
     * @param globalRest     전체 공통 일정 기준 휴식일
     * @param perNovelRest   집필 대상 작품별 휴식일(전체 공통 + 작품 전용 적용 결과). 비어 있으면 globalRest 사용
     */
    public static Set<LocalDate> combine(Set<LocalDate> globalRest, Collection<Set<LocalDate>> perNovelRest) {
        if (perNovelRest == null || perNovelRest.isEmpty()) {
            return new HashSet<>(globalRest);
        }
        Iterator<Set<LocalDate>> it = perNovelRest.iterator();
        Set<LocalDate> result = new HashSet<>(it.next());
        while (it.hasNext() && !result.isEmpty()) {
            result.retainAll(it.next());
        }
        return result;
    }
}
