package com.ha.writerfilm.dashboard.habit;

/** 하루 집필량 (회원의 모든 작품 합계) */
public record DailyAmount(long added, long deleted) {
    public static final DailyAmount ZERO = new DailyAmount(0, 0);
}
