package com.ha.writerfilm.export;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigInteger;
import java.util.List;

import org.apache.poi.xwpf.usermodel.Borders;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.UnderlinePatterns;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFStyles;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTDocDefaults;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTFonts;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPrGeneral;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageMar;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageSz;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTSectPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTSpacing;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTStyle;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTStyles;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STLineSpacingRule;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STStyleType;
import org.springframework.stereotype.Component;

import com.ha.writerfilm.export.RichText.Block;
import com.ha.writerfilm.export.RichText.BlockType;
import com.ha.writerfilm.export.RichText.Run;
import com.ha.writerfilm.export.dto.ExportChapter;

/**
 * DOCX 원고 작성기 (Apache POI XWPF). 출판사 제출·편집용.
 *
 * <ul>
 * <li>A4, 요청한 여백. 문서 기본 글꼴/크기/줄 간격을 docDefaults에 넣고(빈 문단 높이도 맞도록) 런마다 글꼴도 지정한다.</li>
 * <li>회차 제목은 "제목 1" 스타일(탐색 창에 보임), 두 번째 회차부터 제목 앞에서 쪽을 나눈다.</li>
 * <li>본문 h1~h3은 "제목 2~4" 스타일, 굵게/기울임/밑줄/취소선 유지, 코드는 라틴 글꼴만 Consolas.</li>
 * <li>인용은 왼쪽 들여쓰기 + 왼쪽 테두리, 목록은 "• " / "1. " 글자와 내어쓰기, 구분선은 가운데 "* * *".</li>
 * </ul>
 * 문서 전체를 메모리에서 만든 뒤 한 번에 쓴다 (크기 제한은 {@link ExportServiceImpl#MAX_DOCX_CHARS}).
 */
@Component
public class DocxManuscriptWriter implements ManuscriptWriter {
    public static final String CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

    static final String CHAPTER_STYLE = "Heading1";
    static final String HR_TEXT = HtmlToTextConverter.HR_TEXT;
    private static final String CODE_FONT = "Consolas";
    /** A4 (twips) */
    private static final int A4_WIDTH = 11906;
    private static final int A4_HEIGHT = 16838;
    /** 인용/목록 한 단계 들여쓰기 (twips, 약 7.5mm) */
    private static final int INDENT_STEP = 425;

    @Override
    public ExportFormat format() {
        return ExportFormat.DOCX;
    }

    @Override
    public String extension() {
        return "docx";
    }

    @Override
    public String contentType() {
        return CONTENT_TYPE;
    }

    @Override
    public void write(String novelTitle, Iterable<ExportChapter> chapters, ExportOptions options, OutputStream out)
            throws IOException {
        try (XWPFDocument doc = new XWPFDocument()) {
            Builder b = new Builder(doc, options.typography());
            b.setUp(novelTitle);
            boolean first = true;
            for (ExportChapter chapter : chapters) {
                b.chapter(chapter, options.includeTitles(), !first);
                first = false;
            }
            doc.write(new FilterOutputStream(out) {
                @Override
                public void write(byte[] bytes, int off, int len) throws IOException {
                    out.write(bytes, off, len);
                }

                @Override
                public void close() throws IOException {
                    flush(); // ZIP 항목/응답 스트림은 호출자가 닫는다
                }
            });
        }
    }

    static int mmToTwips(double mm) {
        return (int) Math.round(mm * 1440 / 25.4);
    }

    /** 문서 하나를 만드는 상태 */
    static final class Builder {
        private final XWPFDocument doc;
        private final ExportTypography t;
        private final double size;

        Builder(XWPFDocument doc, ExportTypography typography) {
            this.doc = doc;
            this.t = typography;
            this.size = typography.fontSize();
        }

