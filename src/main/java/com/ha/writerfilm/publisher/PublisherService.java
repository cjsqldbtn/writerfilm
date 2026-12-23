package com.ha.writerfilm.publisher;

import java.util.List;

import com.ha.writerfilm.publisher.dto.PublisherDto;
import com.ha.writerfilm.publisher.dto.PublisherRequest;

/** 출판사 관리 (설계서 5.10). 모든 작업은 로그인한 회원의 출판사로 제한된다. */
public interface PublisherService {

    /**
     * 출판사 목록. novelId가 있으면 그 작품의 계약만 기준으로 계약 상태를 계산하고, filter로 거른다.
     */
    List<PublisherDto> getPublishers(Long memberId, Long novelId, ContractFilter filter);

    PublisherDto create(Long memberId, PublisherRequest request);

    PublisherDto update(Long memberId, Long publisherId, PublisherRequest request);

    /** 계약이 있으면 409. 메일 기록·첨부 파일은 함께 삭제된다 (디스크 파일은 커밋 후 삭제) */
    void delete(Long memberId, Long publisherId);
}
