package com.ha.writerfilm.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.export.dto.ExportChapter;
import com.ha.writerfilm.export.dto.ExportRequest;

class ExportOptionsTest {

    @Test
    void defaults() {
        ExportOptions o = ExportOptions.from(null);
        assertEquals(ExportFormat.TXT, o.format());
        assertFalse(o.splitFiles());
        assertTrue(o.includeTitles());
        assertTrue(o.bom());
        assertEquals("{novel}_전체원고", o.fileNamePattern());

        ExportRequest r = new ExportRequest();
        r.setSplitFiles(true);
        r.setFileNamePattern("   ");
        assertEquals("{no3}_{title}", ExportOptions.from(r).fileNamePattern());
    }

    @Test
    void explicitValues() {
        ExportRequest r = new ExportRequest();
        r.setFormat("txt");
        r.setIncludeTitles(false);
        r.setBom(false);
        r.setFileNamePattern(" {novel} ");
        ExportOptions o = ExportOptions.from(r);
        assertFalse(o.includeTitles());
        assertFalse(o.bom());
        assertEquals("{novel}", o.fileNamePattern());
    }

    @Test
    void formatParsing() {
        assertEquals(ExportFormat.DOCX, ExportFormat.parse("docx"));
        ApiException e = assertThrows(ApiException.class, () -> ExportFormat.parse("hwp"));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @Test
    void invalidPatterns() {
        ExportRequest r = new ExportRequest();
        r.setFileNamePattern("x".repeat(201));
        assertThrows(ApiException.class, () -> ExportOptions.from(r));

        ExportRequest split = new ExportRequest();
        split.setSplitFiles(true);
        split.setFileNamePattern("{novel}");
        assertThrows(ApiException.class, () -> ExportOptions.from(split));
    }

    private static ExportChapter ch(long id, int no) {
        return new ExportChapter(id, no, "t" + no, null);
    }

    @Test
    void selectChapters() {
        List<ExportChapter> all = List.of(ch(10, 1), ch(30, 2), ch(20, 3));
        assertEquals(all, ExportServiceImpl.selectChapters(all, null));
        assertEquals(all, ExportServiceImpl.selectChapters(all, List.of()));
        // 요청 순서와 상관없이 회차 번호 순, 중복 무시
        List<ExportChapter> picked = ExportServiceImpl.selectChapters(all, List.of(20L, 10L, 20L));
        assertEquals(List.of(10L, 20L), picked.stream().map(ExportChapter::getChapterId).toList());
    }

    @Test
    void selectChaptersRejectsForeignOrEmpty() {
        List<ExportChapter> all = List.of(ch(10, 1));
        ApiException e = assertThrows(ApiException.class, () -> ExportServiceImpl.selectChapters(all, List.of(10L, 99L)));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertThrows(ApiException.class, () -> ExportServiceImpl.selectChapters(List.of(), null));
        assertThrows(ApiException.class,
                () -> ExportServiceImpl.selectChapters(all, java.util.Arrays.asList(10L, null)));
    }
}
