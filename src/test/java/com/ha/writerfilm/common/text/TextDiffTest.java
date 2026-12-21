package com.ha.writerfilm.common.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

class TextDiffTest {

    private static TextDiff.Result diff(String a, String b) {
        return TextDiff.diffHtml(a, b);
    }

    @Test
    void identical() {
        assertTrue(diff("<p>abc</p>", "<p>abc</p>").isEmpty());
        assertTrue(diff(null, "").isEmpty());
    }

    @Test
    void formattingOnlyChangeIsNotCounted() {
        assertTrue(diff("<p>abc</p>", "<p><strong>abc</strong></p>").isEmpty());
    }

    @Test
    void appendAtEnd() {
        assertEquals(new TextDiff.Result(3, 0), diff("<p>abc</p>", "<p>abcdef</p>"));
    }

    @Test
    void initialWriting() {
        assertEquals(new TextDiff.Result(5, 0), diff("", "<p>hello</p>"));
    }

    @Test
    void deleteAll() {
        assertEquals(new TextDiff.Result(0, 5), diff("<p>hello</p>", ""));
    }

    @Test
    void replaceInMiddle() {
        // "abXYZef" -> "ab12ef": 삭제 3, 추가 2
        assertEquals(new TextDiff.Result(2, 3), diff("abXYZef", "ab12ef"));
    }

    @Test
    void insertInMiddle() {
        assertEquals(new TextDiff.Result(2, 0), diff("abcd", "ab__cd"));
    }

    @Test
    void repeatedCharactersPrefixSuffixDoNotOverlap() {
        // "aaa" -> "aaaa": 추가 1 (접두/접미 중복 계산 방지)
        assertEquals(new TextDiff.Result(1, 0), diff("aaa", "aaaa"));
        assertEquals(new TextDiff.Result(0, 2), diff("aaaa", "aa"));
    }

    @Test
    void lineBreaksAreIgnoredConsistentWithCounter() {
        // 문단 분리만 한 경우 글자 수 변화 없음
        assertTrue(diff("<p>abcd</p>", "<p>ab</p><p>cd</p>").isEmpty());
    }

    @Test
    void netEqualsCountDifference() {
        String a = "<p>오늘은 비가 왔다.</p><p>우산을 챙겼다.</p>";
        String b = "<p>오늘은 눈이 많이 왔다.</p><p>우산 대신 모자를 챙겼다!</p>";
        TextDiff.Result r = diff(a, b);
        assertEquals(TextCounter.countWithSpaces(b) - TextCounter.countWithSpaces(a), r.added() - r.deleted());
    }

    @Test
    void surrogatePairs() {
        assertEquals(new TextDiff.Result(1, 0), diff("a😀", "a😀😀"));
        assertEquals(new TextDiff.Result(1, 1), diff("a😀b", "a😁b"));
    }

    @Test
    void separateEditsFarApartAreCountedIndividually() {
        // 10,000자 원고의 첫 글자와 마지막 글자만 수정 → 추가 2, 삭제 2 (가운데 구간 전체로 부풀리지 않음)
        StringBuilder base = new StringBuilder();
        for (int i = 0; i < 10_000; i++) {
            base.append((char) ('가' + (i % 50)));
        }
        String a = base.toString();
        String b = "X" + a.substring(1, a.length() - 1) + "Y";
        assertEquals(new TextDiff.Result(2, 2), diff(a, b));
    }

    @Test
    void twoInsertionsInDifferentParagraphs() {
        assertEquals(new TextDiff.Result(4, 0), diff("<p>abcdef</p><p>ghijkl</p>", "<p>ab12cdef</p><p>ghij34kl</p>"));
    }

    @Test
    void matchesLcsForRandomInputs() {
        Random rnd = new Random(42);
        for (int t = 0; t < 300; t++) {
            int[] a = randomCps(rnd, rnd.nextInt(30));
            int[] b = randomCps(rnd, rnd.nextInt(30));
            int lcs = lcs(a, b);
            assertEquals(new TextDiff.Result(b.length - lcs, a.length - lcs), TextDiff.diff(a, b));
        }
    }

    private static int[] randomCps(Random rnd, int len) {
        int[] r = new int[len];
        for (int i = 0; i < len; i++) {
            r[i] = 'a' + rnd.nextInt(3);
        }
        return r;
    }

    private static int lcs(int[] a, int[] b) {
        int[][] dp = new int[a.length + 1][b.length + 1];
        for (int i = 1; i <= a.length; i++) {
            for (int j = 1; j <= b.length; j++) {
                dp[i][j] = a[i - 1] == b[j - 1] ? dp[i - 1][j - 1] + 1 : Math.max(dp[i - 1][j], dp[i][j - 1]);
            }
        }
        return dp[a.length][b.length];
    }

    @Test
    void defaultBasisIsWithSpaces() {
        assertEquals(TextDiff.diffHtml("<p>ab</p>", "<p>a b</p>", true), diff("<p>ab</p>", "<p>a b</p>"));
    }

    @Test
    void withoutSpacesIgnoresWhitespaceOnlyEdits() {
        assertTrue(TextDiff.diffHtml("<p>abc</p>", "<p>a b&nbsp;c</p>", false).isEmpty());
        assertEquals(new TextDiff.Result(2, 0), TextDiff.diffHtml("<p>abc</p>", "<p>a b&nbsp;c</p>", true));
    }

    @Test
    void withoutSpacesCountsOnlyVisibleCharacters() {
        // "오늘 비" -> "오늘 많은 눈": 공백 제외 기준 삭제 1(비), 추가 3(많은눈)
        assertEquals(new TextDiff.Result(3, 1), TextDiff.diffHtml("<p>오늘 비</p>", "<p>오늘 많은 눈</p>", false));
    }

    @Test
    void netEqualsCountDifferenceForBothBases() {
        String a = "<p>오늘은 비가 왔다.</p><p>우산을  챙겼다.</p>";
        String b = "<p>오늘은 눈이 많이\t왔다.</p><p>우산 대신 모자를 챙겼다!</p>";
        for (boolean spaces : new boolean[] { true, false }) {
            TextDiff.Result r = TextDiff.diffHtml(a, b, spaces);
            assertEquals(TextCounter.count(b, spaces) - TextCounter.count(a, spaces), r.added() - r.deleted());
        }
    }
}
