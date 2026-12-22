package com.ha.writerfilm.version;

import java.time.Duration;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.ha.writerfilm.version.dto.LatestVersionInfo;
import com.ha.writerfilm.version.dto.VersionSummaryDto;

/**
 * 버전 행 기록 (자동 버전 정책 적용, 보존 개수 정리). 호출자의 트랜잭션 안에서 실행된다.
 * 회차 서비스(자동 저장)와 버전 서비스(수동 버전, 복원)가 함께 쓴다.
 *
 * <p>정책 값은 설정으로 바꿀 수 있다 (설계서 5.5 "보존: 버전 수 및 보관 기간 정책을 설정할 수 있도록 설계"):
 * {@code app.version.auto-interval-minutes}(기본 10), {@code app.version.large-change-chars}(기본 500),
 * {@code app.version.auto-keep}(기본 10, 작품 단위).
 */
@Component
public class VersionRecorder {
    private final VersionMapper mapper;
    private final AutoVersionPolicy policy;

    public VersionRecorder(VersionMapper mapper,
            @Value("${app.version.auto-interval-minutes:10}") long intervalMinutes,
            @Value("${app.version.large-change-chars:500}") int largeChangeChars,
            @Value("${app.version.auto-keep:10}") int autoKeep) {
        this.mapper = mapper;
        this.policy = new AutoVersionPolicy(Duration.ofMinutes(intervalMinutes), largeChangeChars, autoKeep);
    }

    public AutoVersionPolicy policy() {
        return policy;
    }

    /**
     * 자동 저장으로 본문이 바뀐 직후 호출한다. 정책에 따라 저장 직전 또는 저장한 본문을 자동 버전으로 남긴다.
     *
     * @param changedChars 이번 저장의 추가 + 삭제 글자 수 (집필 로그와 같은 기준)
     */
    public void afterAutosave(Long chapterId, String oldContent, int oldWordCount, String newContent,
            int newWordCount, int changedChars) {
        LatestVersionInfo latest = mapper.findLatest(chapterId);
        AutoVersionPolicy.LastVersion last = latest == null ? null
                : new AutoVersionPolicy.LastVersion(
                        latest.getElapsedSeconds() == null ? null : Duration.ofSeconds(latest.getElapsedSeconds()),
                        latest.getContentHash());
        String oldHash = ContentHash.sha256(oldContent);
        String newHash = ContentHash.sha256(newContent);
        AutoVersionPolicy.Decision decision = policy.decide(last, new AutoVersionPolicy.Change(
                oldHash, ContentHash.isBlank(oldContent), newHash, ContentHash.isBlank(newContent), changedChars));
        switch (decision) {
            case BEFORE -> insertRaw(chapterId, oldContent, oldWordCount, VersionType.AUTO, null, oldHash);
            case AFTER -> insertRaw(chapterId, newContent, newWordCount, VersionType.AUTO, null, newHash);
            case NONE -> {
                return;
            }
        }
        pruneAuto(chapterId);
    }

    /**
     * 복원 직전 본문 보관. 본문이 비어 있거나 마지막 버전과 같은 내용이면 만들지 않고 null을 반환한다.
     * 보관본은 자동 버전으로 기록한다 (보존 개수 정리 대상).
     */
    public VersionSummaryDto backupBeforeRestore(Long chapterId, String content, int wordCount, String memo) {
        if (ContentHash.isBlank(content)) {
            return null;
        }
        String hash = ContentHash.sha256(content);
        LatestVersionInfo latest = mapper.findLatest(chapterId);
        if (latest != null && Objects.equals(latest.getContentHash(), hash)) {
            return null;
        }
        Long id = insertRaw(chapterId, content, wordCount, VersionType.AUTO, memo, hash);
        return mapper.findSummaryById(id);
    }

    /** 버전 추가 후 요약 반환 */
    public VersionSummaryDto insert(Long chapterId, String content, int wordCount, VersionType type, String memo) {
        Long id = insertRaw(chapterId, content, wordCount, type, memo, ContentHash.sha256(content));
        return mapper.findSummaryById(id);
    }

    /** 회차가 속한 작품의 자동 버전 보존 개수 초과분 정리 (오래된 것부터) */
    public void pruneAuto(Long chapterId) {
        mapper.pruneAuto(chapterId, policy.autoKeep());
    }

    private Long insertRaw(Long chapterId, String content, int wordCount, VersionType type, String memo,
            String hash) {
        VersionInsertParam param = new VersionInsertParam();
        param.setChapterId(chapterId);
        param.setContent(content == null ? "" : content);
        param.setWordCount(wordCount);
        param.setVersionType(type);
        param.setVersionMemo(memo);
        param.setContentHash(hash);
        mapper.insert(param);
        return param.getVersionId();
    }
}
