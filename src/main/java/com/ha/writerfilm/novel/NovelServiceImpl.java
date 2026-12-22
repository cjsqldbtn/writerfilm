package com.ha.writerfilm.novel;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.order.OrderListValidator;
import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.common.text.ByteLength;
import com.ha.writerfilm.novel.dto.NovelContractDto;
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
    public List<NovelDto> reorderNovels(Long memberId, List<Long> novelIds) {
        mapper.lockMember(memberId);
        OrderListValidator.validate(novelIds, mapper.findIdsByMemberId(memberId), "novelIds", "전체 작품 목록");
        for (int i = 0; i < novelIds.size(); i++) {
            mapper.updateDisplayOrder(memberId, novelIds.get(i), i + 1);
        }
        return getNovels(memberId);
    }

    @Override
    @Transactional
    public void deleteNovel(Long memberId, Long novelId, boolean confirm) {
        accessValidator.checkOwner(memberId, novelId);
        if (!confirm) {
            List<NovelContractDto> contracts = mapper.findContracts(novelId);
            if (!contracts.isEmpty()) {
                throw new NovelContractsExistException(contracts);
            }
        }
        // 소프트 삭제: 회차/집필 로그/계약 등은 보존된다 (집필 로그는 통계에 계속 반영).
        if (mapper.softDelete(novelId) == 0) {
            throw ApiException.notFound("작품을 찾을 수 없습니다.");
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
