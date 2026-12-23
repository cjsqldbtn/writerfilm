package com.ha.writerfilm.mail;

import java.time.LocalDateTime;

import com.ha.writerfilm.mail.dto.MailDto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** PUBLISHER_MAIL 행 + 표시용 출판사명·작품명·첨부 수 */
@Getter
@Setter
@NoArgsConstructor
public class MailRow {
    private Long mailId;
    private Long publisherId;
    private Long novelId;
    private String contactName;
    private String emailAddress;
    private String mailType;
    private String direction;
    private String subject;
    private LocalDateTime mailAt;
    private String processStatus;
    private String memo;
    private LocalDateTime createdAt;

    /* 조회 전용 */
    private String publisherName;
    /** 출판사에 유효(ACTIVE) 계약이 있음 (작품 필터가 있으면 그 작품 계약 기준) 0/1 */
    private Integer publisherContracted;
    private String novelTitle;
    private Integer novelDeleted;
    private Integer fileCount;

    public MailDto toDto() {
        MailDto d = new MailDto();
        d.setMailId(mailId);
        d.setPublisherId(publisherId);
        d.setPublisherName(publisherName);
        d.setPublisherContracted(publisherContracted != null && publisherContracted == 1);
        d.setNovelId(novelId);
        d.setNovelTitle(novelTitle);
        d.setNovelDeleted(novelDeleted != null && novelDeleted == 1);
        d.setContactName(contactName);
        d.setEmailAddress(emailAddress);
        d.setMailType(mailType);
        d.setDirection(direction);
        d.setSubject(subject);
        d.setMailAt(mailAt);
        d.setProcessStatus(processStatus);
        d.setMemo(memo);
        d.setCreatedAt(createdAt);
        d.setFileCount(fileCount == null ? 0 : fileCount);
        return d;
    }
}
