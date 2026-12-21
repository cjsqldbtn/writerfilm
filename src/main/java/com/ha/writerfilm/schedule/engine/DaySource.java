package com.ha.writerfilm.schedule.engine;

import com.ha.writerfilm.schedule.domain.DayType;
import com.ha.writerfilm.schedule.domain.Scope;

/**
 * 날짜 판정에 사용된(또는 상위 설정에 의해 무시된) 개별 설정 정보.
 *
 * @param type    근거 종류
 * @param scope   적용 범위 (DEFAULT, WEEKEND_OPTION이면 null)
 * @param id      RULE_ID 또는 EXCEPTION_ID (DEFAULT, WEEKEND_OPTION, 스냅샷에서 복원한 규칙이면 null)
 * @param dayType REST/WORK (DEFAULT이면 WORK로 간주)
 * @param reason  예외 사유 (규칙은 null)
 * @param memo    규칙/예외 메모
 */
public record DaySource(SourceType type, Scope scope, Long id, DayType dayType, String reason, String memo) {

    public static final DaySource DEFAULT = new DaySource(SourceType.DEFAULT, null, null, DayType.WORK, null, null);

    /** 주말 제외 옵션 (범위·ID 없음, 항상 REST) */
    public static final DaySource WEEKEND = new DaySource(SourceType.WEEKEND_OPTION, null, null, DayType.REST, null,
            null);

    /** 화면 표시용 한글 설명. 예: "작품 전용 정기 휴식", "전체 공통 예외 집필일" */
    public String describe() {
        if (type == SourceType.DEFAULT) {
            return "기본 집필일";
        }
        if (type == SourceType.WEEKEND_OPTION) {
            return "주말 제외 옵션";
        }
        String scopeLabel = scope == Scope.NOVEL ? "작품 전용" : "전체 공통";
        String what;
        if (type == SourceType.DATE_EXCEPTION) {
            what = dayType == DayType.REST ? "일회성 휴식" : "예외 집필일";
        } else {
            what = dayType == DayType.REST ? "정기 휴식" : "정기 집필일";
        }
        return scopeLabel + " " + what;
    }
}
