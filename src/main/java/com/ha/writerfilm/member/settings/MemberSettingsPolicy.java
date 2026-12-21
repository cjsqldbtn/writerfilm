package com.ha.writerfilm.member.settings;

import com.ha.writerfilm.common.exception.ApiException;

/** 회원 설정 값 검증 (CK_MEMBER_MIN_DAILY: 0 ~ 100000). DB 없이 검증 가능한 순수 로직. */
public final class MemberSettingsPolicy {
    public static final int MIN_DAILY_COUNT_MIN = 0;
    public static final int MIN_DAILY_COUNT_MAX = 100_000;

    private MemberSettingsPolicy() {
    }

    public static void validate(MemberSettings settings) {
        if (settings == null) {
            throw ApiException.badRequest("설정 값이 필요합니다.");
        }
        if (settings.minDailyCount() < MIN_DAILY_COUNT_MIN || settings.minDailyCount() > MIN_DAILY_COUNT_MAX) {
            throw ApiException.badRequest("하루 최소 집필량은 " + MIN_DAILY_COUNT_MIN + " ~ " + MIN_DAILY_COUNT_MAX
                    + "자 사이여야 합니다.");
        }
    }

    static int toFlag(boolean value) {
        return value ? 1 : 0;
    }
}
