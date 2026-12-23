package com.ha.writerfilm.settlement;

import java.io.IOException;
import java.io.OutputStream;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.settlement.dto.ContractOptionDto;
import com.ha.writerfilm.settlement.dto.PaymentStatusRequest;
import com.ha.writerfilm.settlement.dto.SettlementDto;
import com.ha.writerfilm.settlement.dto.SettlementRequest;
import com.ha.writerfilm.settlement.dto.SettlementSummaryDto;

@Service
public class SettlementServiceImpl implements SettlementService {
    static final String DUPLICATE_MESSAGE = "같은 계약에 같은 정산 월의 내역이 이미 있습니다.";
    static final String NOT_FOUND_MESSAGE = "정산 내역을 찾을 수 없습니다.";
    static final String CONTRACT_NOT_FOUND_MESSAGE = "계약을 찾을 수 없습니다.";

    private final SettlementMapper mapper;
    private final Clock clock;

    public SettlementServiceImpl(SettlementMapper mapper, Clock clock) {
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContractOptionDto> getContractOptions(Long memberId) {
        return mapper.findContractOptions(memberId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SettlementDto> getSettlements(Long memberId, SettlementFilter filter) {
        return mapper.findList(memberId, filter).stream().map(SettlementRow::toDto).toList();
    }

    /** 등록: 회원의 계약(삭제되지 않은 작품)만, 같은 계약·같은 월은 409 */
    @Override
    @Transactional
    public SettlementDto create(Long memberId, SettlementRequest request) {
        SettlementRow row = SettlementRules.validate(request, today());
        requireContract(memberId, row.getContractId());
        checkDuplicate(row, null);
        try {
            mapper.insert(row);
        } catch (DuplicateKeyException e) {
            throw ApiException.conflict(DUPLICATE_MESSAGE);
        }
        return load(memberId, row.getSettlementId()).toDto();
    }

    /**
     * 수정: 계약을 바꾸면 새 계약도 회원 것이고 작품이 삭제되지 않아야 한다.
     * 계약을 그대로 두면 작품이 삭제된 뒤에도 지급 상태 등을 고칠 수 있다.
     */
    @Override
    @Transactional
    public SettlementDto update(Long memberId, Long settlementId, SettlementRequest request) {
        SettlementRow row = SettlementRules.validate(request, today());
        SettlementRow current = load(memberId, settlementId);
        if (!Objects.equals(current.getContractId(), row.getContractId())) {
            requireContract(memberId, row.getContractId());
        }
        row.setSettlementId(settlementId);
        checkDuplicate(row, settlementId);
        try {
            if (mapper.update(row) == 0) {
                throw ApiException.notFound(NOT_FOUND_MESSAGE);
            }
        } catch (DuplicateKeyException e) {
            throw ApiException.conflict(DUPLICATE_MESSAGE);
        }
        return load(memberId, settlementId).toDto();
    }

    @Override
    @Transactional
    public void delete(Long memberId, Long settlementId) {
        load(memberId, settlementId);
        mapper.delete(settlementId);
    }

    @Override
    @Transactional
    public SettlementDto changePaymentStatus(Long memberId, Long settlementId, PaymentStatusRequest request) {
        if (request == null || request.getPaymentStatus() == null || request.getPaymentStatus().isBlank()) {
            throw ApiException.badRequest("지급 상태를 지정해 주세요.");
        }
        String status = SettlementRules.status(request.getPaymentStatus());
        LocalDate paidDate = SettlementRules.paidDate(status, request.getPaidDate(), today());
        load(memberId, settlementId);
        if (mapper.updatePaymentStatus(settlementId, status, paidDate) == 0) {
            throw ApiException.notFound(NOT_FOUND_MESSAGE);
        }
        return load(memberId, settlementId).toDto();
    }

    @Override
    @Transactional(readOnly = true)
    public SettlementSummaryDto getSummary(Long memberId, Integer year) {
        LocalDate today = today();
        int y = year != null ? year : today.getYear();
        SettlementFilter filter = SettlementFilter.ofYear(y);
        List<SettlementRow> rows = mapper.findList(memberId, filter);
        List<SettlementRow> pending = mapper.findPendingDue(memberId,
                today.plusDays(SettlementSummaryCalculator.UPCOMING_DAYS));
        return SettlementSummaryCalculator.summarize(y, rows, pending, today);
    }

    @Override
    @Transactional(readOnly = true)
    public ExportPlan prepareExport(Long memberId, SettlementFilter filter) {
        List<SettlementRow> rows = mapper.findList(memberId, filter);
        SettlementSummaryDto summary = filter.getYear() == null ? null
                : SettlementSummaryCalculator.summarize(filter.getYear(), rows, null, today());
        return new ExportPlan(fileName(filter), rows, summary);
    }

    @Override
    public void writeExport(ExportPlan plan, OutputStream out) throws IOException {
        SettlementXlsxWriter.write(plan.rows(), plan.summary(), out);
    }

    /** 정산_2026.xlsx / 정산_2026-11.xlsx / 정산_전체.xlsx */
    static String fileName(SettlementFilter filter) {
        if (filter.getMonthKey() != null) {
            return "정산_" + filter.getMonthKey() + ".xlsx";
        }
        if (filter.getYear() != null) {
            return "정산_" + filter.getYear() + ".xlsx";
        }
        return "정산_전체.xlsx";
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    /** 다른 회원의 계약이나 삭제된 작품의 계약은 존재 여부를 드러내지 않도록 404 */
    private ContractOptionDto requireContract(Long memberId, Long contractId) {
        ContractOptionDto contract = mapper.findContract(memberId, contractId);
        if (contract == null) {
            throw ApiException.notFound(CONTRACT_NOT_FOUND_MESSAGE);
        }
        return contract;
    }

    private void checkDuplicate(SettlementRow row, Long excludeId) {
        if (mapper.countDuplicate(row.getContractId(), row.getSettlementMonth(), excludeId) > 0) {
            throw ApiException.conflict(DUPLICATE_MESSAGE);
        }
    }

    private SettlementRow load(Long memberId, Long settlementId) {
        SettlementRow row = settlementId == null ? null : mapper.findOne(memberId, settlementId);
        if (row == null) {
            throw ApiException.notFound(NOT_FOUND_MESSAGE);
        }
        return row;
    }
}
