package com.ha.writerfilm.publisher;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.mail.MailFileStorage;
import com.ha.writerfilm.publisher.dto.PublisherDto;
import com.ha.writerfilm.publisher.dto.PublisherRequest;

@Service
public class PublisherServiceImpl implements PublisherService {
    private final PublisherMapper mapper;
    private final ContractMapper contractMapper;
    private final MailFileStorage storage;

    public PublisherServiceImpl(PublisherMapper mapper, ContractMapper contractMapper, MailFileStorage storage) {
        this.mapper = mapper;
        this.contractMapper = contractMapper;
        this.storage = storage;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublisherDto> getPublishers(Long memberId, Long novelId, ContractFilter filter) {
        List<PublisherRow> publishers = mapper.findByMember(memberId);
        List<ContractRow> contracts = contractMapper.findContracts(memberId, null, novelId);
        return PublisherAssembler.assemble(publishers, contracts, filter == null ? ContractFilter.ALL : filter);
    }

    /** 같은 회원 안에서 같은 이름(공백·대소문자 무시)은 409. 동시 요청은 UX_PUBLISHER_NAME이 막는다 */
    @Override
    @Transactional
    public PublisherDto create(Long memberId, PublisherRequest request) {
        PublisherRow row = PublisherRules.validate(request);
        checkNameUnique(memberId, row.getPublisherName(), null);
        row.setMemberId(memberId);
        mapper.insert(row);
        return single(memberId, row.getPublisherId());
    }

    @Override
    @Transactional
    public PublisherDto update(Long memberId, Long publisherId, PublisherRequest request) {
        PublisherRow row = PublisherRules.validate(request);
        lock(memberId, publisherId);
        checkNameUnique(memberId, row.getPublisherName(), publisherId);
        row.setPublisherId(publisherId);
        row.setMemberId(memberId);
        if (mapper.update(row) == 0) {
            throw notFound();
        }
        return single(memberId, publisherId);
    }

    /**
     * 출판사 행을 잠근 뒤(같은 출판사에 메일·계약을 넣는 요청과 직렬화) 계약 여부를 확인한다.
     * 메일 기록·첨부 메타데이터는 FK CASCADE로 지워지므로 저장 키를 먼저 모아 두고 커밋 후 디스크에서 지운다.
     */
    @Override
    @Transactional
    public void delete(Long memberId, Long publisherId) {
        lock(memberId, publisherId);
        int contracts = mapper.countContracts(publisherId);
        if (contracts > 0) {
            throw ApiException.conflict("출판 계약 " + contracts + "건이 등록된 출판사입니다. 계약을 먼저 삭제해 주세요.");
        }
        List<String> keys = mapper.findFileKeys(publisherId);
        if (mapper.delete(memberId, publisherId) == 0) {
            throw notFound();
        }
        storage.deleteAfterCommit(memberId, keys);
    }

    private PublisherDto single(Long memberId, Long publisherId) {
        PublisherRow row = mapper.findOne(memberId, publisherId);
        if (row == null) {
            throw notFound();
        }
        List<ContractRow> contracts = contractMapper.findContracts(memberId, publisherId, null);
        return PublisherAssembler.assemble(List.of(row), contracts, ContractFilter.ALL).get(0);
    }

    /** 다른 회원의 출판사는 존재 여부를 드러내지 않도록 404 */
    private void lock(Long memberId, Long publisherId) {
        if (publisherId == null || mapper.lockPublisher(memberId, publisherId) == null) {
            throw notFound();
        }
    }

    private void checkNameUnique(Long memberId, String name, Long excludeId) {
        if (mapper.countByName(memberId, PublisherRules.nameKey(name), excludeId) > 0) {
            throw ApiException.conflict("같은 이름의 출판사가 이미 있습니다: " + name);
        }
    }

    private static ApiException notFound() {
        return ApiException.notFound("출판사를 찾을 수 없습니다.");
    }
}
