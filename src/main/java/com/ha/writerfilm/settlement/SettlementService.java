package com.ha.writerfilm.settlement;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

import com.ha.writerfilm.settlement.dto.ContractOptionDto;
import com.ha.writerfilm.settlement.dto.PaymentStatusRequest;
import com.ha.writerfilm.settlement.dto.SettlementDto;
import com.ha.writerfilm.settlement.dto.SettlementRequest;
import com.ha.writerfilm.settlement.dto.SettlementSummaryDto;

/** 출판사별 정산 관리 (설계서 5.11). 모든 작업은 로그인한 회원의 출판사·작품 계약으로 제한된다. */
public interface SettlementService {

    List<ContractOptionDto> getContractOptions(Long memberId);

    List<SettlementDto> getSettlements(Long memberId, SettlementFilter filter);

    SettlementDto create(Long memberId, SettlementRequest request);

    SettlementDto update(Long memberId, Long settlementId, SettlementRequest request);

    void delete(Long memberId, Long settlementId);

    /** 지급 상태만 변경 (PAID: 지급일 없으면 오늘, PENDING: 지급일 비움) */
    SettlementDto changePaymentStatus(Long memberId, Long settlementId, PaymentStatusRequest request);

    /** 연간 수익 통계 (year가 null이면 올해) */
    SettlementSummaryDto getSummary(Long memberId, Integer year);

    /** 엑셀 내보내기 준비 (검증·조회). 응답을 쓰기 전에 호출해 오류를 JSON으로 돌려줄 수 있게 한다 */
    ExportPlan prepareExport(Long memberId, SettlementFilter filter);

    void writeExport(ExportPlan plan, OutputStream out) throws IOException;

    /** 내려받을 파일 이름, 내역 행, 연간 요약(연도 지정 시) */
    record ExportPlan(String fileName, List<SettlementRow> rows, SettlementSummaryDto summary) {
    }
}
