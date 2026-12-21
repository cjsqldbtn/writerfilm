package com.ha.writerfilm.writinglog;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.writinglog.dto.WritingLogRowDto;

@Service
public class WritingLogServiceImpl implements WritingLogService {
    private final WritingLogMapper mapper;
    private final NovelAccessValidator accessValidator;
    private final Clock clock;

    public WritingLogServiceImpl(WritingLogMapper mapper, NovelAccessValidator accessValidator, Clock clock) {
        this.mapper = mapper;
        this.accessValidator = accessValidator;
        this.clock = clock;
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
        mapper.mergeLog(novelId, chapterId, LocalDate.now(clock), addedCount, deletedCount);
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
}
