package com.ha.writerfilm.common.text;

/**
 * 원고 저장 시 추가/삭제 글자 수 계산 (설계서 5.4, 5.7: 작성량과 삭제량을 구분해 기록).
 *
 * <p>공통 접두부/접미부를 먼저 제거한 뒤, 남은 가운데 구간에 Myers 차이 알고리즘(O((N+M)·D))을 적용해
 * 최소 편집 거리 D(= 추가 + 삭제)를 구한다. 따라서 한 번의 저장에 서로 멀리 떨어진 수정이 여러 개 있어도
 * 실제로 추가/삭제된 글자만 집계된다 (통계가 부풀려지지 않음).
 *
 * <p>항상 (추가 - 삭제) = (새 글자 수 - 이전 글자 수) 가 성립하므로 D만 알면
 * 추가 = (D + 차이) / 2, 삭제 = (D - 차이) / 2 로 구할 수 있다.
 *
 * <p>연산량이 {@link #MAX_WORK}를 넘으면(대량 교체 등) 계산을 중단하고, 가운데 구간 전체를 삭제 후 추가한 것으로
 * 보는 접두/접미 방식 결과를 사용한다(상한값).
 */
public final class TextDiff {

    /** Myers 탐색 연산량 상한 (대략 수천만 회 비교 이내로 저장 응답 지연을 막는다) */
    static final long MAX_WORK = 20_000_000L;

    private TextDiff() {
    }

    public record Result(int added, int deleted) {
        public static final Result NONE = new Result(0, 0);

        public boolean isEmpty() {
            return added == 0 && deleted == 0;
        }
    }

    /** HTML 원고 두 개를 공백 포함 기준({@link TextCounter#countableCodePoints(String)})으로 비교한다. */
    public static Result diffHtml(String oldHtml, String newHtml) {
        return diffHtml(oldHtml, newHtml, true);
    }

    /**
     * HTML 원고 두 개를 회원 글자 수 기준으로 비교한다. {@link TextCounter#count(String, boolean)}와 같은 코드 포인트
     * 배열을 쓰므로 (추가 - 삭제) = (새 글자 수 - 이전 글자 수)가 항상 성립한다.
     *
     * @param countSpaces true면 공백 포함, false면 공백 제외 (공백만 바꾼 수정은 집계되지 않음)
     */
    public static Result diffHtml(String oldHtml, String newHtml, boolean countSpaces) {
        return diff(TextCounter.countableCodePoints(oldHtml, countSpaces),
                TextCounter.countableCodePoints(newHtml, countSpaces));
    }

    /** 코드 포인트 배열 비교 */
    public static Result diff(int[] oldCps, int[] newCps) {
        int oldLen = oldCps.length;
        int newLen = newCps.length;
        int max = Math.min(oldLen, newLen);

        int prefix = 0;
        while (prefix < max && oldCps[prefix] == newCps[prefix]) {
            prefix++;
        }
        int suffix = 0;
        int maxSuffix = max - prefix;
        while (suffix < maxSuffix && oldCps[oldLen - 1 - suffix] == newCps[newLen - 1 - suffix]) {
            suffix++;
        }
        int n = oldLen - prefix - suffix; // 이전 본문 가운데 구간 길이
        int m = newLen - prefix - suffix; // 새 본문 가운데 구간 길이
        if (n == 0 && m == 0) {
            return Result.NONE;
        }
        if (n == 0 || m == 0) {
            return new Result(m, n);
        }

        int d = editDistance(oldCps, prefix, n, newCps, prefix, m);
        if (d < 0) {
            // 연산량 초과 → 가운데 구간 전체 교체로 간주 (상한값)
            return new Result(m, n);
        }
        int delta = m - n;
        return new Result((d + delta) / 2, (d - delta) / 2);
    }

    /**
     * Myers 알고리즘으로 삽입/삭제만 허용한 최소 편집 거리 계산. 연산량 상한을 넘으면 -1.
     */
    static int editDistance(int[] a, int aOff, int n, int[] b, int bOff, int m) {
        int maxD = n + m;
        int offset = maxD + 1;
        int[] v = new int[2 * maxD + 3];
        long work = 0;
        for (int d = 0; d <= maxD; d++) {
            for (int k = -d; k <= d; k += 2) {
                int x;
                if (k == -d || (k != d && v[offset + k - 1] < v[offset + k + 1])) {
                    x = v[offset + k + 1]; // 아래로 이동 (새 본문 글자 추가)
                } else {
                    x = v[offset + k - 1] + 1; // 오른쪽 이동 (이전 본문 글자 삭제)
                }
                int y = x - k;
                while (x < n && y < m && a[aOff + x] == b[bOff + y]) {
                    x++;
                    y++;
                    work++;
                }
                v[offset + k] = x;
                if (x >= n && y >= m) {
                    return d;
                }
                work++;
            }
            if (work > MAX_WORK) {
                return -1;
            }
        }
        return maxD;
    }
}
