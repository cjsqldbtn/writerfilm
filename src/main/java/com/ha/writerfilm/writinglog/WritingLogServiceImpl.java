package com.ha.writerfilm.writinglog;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.member.settings.DailyMinimum;
import com.ha.writerfilm.schedule.ScheduleService;
import com.ha.writerfilm.writinglog.dto.WritingLogDailyTotal;
import com.ha.writerfilm.writinglog.dto.WritingLogRowDto;
import com.ha.writerfilm.writinglog.dto.WritingLogSummaryDto;

@Service
public class WritingLogServiceImpl implements WritingLogService {
    private final WritingLogMapper mapper;
    private final NovelAccessValidator accessValidator;
    private final Clock clock;
    private final ScheduleService scheduleService;

    public WritingLogServiceImpl(WritingLogMapper mapper, NovelAccessValidator accessValidator, Clock clock,
            ScheduleService scheduleService) {
        this.mapper = mapper;
        this.accessValidator = accessValidator;
        this.clock = clock;
        this.scheduleService = scheduleService;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Long novelId, Long chapterId, int addedCount, int deletedCount) {
        if (addedCount < 0 || deletedCount < 0) {
            throw new IllegalArgumentException("추가/삭제 글자 수는 음수일 수 없습니다.");
        }
        if (addedCount == 0 && deletedCount == 0) {
            return;
        }
        LocalDate today = LocalDate.now(clock);
        try {
            mapper.mergeLog(novelId, chapterId, today, addedCount, deletedCount);
        } catch (DuplicateKeyException e) {
            // 같은 (회차, 날짜)의 첫 기록이 동시에 들어와 다른 쪽 INSERT가 먼저 커밋된 경우(UX_WLOG_CHAPTER_DATE).
            // 실패한 문장만 롤백되므로 다시 MERGE하면 이번에는 기존 행에 누적된다.
            mapper.mergeLog(novelId, chapterId, today, addedCount, deletedCount);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<WritingLogRowDto> getDailyLogs(Long memberId, LocalDate from, LocalDate to, Long novelId) {
        WritingLogPeriod.validate(from, to);
        accessValidator.checkOwnerIfPresent(memberId, novelId);
        List<WritingLogRowDto> rows = mapper.findDailyByMember(memberId, from, to.plusDays(1), novelId);
        for (WritingLogRowDto row : rows) {
            long added = row.getAddedCount() == null ? 0L : row.getAddedCount();
            long deleted = row.getDeletedCount() == null ? 0L : row.getDeletedCount();
            row.setAddedCount(added);
            row.setDeletedCount(deleted);
            row.setNetCount(added - deleted);
        }
        return rows;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WritingLogSummaryDto> getSummary(Long memberId, String unit, LocalDate from, LocalDate to,
            Long novelId) {
        WritingLogSummary.Unit u = WritingLogSummary.parseUnit(unit);
        WritingLogSummary.validateRange(u, from, to);
        accessValidator.checkOwnerIfPresent(memberId, novelId);
        DailyMinimum minDailyCount = scheduleService.dailyMinimum(memberId, from, to);
        List<WritingLogDailyTotal> days = mapper.findDailyTotalsByMember(memberId, from, to.plusDays(1), novelId);
        return WritingLogSummary.aggregate(u, from, to, days, minDailyCount);
    }
}
