package com.ha.writerfilm.export;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.export.dto.ExportChapter;
import com.ha.writerfilm.export.dto.ExportHistoryItem;
import com.ha.writerfilm.export.dto.ExportRequest;

/**
 * 원고를 파일로 만들어 응답에 바로 스트리밍한다. 서버에 파일을 저장하지 않는다.
 * 파일을 다 쓰면 EXPORT_HISTORY에 한 건 기록한다 (FILE_PATH는 NULL, DB변경_v4.6 Q6).
 */
@Service
public class ExportServiceImpl implements ExportService {
    private static final Logger log = LoggerFactory.getLogger(ExportServiceImpl.class);

    /**
     * DOCX 문서 하나에 넣을 수 있는 본문 HTML 최대 글자 수. 문서 전체를 메모리에서 만들기 때문에 둔 제한이다 (300만 자 ≈ 힙 150MB,
     * 1초 미만). 한 파일이면 선택한 회차의 합계, 회차별 분리면 회차 하나 기준.
     */
    public static final long MAX_DOCX_CHARS = 3_000_000L;
    /**
     * PDF로 한 번에 내보낼 수 있는 본문 HTML 최대 글자 수 (선택한 회차 합계, 회차별 분리여도 합계). openhtmltopdf 조판이 초당 약 3만 자로
     * 느려서(100만 자 ≈ 30~40초, CPU 한 개 점유) 요청 하나가 너무 오래 걸리지 않도록 둔 제한이다. 6천 자 회차 기준 약 160화.
     */
    public static final long MAX_PDF_CHARS = 1_000_000L;
    /** 최근 내보내기 이력 조회 건수 */
    public static final int HISTORY_LIMIT = 20;

    private final ExportMapper exportMapper;
    private final NovelAccessValidator novelAccessValidator;
    private final Map<ExportFormat, ManuscriptWriter> writers = new EnumMap<>(ExportFormat.class);

    public ExportServiceImpl(ExportMapper exportMapper, NovelAccessValidator novelAccessValidator,
            List<ManuscriptWriter> writers) {
        this.exportMapper = exportMapper;
        this.novelAccessValidator = novelAccessValidator;
        for (ManuscriptWriter writer : writers) {
            this.writers.put(writer.format(), writer);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ExportPlan prepare(Long memberId, Long novelId, ExportRequest request) {
        novelAccessValidator.checkOwner(memberId, novelId);
        ExportOptions options = ExportOptions.from(request);
        ManuscriptWriter writer = writers.get(options.format());
        if (writer == null) {
            throw ApiException.badRequest(options.format() + " 형식은 아직 준비 중입니다.");
        }
        String novelTitle = exportMapper.findNovelTitle(novelId);
        if (novelTitle == null) {
            throw ApiException.notFound("작품을 찾을 수 없습니다.");
        }
        List<ExportChapter> chapters = selectChapters(exportMapper.findChapters(novelId),
                request == null ? null : request.getChapterIds());
        if (options.format().usesTypography()) {
            checkDocumentSize(options.format(), chapters, options.splitFiles());
        }
        return new ExportPlan(novelId, novelTitle, chapters, options, writer,
                ManuscriptPackager.downloadFileName(novelTitle, options, writer),
                ManuscriptPackager.contentType(options, writer));
    }

    /**
     * 트랜잭션 없이 회차마다 본문을 읽는다 (조판에 시간이 걸리는 DOCX/PDF 동안 트랜잭션을 붙잡지 않도록). 다 쓴 뒤 이력을 기록하되,
     * 파일은 이미 보냈으므로 이력 기록이 실패해도 내보내기는 실패로 돌리지 않는다.
     */
    @Override
    public void write(ExportPlan plan, OutputStream out) throws IOException {
        ManuscriptPackager.write(plan.writer(), plan.novelTitle(), plan.chapters(),
                header -> exportMapper.findChapterWithContent(plan.novelId(), header.getChapterId()),
                plan.options(), out);
        try {
            exportMapper.insertHistory(plan.novelId(), plan.options().format().name());
        } catch (RuntimeException e) {
            log.warn("내보내기 이력 기록 실패 (novelId={}): {}", plan.novelId(), e.toString());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExportHistoryItem> recentHistory(Long memberId, Long novelId) {
        novelAccessValidator.checkOwner(memberId, novelId);
        return exportMapper.findRecentHistory(novelId, HISTORY_LIMIT);
    }

    /** DOCX/PDF 크기 제한 ({@link #MAX_DOCX_CHARS}, {@link #MAX_PDF_CHARS}). 넘으면 400 */
    static void checkDocumentSize(ExportFormat format, List<ExportChapter> chapters, boolean splitFiles) {
        long total = 0;
        long largest = 0;
        for (ExportChapter c : chapters) {
            long len = c.getContentLength() == null ? 0 : c.getContentLength();
            total += len;
            largest = Math.max(largest, len);
        }
        if (format == ExportFormat.PDF && total > MAX_PDF_CHARS) {
            throw ApiException.badRequest("선택한 회차가 너무 많아 PDF로 한 번에 만들 수 없습니다 (본문 " + MAX_PDF_CHARS / 10_000
                    + "만 자 이하). 회차를 나눠 선택해 주세요.");
        }
        if (format == ExportFormat.DOCX && (splitFiles ? largest : total) > MAX_DOCX_CHARS) {
            throw ApiException.badRequest(splitFiles ? "회차 본문이 너무 길어 DOCX로 만들 수 없습니다."
                    : "선택한 회차가 너무 많아 한 파일로 만들 수 없습니다. 회차를 나눠 선택하거나 회차별 파일로 나눠 내보내 주세요.");
        }
    }

    /**
     * 요청한 회차만 골라 회차 번호 순(all의 순서)으로 돌려준다. requestedIds가 비어 있으면 전체.
     * 작품에 없는 회차 ID가 있으면 400, 내보낼 회차가 없으면 400.
     */
    static List<ExportChapter> selectChapters(List<ExportChapter> all, List<Long> requestedIds) {
        List<ExportChapter> result;
        if (requestedIds == null || requestedIds.isEmpty()) {
            result = all;
        } else {
            if (requestedIds.stream().anyMatch(Objects::isNull)) {
                throw ApiException.badRequest("회차 ID가 올바르지 않습니다.");
            }
            Set<Long> wanted = new LinkedHashSet<>(requestedIds);
            result = new ArrayList<>();
            for (ExportChapter c : all) {
                if (wanted.remove(c.getChapterId())) {
                    result.add(c);
                }
            }
            if (!wanted.isEmpty()) {
                throw ApiException.badRequest("이 작품에 없는 회차가 포함되어 있습니다: " + wanted);
            }
        }
        if (result.isEmpty()) {
            throw ApiException.badRequest("내보낼 회차가 없습니다.");
        }
        return result;
    }
}
