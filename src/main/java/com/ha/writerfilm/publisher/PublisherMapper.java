package com.ha.writerfilm.publisher;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** PUBLISHER (모든 조회·변경은 회원 범위로 제한) */
@Mapper
public interface PublisherMapper {
    /** 회원의 출판사 + 메일 기록 수 (이름순) */
    List<PublisherRow> findByMember(@Param("memberId") Long memberId);

    PublisherRow findOne(@Param("memberId") Long memberId, @Param("publisherId") Long publisherId);

    /** 회원 소유 출판사 행 잠금 (SELECT ... FOR UPDATE). 없거나 다른 회원 것이면 null */
    Long lockPublisher(@Param("memberId") Long memberId, @Param("publisherId") Long publisherId);

    /** 같은 회원의 같은 이름(앞뒤 공백 제거, 대소문자 무시) 개수 */
    int countByName(@Param("memberId") Long memberId, @Param("nameKey") String nameKey,
            @Param("excludeId") Long excludeId);

    int insert(PublisherRow row);

    int update(PublisherRow row);

    int delete(@Param("memberId") Long memberId, @Param("publisherId") Long publisherId);

    int countContracts(@Param("publisherId") Long publisherId);

    int countMails(@Param("publisherId") Long publisherId);

    /** 출판사의 모든 메일 첨부 파일 저장 키 (출판사 삭제 시 디스크 파일 정리용) */
    List<String> findFileKeys(@Param("publisherId") Long publisherId);
}
