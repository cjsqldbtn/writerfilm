package com.ha.writerfilm.settlement;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.ha.writerfilm.settlement.dto.AmountTotals;
import com.ha.writerfilm.settlement.dto.MonthTotals;
import com.ha.writerfilm.settlement.dto.NovelTotals;
import com.ha.writerfilm.settlement.dto.PublisherTotals;
import com.ha.writerfilm.settlement.dto.SettlementSummaryDto;

/**
 * 정산 엑셀(XLSX) 작성 (설계서 5.11 엑셀 다운로드).
 * 시트 "정산 내역"(항상) + "연간 요약"(연도를 지정한 경우).
 * 열 너비는 autoSizeColumn(AWT 글꼴 필요) 대신 고정 값으로 둔다. 합계는 수식이 아닌 계산 값이다.
 */
public final class SettlementXlsxWriter {
    public static final String SHEET_LIST = "정산 내역";
    public static final String SHEET_SUMMARY = "연간 요약";
    public static final String[] LIST_HEADERS = { "정산 월", "출판사", "작품", "배분율(%)", "총매출", "공제액", "실수령액",
            "지급 상태", "지급 예정일", "지급일", "메모" };
    static final String[] TOTAL_HEADERS = { "총매출", "공제액", "실수령액", "지급 완료", "지급 예정", "건수" };
    /** 열 너비 (문자 수 기준) */
    private static final int[] LIST_WIDTHS = { 10, 20, 28, 10, 16, 16, 16, 11, 12, 12, 40 };

    private SettlementXlsxWriter() {
    }

    public static String statusLabel(String status) {
        return SettlementRules.STATUS_PAID.equals(status) ? "지급 완료" : "지급 예정";
    }

