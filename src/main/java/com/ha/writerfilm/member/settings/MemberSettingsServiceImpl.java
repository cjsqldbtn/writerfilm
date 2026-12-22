package com.ha.writerfilm.member.settings;

import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.chapter.ChapterMapper;
import com.ha.writerfilm.chapter.dto.ChapterDetailDto;
import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.text.TextCounter;
import com.ha.writerfilm.schedule.ScheduleService;
import com.ha.writerfilm.version.VersionMapper;
import com.ha.writerfilm.version.dto.VersionDetailDto;

@Service
public class MemberSettingsServiceImpl implements MemberSettingsService {
    private final MemberSettingsMapper mapper;
    private final ChapterMapper chapterMapper;
    private final VersionMapper versionMapper;
    /**
     * 일정 모듈도 이 서비스(주말 제외 설정)를 사용하므로 생성자 순환 참조를 피하기 위해 지연 조회한다.
     */
    private final ObjectProvider<ScheduleService> scheduleService;

    public MemberSettingsServiceImpl(MemberSettingsMapper mapper, ChapterMapper chapterMapper,
            VersionMapper versionMapper, ObjectProvider<ScheduleService> scheduleService) {
        this.mapper = mapper;
        this.chapterMapper = chapterMapper;
        this.versionMapper = versionMapper;
        this.scheduleService = scheduleService;
    }

    @Override
    @Transactional(readOnly = true)
    public MemberSettings get(Long memberId) {
        MemberSettingsRow row = mapper.findByMemberId(memberId);
        if (row == null) {
            throw ApiException.notFound("회원 정보를 찾을 수 없습니다.");
        }
        return row.toSettings();
    }

    @Override
    @Transactional
    public MemberSettings getForWrite(Long memberId) {
        MemberSettingsRow row = mapper.findByMemberIdForUpdate(memberId);
        if (row == null) {
            throw ApiException.notFound("회원 정보를 찾을 수 없습니다.");
        }
        return row.toSettings();
    }

    /**
     * 설정 변경 (하나의 트랜잭션).
     * <ol>
     * <li>주말 제외 옵션이 바뀌면 저장하기 전에 지난 날짜 일정 스냅샷을 고정한다(설계서 5.3, [N3]).</li>
     * <li>글자 수 기준이 바뀌면 회원의 모든 회차(삭제된 작품 포함) WORD_COUNT를 새 기준으로 다시 계산한다.
     * 자동 저장 수정 토큰인 CHAPTER.UPDATED_AT은 바꾸지 않는다. 집필 로그는 소급하지 않는다.</li>
     * </ol>
     */
    @Override
    @Transactional
    public MemberSettings update(Long memberId, MemberSettings settings) {
        MemberSettingsPolicy.validate(settings);
        MemberSettingsRow row = mapper.findByMemberIdForUpdate(memberId);
        if (row == null) {
            throw ApiException.notFound("회원 정보를 찾을 수 없습니다.");
        }
        MemberSettings before = row.toSettings();

        // 주말 옵션이나 하루 최소 집필량이 바뀌면 지난 날짜의 판정 기준을 먼저 고정한다(v4.2 N3, v4.3)
        if (before.excludeWeekends() != settings.excludeWeekends()
                || before.minDailyCount() != settings.minDailyCount()) {
            scheduleService.getObject().freezePastSnapshots(memberId);
        }

        mapper.update(memberId, settings.minDailyCount(),
                MemberSettingsPolicy.toFlag(settings.countSpaces()),
                MemberSettingsPolicy.toFlag(settings.includeDeadlineDay()),
                MemberSettingsPolicy.toFlag(settings.excludeWeekends()));

        if (before.countSpaces() != settings.countSpaces()) {
            recountWordCounts(memberId, settings.countSpaces());
        }
        return get(memberId);
    }

    /** 본문(CLOB)을 회차·버전 단위로 하나씩 읽어 메모리 사용을 제한한다. 값이 같으면 갱신하지 않는다. */
    private void recountWordCounts(Long memberId, boolean countSpaces) {
        List<Long> chapterIds = chapterMapper.findAllIdsByMember(memberId);
        for (Long chapterId : chapterIds) {
            ChapterDetailDto chapter = chapterMapper.findContentForRecount(chapterId);
            if (chapter == null) {
                continue;
            }
            int count = TextCounter.count(chapter.getContent(), countSpaces);
            if (chapter.getWordCount() == null || chapter.getWordCount() != count) {
                chapterMapper.updateWordCountOnly(chapterId, count);
            }
            recountVersions(chapterId, countSpaces);
        }
    }

    /** 버전 목록·비교 화면의 글자 수도 같은 기준을 따르도록 함께 다시 센다. */
    private void recountVersions(Long chapterId, boolean countSpaces) {
        for (Long versionId : versionMapper.findIdsForRecount(chapterId)) {
            VersionDetailDto version = versionMapper.findContentForRecount(versionId);
            if (version == null) {
                continue;
            }
            int count = TextCounter.count(version.getContent(), countSpaces);
            if (version.getWordCount() == null || version.getWordCount() != count) {
                versionMapper.updateWordCountOnly(versionId, count);
            }
        }
    }
}
