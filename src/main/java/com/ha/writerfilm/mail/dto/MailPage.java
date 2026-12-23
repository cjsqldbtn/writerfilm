package com.ha.writerfilm.mail.dto;

import java.util.List;

/** 메일 기록 목록 한 페이지 (page는 1부터) */
public record MailPage(List<MailDto> items, int total, int page, int size) {
}