        void setUp(String novelTitle) {
            doc.getProperties().getCoreProperties().setTitle(XmlText.clean(novelTitle));
            CTSectPr sect = doc.getDocument().getBody().isSetSectPr() ? doc.getDocument().getBody().getSectPr()
                    : doc.getDocument().getBody().addNewSectPr();
            CTPageSz pgSz = sect.isSetPgSz() ? sect.getPgSz() : sect.addNewPgSz();
            pgSz.setW(BigInteger.valueOf(A4_WIDTH));
            pgSz.setH(BigInteger.valueOf(A4_HEIGHT));
            CTPageMar mar = sect.isSetPgMar() ? sect.getPgMar() : sect.addNewPgMar();
            mar.setTop(BigInteger.valueOf(mmToTwips(t.marginTop())));
            mar.setBottom(BigInteger.valueOf(mmToTwips(t.marginBottom())));
            mar.setLeft(BigInteger.valueOf(mmToTwips(t.marginLeft())));
            mar.setRight(BigInteger.valueOf(mmToTwips(t.marginRight())));
            mar.setHeader(BigInteger.valueOf(mmToTwips(Math.min(10, t.marginTop() / 2.0))));
            mar.setFooter(BigInteger.valueOf(mmToTwips(Math.min(10, t.marginBottom() / 2.0))));
            mar.setGutter(BigInteger.ZERO);
            setUpStyles();
        }

        private void setUpStyles() {
            CTStyles ct = CTStyles.Factory.newInstance();
            CTDocDefaults defaults = ct.addNewDocDefaults();
            CTRPr rPr = defaults.addNewRPrDefault().addNewRPr();
            fonts(rPr.addNewRFonts(), t.fontFamily().docxLatin(), t.fontFamily().docxEastAsia());
            rPr.addNewSz().setVal(BigInteger.valueOf(halfPoints(size)));
            rPr.addNewSzCs().setVal(BigInteger.valueOf(halfPoints(size)));
            rPr.addNewLang().setEastAsia("ko-KR");
            CTPPrGeneral pPr = defaults.addNewPPrDefault().addNewPPr();
            CTSpacing spacing = pPr.addNewSpacing();
            spacing.setAfter(BigInteger.valueOf(Math.round(size * 10))); // 문단 뒤 0.5줄(글자 크기의 절반)
            spacing.setLine(BigInteger.valueOf(Math.round(t.lineSpacing() * 240)));
            spacing.setLineRule(STLineSpacingRule.AUTO);

            CTStyle normal = ct.addNewStyle();
            normal.setType(STStyleType.PARAGRAPH);
            normal.setStyleId("Normal");
            normal.setDefault(true);
            normal.addNewName().setVal("Normal");
            normal.addNewQFormat();

            heading(ct, "Heading1", "heading 1", 0, 1.6);
            heading(ct, "Heading2", "heading 2", 1, 1.4);
            heading(ct, "Heading3", "heading 3", 2, 1.25);
            heading(ct, "Heading4", "heading 4", 3, 1.1);

            XWPFStyles styles = doc.createStyles();
            styles.setStyles(ct);
        }

        private void heading(CTStyles ct, String id, String name, int outlineLevel, double scale) {
            CTStyle s = ct.addNewStyle();
            s.setType(STStyleType.PARAGRAPH);
            s.setStyleId(id);
            s.addNewName().setVal(name);
            s.addNewBasedOn().setVal("Normal");
            s.addNewNext().setVal("Normal");
            s.addNewUiPriority().setVal(BigInteger.valueOf(9));
            s.addNewQFormat();
            CTPPrGeneral pPr = s.addNewPPr();
            pPr.addNewKeepNext();
            pPr.addNewOutlineLvl().setVal(BigInteger.valueOf(outlineLevel));
            CTSpacing spacing = pPr.addNewSpacing();
            spacing.setBefore(BigInteger.valueOf(outlineLevel == 0 ? 0 : Math.round(size * 12)));
            spacing.setAfter(BigInteger.valueOf(Math.round(size * (outlineLevel == 0 ? 20 : 10))));
            spacing.setLine(BigInteger.valueOf(Math.round(Math.min(t.lineSpacing(), 1.4) * 240)));
            spacing.setLineRule(STLineSpacingRule.AUTO);
            CTRPr rPr = s.addNewRPr();
            rPr.addNewB();
            rPr.addNewBCs();
            rPr.addNewSz().setVal(BigInteger.valueOf(halfPoints(size * scale)));
            rPr.addNewSzCs().setVal(BigInteger.valueOf(halfPoints(size * scale)));
        }

