package com.ha.writerfilm.settlement;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ha.writerfilm.common.security.SecurityUtil;
import com.ha.writerfilm.export.ExportFileNames;
import com.ha.writerfilm.settlement.dto.ContractOptionDto;
import com.ha.writerfilm.settlement.dto.PaymentStatusRequest;
import com.ha.writerfilm.settlement.dto.SettlementDto;
import com.ha.writerfilm.settlement.dto.SettlementRequest;
import com.ha.writerfilm.settlement.dto.SettlementSummaryDto;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

/**
 * 출판사별 정산 관리 API (설계서 5.11).
 *
 * <pre>
 * GET    /api/settlements/contract-options          정산 입력용 계약 목록
 * GET    /api/settlements?year=&month=&publisherId=&novelId=&status=
 * POST   /api/settlements                           201
 * PUT    /api/settlements/{id}
 * PUT    /api/settlements/{id}/payment-status       {paymentStatus, paidDate} 지급 상태만 변경
 * DELETE /api/settlements/{id}                      204
 * GET    /api/settlements/summary?year=             연간 수익 통계
 * GET    /api/settlements/export?(목록과 같은 조건)   XLSX 다운로드
 * </pre>
 */
@Slf4j
@RestController
@RequestMapping("/api/settlements")
public class SettlementController {
    static final String XLSX_CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final SettlementService service;

    public SettlementController(SettlementService service) {
        this.service = service;
    }

    @GetMapping("/contract-options")
    public List<ContractOptionDto> contractOptions() {
        return service.getContractOptions(SecurityUtil.currentMemberId());
    }

    @GetMapping
    public List<SettlementDto> list(@RequestParam(name = "year", required = false) Integer year,
            @RequestParam(name = "month", required = false) Integer month,
            @RequestParam(name = "publisherId", required = false) Long publisherId,
            @RequestParam(name = "novelId", required = false) Long novelId,
            @RequestParam(name = "status", required = false) String status) {
        return service.getSettlements(SecurityUtil.currentMemberId(),
                SettlementFilter.of(year, month, publisherId, novelId, status));
    }

    @PostMapping
    public ResponseEntity<SettlementDto> create(@RequestBody SettlementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(SecurityUtil.currentMemberId(), request));
    }

    @PutMapping("/{settlementId}")
    public SettlementDto update(@PathVariable("settlementId") Long settlementId,
            @RequestBody SettlementRequest request) {
        return service.update(SecurityUtil.currentMemberId(), settlementId, request);
    }

    @PutMapping("/{settlementId}/payment-status")
    public SettlementDto changePaymentStatus(@PathVariable("settlementId") Long settlementId,
            @RequestBody PaymentStatusRequest request) {
        return service.changePaymentStatus(SecurityUtil.currentMemberId(), settlementId, request);
    }

    @DeleteMapping("/{settlementId}")
    public ResponseEntity<Void> delete(@PathVariable("settlementId") Long settlementId) {
        service.delete(SecurityUtil.currentMemberId(), settlementId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/summary")
    public SettlementSummaryDto summary(@RequestParam(name = "year", required = false) Integer year) {
        if (year != null) {
            SettlementRules.checkYear(year);
        }
        return service.getSummary(SecurityUtil.currentMemberId(), year);
    }

    @GetMapping("/export")
    public void export(@RequestParam(name = "year", required = false) Integer year,
            @RequestParam(name = "month", required = false) Integer month,
            @RequestParam(name = "publisherId", required = false) Long publisherId,
            @RequestParam(name = "novelId", required = false) Long novelId,
            @RequestParam(name = "status", required = false) String status, HttpServletResponse response)
            throws IOException {
        // 검증·조회는 응답을 쓰기 전에 끝내 오류를 일반 JSON 오류 응답으로 돌려준다
        SettlementService.ExportPlan plan = service.prepareExport(SecurityUtil.currentMemberId(),
                SettlementFilter.of(year, month, publisherId, novelId, status));
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(XLSX_CONTENT_TYPE);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, ExportFileNames.contentDisposition(plan.fileName()));
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setHeader("X-Content-Type-Options", "nosniff");
        try {
            service.writeExport(plan, response.getOutputStream());
        } catch (IOException | RuntimeException e) {
            log.warn("정산 엑셀 내보내기 중 오류: {}", e.toString());
            throw e;
        }
    }
}
