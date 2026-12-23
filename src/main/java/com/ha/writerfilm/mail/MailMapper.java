package com.ha.writerfilm.mail;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** PUBLISHER_MAIL, PUBLISHER_MAIL_FILE (출판사 소유자 = 회원 범위로 제한) */
@Mapper
public interface MailMapper {
    /** 검색 조건에 맞는 한 페이지 (메일 일시 또는 등록일시 최신순) */
    List<MailRow> search(MailSearch search);

    int count(MailSearch search);

    MailRow findOne(@Param("memberId") Long memberId, @Param("mailId") Long mailId);

    /** 회원 소유 메일 행과 그 출판사 행을 함께 잠근다 (SELECT ... FOR UPDATE). 없으면 null */
    Long lockMail(@Param("memberId") Long memberId, @Param("mailId") Long mailId);

    int insert(MailRow row);

    int update(MailRow row);

    int updateStatus(@Param("mailId") Long mailId, @Param("processStatus") String processStatus);

    int delete(@Param("mailId") Long mailId);

    /* ---- 첨부 파일 ---- */

    List<MailFileRow> findFiles(@Param("mailId") Long mailId);

    int countFiles(@Param("mailId") Long mailId);

    List<String> findFileKeys(@Param("mailId") Long mailId);

    /** 회원 소유(파일 → 메일 → 출판사 → 회원) 첨부 파일. 없으면 null */
    MailFileRow findFile(@Param("memberId") Long memberId, @Param("mailFileId") Long mailFileId);

    int insertFile(MailFileRow row);

    int deleteFile(@Param("mailFileId") Long mailFileId);
}
