package com.ha.writerfilm.writinglog;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.writinglog.dto.WritingLogRowDto;

@Mapper
public interface WritingLogMapper {
    /** (작품, 회차, 날짜)당 한 행으로 누적 (Oracle MERGE) */
    int mergeLog(@Param("novelId") Long novelId, @Param("chapterId") Long chapterId,
            @Param("writingDate") LocalDate writingDate, @Param("addedCount") int addedCount,
            @Param("deletedCount") int deletedCount);

    /** [from, toExclusive) 기간의 날짜별·작품별 합계 (회원 소유 작품만) */
    List<WritingLogRowDto> findDailyByMember(@Param("memberId") Long memberId, @Param("from") LocalDate from,
            @Param("toExclusive") LocalDate toExclusive, @Param("novelId") Long novelId);
}
