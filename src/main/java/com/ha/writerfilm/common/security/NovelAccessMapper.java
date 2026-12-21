package com.ha.writerfilm.common.security;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface NovelAccessMapper {
    /** 삭제되지 않은 NOVEL 존재 여부 (0/1) - 소프트 삭제(IS_DELETED=1)된 작품은 없는 것으로 본다 */
    int existsNovel(@Param("novelId") Long novelId);

    /** 해당 회원 소유 NOVEL 여부 (0/1) */
    int isNovelOwner(@Param("memberId") Long memberId, @Param("novelId") Long novelId);
}
