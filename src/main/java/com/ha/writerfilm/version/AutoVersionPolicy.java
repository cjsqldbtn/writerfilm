package com.ha.writerfilm.version;

import java.time.Duration;
import java.util.Objects;

/**
 * 자동 버전 생성 정책 (설계서 5.5, 12 "버전 생성: 자동 버전 + 수동 버전"). 순수 로직이다.
 *
 * <p>자동 저장(1~2초 Debounce)과 버전 생성은 분리한다. 자동 저장이 성공해 본문이 바뀔 때마다 아래 순서로 판단한다.
 * <ol>
 * <li><b>큰 변경 직전 보관 (BEFORE)</b>: 이번 저장의 추가+삭제 글자 수가 {@code largeChangeChars} 이상이면
 * 저장 직전 본문을 버전으로 남긴다. 실수로 큰 덩어리를 지우거나 덮어써도 바로 앞 상태로 돌아갈 수 있다.
 * (직전 본문이 비어 있거나 마지막 버전과 같은 내용이면 만들지 않는다.)</li>
 * <li><b>첫 버전</b>: 회차에 버전이 하나도 없으면, 직전 본문이 있으면 그것을(기존 원고 보관, BEFORE),
 * 직전 본문이 비어 있으면 저장한 본문을(AFTER) 첫 버전으로 남긴다.</li>
 * <li><b>시간 간격 (AFTER)</b>: 마지막 버전(유형 무관)으로부터 {@code interval} 이상 지났고 저장한 본문이 마지막 버전과
 * 다르면 저장한 본문을 버전으로 남긴다. 계속 집필하면 약 interval마다 한 번씩 버전이 쌓인다.</li>
 * </ol>
 * 보존: 작품별 자동 버전은 최근 {@code autoKeep}개만(v4.4 결정: 작품당 10개) 남기고 오래된 것부터 지운다. 수동·복원 버전은 개수 제한 없이 보존한다.
 *
 * @param interval         자동 버전 최소 시간 간격
 * @param largeChangeChars 한 번의 저장에서 이 글자 수 이상 추가+삭제되면 "의미 있는 변경"으로 본다
 * @param autoKeep         작품별 자동 버전 보존 개수
 */
public record AutoVersionPolicy(Duration interval, int largeChangeChars, int autoKeep) {

    public static final Duration DEFAULT_INTERVAL = Duration.ofMinutes(10);
    public static final int DEFAULT_LARGE_CHANGE_CHARS = 500;
    public static final int DEFAULT_AUTO_KEEP = 10;

    public AutoVersionPolicy {
        Objects.requireNonNull(interval, "interval");
        if (interval.isNegative() || interval.isZero()) {
            throw new IllegalArgumentException("자동 버전 간격은 0보다 커야 합니다.");
        }
        if (largeChangeChars < 1) {
            throw new IllegalArgumentException("큰 변경 기준 글자 수는 1 이상이어야 합니다.");
        }
        if (autoKeep < 1) {
            throw new IllegalArgumentException("자동 버전 보존 개수는 1 이상이어야 합니다.");
        }
    }

    public static AutoVersionPolicy defaults() {
        return new AutoVersionPolicy(DEFAULT_INTERVAL, DEFAULT_LARGE_CHANGE_CHARS, DEFAULT_AUTO_KEEP);
    }

    /** 어떤 본문을 자동 버전으로 남길지 */
    public enum Decision {
        /** 만들지 않음 */
        NONE,
        /** 저장 직전 본문을 남김 */
        BEFORE,
        /** 저장한(새) 본문을 남김 */
        AFTER
    }

    /**
     * 회차의 마지막 버전 정보
     *
     * @param elapsed     마지막 버전 생성 후 지난 시간 (DB 시각 기준)
     * @param contentHash 마지막 버전 본문 해시 (없으면 null: 항상 다른 내용으로 본다)
     */
    public record LastVersion(Duration elapsed, String contentHash) {
    }

    /** 자동 저장 한 번의 본문 변화 */
    public record Change(String oldHash, boolean oldBlank, String newHash, boolean newBlank, int changedChars) {
    }

    /**
     * @param last   회차의 마지막 버전 (없으면 null)
     * @param change 이번 자동 저장의 변화
     */
    public Decision decide(LastVersion last, Change change) {
        boolean oldSameAsLast = last != null && Objects.equals(change.oldHash(), last.contentHash());
        if (change.changedChars() >= largeChangeChars && !change.oldBlank() && !oldSameAsLast) {
            return Decision.BEFORE;
        }
        if (last == null) {
            if (!change.oldBlank()) {
                return Decision.BEFORE;
            }
            return change.newBlank() ? Decision.NONE : Decision.AFTER;
        }
        boolean intervalPassed = last.elapsed() != null && last.elapsed().compareTo(interval) >= 0;
        if (intervalPassed && !change.newBlank() && !Objects.equals(change.newHash(), last.contentHash())) {
            return Decision.AFTER;
        }
        return Decision.NONE;
    }
}
