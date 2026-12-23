package com.ha.writerfilm.publisher;

import java.util.Collection;

/** 계약 목록으로 출판사의 계약 상태 분류와 '계약 출판사' 여부를 계산한다 (DB 없이 동작하는 순수 로직) */
public final class ContractState {
    private ContractState() {
    }

    /** ACTIVE(진행/유효) / ENDED(종료) / NONE(미계약) - {@link ContractFilter} 정의와 같다 */
    public static ContractFilter of(Collection<ContractStatus> statuses) {
        if (statuses == null || statuses.isEmpty()) {
            return ContractFilter.NONE;
        }
        for (ContractStatus s : statuses) {
            if (s != null && s.ongoing()) {
                return ContractFilter.ACTIVE;
            }
        }
        return ContractFilter.ENDED;
    }

    /** '계약 출판사' 라벨: 유효(ACTIVE) 계약이 있을 때만 (협의중은 아직 체결 전) */
    public static boolean contracted(Collection<ContractStatus> statuses) {
        return statuses != null && statuses.contains(ContractStatus.ACTIVE);
    }

    /** 화면 표시용 라벨 */
    public static String label(ContractFilter state, boolean contracted) {
        if (contracted) {
            return "계약 출판사";
        }
        return switch (state) {
            case ACTIVE -> "계약 협의중";
            case ENDED -> "계약 종료";
            default -> "미계약";
        };
    }
}
