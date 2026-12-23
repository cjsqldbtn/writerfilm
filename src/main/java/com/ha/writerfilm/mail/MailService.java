package com.ha.writerfilm.mail;

import com.ha.writerfilm.mail.dto.MailDto;
import com.ha.writerfilm.mail.dto.MailPage;
import com.ha.writerfilm.mail.dto.MailRequest;

/** 메일 정리함 (설계서 5.10). 모든 작업은 로그인한 회원의 출판사 메일 기록으로 제한된다. */
public interface MailService {

    MailPage search(MailSearch search);

    /** 상세 (첨부 파일 목록 포함) */
    MailDto get(Long memberId, Long mailId);

    MailDto create(Long memberId, MailRequest request);

    MailDto update(Long memberId, Long mailId, MailRequest request);

    MailDto updateStatus(Long memberId, Long mailId, String processStatus);

    /** 메일 기록과 첨부 파일 삭제 (디스크 파일은 커밋 후 삭제) */
    void delete(Long memberId, Long mailId);
}