    /**
     * @param summary 연간 요약 (null이면 요약 시트를 만들지 않는다)
     */
    public static void write(List<SettlementRow> rows, SettlementSummaryDto summary, OutputStream out)
            throws IOException {
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Styles st = new Styles(wb);
            writeList(wb, st, rows);
            if (summary != null) {
                writeSummary(wb, st, summary);
            }
            wb.write(out);
        }
        out.flush();
    }

    private static void writeList(XSSFWorkbook wb, Styles st, List<SettlementRow> rows) {
        Sheet sheet = wb.createSheet(SHEET_LIST);
        header(sheet.createRow(0), LIST_HEADERS, st.header);
        sheet.createFreezePane(0, 1);
        for (int i = 0; i < LIST_WIDTHS.length; i++) {
            sheet.setColumnWidth(i, LIST_WIDTHS[i] * 256);
        }

        AmountTotals totals = new AmountTotals();
        int r = 1;
        for (SettlementRow s : rows) {
            Row row = sheet.createRow(r++);
            text(row, 0, s.getSettlementMonth(), st.center);
            text(row, 1, s.getPublisherName(), null);
            text(row, 2, s.isNovelDeletedFlag() ? s.getNovelTitle() + " (삭제된 작품)" : s.getNovelTitle(), null);
            number(row, 3, s.getRoyaltyRate(), st.rate);
            number(row, 4, s.getGrossAmount(), st.amount);
            number(row, 5, s.getDeductionAmount(), st.amount);
            number(row, 6, s.getNetAmount(), st.amount);
            text(row, 7, statusLabel(s.getPaymentStatus()), st.center);
            date(row, 8, s.getPaymentDueDate(), st.date);
            date(row, 9, s.getPaidDate(), st.date);
            text(row, 10, s.getMemo(), null);
            totals.add(s.getGrossAmount(), s.getDeductionAmount(), s.getNetAmount(), s.isPaid());
        }

        Row total = sheet.createRow(r);
        text(total, 0, "합계", st.totalLabel);
        text(total, 1, rows.size() + "건", st.totalLabel);
        text(total, 2, null, st.totalLabel);
        text(total, 3, null, st.totalLabel);
        number(total, 4, totals.getGross(), st.totalAmount);
        number(total, 5, totals.getDeduction(), st.totalAmount);
        number(total, 6, totals.getNet(), st.totalAmount);
        for (int c = 7; c < LIST_HEADERS.length; c++) {
            text(total, c, null, st.totalLabel);
        }
    }

    private static void writeSummary(XSSFWorkbook wb, Styles st, SettlementSummaryDto summary) {
        Sheet sheet = wb.createSheet(SHEET_SUMMARY);
        sheet.setColumnWidth(0, 28 * 256);
        for (int i = 1; i <= TOTAL_HEADERS.length; i++) {
            sheet.setColumnWidth(i, (i == TOTAL_HEADERS.length ? 8 : 16) * 256);
        }
        int r = 0;
        text(sheet.createRow(r++), 0, summary.year() + "년 정산 요약 (정산 월 기준)", st.title);
        r++;

        text(sheet.createRow(r++), 0, "월별", st.section);
        header(sheet.createRow(r++), "월", st.header);
        for (MonthTotals m : summary.months()) {
            r = totalsRow(sheet, r, m.getMonth() + "월", m, st, false);
        }
        r = totalsRow(sheet, r, "합계", summary.totals(), st, true);
        r++;

        text(sheet.createRow(r++), 0, "출판사별", st.section);
        header(sheet.createRow(r++), "출판사", st.header);
        for (PublisherTotals p : summary.byPublisher()) {
            r = totalsRow(sheet, r, p.getPublisherName(), p, st, false);
        }
        if (summary.byPublisher().isEmpty()) {
            text(sheet.createRow(r++), 0, "정산 내역이 없습니다.", null);
        }
        r++;

        text(sheet.createRow(r++), 0, "작품별", st.section);
        header(sheet.createRow(r++), "작품", st.header);
        for (NovelTotals n : summary.byNovel()) {
            r = totalsRow(sheet, r, n.isNovelDeleted() ? n.getNovelTitle() + " (삭제된 작품)" : n.getNovelTitle(), n, st,
                    false);
        }
        if (summary.byNovel().isEmpty()) {
            text(sheet.createRow(r++), 0, "정산 내역이 없습니다.", null);
        }
    }

    private static void header(Row row, String first, CellStyle style) {
        String[] all = new String[TOTAL_HEADERS.length + 1];
        all[0] = first;
        System.arraycopy(TOTAL_HEADERS, 0, all, 1, TOTAL_HEADERS.length);
        header(row, all, style);
    }

    private static int totalsRow(Sheet sheet, int r, String label, AmountTotals t, Styles st, boolean total) {
        Row row = sheet.createRow(r);
        CellStyle amount = total ? st.totalAmount : st.amount;
        text(row, 0, label, total ? st.totalLabel : null);
        number(row, 1, t.getGross(), amount);
        number(row, 2, t.getDeduction(), amount);
        number(row, 3, t.getNet(), amount);
        number(row, 4, t.getPaidNet(), amount);
        number(row, 5, t.getPendingNet(), amount);
        Cell c = row.createCell(6);
        c.setCellValue(t.getCount());
        c.setCellStyle(total ? st.totalAmount : st.amount);
        return r + 1;
    }

    private static void header(Row row, String[] headers, CellStyle style) {
        for (int i = 0; i < headers.length; i++) {
            Cell c = row.createCell(i);
            c.setCellValue(headers[i]);
            c.setCellStyle(style);
        }
    }

    private static void text(Row row, int col, String value, CellStyle style) {
        Cell c = row.createCell(col);
        if (value != null) {
            c.setCellValue(value);
        }
        if (style != null) {
            c.setCellStyle(style);
        }
    }

    private static void number(Row row, int col, BigDecimal value, CellStyle style) {
        Cell c = row.createCell(col);
        if (value != null) {
            c.setCellValue(value.doubleValue());
        }
        c.setCellStyle(style);
    }

    private static void date(Row row, int col, LocalDate value, CellStyle style) {
        Cell c = row.createCell(col);
        if (value != null) {
            c.setCellValue(value);
        }
        c.setCellStyle(style);
    }

    /** 통합 문서 안에서 재사용하는 셀 스타일 */
    private static final class Styles {
        final CellStyle header;
        final CellStyle center;
        final CellStyle amount;
        final CellStyle rate;
        final CellStyle date;
        final CellStyle totalLabel;
        final CellStyle totalAmount;
        final CellStyle title;
        final CellStyle section;

        Styles(XSSFWorkbook wb) {
            short amountFmt = wb.createDataFormat().getFormat("#,##0");
            short rateFmt = wb.createDataFormat().getFormat("0.00");
            short dateFmt = wb.createDataFormat().getFormat("yyyy-mm-dd");

            Font bold = wb.createFont();
            bold.setBold(true);
            Font big = wb.createFont();
            big.setBold(true);
            big.setFontHeightInPoints((short) 14);

            header = wb.createCellStyle();
            header.setFont(bold);
            header.setAlignment(HorizontalAlignment.CENTER);
            header.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            header.setBorderBottom(BorderStyle.THIN);

            center = wb.createCellStyle();
            center.setAlignment(HorizontalAlignment.CENTER);

            amount = wb.createCellStyle();
            amount.setDataFormat(amountFmt);

            rate = wb.createCellStyle();
            rate.setDataFormat(rateFmt);

            date = wb.createCellStyle();
            date.setDataFormat(dateFmt);
            date.setAlignment(HorizontalAlignment.CENTER);

            totalLabel = wb.createCellStyle();
            totalLabel.setFont(bold);
            totalLabel.setBorderTop(BorderStyle.THIN);

            totalAmount = wb.createCellStyle();
            totalAmount.setFont(bold);
            totalAmount.setDataFormat(amountFmt);
            totalAmount.setBorderTop(BorderStyle.THIN);

            title = wb.createCellStyle();
            title.setFont(big);

            section = wb.createCellStyle();
            section.setFont(bold);
        }
    }
}
