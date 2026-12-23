package com.ha.writerfilm.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.xml.sax.InputSource;

import com.ha.writerfilm.export.dto.ExportChapter;
import com.ha.writerfilm.export.dto.ExportRequest;

class PdfManuscriptWriterTest {
    private final PdfManuscriptWriter writer = new PdfManuscriptWriter();

    private byte[] pdf(List<ExportChapter> chapters, ExportOptions options) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writer.write("시험 작품", chapters, options, out);
        return out.toByteArray();
    }

    private static String bodyXhtml(String html) {
        StringBuilder sb = new StringBuilder();
        PdfManuscriptWriter.appendBlocks(sb, RichText.parse(html));
        return sb.toString();
    }

    @Test
    void koreanTextIsExtractableAndFontsEmbedded() throws IOException {
        byte[] bytes = pdf(ExportSamples.chapters(), ExportSamples.options("PDF"));
        assertTrue(new String(bytes, 0, 5).startsWith("%PDF-"));
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            assertEquals(2, doc.getNumberOfPages(), "회차마다 새 쪽");
            assertEquals("시험 작품", doc.getDocumentInformation().getTitle());
            String text = new PDFTextStripper().getText(doc);
            assertTrue(text.contains("첫번째 만남"), text);
            assertTrue(text.contains("비가 내리는 밤이었다"), text);
            assertTrue(text.contains("천천히"), text);
            assertTrue(text.contains("English & 한글 <섞인> 문장"), text);
            assertTrue(text.contains("* * *"), text);
            assertTrue(text.contains("• 첫 번째 단서"), text);
            assertTrue(text.contains("2. 불을 켠다"), text);
            assertTrue(text.contains("다음 날 아침"), text);

            PDResources res = doc.getPage(0).getResources();
            boolean regular = false;
            boolean bold = false;
            for (COSName name : res.getFontNames()) {
                PDFont font = res.getFont(name);
                String n = font.getName();
                regular |= n.contains("NotoSansKR-Regular");
                bold |= n.contains("NotoSansKR-Bold");
            }
            assertTrue(regular && bold, "Noto Sans KR 두 굵기 임베드");
        }
        writeSamples(bytes);
    }

    @Test
    void chapterBreaksWithoutTitles() throws IOException {
        ExportRequest r = new ExportRequest();
        r.setFormat("PDF");
        r.setIncludeTitles(false);
        byte[] bytes = pdf(ExportSamples.chapters(), ExportOptions.from(r));
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            assertEquals(2, doc.getNumberOfPages());
            String text = new PDFTextStripper().getText(doc);
            assertFalse(text.contains("첫번째 만남"));
        }
    }

    @Test
    void emptyDocumentStillRenders() throws IOException {
        byte[] bytes = pdf(List.of(), ExportSamples.options("PDF"));
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            assertEquals(1, doc.getNumberOfPages());
        }
    }

    @Test
    void maliciousHtmlIsEscapedAndDropped() throws Exception {
        String html = "<p onclick=\"alert(1)\" style=\"background:url(http://evil/x.png)\">a &amp; b &lt; c &gt; d</p>"
                + "<script>alert('x')</script><style>body{background:url(http://evil/)}</style>"
                + "<p>text &lt;/style&gt; and </style> &lt;script&gt;</p>"
                + "<img src=\"http://evil/img.png\"><link rel=\"stylesheet\" href=\"http://evil/a.css\">"
                + "<a href=\"javascript:alert(1)\">링크</a><iframe src=\"http://evil\">x</iframe>"
                + "<p>\"quote\" 'single' ]]&gt; \u0001ctl</p>";
        String body = bodyXhtml(html);
        assertFalse(body.contains("onclick"), body);
        assertFalse(body.contains("evil"), body);
        assertFalse(body.contains("alert"), body);
        assertFalse(body.contains("<script"), body);
        assertFalse(body.contains("</style>"), body);
        assertFalse(body.contains("<img"), body);
        assertFalse(body.contains("href"), body);
        assertFalse(body.contains("\u0001"), body);
        assertTrue(body.contains("a &amp; b &lt; c &gt; d"), body);
        assertTrue(body.contains("text &lt;/style&gt; and  &lt;script&gt;"), body);
        assertTrue(body.contains("링크"), body);
        assertTrue(body.contains("&quot;quote&quot; &#39;single&#39; ]]&gt; ctl"), body);

        // 문서 전체가 정형 XML이어야 한다 (제목/회차 제목도 이스케이프)
        String xhtml = PdfManuscriptWriter.toXhtml("<작품> & \"제목\"</title><script>",
                List.of(new ExportChapter(1L, 1, "</h1><style>*{}</style>", html)), ExportSamples.options("PDF"));
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        org.w3c.dom.Document dom = f.newDocumentBuilder().parse(new InputSource(new StringReader(xhtml)));
        assertEquals(0, dom.getElementsByTagName("script").getLength());
        assertEquals(1, dom.getElementsByTagName("style").getLength(), "우리가 만든 style 하나뿐");
        assertFalse(xhtml.contains("url("), "CSS에 외부 자원 없음");
        assertEquals("<작품> & \"제목\"</title><script>", dom.getElementsByTagName("title").item(0).getTextContent());

        // 실제 PDF로도 만들어진다 (외부 자원 요청 없이)
        byte[] bytes = pdf(List.of(new ExportChapter(1L, 1, "</h1>", html)), ExportSamples.options("PDF"));
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            String text = new PDFTextStripper().getText(doc);
            assertTrue(text.contains("a & b < c > d"), text);
            assertTrue(text.contains("</h1>"), text);
        }
    }

    @Test
    void cssUsesTypographyOptions() {
        ExportRequest r = new ExportRequest();
        r.setFormat("PDF");
        r.setFontSize(12.5);
        r.setLineSpacing(2.0);
        r.setMargin(15);
        r.setMarginLeft(30);
        String css = PdfManuscriptWriter.css(ExportOptions.from(r).typography());
        assertTrue(css.contains("size:A4;margin:15mm 15mm 15mm 30mm;"), css);
        assertTrue(css.contains("font-size:12.50pt;line-height:2.00;"), css);
        assertTrue(css.contains("font-family:'Noto Sans KR'"), css);
        assertTrue(css.contains("counter(page)"));

        r.setMarginBottom(10);
        assertFalse(PdfManuscriptWriter.css(ExportOptions.from(r).typography()).contains("counter(page)"),
                "아래 여백이 좁으면 쪽 번호 없음");
    }

    @Test
    void blockMarkup() {
        assertEquals("<p>&#160;</p>", bodyXhtml("<p></p>"));
        assertEquals("<p class=\"hr\">* * *</p>", bodyXhtml("<hr>"));
        assertEquals("<p class=\"quote\" style=\"margin-left:1.5em\">인용</p>",
                bodyXhtml("<blockquote><p>인용</p></blockquote>"));
        assertEquals("<p class=\"li\" style=\"margin-left:1.6em\"><span class=\"marker\">1. </span>하나</p>",
                bodyXhtml("<ol><li><p>하나</p></li></ol>"));
        assertEquals("<h2><span class=\"b\"><span class=\"i\">제목</span></span></h2>",
                bodyXhtml("<h1><strong><em>제목</em></strong></h1>"));
        assertEquals("<p>가<br/>나</p>", bodyXhtml("<p>가<br>나</p>"));
    }

    /** EXPORT_SAMPLE_DIR 환경 변수가 있으면 예제 DOCX/PDF와 첫 쪽 PNG를 남긴다 (사람이 눈으로 확인하는 용도) */
    private static void writeSamples(byte[] pdfBytes) throws IOException {
        String dir = System.getenv("EXPORT_SAMPLE_DIR");
        if (dir == null || dir.isBlank()) {
            return;
        }
        Path base = Path.of(dir);
        Files.createDirectories(base);
        Files.write(base.resolve("sample.pdf"), pdfBytes);
        try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
            BufferedImage img = new PDFRenderer(doc).renderImageWithDPI(0, 110);
            ImageIO.write(img, "png", base.resolve("sample-page1.png").toFile());
        }
        ByteArrayOutputStream docx = new ByteArrayOutputStream();
        new DocxManuscriptWriter().write("시험 작품", ExportSamples.chapters(), ExportSamples.options("DOCX"), docx);
        Files.write(base.resolve("sample.docx"), docx.toByteArray());
        assertTrue(new ByteArrayInputStream(docx.toByteArray()).available() > 0);
    }
}
