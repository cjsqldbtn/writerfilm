package com.ha.writerfilm.novel.dto;

import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 작품 삭제 확인(409 CONTRACTS_EXIST)에 함께 내려주는 출판 계약 요약 [N5] */
@Getter
@Setter
@NoArgsConstructor
public class NovelContractDto {
    private Long contractId;
    private String publisherName;
    private LocalDate contractDate;
    /** NEGOTIATING, ACTIVE, ENDED, CANCELLED */
    private String contractStatus;
}
