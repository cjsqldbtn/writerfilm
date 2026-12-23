package com.ha.writerfilm.mail.dto;

import java.util.List;

/** 업로드 결과: 이번에 올린 파일과 업로드 후 메일의 전체 첨부 목록 */
public record MailFileUploadResult(List<MailFileDto> uploaded, List<MailFileDto> files) {
}
