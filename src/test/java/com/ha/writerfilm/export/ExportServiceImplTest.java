package com.ha.writerfilm.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.export.dto.ExportChapter;
import com.ha.writerfilm.export.dto.ExportHistoryItem;
import com.ha.writerfilm.export.dto.ExportRequest;

class ExportServiceImplTest {

    /** DB 없이 쓰는 가짜 매퍼 */
    private static final class FakeMapper implements ExportMapper {
        final List<String> inserted = new ArrayList<>();
        long contentLength = 100;
        boolean failInsert;
        int historyLimit;

        @Override
        public String findNovelTitle(Long novelId) {
            return "작품";
        }

        @Override
        public List<ExportChapter> findChapters(Long novelId) {
            return List.of(new ExportChapter(1L, 1, "하나", null, contentLength),
                    new ExportChapter(2L, 2, "둘", null, contentLength));
        }

        @Override
        public ExportChapter findChapterWithContent(Long novelId, Long chapterId) {
            return new ExportChapter(chapterId, chapterId.intValue(), "회차" + chapterId, "<p>본문 " + chapterId + "</p>");
        }

        @Override
        public int insertHistory(Long novelId, String fileType) {
            if (failInsert) {
                throw new IllegalStateException("db down");
            }
            inserted.add(novelId + ":" + fileType);
            return 1;
        }

        @Override
        public List<ExportHistoryItem> findRecentHistory(Long novelId, int limit) {
            historyLimit = limit;
            return List.of();
        }
    }

    private static final class FakeValidator extends NovelAccessValidator {
        int checks;

        FakeValidator() {
            super(null);
        }

        @Override
        public void checkOwner(Long memberId, Long novelId) {
            checks++;
            if (!Long.valueOf(7L).equals(memberId)) {
                throw ApiException.forbidden("x");
            }
        }
    }

    private final FakeMapper mapper = new FakeMapper();
    private final FakeValidator validator = new FakeValidator();
    private final ExportServiceImpl service = new ExportServiceImpl(mapper, validator,
            List.of(new TxtManuscriptWriter(), new DocxManuscriptWriter(), new PdfManuscriptWriter()));

    private static ExportRequest request(String format, boolean split) {
        ExportRequest r = new ExportRequest();
        r.setFormat(format);
        r.setSplitFiles(split);
        return r;
    }

    @Test
    void recordsHistoryOncePerExport() throws IOException {
        for (String format : new String[] { "TXT", "DOCX", "PDF" }) {
            ExportPlan plan = service.prepare(7L, 3L, request(format, false));
            service.write(plan, new ByteArrayOutputStream());
        }
        ExportPlan split = service.prepare(7L, 3L, request("DOCX", true));
        assertEquals(ManuscriptPackager.ZIP_CONTENT_TYPE, split.contentType());
        service.write(split, new ByteArrayOutputStream());
        assertEquals(List.of("3:TXT", "3:DOCX", "3:PDF", "3:DOCX"), mapper.inserted);
    }

    @Test
    void contentTypesAndFileNames() {
        ExportPlan docx = service.prepare(7L, 3L, request("DOCX", false));
        assertEquals(DocxManuscriptWriter.CONTENT_TYPE, docx.contentType());
        assertEquals("작품_전체원고.docx", docx.fileName());
        ExportPlan pdf = service.prepare(7L, 3L, request("pdf", false));
        assertEquals("application/pdf", pdf.contentType());
        assertEquals("작품_전체원고.pdf", pdf.fileName());
    }

    @Test
    void historyFailureDoesNotFailExport() throws IOException {
        mapper.failInsert = true;
        ExportPlan plan = service.prepare(7L, 3L, request("TXT", false));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        service.write(plan, out);
        assertTrue(out.size() > 0);
    }

    @Test
    void noHistoryWhenValidationFails() {
        assertThrows(ApiException.class, () -> service.prepare(8L, 3L, request("PDF", false)));
        ExportRequest bad = request("PDF", false);
        bad.setFontSize(30.0);
        assertThrows(ApiException.class, () -> service.prepare(7L, 3L, bad));
        assertTrue(mapper.inserted.isEmpty());
    }

    @Test
    void documentSizeLimit() {
        // 회차 2개 합계가 PDF 제한을 넘으면 분리 여부와 상관없이 400
        mapper.contentLength = ExportServiceImpl.MAX_PDF_CHARS / 2 + 1;
        ApiException e = assertThrows(ApiException.class, () -> service.prepare(7L, 3L, request("PDF", false)));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertThrows(ApiException.class, () -> service.prepare(7L, 3L, request("PDF", true)));
        service.prepare(7L, 3L, request("DOCX", false));
        service.prepare(7L, 3L, request("TXT", false));

        // DOCX: 한 파일이면 합계, 회차별 분리면 회차 하나 기준
        mapper.contentLength = ExportServiceImpl.MAX_DOCX_CHARS / 2 + 1;
        assertThrows(ApiException.class, () -> service.prepare(7L, 3L, request("DOCX", false)));
        service.prepare(7L, 3L, request("DOCX", true));
        mapper.contentLength = ExportServiceImpl.MAX_DOCX_CHARS + 1;
        assertThrows(ApiException.class, () -> service.prepare(7L, 3L, request("DOCX", true)));
        service.prepare(7L, 3L, request("TXT", true)); // TXT는 제한 없음
    }

    @Test
    void recentHistoryChecksOwner() {
        service.recentHistory(7L, 3L);
        assertEquals(ExportServiceImpl.HISTORY_LIMIT, mapper.historyLimit);
        assertEquals(20, mapper.historyLimit);
        assertThrows(ApiException.class, () -> service.recentHistory(8L, 3L));
        assertEquals(2, validator.checks);
    }
}
