package com.ha.writerfilm.mail;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.mail.dto.MailDto;
import com.ha.writerfilm.mail.dto.MailPage;
import com.ha.writerfilm.mail.dto.MailRequest;
import com.ha.writerfilm.publisher.PublisherMapper;

@Service
public class MailServiceImpl implements MailService {
    private final MailMapper mapper;
    private final PublisherMapper publisherMapper;
    private final NovelAccessValidator novelAccess;
    private final MailFileStorage storage;

    public MailServiceImpl(MailMapper mapper, PublisherMapper publisherMapper, NovelAccessValidator novelAccess,
            MailFileStorage storage) {
        this.mapper = mapper;
        this.publisherMapper = publisherMapper;
        this.novelAccess = novelAccess;
        this.storage = storage;
    }

    @Override
    @Transactional(readOnly = true)
    public MailPage search(MailSearch search) {
        int total = mapper.count(search);
        List<MailDto> items = total == 0 || search.getStartRow() >= total ? List.of()
                : mapper.search(search).stream().map(MailRow::toDto).toList();
        return new MailPage(items, total, search.getPage(), search.getSize());
    }

    @Override
    @Transactional(readOnly = true)
    public MailDto get(Long memberId, Long mailId) {
        MailDto dto = load(memberId, mailId).toDto();
        dto.setFiles(mapper.findFiles(mailId).stream().map(MailFileRow::toDto).toList());
        return dto;
    }

    /**
     * 생성. 출판사는 회원 소유여야 하고(아니면 404) 행을 잠가 출판사 삭제와 직렬화한다.
     * 작품을 연결하면 회원 소유이고 삭제되지 않은 작품이어야 한다(없으면 404, 다른 회원 403).
     */
    @Override
    @Transactional
    public MailDto create(Long memberId, MailRequest request) {
        MailRow row = MailRules.validate(request);
        lockPublisher(memberId, row.getPublisherId());
        novelAccess.checkOwnerIfPresent(memberId, row.getNovelId());
        mapper.insert(row);
        return get(memberId, row.getMailId());
    }

    /** 수정. 작품 연결을 바꿀 때만 작품을 검사한다 (이미 연결된 작품이 삭제되었어도 다른 항목은 고칠 수 있게) */
    @Override
    @Transactional
    public MailDto update(Long memberId, Long mailId, MailRequest request) {
        MailRow row = MailRules.validate(request);
        lockMail(memberId, mailId);
        MailRow current = load(memberId, mailId);
        if (!Objects.equals(current.getPublisherId(), row.getPublisherId())) {
            lockPublisher(memberId, row.getPublisherId());
        }
        if (!Objects.equals(current.getNovelId(), row.getNovelId())) {
            novelAccess.checkOwnerIfPresent(memberId, row.getNovelId());
        }
        row.setMailId(mailId);
        mapper.update(row);
        return get(memberId, mailId);
    }

    @Override
    @Transactional
    public MailDto updateStatus(Long memberId, Long mailId, String processStatus) {
        String status = MailRules.code(processStatus, MailRules.PROCESS_STATUSES, "처리 상태", true);
        lockMail(memberId, mailId);
        mapper.updateStatus(mailId, status);
        return get(memberId, mailId);
    }

    @Override
    @Transactional
    public void delete(Long memberId, Long mailId) {
        lockMail(memberId, mailId);
        List<String> keys = mapper.findFileKeys(mailId);
        mapper.delete(mailId);
        storage.deleteAfterCommit(memberId, keys);
    }

    private void lockPublisher(Long memberId, Long publisherId) {
        if (publisherMapper.lockPublisher(memberId, publisherId) == null) {
            throw ApiException.notFound("출판사를 찾을 수 없습니다.");
        }
    }

    private void lockMail(Long memberId, Long mailId) {
        if (mailId == null || mapper.lockMail(memberId, mailId) == null) {
            throw notFound();
        }
    }

    private MailRow load(Long memberId, Long mailId) {
        MailRow row = mailId == null ? null : mapper.findOne(memberId, mailId);
        if (row == null) {
            throw notFound();
        }
        return row;
    }

    static ApiException notFound() {
        return ApiException.notFound("메일 기록을 찾을 수 없습니다.");
    }
}
