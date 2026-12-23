package com.ha.writerfilm.settlement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.settlement.dto.ContractOptionDto;
import com.ha.writerfilm.settlement.dto.PaymentStatusRequest;
import com.ha.writerfilm.settlement.dto.SettlementDto;
import com.ha.writerfilm.settlement.dto.SettlementRequest;
import com.ha.writerfilm.settlement.dto.SettlementSummaryDto;

/** DB 없이 메모리 매퍼(동적 프록시)로 소유 범위·중복·요약 규칙을 검증한다. */
class SettlementServiceImplTest {
    private static final long MEMBER = 1L;
    private static final long OTHER = 2L;
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 22);

    /** contractId → (소유 회원, 계약 정보, 작품 삭제 여부) */
    private record Contract(long memberId, ContractOptionDto dto, boolean novelDeleted) {
    }

    private final Map<Long, Contract> contracts = new HashMap<>();
    private final Map<Long, SettlementRow> table = new TreeMap<>();
    private long seq = 0;
    private boolean raiseDuplicateOnInsert = false;
    private SettlementServiceImpl service;

    @BeforeEach
    void setUp() {
        contract(100L, MEMBER, 1L, "A 출판사", 11L, "작품 A", "10.00", false);
        contract(101L, MEMBER, 2L, "B 출판사", 12L, "작품 B", "15.50", false);
        contract(102L, MEMBER, 1L, "A 출판사", 13L, "삭제된 작품", "10.00", true);
        contract(200L, OTHER, 3L, "C 출판사", 21L, "남의 작품", "10.00", false);

        SettlementMapper mapper = (SettlementMapper) Proxy.newProxyInstance(SettlementMapper.class.getClassLoader(),
                new Class<?>[] { SettlementMapper.class }, (p, m, args) -> switch (m.getName()) {
                    case "findContractOptions" -> contracts.values().stream()
                            .filter(c -> c.memberId == (Long) args[0] && !c.novelDeleted).map(Contract::dto)
                            .toList();
                    case "findContract" -> {
                        Contract c = contracts.get(args[1]);
                        yield c != null && c.memberId == (Long) args[0] && !c.novelDeleted ? c.dto : null;
                    }
                    case "findList" -> filter((Long) args[0], (SettlementFilter) args[1]);
                    case "findOne" -> {
                        SettlementRow r = table.get(args[1]);
                        yield r != null && owner(r) == (Long) args[0] ? joined(r) : null;
                    }
                    case "findPendingDue" -> table.values().stream()
                            .filter(r -> owner(r) == (Long) args[0] && !r.isPaid() && r.getPaymentDueDate() != null
                                    && !r.getPaymentDueDate().isAfter((LocalDate) args[1]))
                            .map(this::joined).toList();
                    case "countDuplicate" -> (int) table.values().stream()
                            .filter(r -> r.getContractId().equals(args[0]) && r.getSettlementMonth().equals(args[1])
                                    && (args[2] == null || !r.getSettlementId().equals(args[2])))
                            .count();
                    case "insert" -> {
                        if (raiseDuplicateOnInsert) {
                            throw new DuplicateKeyException("UK_SETTLE_CONTRACT_MONTH");
                        }
                        SettlementRow r = (SettlementRow) args[0];
                        r.setSettlementId(++seq);
                        table.put(r.getSettlementId(), r);
                        yield 1;
                    }
                    case "update" -> {
                        SettlementRow r = (SettlementRow) args[0];
                        yield table.replace(r.getSettlementId(), r) == null ? 0 : 1;
                    }
                    case "updatePaymentStatus" -> {
                        SettlementRow r = table.get(args[0]);
                        if (r == null) {
                            yield 0;
                        }
                        r.setPaymentStatus((String) args[1]);
                        r.setPaidDate((LocalDate) args[2]);
                        yield 1;
                    }
                    case "delete" -> table.remove(args[0]) == null ? 0 : 1;
                    default -> throw new UnsupportedOperationException(m.getName());
                });
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneId.of("Asia/Seoul")).toInstant(), ZoneId.of("Asia/Seoul"));
        service = new SettlementServiceImpl(mapper, clock);
    }

    private void contract(long id, long member, long publisherId, String publisherName, long novelId, String title,
            String rate, boolean deleted) {
        ContractOptionDto d = new ContractOptionDto();
        d.setContractId(id);
        d.setPublisherId(publisherId);
        d.setPublisherName(publisherName);
        d.setNovelId(novelId);
        d.setNovelTitle(title);
        d.setRoyaltyRate(new BigDecimal(rate));
        d.setContractStatus("ACTIVE");
        d.setContractDate(LocalDate.of(2026, 1, 1));
        contracts.put(id, new Contract(member, d, deleted));
    }

    private long owner(SettlementRow r) {
        return contracts.get(r.getContractId()).memberId;
    }

    private SettlementRow joined(SettlementRow r) {
        Contract c = contracts.get(r.getContractId());
        SettlementRow j = new SettlementRow();
        j.setSettlementId(r.getSettlementId());
        j.setContractId(r.getContractId());
        j.setSettlementMonth(r.getSettlementMonth());
        j.setGrossAmount(r.getGrossAmount());
        j.setDeductionAmount(r.getDeductionAmount());
        j.setNetAmount(r.getNetAmount());
        j.setPaymentStatus(r.getPaymentStatus());
        j.setPaymentDueDate(r.getPaymentDueDate());
        j.setPaidDate(r.getPaidDate());
        j.setMemo(r.getMemo());
        j.setPublisherId(c.dto.getPublisherId());
        j.setPublisherName(c.dto.getPublisherName());
        j.setNovelId(c.dto.getNovelId());
        j.setNovelTitle(c.dto.getNovelTitle());
        j.setNovelDeleted(c.novelDeleted ? 1 : 0);
        j.setRoyaltyRate(c.dto.getRoyaltyRate());
        j.setContractStatus(c.dto.getContractStatus());
        return j;
    }

    private List<SettlementRow> filter(long memberId, SettlementFilter f) {
        return table.values().stream().filter(r -> owner(r) == memberId).map(this::joined)
                .filter(r -> f.getMonthKey() == null || r.getSettlementMonth().equals(f.getMonthKey()))
                .filter(r -> f.getYearPrefix() == null || r.getSettlementMonth().startsWith(f.getYearPrefix()))
                .filter(r -> f.getPublisherId() == null || r.getPublisherId().equals(f.getPublisherId()))
                .filter(r -> f.getNovelId() == null || r.getNovelId().equals(f.getNovelId()))
                .filter(r -> f.getStatus() == null || r.getPaymentStatus().equals(f.getStatus()))
                .sorted(Comparator.comparing(SettlementRow::getSettlementMonth).reversed()
                        .thenComparing(SettlementRow::getPublisherName).thenComparing(SettlementRow::getNovelTitle))
                .toList();
    }

    private static SettlementRequest req(long contractId, String month, String gross, String deduction) {
        SettlementRequest r = new SettlementRequest();
        r.setContractId(contractId);
        r.setSettlementMonth(month);
        r.setGrossAmount(new BigDecimal(gross));
        r.setDeductionAmount(new BigDecimal(deduction));
        return r;
    }

    private static HttpStatus status(Runnable r) {
        return assertThrows(ApiException.class, r::run).getStatus();
    }

    @Test
    void createReturnsJoinedDtoWithDefaultNet() {
        SettlementDto d = service.create(MEMBER, req(100L, "2026-11", "1000000", "300000"));
        assertEquals(new BigDecimal("700000.00"), d.getNetAmount());
        assertEquals("A 출판사", d.getPublisherName());
        assertEquals("작품 A", d.getNovelTitle());
        assertEquals(new BigDecimal("10.00"), d.getRoyaltyRate());
        assertEquals("PENDING", d.getPaymentStatus());
    }

    @Test
    void contractMustBeOwnedAndNovelNotDeleted() {
        assertEquals(HttpStatus.NOT_FOUND, status(() -> service.create(MEMBER, req(200L, "2026-11", "1", "0"))));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> service.create(MEMBER, req(102L, "2026-11", "1", "0"))));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> service.create(MEMBER, req(999L, "2026-11", "1", "0"))));
        assertTrue(table.isEmpty());
    }

    @Test
    void duplicateContractMonthIsConflict() {
        service.create(MEMBER, req(100L, "2026-11", "1000", "0"));
        assertEquals(HttpStatus.CONFLICT, status(() -> service.create(MEMBER, req(100L, "2026-11", "2000", "0"))));
        // 다른 월, 다른 계약은 가능
        service.create(MEMBER, req(100L, "2026-10", "1000", "0"));
        service.create(MEMBER, req(101L, "2026-11", "1000", "0"));
    }

    @Test
    void duplicateKeyFromDbRaceIsConflict() {
        raiseDuplicateOnInsert = true;
        assertEquals(HttpStatus.CONFLICT, status(() -> service.create(MEMBER, req(100L, "2026-11", "1000", "0"))));
    }

    @Test
    void updateKeepsOwnMonthButRejectsMovingOntoAnother() {
        SettlementDto a = service.create(MEMBER, req(100L, "2026-11", "1000", "0"));
        service.create(MEMBER, req(100L, "2026-10", "1000", "0"));
        SettlementDto same = service.update(MEMBER, a.getSettlementId(), req(100L, "2026-11", "5000", "1000"));
        assertEquals(new BigDecimal("4000.00"), same.getNetAmount());
        assertEquals(HttpStatus.CONFLICT,
                status(() -> service.update(MEMBER, a.getSettlementId(), req(100L, "2026-10", "1", "0"))));
    }

    @Test
    void otherMembersSettlementIsNotFound() {
        SettlementDto a = service.create(MEMBER, req(100L, "2026-11", "1000", "0"));
        assertEquals(HttpStatus.NOT_FOUND,
                status(() -> service.update(OTHER, a.getSettlementId(), req(200L, "2026-11", "1", "0"))));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> service.delete(OTHER, a.getSettlementId())));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> service.delete(MEMBER, null)));
        assertEquals(1, table.size());
        service.delete(MEMBER, a.getSettlementId());
        assertTrue(table.isEmpty());
    }

    @Test
    void settlementOfDeletedNovelCanStillBeUpdatedWithoutChangingContract() {
        SettlementRow row = SettlementRules.validate(req(102L, "2026-05", "1000", "0"), TODAY);
        row.setSettlementId(++seq);
        table.put(row.getSettlementId(), row);

        SettlementRequest paid = req(102L, "2026-05", "1000", "0");
        paid.setPaymentStatus("PAID");
        SettlementDto d = service.update(MEMBER, row.getSettlementId(), paid);
        assertEquals("PAID", d.getPaymentStatus());
        assertEquals(TODAY, d.getPaidDate());
        assertTrue(d.isNovelDeleted());

        // 다른 회원 계약으로 옮기기는 404
        assertEquals(HttpStatus.NOT_FOUND,
                status(() -> service.update(MEMBER, row.getSettlementId(), req(200L, "2026-05", "1", "0"))));
    }

    @Test
    void togglePaidThenPendingClearsPaidDate() {
        SettlementDto a = service.create(MEMBER, req(100L, "2026-11", "1000", "0"));
        SettlementRequest paid = req(100L, "2026-11", "1000", "0");
        paid.setPaymentStatus("PAID");
        assertEquals(TODAY, service.update(MEMBER, a.getSettlementId(), paid).getPaidDate());
        SettlementRequest pending = req(100L, "2026-11", "1000", "0");
        pending.setPaymentStatus("PENDING");
        pending.setPaidDate(TODAY);
        assertNull(service.update(MEMBER, a.getSettlementId(), pending).getPaidDate());
    }

    @Test
    void changePaymentStatusKeepsOtherFields() {
        SettlementRequest r = req(100L, "2026-11", "1000", "200");
        r.setNetAmount(new BigDecimal("500"));
        r.setMemo("메모");
        SettlementDto a = service.create(MEMBER, r);

        PaymentStatusRequest paid = new PaymentStatusRequest();
        paid.setPaymentStatus("PAID");
        SettlementDto d = service.changePaymentStatus(MEMBER, a.getSettlementId(), paid);
        assertEquals("PAID", d.getPaymentStatus());
        assertEquals(TODAY, d.getPaidDate());
        assertEquals(new BigDecimal("500.00"), d.getNetAmount());
        assertEquals("메모", d.getMemo());

        paid.setPaidDate(LocalDate.of(2026, 12, 1));
        assertEquals(LocalDate.of(2026, 12, 1),
                service.changePaymentStatus(MEMBER, a.getSettlementId(), paid).getPaidDate());

        PaymentStatusRequest pending = new PaymentStatusRequest();
        pending.setPaymentStatus("pending");
        pending.setPaidDate(TODAY);
        assertNull(service.changePaymentStatus(MEMBER, a.getSettlementId(), pending).getPaidDate());

        assertEquals(HttpStatus.BAD_REQUEST,
                status(() -> service.changePaymentStatus(MEMBER, a.getSettlementId(), new PaymentStatusRequest())));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> service.changePaymentStatus(OTHER, a.getSettlementId(), paid)));
    }

    @Test
    void listFiltersAndScopesToMember() {
        service.create(MEMBER, req(100L, "2026-11", "1000", "0"));
        service.create(MEMBER, req(101L, "2026-11", "2000", "0"));
        service.create(MEMBER, req(100L, "2025-12", "3000", "0"));
        SettlementRow other = SettlementRules.validate(req(200L, "2026-11", "9", "0"), TODAY);
        other.setSettlementId(++seq);
        table.put(other.getSettlementId(), other);

        assertEquals(3, service.getSettlements(MEMBER, SettlementFilter.of(null, null, null, null, null)).size());
        assertEquals(2, service.getSettlements(MEMBER, SettlementFilter.ofYear(2026)).size());
        assertEquals(1, service.getSettlements(MEMBER, SettlementFilter.of(2026, 11, 2L, null, null)).size());
        assertEquals(0, service.getSettlements(MEMBER, SettlementFilter.of(2026, 11, null, null, "PAID")).size());
        assertEquals(1, service.getSettlements(OTHER, SettlementFilter.of(null, null, null, null, null)).size());
    }

    @Test
    void summaryAggregatesYearMonthsPublishersNovelsAndUpcoming() {
        SettlementRequest a = req(100L, "2026-11", "1000000", "300000");
        a.setPaymentStatus("PAID");
        service.create(MEMBER, a);
        SettlementRequest b = req(101L, "2026-11", "500000", "100000");
        b.setPaymentDueDate(TODAY.plusDays(10));
        service.create(MEMBER, b);
        SettlementRequest c = req(100L, "2026-03", "200000", "0");
        c.setPaymentDueDate(TODAY.minusDays(5));
        service.create(MEMBER, c);
        SettlementRequest farFuture = req(101L, "2026-10", "100", "0");
        farFuture.setPaymentDueDate(TODAY.plusDays(31));
        service.create(MEMBER, farFuture);
        SettlementRequest lastYear = req(100L, "2025-12", "999", "0");
        lastYear.setPaymentDueDate(TODAY.minusDays(40));
        service.create(MEMBER, lastYear);

        SettlementSummaryDto s = service.getSummary(MEMBER, 2026);
        assertEquals(2026, s.year());
        assertEquals(4, s.totals().getCount());
        assertEquals(0, new BigDecimal("1700100").compareTo(s.totals().getGross()));
        assertEquals(0, new BigDecimal("1300100").compareTo(s.totals().getNet()));
        assertEquals(0, new BigDecimal("700000").compareTo(s.totals().getPaidNet()));
        assertEquals(0, new BigDecimal("600100").compareTo(s.totals().getPendingNet()));
        assertEquals(12, s.months().size());
        assertEquals(0, new BigDecimal("1100000").compareTo(s.months().get(10).getNet()));
        assertEquals(0, new BigDecimal("200000").compareTo(s.months().get(2).getNet()));
        assertEquals(0, s.months().get(0).getCount());

        assertEquals(2, s.byPublisher().size());
        assertEquals("A 출판사", s.byPublisher().get(0).getPublisherName());
        assertEquals(0, new BigDecimal("900000").compareTo(s.byPublisher().get(0).getNet()));
        assertEquals(2, s.byNovel().size());

        // 연도와 관계없이 지난 건 + 30일 안, 예정일 순
        assertEquals(3, s.upcoming().size());
        assertEquals("2025-12", s.upcoming().get(0).settlementMonth());
        assertTrue(s.upcoming().get(0).overdue());
        assertEquals(-40, s.upcoming().get(0).daysUntilDue());
        assertEquals("2026-03", s.upcoming().get(1).settlementMonth());
        assertEquals(10, s.upcoming().get(2).daysUntilDue());
        assertFalse(s.upcoming().get(2).overdue());

        // 연도 생략 → 올해
        assertEquals(2026, service.getSummary(MEMBER, null).year());
    }

    @Test
    void exportPlanFileNamesAndSummary() throws Exception {
        service.create(MEMBER, req(100L, "2026-11", "1000", "0"));
        SettlementService.ExportPlan year = service.prepareExport(MEMBER, SettlementFilter.ofYear(2026));
        assertEquals("정산_2026.xlsx", year.fileName());
        assertEquals(1, year.rows().size());
        assertEquals(1, year.summary().totals().getCount());
        assertTrue(year.summary().upcoming().isEmpty());

        assertEquals("정산_2026-11.xlsx",
                service.prepareExport(MEMBER, SettlementFilter.of(2026, 11, null, null, null)).fileName());
        SettlementService.ExportPlan all = service.prepareExport(MEMBER, SettlementFilter.of(null, null, null, null, null));
        assertEquals("정산_전체.xlsx", all.fileName());
        assertNull(all.summary());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        service.writeExport(year, out);
        assertTrue(out.size() > 0);
    }
}
