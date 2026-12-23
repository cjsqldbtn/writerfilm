package com.ha.writerfilm.publisher;

import java.util.List;
import java.util.Objects;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.publisher.dto.ContractDto;
import com.ha.writerfilm.publisher.dto.ContractRequest;

@Service
public class ContractServiceImpl implements ContractService {
    private final ContractMapper mapper;
    private final PublisherMapper publisherMapper;
    private final NovelAccessValidator novelAccess;

    public ContractServiceImpl(ContractMapper mapper, PublisherMapper publisherMapper,
            NovelAccessValidator novelAccess) {
        this.mapper = mapper;
        this.publisherMapper = publisherMapper;
        this.novelAccess = novelAccess;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContractDto> getContracts(Long memberId, Long publisherId, Long novelId) {
        return mapper.findContracts(memberId, publisherId, novelId).stream().map(ContractRow::toDto).toList();
    }

    /** 출판사: 회원 소유(아니면 404, 행 잠금). 작품: 회원 소유이고 삭제되지 않아야 한다(없으면 404, 다른 회원 403) */
    @Override
    @Transactional
    public ContractDto create(Long memberId, ContractRequest request) {
        ContractRow row = ContractRules.validate(request);
        lockPublisher(memberId, row.getPublisherId());
        novelAccess.checkOwner(memberId, row.getNovelId());
        mapper.insert(row);
        return load(memberId, row.getContractId()).toDto();
    }

    /**
     * 수정. 작품을 바꿀 때만 작품 검사를 한다 - 소프트 삭제된 작품의 기존 계약도 상태(종료 등)는 고칠 수 있어야 한다.
     */
    @Override
    @Transactional
    public ContractDto update(Long memberId, Long contractId, ContractRequest request) {
        ContractRow row = ContractRules.validate(request);
        lockContract(memberId, contractId);
        ContractRow current = load(memberId, contractId);
        lockPublisher(memberId, row.getPublisherId());
        if (!Objects.equals(current.getNovelId(), row.getNovelId())) {
            novelAccess.checkOwner(memberId, row.getNovelId());
        }
        row.setContractId(contractId);
        mapper.update(row);
        return load(memberId, contractId).toDto();
    }

    @Override
    @Transactional
    public void delete(Long memberId, Long contractId) {
        lockContract(memberId, contractId);
        int settlements = mapper.countSettlements(contractId);
        if (settlements > 0) {
            throw settlementsExist(settlements);
        }
        try {
            mapper.delete(contractId);
        } catch (DataIntegrityViolationException e) {
            // 확인과 삭제 사이에 정산이 등록된 경우 (FK_SETTLE_CONTRACT)
            throw settlementsExist(mapper.countSettlements(contractId));
        }
    }

    private static ApiException settlementsExist(int count) {
        return ApiException.conflict("정산 기록" + (count > 0 ? " " + count + "건" : "")
                + "이 등록된 계약입니다. 정산 기록을 먼저 삭제해 주세요.");
    }

    private void lockPublisher(Long memberId, Long publisherId) {
        if (publisherMapper.lockPublisher(memberId, publisherId) == null) {
            throw ApiException.notFound("출판사를 찾을 수 없습니다.");
        }
    }

    private void lockContract(Long memberId, Long contractId) {
        if (contractId == null || mapper.lockContract(memberId, contractId) == null) {
            throw notFound();
        }
    }

    private ContractRow load(Long memberId, Long contractId) {
        ContractRow row = mapper.findOne(memberId, contractId);
        if (row == null) {
            throw notFound();
        }
        return row;
    }

    private static ApiException notFound() {
        return ApiException.notFound("계약을 찾을 수 없습니다.");
    }
}
