package com.ha.writerfilm.mail;

import java.time.LocalDateTime;

import com.ha.writerfilm.mail.dto.MailFileDto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** PUBLISHER_MAIL_FILE 행 */
@Getter
@Setter
@NoArgsConstructor
public class MailFileRow {
    private Long mailFileId;
    private Long mailId;
    private String originalFileName;
    /** UUID 문자열 (확장자 없음). 응답으로 내보내지 않는다 */
    private String storedFileKey;
    private String contentType;
    private Long fileSize;
    private LocalDateTime uploadedAt;

    public MailFileDto toDto() {
        MailFileDto d = new MailFileDto();
        d.setMailFileId(mailFileId);
        d.setMailId(mailId);
        d.setOriginalFileName(originalFileName);
        d.setContentType(contentType);
        d.setFileSize(fileSize == null ? 0 : fileSize);
        d.setUploadedAt(uploadedAt);
        return d;
    }
}
