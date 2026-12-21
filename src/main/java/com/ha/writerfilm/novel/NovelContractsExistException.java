package com.ha.writerfilm.novel;

import java.util.List;

import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.novel.dto.NovelContractDto;

import lombok.Getter;

/** 출판 계약이 등록된 작품을 확인(confirm=true) 없이 삭제하려 함 [N5] */
@Getter
public class NovelContractsExistException extends ApiException {
    public static final String CODE = "CONTRACTS_EXIST";

    private final transient List<NovelContractDto> contracts;

    public NovelContractsExistException(List<NovelContractDto> contracts) {
        super(HttpStatus.CONFLICT, "출판 계약이 등록된 작품입니다. 삭제해도 계약·정산 기록은 보존됩니다. 정말 삭제하시겠습니까?");
        this.contracts = List.copyOf(contracts);
    }
}
