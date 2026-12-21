package com.ha.writerfilm.writinglog.dto;

/**
 * 월/연 단위 집필 집계 한 행 [B4].
 *
 * @param period       'YYYY-MM'(MONTH) 또는 'YYYY'(YEAR)
 * @param addedCount   추가 글자 수 합계
 * @param deletedCount 삭제 글자 수 합계
 * @param netCount     순증가 = 추가 - 삭제
 * @param writingDays  하루 추가 글자 수 합계가 회원 MIN_DAILY_COUNT 이상인 날 수
 */
public record WritingLogSummaryDto(String period, long addedCount, long deletedCount, long netCount,
        int writingDays) {
}
