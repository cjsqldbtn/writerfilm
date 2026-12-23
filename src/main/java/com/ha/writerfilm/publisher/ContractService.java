package com.ha.writerfilm.publisher;

import java.util.List;

import com.ha.writerfilm.publisher.dto.ContractDto;
import com.ha.writerfilm.publisher.dto.ContractRequest;

/** 출판 계약 (설계서 5.10, PUBLISHER_CONTRACT). 출판사 소유자 = 로그인한 회원으로 제한된다. */
public interface ContractService {

    List<ContractDto> getContracts(Long memberId, Long publisherId, Long novelId);

    ContractDto create(Long memberId, ContractRequest request);

    ContractDto update(Long memberId, Long contractId, ContractRequest request);

    /** 정산 기록이 있으면 409 */
    void delete(Long memberId, Long contractId);
}
