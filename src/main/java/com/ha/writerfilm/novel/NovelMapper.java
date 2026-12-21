package com.ha.writerfilm.novel;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.novel.dto.NovelDto;

@Mapper
public interface NovelMapper {
    List<NovelDto> findByMemberId(@Param("memberId") Long memberId);

    NovelDto findById(@Param("novelId") Long novelId);

    int insert(NovelInsertParam param);

    int update(@Param("novelId") Long novelId, @Param("title") String title,
            @Param("targetWordCount") Long targetWordCount, @Param("deadline") LocalDate deadline,
            @Param("status") String status);

    int delete(@Param("novelId") Long novelId);
}
