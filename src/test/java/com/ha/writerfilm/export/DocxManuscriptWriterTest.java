package com.ha.writerfilm.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.UnderlinePatterns;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.junit.jupiter.api.Test;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageMar;

import com.ha.writerfilm.export.dto.ExportChapter;
import com.ha.writerfilm.export.dto.ExportRequest;

class DocxManuscriptWriterTest {
    private final DocxManuscriptWriter writer = new DocxManuscriptWriter();

    private byte[] lastBytes;

    private XWPFDocument docx(List<ExportChapter> chapters, ExportOptions options) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writer.write("시험 작품", chapters, options, out);
        lastBytes = out.toByteArray();
        return new XWPFDocument(new ByteArrayInputStream(lastBytes));
    }

    /** 마지막으로 만든 DOCX의 word/styles.xml */
    private String stylesXml() throws IOException {
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(lastBytes))) {
            ZipEntry e;
            while ((e = zip.getNextEntry()) != null) {
                if (e.getName().equals("word/styles.xml")) {
                    return new String(zip.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                }
            }
        }
        throw new AssertionError("styles.xml 없음");
    }

    private static XWPFParagraph find(XWPFDocument doc, String text) {
        return doc.getParagraphs().stream().filter(p -> p.getText().contains(text)).findFirst()
                .orElseThrow(() -> new AssertionError("문단 없음: " + text));
    }

    private static XWPFRun run(XWPFParagraph p, String text) {
        return p.getRuns().stream().filter(r -> text.equals(r.text())).findFirst()
                .orElseThrow(() -> new AssertionError("런 없음: " + text + " in " + p.getText()));
    }

    @Test
    void mapsParagraphsAndInlineFormatting() throws IOException {
        try (XWPFDocument doc = docx(ExportSamples.chapters(), ExportSamples.options("DOCX"))) {
            assertEquals("시험 작품", doc.getProperties().getCoreProperties().getTitle());

            XWPFParagraph title1 = find(doc, "첫번째 만남");
            assertEquals("Heading1", title1.getStyle());
            assertFalse(title1.isPageBreak(), "첫 회차는 쪽 나눔 없음");
            XWPFParagraph title2 = find(doc, "운명의 시작");
            assertEquals("Heading1", title2.getStyle());
            assertTrue(title2.isPageBreak(), "두 번째 회차부터 앞에서 쪽 나눔");

            XWPFParagraph p1 = find(doc, "비가 내리는 밤이었다");
            assertEquals("비가 내리는 밤이었다. 그녀는 천천히 문을 열었다.", p1.getText());
            assertTrue(run(p1, "천천히").isBold());
            assertFalse(run(p1, "비가 내리는 밤이었다. 그녀는 ").isBold());

            XWPFParagraph p2 = find(doc, "누구세요");
            assertTrue(run(p2, "“누구세요?”").isItalic());
            assertEquals(UnderlinePatterns.SINGLE, run(p2, "떨렸다").getUnderline());
            assertTrue(run(p2, "아무도 없었다.").isStrikeThrough());

            XWPFParagraph bothFormats = find(doc, "깨진 유리");
            XWPFRun r = run(bothFormats, "깨진 유리");
            assertTrue(r.isBold() && r.isItalic());
            assertTrue(bothFormats.getText().startsWith("• 두 번째 단서: "));
            assertTrue(bothFormats.getIndentationLeft() > 0);

            assertEquals("2. 불을 켠다", find(doc, "불을 켠다").getText());
            assertEquals("Heading3", find(doc, "작은 제목").getStyle());

            XWPFParagraph quote = find(doc, "기억은 언제나");
            assertTrue(quote.getIndentationLeft() > 0);

            XWPFParagraph hr = find(doc, "* * *");
            assertEquals(ParagraphAlignment.CENTER, hr.getAlignment());

            XWPFParagraph mixed = find(doc, "English & 한글 <섞인> 문장");
            assertTrue(mixed.getText().contains("12345.\n줄바꿈 다음 줄."), mixed.getText());

            // 빈 문단 <p></p> 유지
            assertTrue(doc.getParagraphs().stream().anyMatch(p -> p.getText().isEmpty()));

            // 한글 글꼴(eastAsia)과 라틴 글꼴, 코드 글꼴
            assertEquals("맑은 고딕", run(p1, "천천히").getFontFamily(XWPFRun.FontCharRange.eastAsia));
            assertEquals("Malgun Gothic", run(p1, "천천히").getFontFamily(XWPFRun.FontCharRange.ascii));
            assertEquals("Consolas", run(find(doc, "중얼거렸다"), "code()").getFontFamily(XWPFRun.FontCharRange.ascii));
        }
    }

    @Test
    void appliesTypography() throws IOException {
        ExportRequest r = new ExportRequest();
        r.setFormat("DOCX");
        r.setFontFamily("serif");
        r.setFontSize(12.0);
        r.setLineSpacing(2.0);
        r.setMargin(25);
        r.setMarginTop(30);
        try (XWPFDocument doc = docx(ExportSamples.chapters(), ExportOptions.from(r))) {
            CTPageMar mar = doc.getDocument().getBody().getSectPr().getPgMar();
            assertEquals(String.valueOf(DocxManuscriptWriter.mmToTwips(30)), mar.getTop().toString());
            assertEquals(String.valueOf(DocxManuscriptWriter.mmToTwips(25)), mar.getLeft().toString());
            assertEquals("11906", doc.getDocument().getBody().getSectPr().getPgSz().getW().toString());
            String styles = stylesXml();
            assertTrue(styles.contains("w:line=\"480\""), "줄 간격 2.0 = 480/240");
            assertTrue(styles.contains("w:val=\"24\""), "12pt = 24 half-points");
            XWPFRun run = doc.getParagraphs().get(1).getRuns().get(0);
            assertEquals("바탕", run.getFontFamily(XWPFRun.FontCharRange.eastAsia));
        }
    }

    @Test
    void withoutTitlesBreaksBeforeFirstParagraph() throws IOException {
        ExportRequest r = new ExportRequest();
        r.setFormat("DOCX");
        r.setIncludeTitles(false);
        try (XWPFDocument doc = docx(ExportSamples.chapters(), ExportOptions.from(r))) {
            assertFalse(doc.getParagraphs().stream().anyMatch(p -> p.getText().contains("첫번째 만남")));
            assertTrue(find(doc, "다음 날 아침").isPageBreak());
            assertFalse(doc.getParagraphs().get(0).isPageBreak());
        }
    }

    @Test
    void invalidXmlCharactersAreRemoved() throws IOException {
        List<ExportChapter> chapters = List.of(new ExportChapter(1L, 1, "제목\u0001", "<p>가\u0000나\u000B다 \uFFFF</p>"));
        try (XWPFDocument doc = docx(chapters, ExportSamples.options("DOCX"))) {
            assertEquals("제목", doc.getParagraphs().get(0).getText());
            assertEquals("가나다 ", doc.getParagraphs().get(1).getText());
            assertNull(doc.getParagraphs().get(1).getStyle());
        }
    }

    @Test
    void splitFilesProducesOneDocxPerChapter() throws IOException {
        ExportRequest r = new ExportRequest();
        r.setFormat("DOCX");
        r.setSplitFiles(true);
        ExportOptions options = ExportOptions.from(r);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ManuscriptPackager.write(writer, "작품", ExportSamples.chapters(), h -> h, options, out);
        int count = 0;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(out.toByteArray()))) {
            ZipEntry e;
            while ((e = zip.getNextEntry()) != null) {
                count++;
                assertTrue(e.getName().startsWith("작품/Chapters/00" + count + "_"), e.getName());
                assertTrue(e.getName().endsWith(".docx"));
                try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(zip.readAllBytes()))) {
                    assertFalse(doc.getParagraphs().get(0).isPageBreak());
                }
            }
        }
        assertEquals(2, count);
        assertEquals("작품.zip", ManuscriptPackager.downloadFileName("작품", options, writer));
        assertEquals("시험_전체원고.docx",
                ManuscriptPackager.downloadFileName("시험", ExportSamples.options("DOCX"), writer));
    }
}
