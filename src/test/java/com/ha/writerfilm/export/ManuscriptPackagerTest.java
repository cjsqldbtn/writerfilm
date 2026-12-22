package com.ha.writerfilm.export;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.export.dto.ExportChapter;
import com.ha.writerfilm.export.dto.ExportRequest;

class ManuscriptPackagerTest {
    private final TxtManuscriptWriter writer = new TxtManuscriptWriter();

    private static final Map<Long, String> CONTENT = Map.of(
            1L, "<p>첫 문단</p><p></p><p>둘째<br>줄</p>",
            2L, "<p>2화 본문</p>",
            3L, "<p>3화 본문</p>");

    private static List<ExportChapter> headers() {
        return List.of(new ExportChapter(1L, 1, "첫번째만남", null), new ExportChapter(2L, 2, "운명의 시작?", null),
                new ExportChapter(3L, 3, "운명의 시작", null));
    }

    private final List<Long> loaded = new ArrayList<>();
    private final Function<ExportChapter, ExportChapter> loader = h -> {
        loaded.add(h.getChapterId());
        return new ExportChapter(h.getChapterId(), h.getChapterNo(), h.getTitle(), CONTENT.get(h.getChapterId()));
    };

    private static ExportOptions options(boolean split, boolean titles, boolean bom) {
        ExportRequest r = new ExportRequest();
        r.setSplitFiles(split);
        r.setIncludeTitles(titles);
        r.setBom(bom);
        return ExportOptions.from(r);
    }

    private byte[] run(ExportOptions o, List<ExportChapter> chapters) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ManuscriptPackager.write(writer, "작품", chapters, loader, o, out);
        return out.toByteArray();
    }

    @Test
    void singleFileWithTitlesAndBom() throws IOException {
        byte[] bytes = run(options(false, true, true), headers());
        assertArrayEquals(TxtManuscriptWriter.UTF8_BOM, Arrays.copyOf(bytes, 3));
        String text = new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8);
        assertEquals("첫번째만남\r\n\r\n첫 문단\r\n\r\n둘째\r\n줄"
                + "\r\n\r\n운명의 시작?\r\n\r\n2화 본문"
                + "\r\n\r\n운명의 시작\r\n\r\n3화 본문", text);
        assertEquals(List.of(1L, 2L, 3L), loaded);
    }

    @Test
    void singleFileWithoutTitlesOrBom() throws IOException {
        byte[] bytes = run(options(false, false, false), headers().subList(1, 3));
        assertEquals("2화 본문\r\n\r\n3화 본문", new String(bytes, StandardCharsets.UTF_8));
    }

    @Test
    void deletedChapterSkipped() throws IOException {
        Function<ExportChapter, ExportChapter> partial = h -> h.getChapterId() == 2L ? null : loader.apply(h);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ManuscriptPackager.write(writer, "작품", headers(), partial, options(false, false, false), out);
        assertEquals("첫 문단\r\n\r\n둘째\r\n줄\r\n\r\n3화 본문", out.toString(StandardCharsets.UTF_8));
    }

    @Test
    void emptyTitleHeading() {
        assertEquals("7화", TxtManuscriptWriter.chapterHeading(new ExportChapter(1L, 7, "  ", null)));
        assertEquals("7화", TxtManuscriptWriter.chapterHeading(new ExportChapter(1L, 7, null, null)));
    }

    @Test
    void splitFilesZip() throws IOException {
        byte[] bytes = run(options(true, false, true), headers());
        Map<String, byte[]> entries = new LinkedHashMap<>();
        try (ZipInputStream zin = new ZipInputStream(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8)) {
            ZipEntry e;
            while ((e = zin.getNextEntry()) != null) {
                entries.put(e.getName(), zin.readAllBytes());
            }
        }
        assertEquals(List.of("작품/Chapters/001_첫번째만남.txt", "작품/Chapters/002_운명의 시작.txt",
                "작품/Chapters/003_운명의 시작.txt"), new ArrayList<>(entries.keySet()));
        byte[] first = entries.get("작품/Chapters/001_첫번째만남.txt");
        assertArrayEquals(TxtManuscriptWriter.UTF8_BOM, Arrays.copyOf(first, 3));
        assertEquals("첫 문단\r\n\r\n둘째\r\n줄", new String(first, 3, first.length - 3, StandardCharsets.UTF_8));
    }

    @Test
    void splitFilesDedupesNames() throws IOException {
        ExportRequest r = new ExportRequest();
        r.setSplitFiles(true);
        r.setFileNamePattern("{title}");
        r.setBom(false);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ManuscriptPackager.write(writer, "작/품", headers(), loader, ExportOptions.from(r), out);
        List<String> names = new ArrayList<>();
        try (ZipInputStream zin = new ZipInputStream(new ByteArrayInputStream(out.toByteArray()),
                StandardCharsets.UTF_8)) {
            ZipEntry e;
            while ((e = zin.getNextEntry()) != null) {
                names.add(e.getName());
            }
        }
        assertEquals(List.of("작품/Chapters/첫번째만남.txt", "작품/Chapters/운명의 시작.txt",
                "작품/Chapters/운명의 시작 (2).txt"), names);
    }

    @Test
    void downloadNamesAndTypes() {
        ExportOptions single = options(false, true, true);
        ExportOptions split = options(true, true, true);
        assertEquals("작품_전체원고.txt", ManuscriptPackager.downloadFileName("작품", single, writer));
        assertEquals("작품.zip", ManuscriptPackager.downloadFileName("작품", split, writer));
        assertEquals("untitled.zip", ManuscriptPackager.downloadFileName("???", split, writer));
        assertEquals("text/plain; charset=UTF-8", ManuscriptPackager.contentType(single, writer));
        assertEquals("application/zip", ManuscriptPackager.contentType(split, writer));
    }

    @Test
    void outputStreamNotClosedBySplit() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream() {
            boolean closed;

            @Override
            public void close() {
                closed = true;
            }

            @Override
            public String toString() {
                return String.valueOf(closed);
            }
        };
        ManuscriptPackager.write(writer, "작품", headers(), loader, options(true, true, true), out);
        assertEquals("false", out.toString());
        assertTrue(out.size() > 0);
    }
}
