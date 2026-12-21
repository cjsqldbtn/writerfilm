package com.ha.writerfilm.dashboard.habit;

/**
 * 집필 잔디 색상 단계 (설계서 5.7 일별 집필량 색상 기준, 총 추가 글자 수 기준).
 * <pre>
 * 0 : 0자 (활동 없음)
 * 1 : 1~499자      (가장 연한 색)
 * 2 : 500~999자    (연한 색)
 * 3 : 1,000~1,999자 (중간 색)
 * 4 : 2,000~2,999자 (진한 색)
 * 5 : 3,000자 이상  (가장 진한 색)
 * </pre>
 * 등록된 휴식일 표시는 단계와 별도 플래그(restDay)로 내려준다. 휴식일에 집필했다면 화면은 단계 색상을 우선한다.
 */
public final class GrassLevel {

    private GrassLevel() {
    }

    public static int of(long addedCount) {
        if (addedCount <= 0) {
            return 0;
        }
        if (addedCount < 500) {
            return 1;
        }
        if (addedCount < 1000) {
            return 2;
        }
        if (addedCount < 2000) {
            return 3;
        }
        if (addedCount < 3000) {
            return 4;
        }
        return 5;
    }
}
