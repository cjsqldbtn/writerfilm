package com.ha.writerfilm.settlement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.PaneInformation;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import com.ha.writerfilm.settlement.dto.SettlementSummaryDto;

/** 만든 XLSX 바이트를 POI로 다시 읽어 시트·머리글·값·서식을 확인한다 */
class SettlementXlsxWriterTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 22);

    private static SettlementRow row(String month, String publisher, long publisherId, String novel, long novelId,
            String gross, String deduction, String net, String status, LocalDate due, LocalDate paid, String memo,
            boolean deleted) {
        SettlementRow r = new SettlementRow();
        r.setSettlementId(publisherId * 100 + novelId);
        r.setContractId(publisherId * 10 + novelId);
        r.setSettlementMonth(month);
        r.setPublisherId(publisherId);
        r.setPublisherName(publisher);
        r.setNovelId(novelId);
        r.setNovelTitle(novel);
        r.setNovelDeleted(deleted ? 1 : 0);
        r.setRoyaltyRate(new BigDecimal("12.50"));
        r.setGrossAmount(new BigDecimal(gross));
        r.setDeductionAmount(new BigDecimal(deduction));
        r.setNetAmount(new BigDecimal(net));
        r.setPaymentStatus(status);
        r.setPaymentDueDate(due);
        r.setPaidDate(paid);
        r.setMemo(memo);
        return r;
    }

    private static List<SettlementRow> rows() {
        return List.of(
                row("2026-11", "A 출판사", 1, "작품 A", 1, "1000000", "300000", "700000", "PAID",
                        LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 9), "11월분", false),
                row("2026-10", "B 출판사", 2, "작품 B", 2, "500000", "0", "500000", "PENDING", null, null, null, true));
    }

    private static XSSFWorkbook roundTrip(List<SettlementRow> rows, SettlementSummaryDto summary) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        SettlementXlsxWriter.write(rows, summary, out);
        return new XSSFWorkbook(new ByteArrayInputStream(out.toByteArray()));
    }

    private static String text(Sheet s, int r, int c) {
        return new DataFormatter().formatCellValue(s.getRow(r).getCell(c));
    }

    @Test
    void listSheetHasHeadersValuesFormatsAndTotals() throws Exception {
        try (XSSFWorkbook wb = roundTrip(rows(), null)) {
            assertEquals(1, wb.getNumberOfSheets());
            Sheet s = wb.getSheet("정산 내역");
            assertNotNull(s);

            Row header = s.getRow(0);
            for (int i = 0; i < SettlementXlsxWriter.LIST_HEADERS.length; i++) {
                assertEquals(SettlementXlsxWriter.LIST_HEADERS[i], header.getCell(i).getStringCellValue());
                assertTrue(wb.getFontAt(header.getCell(i).getCellStyle().getFontIndex()).getBold());
            }
            assertEquals("정산 월", header.getCell(0).getStringCellValue());
            assertEquals("메모", header.getCell(10).getStringCellValue());

            PaneInformation pane = s.getPaneInformation();
            assertNotNull(pane);
            assertTrue(pane.isFreezePane());
            assertEquals(1, pane.getHorizontalSplitPosition());

            assertEquals("2026-11", text(s, 1, 0));
            assertEquals("A 출판사", text(s, 1, 1));
            assertEquals("작품 A", text(s, 1, 2));
            assertEquals(12.5, s.getRow(1).getCell(3).getNumericCellValue());
            Cell gross = s.getRow(1).getCell(4);
            assertEquals(1000000.0, gross.getNumericCellValue());
            assertEquals("#,##0", gross.getCellStyle().getDataFormatString());
            assertEquals("1,000,000", text(s, 1, 4));
            assertEquals("700,000", text(s, 1, 6));
            assertEquals("지급 완료", text(s, 1, 7));
            assertEquals("2026-12-10", text(s, 1, 8));
            assertEquals("2026-12-09", text(s, 1, 9));
            assertEquals(LocalDate.of(2026, 12, 9), s.getRow(1).getCell(9).getLocalDateTimeCellValue().toLocalDate());
            assertEquals("11월분", text(s, 1, 10));

            assertEquals("작품 B (삭제된 작품)", text(s, 2, 2));
            assertEquals("지급 예정", text(s, 2, 7));
            assertEquals("", text(s, 2, 8));

            assertEquals("합계", text(s, 3, 0));
            assertEquals("2건", text(s, 3, 1));
            assertEquals(1500000.0, s.getRow(3).getCell(4).getNumericCellValue());
            assertEquals(300000.0, s.getRow(3).getCell(5).getNumericCellValue());
            assertEquals(1200000.0, s.getRow(3).getCell(6).getNumericCellValue());
            assertTrue(s.getColumnWidth(10) > s.getColumnWidth(0));
        }
    }

    @Test
    void summarySheetWhenYearGiven() throws Exception {
        List<SettlementRow> rows = rows();
        SettlementSummaryDto summary = SettlementSummaryCalculator.summarize(2026, rows, null, TODAY);
        try (XSSFWorkbook wb = roundTrip(rows, summary)) {
            assertEquals(2, wb.getNumberOfSheets());
            Sheet s = wb.getSheet("연간 요약");
            assertNotNull(s);
            assertEquals("2026년 정산 요약 (정산 월 기준)", text(s, 0, 0));
            assertEquals("월별", text(s, 2, 0));
            assertEquals("월", text(s, 3, 0));
            assertEquals("실수령액", text(s, 3, 3));
            assertEquals("1월", text(s, 4, 0));
            // 10월 = 4 + 9
            assertEquals("10월", text(s, 13, 0));
            assertEquals(500000.0, s.getRow(13).getCell(3).getNumericCellValue());
            assertEquals(500000.0, s.getRow(13).getCell(5).getNumericCellValue());
            assertEquals("11월", text(s, 14, 0));
            assertEquals(700000.0, s.getRow(14).getCell(4).getNumericCellValue());
            assertEquals("합계", text(s, 16, 0));
            assertEquals(1200000.0, s.getRow(16).getCell(3).getNumericCellValue());
            assertEquals(2.0, s.getRow(16).getCell(6).getNumericCellValue());

            assertEquals("출판사별", text(s, 18, 0));
            assertEquals("출판사", text(s, 19, 0));
            assertEquals("A 출판사", text(s, 20, 0));
            assertEquals("B 출판사", text(s, 21, 0));
            assertEquals("작품별", text(s, 23, 0));
            assertEquals("작품 A", text(s, 25, 0));
            assertEquals("작품 B (삭제된 작품)", text(s, 26, 0));
        }
    }

    @Test
    void emptyListStillWritesHeaderAndZeroTotals() throws Exception {
        SettlementSummaryDto summary = SettlementSummaryCalculator.summarize(2026, List.of(), null, TODAY);
        try (XSSFWorkbook wb = roundTrip(List.of(), summary)) {
            Sheet s = wb.getSheet("정산 내역");
            assertEquals("정산 월", text(s, 0, 0));
            assertEquals("합계", text(s, 1, 0));
            assertEquals("0건", text(s, 1, 1));
            assertEquals(0.0, s.getRow(1).getCell(6).getNumericCellValue());
            assertNull(s.getRow(2));
            assertEquals("정산 내역이 없습니다.", text(wb.getSheet("연간 요약"), 20, 0));
        }
    }
}
