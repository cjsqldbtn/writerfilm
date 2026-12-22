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

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.export.dto.ExportChapter;
import com.ha.writerfilm.export.dto.ExportRequest;

/**
 * 원고를 파일로 만들어 응답에 바로 스트리밍한다. 서버에 파일을 저장하지 않는다.
 *
 * TODO EXPORT_HISTORY 기록: 테이블의 FILE_PATH(NOT NULL)는 저장된 파일 경로를 전제로 한다. 지금은 파일을 저장하지 않으므로
 * 기록하지 않는다. 내보내기 이력이 필요해지면 FILE_PATH 의미(다운로드 파일명 등)나 NULL 허용을 먼저 결정할 것.
 */
@Service
public class ExportServiceImpl implements ExportService {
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
        return new ExportPlan(novelId, novelTitle, chapters, options, writer,
                ManuscriptPackager.downloadFileName(novelTitle, options, writer),
                ManuscriptPackager.contentType(options, writer));
    }

    @Override
    @Transactional(readOnly = true)
    public void write(ExportPlan plan, OutputStream out) throws IOException {
        ManuscriptPackager.write(plan.writer(), plan.novelTitle(), plan.chapters(),
                header -> exportMapper.findChapterWithContent(plan.novelId(), header.getChapterId()),
                plan.options(), out);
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
