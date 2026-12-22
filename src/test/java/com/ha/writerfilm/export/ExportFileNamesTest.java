package com.ha.writerfilm.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ExportFileNamesTest {

    @Test
    void applyPatternTokens() {
        assertEquals("001_첫 만남", ExportFileNames.applyPattern("{no3}_{title}", "작품", 1, "첫 만남"));
        assertEquals("작품_12화_12_0012_제목",
                ExportFileNames.applyPattern("{novel}_{no}화_{no2}_{no4}_{title}", "작품", 12, "제목"));
        assertEquals("1234", ExportFileNames.applyPattern("{no3}", "n", 1234, "t"));
        assertEquals("작품_전체원고", ExportFileNames.applyPattern("{novel}_전체원고", "작품", null, null));
        assertEquals("_", ExportFileNames.applyPattern("{no3}_{title}", "작품", null, "무시"));
        assertEquals("{unknown}_x", ExportFileNames.applyPattern("{unknown}_{novel}", "x", 1, "t"));
    }

    @Test
    void tokensInValuesNotReplacedAgain() {
        assertEquals("{title}_001", ExportFileNames.applyPattern("{novel}_{no3}", "{title}", 1, "제목"));
        assertEquals("$1\\x", ExportFileNames.applyPattern("{title}", "n", 1, "$1\\x"));
    }

    @Test
    void sanitizeRemovesIllegalCharacters() {
        assertEquals("abcdefghi", ExportFileNames.sanitize("a\\b/c:d*e?f\"g<h>i|"));
        assertEquals("탭 줄바꿈", ExportFileNames.sanitize("탭\t줄바꿈"));
        assertEquals("ab", ExportFileNames.sanitize("a\u0000\u001Fb\u007F"));
        assertEquals("a b", ExportFileNames.sanitize("  a    b  "));
        assertEquals("name", ExportFileNames.sanitize("..name.. "));
    }

    @Test
    void sanitizeFallback() {
        assertEquals("untitled", ExportFileNames.sanitize(null));
        assertEquals("untitled", ExportFileNames.sanitize(""));
        assertEquals("untitled", ExportFileNames.sanitize("  ***???  "));
        assertEquals("untitled", ExportFileNames.sanitize("..."));
        assertEquals("untitled", ExportFileNames.sanitize("CON"));
        assertEquals("untitled", ExportFileNames.sanitize("com1"));
        assertEquals("CONTENT", ExportFileNames.sanitize("CONTENT"));
    }

    @Test
    void sanitizeTruncates() {
        String s = ExportFileNames.sanitize("가".repeat(150));
        assertEquals(100, s.length());
        String emoji = ExportFileNames.sanitize("😀".repeat(120));
        assertEquals(100, emoji.codePointCount(0, emoji.length())); // 서러게이트 쌍을 자르지 않음
        assertEquals("가".repeat(99), ExportFileNames.sanitize("가".repeat(99) + " 나")); // 자른 뒤 공백 제거
    }

    @Test
    void fileName() {
        assertEquals("003_운명의 시작.txt", ExportFileNames.fileName("{no3}_{title}", "작품", 3, "운명의 시작?", "txt"));
        assertEquals("003_.txt", ExportFileNames.fileName("{no3}_{title}", "작품", 3, "", "txt"));
        assertEquals("untitled.txt", ExportFileNames.fileName("{title}", "작품", 3, "///", "txt"));
    }

    @Test
    void deduplicator() {
        ExportFileNames.Deduplicator d = new ExportFileNames.Deduplicator();
        assertEquals("a.txt", d.unique("a.txt"));
        assertEquals("a (2).txt", d.unique("a.txt"));
        assertEquals("A (3).TXT", d.unique("A.TXT"));
        assertEquals("b.txt", d.unique("b.txt"));
        assertEquals("a (2) (2).txt", d.unique("a (2).txt"));
    }

    @Test
    void contentDisposition() {
        String h = ExportFileNames.contentDisposition("작품_전체원고.txt");
        assertEquals("attachment; filename=\"manuscript.txt\"; "
                + "filename*=UTF-8''%EC%9E%91%ED%92%88_%EC%A0%84%EC%B2%B4%EC%9B%90%EA%B3%A0.txt", h);
        assertEquals("attachment; filename=\"My Novel.zip\"; filename*=UTF-8''My%20Novel.zip",
                ExportFileNames.contentDisposition("My Novel.zip"));
    }

    @Test
    void asciiFallbackAndEncoding() {
        assertEquals("Novel_1_.txt", ExportFileNames.asciiFallback("Novel_1화.txt"));
        assertEquals("a_b.txt", ExportFileNames.asciiFallback("a\"b.txt"));
        assertEquals("a_b", ExportFileNames.asciiFallback("a가나b"));
        assertEquals("%27%28%29%25%3B", ExportFileNames.rfc5987Encode("'()%;"));
        assertTrue(ExportFileNames.rfc5987Encode("a-b.c_d~e!").equals("a-b.c_d~e!"));
    }
}