        private static void fonts(CTFonts f, String latin, String eastAsia) {
            f.setAscii(latin);
            f.setHAnsi(latin);
            f.setCs(latin);
            f.setEastAsia(eastAsia);
        }

        private static long halfPoints(double pt) {
            return Math.round(pt * 2);
        }

        void chapter(ExportChapter chapter, boolean includeTitle, boolean pageBreakBefore) {
            boolean breakPending = pageBreakBefore;
            if (includeTitle) {
                XWPFParagraph p = doc.createParagraph();
                p.setStyle(CHAPTER_STYLE);
                p.setPageBreak(breakPending);
                breakPending = false;
                XWPFRun r = p.createRun();
                font(r, false);
                r.setBold(true);
                r.setFontSize(size * 1.6);
                r.setText(XmlText.clean(TxtManuscriptWriter.chapterHeading(chapter)));
            }
            List<Block> blocks = RichText.parse(chapter.getContent());
            if (blocks.isEmpty() && breakPending) {
                doc.createParagraph().setPageBreak(true);
                return;
            }
            for (Block block : blocks) {
                XWPFParagraph p = paragraph(block);
                if (breakPending) {
                    p.setPageBreak(true);
                    breakPending = false;
                }
            }
        }

        private XWPFParagraph paragraph(Block block) {
            XWPFParagraph p = doc.createParagraph();
            int indent = INDENT_STEP * (block.quoteDepth() + block.listDepth());
            if (block.quoteDepth() > 0) {
                p.setBorderLeft(Borders.SINGLE);
            }
            if (block.type() == BlockType.RULE) {
                p.setAlignment(ParagraphAlignment.CENTER);
                XWPFRun r = p.createRun();
                font(r, false);
                r.setText(HR_TEXT);
                return p;
            }
            double scale = switch (block.type()) {
                case HEADING1 -> {
                    p.setStyle("Heading2");
                    yield 1.4;
                }
                case HEADING2 -> {
                    p.setStyle("Heading3");
                    yield 1.25;
                }
                case HEADING3 -> {
                    p.setStyle("Heading4");
                    yield 1.1;
                }
                default -> 1.0;
            };
            if (indent > 0) {
                p.setIndentationLeft(indent);
            }
            if (block.listMarker() != null) {
                p.setIndentationHanging(INDENT_STEP);
                XWPFRun marker = p.createRun();
                font(marker, false);
                if (scale != 1.0) {
                    marker.setFontSize(size * scale);
                }
                marker.setText(block.listMarker());
            }
            for (Run run : block.runs()) {
                XWPFRun r = p.createRun();
                // rPr 요소는 스키마 순서(rFonts, b, i, strike, sz, u)대로 넣는다. POI는 호출한 순서대로 붙인다.
                font(r, run.code());
                boolean heading = scale != 1.0;
                if (heading || run.bold()) {
                    r.setBold(true);
                }
                if (!run.lineBreak() && run.italic()) {
                    r.setItalic(true);
                }
                if (!run.lineBreak() && run.strike()) {
                    r.setStrikeThrough(true);
                }
                if (heading) {
                    r.setFontSize(size * scale);
                }
                if (run.lineBreak()) {
                    r.addBreak();
                    continue;
                }
                if (run.underline()) {
                    r.setUnderline(UnderlinePatterns.SINGLE);
                }
                r.setText(run.text());
            }
            return p;
        }

        private void font(XWPFRun r, boolean code) {
            String latin = code ? CODE_FONT : t.fontFamily().docxLatin();
            r.setFontFamily(latin, XWPFRun.FontCharRange.ascii);
            r.setFontFamily(latin, XWPFRun.FontCharRange.hAnsi);
            r.setFontFamily(latin, XWPFRun.FontCharRange.cs);
            r.setFontFamily(t.fontFamily().docxEastAsia(), XWPFRun.FontCharRange.eastAsia);
        }
    }
}
