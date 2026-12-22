package com.ha.writerfilm.chapter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.chapter.dto.ChapterContentRequest;
import com.ha.writerfilm.chapter.dto.ChapterCreateRequest;
import com.ha.writerfilm.chapter.dto.ChapterDetailDto;
import com.ha.writerfilm.chapter.dto.ChapterSaveResult;
import com.ha.writerfilm.chapter.dto.ChapterSummaryDto;
import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.common.text.ByteLength;
import com.ha.writerfilm.common.text.TextCounter;
import com.ha.writerfilm.common.text.TextDiff;
import com.ha.writerfilm.member.settings.MemberSettingsService;
import com.ha.writerfilm.version.VersionRecorder;
import com.ha.writerfilm.writinglog.WritingLogService;

@Service
public class ChapterServiceImpl implements ChapterService {
    /** CHAPTER.TITLE VARCHAR2(200) */
    private static final int TITLE_MAX_BYTES = 200;

    private final ChapterMapper mapper;
    private final NovelAccessValidator accessValidator;
    private final WritingLogService writingLogService;
    private final MemberSettingsService settingsService;
    private final VersionRecorder versionRecorder;

    public ChapterServiceImpl(ChapterMapper mapper, NovelAccessValidator accessValidator,
            WritingLogService writingLogService, MemberSettingsService settingsService,
            VersionRecorder versionRecorder) {
        this.mapper = mapper;
        this.accessValidator = accessValidator;
        this.writingLogService = writingLogService;
        this.settingsService = settingsService;
        this.versionRecorder = versionRecorder;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChapterSummaryDto> getChapters(Long memberId, Long novelId) {
        accessValidator.checkOwner(memberId, novelId);
        return mapper.findByNovelId(novelId);
    }

    @Override
    @Transactional
    public ChapterDetailDto createChapter(Long memberId, Long novelId, ChapterCreateRequest request) {
        accessValidator.checkOwner(memberId, novelId);
        String title = validTitle(request.getTitle());
        String content = request.getContent() == null ? "" : request.getContent();

        lockNovel(novelId); // 동시 생성 시 CHAPTER_NO 중복 방지
        ChapterInsertParam param = new ChapterInsertParam();
        param.setNovelId(novelId);
        param.setChapterNo(mapper.nextChapterNo(novelId));
        param.setTitle(title);
        param.setContent(content);
        param.setWordCount(TextCounter.count(content, countSpaces(memberId)));
        mapper.insert(param);

        // 초기 본문도 오늘의 작성량(추가)으로 기록
        writingLogService.record(novelId, param.getChapterId(), param.getWordCount(), 0);
        return mapper.findDetailById(param.getChapterId());
    }

    @Override
    @Transactional(readOnly = true)
    public ChapterDetailDto getChapter(Long memberId, Long chapterId) {
        ChapterDetailDto detail = mapper.findDetailById(chapterId);
        if (detail == null) {
            throw ApiException.notFound("회차를 찾을 수 없습니다.");
        }
        accessValidator.checkOwner(memberId, detail.getNovelId());
        if (detail.getContent() == null) {
            detail.setContent("");
        }
        return detail;
    }

    @Override
    @Transactional
    public ChapterSummaryDto updateTitle(Long memberId, Long chapterId, String title) {
        loadOwnedSummary(memberId, chapterId);
        mapper.updateTitle(chapterId, validTitle(title));
        return mapper.findSummaryById(chapterId);
    }

    /**
     * 자동 저장. 본문 저장과 집필 로그 기록, 자동 버전 생성을 하나의 트랜잭션으로 처리한다(설계서 7.5, 5.5).
     * 수정 토큰(UPDATED_AT)이 다르면 409를 반환해 덮어쓰기를 막는다(설계서 5.2, 9).
     */
    @Override
    @Transactional
    public ChapterSaveResult saveContent(Long memberId, Long chapterId, ChapterContentRequest request) {
        ContentReplacement r = replaceContent(memberId, chapterId, request.getContent(), request.getBaseUpdatedAt());
        if (r.changed()) {
            // 버전 생성은 자동 저장과 분리된 정책으로 판단한다 (설계서 5.5: 일정 시간 간격, 의미 있는 변경량)
            versionRecorder.afterAutosave(chapterId, r.oldContent(), r.oldWordCount(), r.newContent(),
                    r.saved().wordCount(), r.diff().added() + r.diff().deleted());
        }
        return r.saved();
    }

    @Override
    @Transactional
    public ContentReplacement replaceContent(Long memberId, Long chapterId, String newContent,
            LocalDateTime baseUpdatedAt) {
        ChapterDetailDto current = mapper.findDetailById(chapterId);
        if (current == null) {
            throw ApiException.notFound("회차를 찾을 수 없습니다.");
        }
        accessValidator.checkOwner(memberId, current.getNovelId());

        String oldContent = current.getContent() == null ? "" : current.getContent();
        int oldWordCount = current.getWordCount() == null ? 0 : current.getWordCount();

        // 내용이 같으면 저장/로그 없이 현재 토큰을 돌려준다(토큰이 달랐다면 클라이언트가 최신 토큰으로 동기화됨).
        if (oldContent.equals(newContent)) {
            return new ContentReplacement(current.getNovelId(), oldContent, oldWordCount, newContent, false,
                    TextDiff.Result.NONE, new ChapterSaveResult(chapterId, current.getWordCount(), current.getUpdatedAt()));
        }
        if (!Objects.equals(current.getUpdatedAt(), baseUpdatedAt)) {
            throw new ChapterConflictException(chapterId, current.getUpdatedAt(), current.getWordCount());
        }

        boolean countSpaces = countSpaces(memberId);
        int wordCount = TextCounter.count(newContent, countSpaces);
        int updated = mapper.updateContent(chapterId, newContent, wordCount, baseUpdatedAt);
        if (updated == 0) {
            // 조회 이후 다른 저장이 먼저 커밋된 경우
            ChapterSummaryDto latest = mapper.findSummaryById(chapterId);
            if (latest == null) {
                throw ApiException.notFound("회차를 찾을 수 없습니다.");
            }
            throw new ChapterConflictException(chapterId, latest.getUpdatedAt(), latest.getWordCount());
        }

        // 조건부 UPDATE가 성공했으므로 oldContent는 baseUpdatedAt 시점의 본문이다.
        // 글자 수와 같은 기준(회원 공백 포함/제외 설정)으로 추가/삭제량을 계산한다.
        TextDiff.Result diff = TextDiff.diffHtml(oldContent, newContent, countSpaces);
        writingLogService.record(current.getNovelId(), chapterId, diff.added(), diff.deleted());

        // DB에 저장된 TIMESTAMP 값을 그대로 다시 읽어 반환 (다음 저장의 토큰으로 정확히 왕복되도록)
        ChapterSummaryDto saved = mapper.findSummaryById(chapterId);
        return new ContentReplacement(current.getNovelId(), oldContent, oldWordCount, newContent, true, diff,
                new ChapterSaveResult(chapterId, saved.getWordCount(), saved.getUpdatedAt()));
    }

    /** 회차 삭제. 집필 로그는 FK ON DELETE SET NULL로 보존되어 통계가 유지된다. 뒤 회차 번호는 1씩 당긴다. */
    @Override
    @Transactional
    public void deleteChapter(Long memberId, Long chapterId) {
        ChapterSummaryDto chapter = loadOwnedSummary(memberId, chapterId);
        lockNovel(chapter.getNovelId());
        // 잠금 이후 최신 회차 번호로 다시 조회 (동시 순서 변경 대비)
        ChapterSummaryDto locked = mapper.findSummaryById(chapterId);
        if (locked == null) {
            throw ApiException.notFound("회차를 찾을 수 없습니다.");
        }
        mapper.delete(chapterId);
        mapper.shiftDownAfter(locked.getNovelId(), locked.getChapterNo());
    }

    @Override
    @Transactional
    public List<ChapterSummaryDto> reorder(Long memberId, Long novelId, List<Long> chapterIds) {
        accessValidator.checkOwner(memberId, novelId);
        lockNovel(novelId);
        ChapterOrderValidator.validate(chapterIds, mapper.findIdsByNovelId(novelId));

        // UNIQUE(NOVEL_ID, CHAPTER_NO) 충돌 방지: 임시 음수 → 1..n 재부여
        mapper.negateChapterNos(novelId);
        int no = 1;
        for (Long id : chapterIds) {
            mapper.updateChapterNo(novelId, id, no++);
        }
        return mapper.findByNovelId(novelId);
    }

    /**
     * 회원 글자 수 기준 (MEMBER.COUNT_SPACES).
     * 설정 변경(공백 기준 변경 시 전체 재계산)과 같은 회원 행 잠금을 잡아, 재계산 도중의 저장이
     * 이전 기준으로 글자 수를 쓰지 않게 한다.
     */
    private boolean countSpaces(Long memberId) {
        return settingsService.getForWrite(memberId).countSpaces();
    }

    /** 작품 행 잠금. 검증 이후 작품이 삭제되었으면 404 */
    private void lockNovel(Long novelId) {
        if (mapper.lockNovel(novelId) == null) {
            throw ApiException.notFound("작품을 찾을 수 없습니다.");
        }
    }

    private ChapterSummaryDto loadOwnedSummary(Long memberId, Long chapterId) {
        ChapterSummaryDto chapter = mapper.findSummaryById(chapterId);
        if (chapter == null) {
            throw ApiException.notFound("회차를 찾을 수 없습니다.");
        }
        accessValidator.checkOwner(memberId, chapter.getNovelId());
        return chapter;
    }

    private static String validTitle(String title) {
        String trimmed = title == null ? "" : title.trim();
        if (trimmed.isEmpty()) {
            throw ApiException.badRequest("회차 제목을 입력해 주세요.");
        }
        if (!ByteLength.fits(trimmed, TITLE_MAX_BYTES)) {
            throw ApiException.badRequest("회차 제목이 너무 깁니다. (최대 200바이트, 한글 약 66자)");
        }
        return trimmed;
    }
}
