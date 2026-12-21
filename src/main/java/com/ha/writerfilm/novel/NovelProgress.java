package com.ha.writerfilm.novel;

/**
 * 작품 진행률 계산 (설계서 5.1: 진행률(%) = 현재 누적 글자 수 / 목표 글자 수 × 100).
 * 목표가 0(미설정)이면 null, 목표 초과 시 100을 넘을 수 있다. 소수점 첫째 자리 반올림.
 */
public final class NovelProgress {

    private NovelProgress() {
    }

    public static Double rate(long currentWordCount, Long targetWordCount) {
        if (targetWordCount == null || targetWordCount <= 0) {
            return null;
        }
        return Math.round(currentWordCount * 1000.0 / targetWordCount) / 10.0;
    }
}
