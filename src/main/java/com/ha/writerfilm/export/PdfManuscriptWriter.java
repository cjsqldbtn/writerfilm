package com.ha.writerfilm.export;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;

import com.ha.writerfilm.export.RichText.Block;
import com.ha.writerfilm.export.RichText.Run;
import com.ha.writerfilm.export.dto.ExportChapter;
import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder.FontStyle;
import com.openhtmltopdf.outputdevice.helper.ExternalResourceControlPriority;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

/**
 * PDF 원고 작성기 (openhtmltopdf + PDFBox). 읽기 전용·보관용.
 *
 * <p>
 * 원고 HTML을 그대로 넘기지 않는다. {@link RichText}로 글자와 서식만 뽑은 뒤 이 클래스가 만든 태그/클래스만으로 XHTML을 새로
 * 쓰고, 글자는 모두 이스케이프한다. CSS도 이 클래스가 숫자 옵션만 넣어 만든다 (url() 없음). 그래도 혹시 모를 외부 자원 요청은
 * {@code useExternalResourceAccessControl}로 모두 거부한다.
 *
 * <p>
 * 글꼴은 클래스패스의 Noto Sans KR Regular(400)/Bold(700)를 서브셋으로 임베드한다. 기울임 글꼴은 없어서 openhtmltopdf가 글자를
 * 기울여 흉내 낸다. 문서 전체를 메모리에서 조판한다 (크기 제한은 {@link ExportServiceImpl#MAX_PDF_CHARS}).
 */
@Component
public class PdfManuscriptWriter implements ManuscriptWriter {
    public static final String FONT_FAMILY = "Noto Sans KR";
    static final String FONT_REGULAR = "/fonts/NotoSansKR-Regular.ttf";
    static final String FONT_BOLD = "/fonts/NotoSansKR-Bold.ttf";
    /** 아래 여백이 이보다 좁으면 쪽 번호를 넣지 않는다 (mm) */
    static final int PAGE_NUMBER_MIN_MARGIN = 12;

    @Override
    public ExportFormat format() {
        return ExportFormat.PDF;
    }

    @Override
    public String extension() {
        return "pdf";
    }

    @Override
    public String contentType() {
        return "application/pdf";
    }

    @Override
    public void write(String novelTitle, Iterable<ExportChapter> chapters, ExportOptions options, OutputStream out)
            throws IOException {
        String xhtml = toXhtml(novelTitle, chapters, options);
        PdfRendererBuilder builder = new PdfRendererBuilder();
        builder.useExternalResourceAccessControl((uri, type) -> false,
                ExternalResourceControlPriority.RUN_BEFORE_RESOLVING_URI);
        builder.useExternalResourceAccessControl((uri, type) -> false,
                ExternalResourceControlPriority.RUN_AFTER_RESOLVING_URI);
        builder.useFont(() -> font(FONT_REGULAR), FONT_FAMILY, 400, FontStyle.NORMAL, true);
        builder.useFont(() -> font(FONT_BOLD), FONT_FAMILY, 700, FontStyle.NORMAL, true);
        builder.withHtmlContent(xhtml, null);
        builder.withProducer("writerfilm");
        builder.toStream(out); // PdfBoxRenderer는 out을 닫지 않는다
        builder.run();
        out.flush();
    }

    private static InputStream font(String path) {
        InputStream in = PdfManuscriptWriter.class.getResourceAsStream(path);
        if (in == null) {
            throw new UncheckedIOException(new FileNotFoundException("PDF 글꼴을 찾을 수 없습니다: " + path));
        }
        return in;
    }

    /** 원고 전체 XHTML. 회차 본문은 순회하면서 하나씩 읽는다. */
    static String toXhtml(String novelTitle, Iterable<ExportChapter> chapters, ExportOptions options) {
        StringBuilder body = new StringBuilder(64 * 1024);
        StringBuilder bookmarks = new StringBuilder();
        int index = 0;
        for (ExportChapter chapter : chapters) {
            index++;
            body.append(index == 1 ? "<div class=\"chapter\">" : "<div class=\"chapter break\">");
            if (options.includeTitles()) {
                String heading = TxtManuscriptWriter.chapterHeading(chapter);
                body.append("<h1 class=\"chapter-title\" id=\"ch").append(index).append("\">")
                        .append(XmlText.escape(heading)).append("</h1>");
                bookmarks.append("<bookmark name=\"").append(XmlText.escape(heading)).append("\" href=\"#ch")
                        .append(index).append("\"/>");
            }
            appendBlocks(body, RichText.parse(chapter.getContent()));
            body.append("</div>");
        }
        StringBuilder sb = new StringBuilder(body.length() + 4096);
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
                .append("<html xmlns=\"http://www.w3.org/1999/xhtml\" lang=\"ko\" xml:lang=\"ko\"><head>")
                .append("<meta http-equiv=\"Content-Type\" content=\"text/html; charset=UTF-8\"/>")
                .append("<title>").append(XmlText.escape(novelTitle)).append("</title>");
        if (bookmarks.length() > 0) {
            sb.append("<bookmarks>").append(bookmarks).append("</bookmarks>");
        }
        sb.append("<style>").append(css(options.typography())).append("</style></head><body>").append(body)
                .append("</body></html>");
        return sb.toString();
    }

