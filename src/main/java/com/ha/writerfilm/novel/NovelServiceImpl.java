package com.ha.writerfilm.novel;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.common.text.ByteLength;
import com.ha.writerfilm.novel.dto.NovelDto;
import com.ha.writerfilm.novel.dto.NovelRequest;

@Service
public class NovelServiceImpl implements NovelService {
    /** NOVEL.TITLE VARCHAR2(200) */
    private static final int TITLE_MAX_BYTES = 200;

    private final NovelMapper mapper;
    private final NovelAccessValidator accessValidator;
    private final Clock clock;

    public NovelServiceImpl(NovelMapper mapper, NovelAccessValidator accessValidator, Clock clock) {
        this.mapper = mapper;
        this.accessValidator = accessValidator;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<NovelDto> getNovels(Long memberId) {
        List<NovelDto> novels = mapper.findByMemberId(memberId);
        novels.forEach(NovelServiceImpl::fillProgress);
        return novels;
    }

    @Override
    @Transactional(readOnly = true)
    public NovelDto getNovel(Long memberId, Long novelId) {
        accessValidator.checkOwner(memberId, novelId);
        return load(novelId);
    }

    @Override
    @Transactional
    public NovelDto createNovel(Long memberId, NovelRequest request) {
        String title = validTitle(request.getTitle());
        NovelDeadlinePolicy.validate(request.getDeadline(), LocalDate.now(clock));
        NovelStatus status = request.getStatus() == null ? NovelStatus.PLANNING
                : NovelStatus.parse(request.getStatus());

        NovelInsertParam param = new NovelInsertParam();
        param.setMemberId(memberId);
        param.setTitle(title);
        param.setTargetWordCount(request.getTargetWordCount());
        param.setDeadline(request.getDeadline());
        param.setStatus(status.name());
        mapper.insert(param);
        return load(param.getNovelId());
    }

    @Override
    @Transactional
    public NovelDto updateNovel(Long memberId, Long novelId, NovelRequest request) {
        accessValidator.checkOwner(memberId, novelId);
        String title = validTitle(request.getTitle());
        NovelDeadlinePolicy.validate(request.getDeadline(), LocalDate.now(clock));
        String status = request.getStatus() == null ? null : NovelStatus.parse(request.getStatus()).name();
        mapper.update(novelId, title, request.getTargetWordCount(), request.getDeadline(), status);
        return load(novelId);
    }

    @Override
    @Transactional
    public void deleteNovel(Long memberId, Long novelId) {
        accessValidator.checkOwner(memberId, novelId);
        try {
            // 회차/로그/스토리보드/캐릭터/세계관/일정 등은 FK ON DELETE CASCADE로 함께 삭제된다.
            mapper.delete(novelId);
        } catch (DataIntegrityViolationException e) {
            // PUBLISHER_CONTRACT.NOVEL_ID FK에는 ON DELETE CASCADE가 없다 (정산 이력 보호).
            throw ApiException.conflict("출판 계약이 등록된 작품은 삭제할 수 없습니다. 출판 계약 및 정산 정보를 먼저 정리해 주세요.");
        }
    }

    private NovelDto load(Long novelId) {
        NovelDto dto = mapper.findById(novelId);
        if (dto == null) {
            throw ApiException.notFound("작품을 찾을 수 없습니다.");
        }
        fillProgress(dto);
        return dto;
    }

    private static void fillProgress(NovelDto dto) {
        long current = dto.getCurrentWordCount() == null ? 0L : dto.getCurrentWordCount();
        dto.setCurrentWordCount(current);
        if (dto.getChapterCount() == null) {
            dto.setChapterCount(0);
        }
        dto.setProgressRate(NovelProgress.rate(current, dto.getTargetWordCount()));
    }

    private static String validTitle(String title) {
        String trimmed = title == null ? "" : title.trim();
        if (trimmed.isEmpty()) {
            throw ApiException.badRequest("작품 제목을 입력해 주세요.");
        }
        if (!ByteLength.fits(trimmed, TITLE_MAX_BYTES)) {
            throw ApiException.badRequest("작품 제목이 너무 깁니다. (최대 200바이트, 한글 약 66자)");
        }
        return trimmed;
    }
}
