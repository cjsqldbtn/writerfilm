package com.ha.writerfilm.writinglog;

import java.time.LocalDate;
import java.util.List;

import com.ha.writerfilm.writinglog.dto.WritingLogRowDto;
import com.ha.writerfilm.writinglog.dto.WritingLogSummaryDto;

public interface WritingLogService {
    /**
     * 오늘(app.time-zone 기준) 날짜로 추가/삭제 글자 수를 누적 기록한다. 둘 다 0이면 기록하지 않는다.
     * 원고 저장과 같은 트랜잭션에서 호출해야 한다(설계서 7.5).
     */
    void record(Long novelId, Long chapterId, int addedCount, int deletedCount);

    List<WritingLogRowDto> getDailyLogs(Long memberId, LocalDate from, LocalDate to, Long novelId);

    /**
     * 월/연 단위 집계 [B4]. unit은 MONTH 또는 YEAR. 삭제된 작품의 기록도 포함한다.
     * writingDays는 하루 추가 글자 수 합계가 회원 MIN_DAILY_COUNT 이상인 날 수.
     */
    List<WritingLogSummaryDto> getSummary(Long memberId, String unit, LocalDate from, LocalDate to, Long novelId);
}
