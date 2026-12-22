package com.ha.writerfilm.export;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.ha.writerfilm.export.dto.ExportChapter;

/**
 * 내보내기 결과물(단일 파일 또는 ZIP)을 만든다. DB에 의존하지 않으며 본문은 loader로 회차마다 읽어 온다.
 *
 * <pre>
 * 단일 파일: {파일명 규칙}.txt
 * 회차별 분리: {작품명}.zip
 *   └── {작품명}/Chapters/001_첫번째만남.txt …
 * </pre>
 */
public final class ManuscriptPackager {
    public static final String ZIP_CONTENT_TYPE = "application/zip";

    private ManuscriptPackager() {
    }

    /** 응답 파일명 */
    public static String downloadFileName(String novelTitle, ExportOptions options, ManuscriptWriter writer) {
        if (options.splitFiles()) {
            return ExportFileNames.sanitize(novelTitle) + ".zip";
        }
        return ExportFileNames.fileName(options.fileNamePattern(), novelTitle, null, null, writer.extension());
    }

    public static String contentType(ExportOptions options, ManuscriptWriter writer) {
        return options.splitFiles() ? ZIP_CONTENT_TYPE : writer.contentType();
    }

    /**
     * @param chapters 회차 번호 순으로 정렬된 회차 목록 (본문 없이)
     * @param loader   회차의 본문을 채운 객체를 돌려준다. 그 사이 삭제되어 null을 돌려주면 건너뛴다.
     */
    public static void write(ManuscriptWriter writer, String novelTitle, List<ExportChapter> chapters,
            Function<ExportChapter, ExportChapter> loader, ExportOptions options, OutputStream out)
            throws IOException {
        if (!options.splitFiles()) {
            writer.write(novelTitle, () -> new LoadingIterator(chapters.iterator(), loader), options, out);
            out.flush();
            return;
        }
        String dir = ExportFileNames.sanitize(novelTitle) + "/" + ExportFileNames.CHAPTERS_DIR + "/";
        ExportFileNames.Deduplicator names = new ExportFileNames.Deduplicator();
        ZipOutputStream zip = new ZipOutputStream(new NonClosingOutputStream(out), StandardCharsets.UTF_8);
        for (ExportChapter header : chapters) {
            ExportChapter chapter = loader.apply(header);
            if (chapter == null) {
                continue;
            }
            String name = names.unique(ExportFileNames.fileName(options.fileNamePattern(), novelTitle,
                    chapter.getChapterNo(), chapter.getTitle(), writer.extension()));
            zip.putNextEntry(new ZipEntry(dir + name));
            writer.write(novelTitle, List.of(chapter), options, zip);
            zip.closeEntry();
        }
        zip.finish();
        zip.close(); // NonClosingOutputStream 덕분에 응답 스트림은 닫히지 않는다
        out.flush();
    }

    /** next()에서 본문을 읽어 오는 반복자. loader가 null을 돌려준 회차는 건너뛴다. */
    private static final class LoadingIterator implements Iterator<ExportChapter> {
        private final Iterator<ExportChapter> source;
        private final Function<ExportChapter, ExportChapter> loader;
        private ExportChapter next;

        LoadingIterator(Iterator<ExportChapter> source, Function<ExportChapter, ExportChapter> loader) {
            this.source = source;
            this.loader = loader;
        }

        @Override
        public boolean hasNext() {
            while (next == null && source.hasNext()) {
                next = loader.apply(source.next());
            }
            return next != null;
        }

        @Override
        public ExportChapter next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }
            ExportChapter result = Objects.requireNonNull(next);
            next = null;
            return result;
        }
    }

    private static final class NonClosingOutputStream extends FilterOutputStream {
        NonClosingOutputStream(OutputStream out) {
            super(out);
        }

        @Override
        public void write(byte[] b, int off, int len) throws IOException {
            out.write(b, off, len);
        }

        @Override
        public void close() throws IOException {
            flush();
        }
    }
}
