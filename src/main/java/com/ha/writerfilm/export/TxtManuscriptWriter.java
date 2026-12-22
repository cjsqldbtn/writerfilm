package com.ha.writerfilm.export;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;

import org.springframework.stereotype.Component;

import com.ha.writerfilm.export.dto.ExportChapter;

/**
 * TXT 원고 작성기 (UTF-8, CRLF 줄바꿈). 서식은 제거하고 문단 하나를 한 줄로 쓴다.
 * 회차 제목 포함 시 각 회차 앞에 제목 줄과 빈 줄을 넣고, 회차 사이는 빈 줄 두 개로 구분한다.
 */
@Component
public class TxtManuscriptWriter implements ManuscriptWriter {
    static final String NEWLINE = "\r\n";
    static final byte[] UTF8_BOM = { (byte) 0xEF, (byte) 0xBB, (byte) 0xBF };

    @Override
    public ExportFormat format() {
        return ExportFormat.TXT;
    }

    @Override
    public String extension() {
        return "txt";
    }

    @Override
    public String contentType() {
        return "text/plain; charset=UTF-8";
    }

    @Override
    public void write(String novelTitle, Iterable<ExportChapter> chapters, ExportOptions options, OutputStream out)
            throws IOException {
        if (options.bom()) {
            out.write(UTF8_BOM);
        }
        Writer w = new OutputStreamWriter(out, StandardCharsets.UTF_8);
        boolean first = true;
        for (ExportChapter chapter : chapters) {
            if (!first) {
                w.write(NEWLINE);
                w.write(NEWLINE);
            }
            first = false;
            if (options.includeTitles()) {
                w.write(chapterHeading(chapter));
                w.write(NEWLINE);
                w.write(NEWLINE);
            }
            w.write(HtmlToTextConverter.toText(chapter.getContent(), NEWLINE));
        }
        w.flush(); // out은 호출자가 닫는다
    }

    /** 제목이 비어 있으면 "N화" */
    static String chapterHeading(ExportChapter chapter) {
        String title = chapter.getTitle() == null ? "" : chapter.getTitle().strip();
        return title.isEmpty() ? chapter.getChapterNo() + "화" : title;
    }
}
