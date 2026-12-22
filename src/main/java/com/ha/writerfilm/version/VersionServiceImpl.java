package com.ha.writerfilm.version;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.chapter.ChapterConflictException;
import com.ha.writerfilm.chapter.ChapterMapper;
import com.ha.writerfilm.chapter.ChapterService;
import com.ha.writerfilm.chapter.ContentReplacement;
import com.ha.writerfilm.chapter.dto.ChapterDetailDto;
import com.ha.writerfilm.chapter.dto.ChapterSummaryDto;
import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.common.text.ByteLength;
import com.ha.writerfilm.version.dto.VersionCreateRequest;
import com.ha.writerfilm.version.dto.VersionDetailDto;
import com.ha.writerfilm.version.dto.VersionRestoreRequest;
import com.ha.writerfilm.version.dto.VersionRestoreResult;
import com.ha.writerfilm.version.dto.VersionSummaryDto;

@Service
public class VersionServiceImpl implements VersionService {
    /** WRITING_VERSION.VERSION_MEMO VARCHAR2(500) */
    private static final int MEMO_MAX_BYTES = 500;
    private static final DateTimeFormatter MEMO_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    static final String BACKUP_MEMO = "복원 전 원고 (자동 보관)";

    private final VersionMapper mapper;
    private final VersionRecorder recorder;
    private final ChapterMapper chapterMapper;
    private final ChapterService chapterService;
    private final NovelAccessValidator accessValidator;

    public VersionServiceImpl(VersionMapper mapper, VersionRecorder recorder, ChapterMapper chapterMapper,
            ChapterService chapterService, NovelAccessValidator accessValidator) {
        this.mapper = mapper;
        this.recorder = recorder;
        this.chapterMapper = chapterMapper;
        this.chapterService = chapterService;
        this.accessValidator = accessValidator;
    }

    @Override
    @Transactional(readOnly = true)
    public List<VersionSummaryDto> getVersions(Long memberId, Long chapterId) {
        ChapterSummaryDto chapter = chapterMapper.findSummaryById(chapterId);
        if (chapter == null) {
            throw ApiException.notFound("회차를 찾을 수 없습니다.");
        }
        accessValidator.checkOwner(memberId, chapter.getNovelId());
        return mapper.findByChapterId(chapterId);
    }

    @Override
    @Transactional(readOnly = true)
    public VersionDetailDto getVersion(Long memberId, Long versionId) {
        VersionDetailDto version = mapper.findDetailById(versionId);
        if (version == null) {
            throw ApiException.notFound("버전을 찾을 수 없습니다.");
        }
        accessValidator.checkOwner(memberId, version.getNovelId());
        if (version.getContent() == null) {
            version.setContent("");
        }
        return version;
    }

    /** 수동 버전: 서버에 저장된 현재 회차 본문을 남긴다 */
    @Override
    @Transactional
    public VersionSummaryDto createManual(Long memberId, Long chapterId, VersionCreateRequest request) {
        ChapterDetailDto chapter = chapterService.getChapter(memberId, chapterId); // 404/403 검증 포함
        if (request.getBaseUpdatedAt() != null && !Objects.equals(chapter.getUpdatedAt(), request.getBaseUpdatedAt())) {
            throw new ChapterConflictException(chapterId, chapter.getUpdatedAt(), chapter.getWordCount());
        }
        String memo = validMemo(request.getMemo());
        int wordCount = chapter.getWordCount() == null ? 0 : chapter.getWordCount();
        return recorder.insert(chapterId, chapter.getContent(), wordCount, VersionType.MANUAL, memo);
    }

    @Override
    @Transactional
    public VersionSummaryDto updateMemo(Long memberId, Long versionId, String memo) {
        loadOwnedSummary(memberId, versionId);
        mapper.updateMemo(versionId, validMemo(memo));
        return mapper.findSummaryById(versionId);
    }

    /** 수동·복원 버전만 삭제할 수 있다. 자동 버전은 보존 개수 정책으로 정리된다. */
    @Override
    @Transactional
    public void deleteVersion(Long memberId, Long versionId) {
        VersionSummaryDto version = loadOwnedSummary(memberId, versionId);
        if (version.getVersionType() == null || !version.getVersionType().deletableByUser()) {
            throw ApiException.badRequest("자동 버전은 삭제할 수 없습니다. 오래된 자동 버전은 보존 개수를 넘으면 자동으로 정리됩니다.");
        }
        mapper.delete(versionId);
    }

    /**
     * 버전 복원 (설계서 5.5: 과거 버전을 덮어쓰지 않고 복원 시점의 새로운 버전 생성).
     * <ol>
     * <li>자동 저장과 같은 경로({@link ChapterService#replaceContent})로 수정 토큰을 확인하고 본문을 교체하며 집필 로그를 기록한다.</li>
     * <li>복원 직전 본문을 자동 버전으로 보관한다 (마지막 버전과 같은 내용이거나 비어 있으면 생략).</li>
     * <li>복원한 본문을 RESTORE 버전으로 새로 남긴다.</li>
     * </ol>
     */
    @Override
    @Transactional
    public VersionRestoreResult restore(Long memberId, Long versionId, VersionRestoreRequest request) {
        VersionDetailDto version = getVersion(memberId, versionId);
        String memo = validMemo(request.getMemo());
        if (memo == null) {
            memo = version.getCreatedAt() == null ? "이전 버전에서 복원"
                    : version.getCreatedAt().format(MEMO_TIME) + " 버전에서 복원";
        }

        ContentReplacement r = chapterService.replaceContent(memberId, version.getChapterId(), version.getContent(),
                request.getBaseUpdatedAt());
        if (!r.changed()) {
            return new VersionRestoreResult(version.getChapterId(), r.saved().wordCount(), r.saved().updatedAt(),
                    false, null, null);
        }
        VersionSummaryDto backup = recorder.backupBeforeRestore(version.getChapterId(), r.oldContent(),
                r.oldWordCount(), BACKUP_MEMO);
        VersionSummaryDto restored = recorder.insert(version.getChapterId(), r.newContent(), r.saved().wordCount(),
                VersionType.RESTORE, memo);
        recorder.pruneAuto(version.getChapterId());
        return new VersionRestoreResult(version.getChapterId(), r.saved().wordCount(), r.saved().updatedAt(), true,
                backup, restored);
    }

    private VersionSummaryDto loadOwnedSummary(Long memberId, Long versionId) {
        VersionSummaryDto version = mapper.findSummaryById(versionId);
        if (version == null) {
            throw ApiException.notFound("버전을 찾을 수 없습니다.");
        }
        accessValidator.checkOwner(memberId, version.getNovelId());
        return version;
    }

    /** 앞뒤 공백 제거, 빈 값은 null. VARCHAR2(500) 바이트 검증 */
    static String validMemo(String memo) {
        if (memo == null) {
            return null;
        }
        String trimmed = memo.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (!ByteLength.fits(trimmed, MEMO_MAX_BYTES)) {
            throw ApiException.badRequest("버전 메모가 너무 깁니다. (최대 500바이트, 한글 약 166자)");
        }
        return trimmed;
    }
}