    /** 문단 목록을 XHTML로. 태그·클래스·인라인 스타일은 모두 여기서 정한 값이고 글자만 원고에서 온다. */
    static void appendBlocks(StringBuilder sb, List<Block> blocks) {
        for (Block block : blocks) {
            String tag = switch (block.type()) {
                case HEADING1 -> "h2";
                case HEADING2 -> "h3";
                case HEADING3 -> "h4";
                default -> "p";
            };
            sb.append('<').append(tag);
            StringBuilder cls = new StringBuilder();
            if (block.type() == RichText.BlockType.RULE) {
                cls.append("hr");
            }
            if (block.quoteDepth() > 0) {
                cls.append(cls.length() > 0 ? " " : "").append("quote");
            }
            if (block.listMarker() != null) {
                cls.append(cls.length() > 0 ? " " : "").append("li");
            }
            if (cls.length() > 0) {
                sb.append(" class=\"").append(cls).append('"');
            }
            double indent = block.quoteDepth() * 1.5 + block.listDepth() * 1.6;
            if (indent > 0) {
                sb.append(" style=\"margin-left:").append(String.format(Locale.ROOT, "%.1f", indent)).append("em\"");
            }
            sb.append('>');
            if (block.type() == RichText.BlockType.RULE) {
                sb.append(XmlText.escape(HtmlToTextConverter.HR_TEXT));
            } else if (block.isEmpty() && block.listMarker() == null) {
                sb.append("&#160;"); // 빈 문단도 한 줄 높이를 차지하도록
            } else {
                if (block.listMarker() != null) {
                    sb.append("<span class=\"marker\">").append(XmlText.escape(block.listMarker())).append("</span>");
                }
                for (Run run : block.runs()) {
                    appendRun(sb, run);
                }
            }
            sb.append("</").append(tag).append('>');
        }
    }

    private static void appendRun(StringBuilder sb, Run run) {
        if (run.lineBreak()) {
            sb.append("<br/>");
            return;
        }
        StringBuilder close = new StringBuilder();
        wrap(sb, close, run.bold(), "b");
        wrap(sb, close, run.italic(), "i");
        wrap(sb, close, run.underline(), "u");
        wrap(sb, close, run.strike(), "s");
        wrap(sb, close, run.code(), "code");
        sb.append(XmlText.escape(run.text()));
        sb.append(close);
    }

    /** 서식마다 span을 하나씩 중첩한다 (밑줄과 취소선이 함께 있어도 text-decoration이 서로 덮어쓰지 않도록) */
    private static void wrap(StringBuilder sb, StringBuilder close, boolean on, String cls) {
        if (on) {
            sb.append("<span class=\"").append(cls).append("\">");
            close.append("</span>");
        }
    }

    static String css(ExportTypography t) {
        String f = "'" + FONT_FAMILY + "'";
        StringBuilder css = new StringBuilder();
        css.append("@page{size:A4;margin:").append(t.marginTop()).append("mm ").append(t.marginRight()).append("mm ")
                .append(t.marginBottom()).append("mm ").append(t.marginLeft()).append("mm;");
        if (t.marginBottom() >= PAGE_NUMBER_MIN_MARGIN) {
            css.append("@bottom-center{content:counter(page);font-family:").append(f)
                    .append(";font-size:8pt;color:#888888;}");
        }
        css.append('}');
        css.append("html,body{margin:0;padding:0;}");
        css.append("body{font-family:").append(f).append(";font-size:").append(num(t.fontSize()))
                .append("pt;line-height:").append(num(t.lineSpacing()))
                .append(";color:#111111;word-wrap:break-word;}");
        css.append("p,h1,h2,h3,h4{margin:0;padding:0 0 0.5em 0;white-space:pre-wrap;font-weight:400;}");
        css.append(".chapter.break{page-break-before:always;}");
        css.append("h1.chapter-title{font-size:1.6em;font-weight:700;line-height:1.4;padding-bottom:1em;}");
        css.append("h2,h3,h4{font-weight:700;line-height:1.4;padding-top:0.4em;page-break-after:avoid;}");
        css.append("h2{font-size:1.4em;}h3{font-size:1.25em;}h4{font-size:1.1em;}");
        css.append(".quote{border-left:2px solid #999999;padding-left:0.8em;color:#333333;}");
        css.append(".li{text-indent:-1.2em;padding-left:1.2em;}");
        css.append(".hr{text-align:center;color:#555555;}");
        css.append(".b{font-weight:700;}.i{font-style:italic;}");
        css.append(".u{text-decoration:underline;}.s{text-decoration:line-through;}");
        css.append(".code{background-color:#f1f1f1;}");
        return css.toString();
    }

    private static String num(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }
}
