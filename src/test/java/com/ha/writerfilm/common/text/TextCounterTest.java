package com.ha.writerfilm.common.text;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TextCounterTest {

    @Test
    void nullAndEmpty() {
        assertEquals("", TextCounter.toPlainText(null));
        assertEquals(0, TextCounter.countWithSpaces(null));
        assertEquals(0, TextCounter.countWithSpaces(""));
        assertEquals(0, TextCounter.countWithSpaces("<p></p>"));
    }

    @Test
    void stripsTagsAndCountsSpacesButNotLineBreaks() {
        String html = "<p>안녕 하세요</p><p><strong>굵게</strong> 끝</p>";
        assertEquals("안녕 하세요\n굵게 끝\n", TextCounter.toPlainText(html));
        assertEquals(6 + 4, TextCounter.countWithSpaces(html));
        assertEquals(5 + 3, TextCounter.countWithoutSpaces(html));
    }

    @Test
    void lineBreakTags() {
        String html = "<h1>A</h1><div>B</div><ul><li>C</li></ul><blockquote>D</blockquote>E<br>F<br/>G<BR />H";
        assertEquals("A\nB\nC\nD\nE\nF\nG\nH", TextCounter.toPlainText(html));
        assertEquals(8, TextCounter.countWithSpaces(html));
    }

    @Test
    void decodesEntities() {
        String html = "<p>a&nbsp;b &amp; &lt;tag&gt; &quot;q&quot; &#39;s&#39; &#44032;&#xAC01; &unknown;</p>";
        assertEquals("a b & <tag> \"q\" 's' 가각 &unknown;\n", TextCounter.toPlainText(html));
    }

    @Test
    void escapedTagIsTextNotStripped() {
        assertEquals(3, TextCounter.countWithSpaces("&lt;b&gt;"));
    }

    @Test
    void noDoubleDecoding() {
        assertEquals("&lt;", TextCounter.toPlainText("&amp;lt;"));
    }

    @Test
    void countsCodePointsNotUtf16Units() {
        // 이모지(서로게이트 쌍)는 1글자
        assertEquals(3, TextCounter.countWithSpaces("<p>a😀b</p>"));
        assertEquals(1, TextCounter.countWithSpaces("&#x1F600;"));
    }

    @Test
    void rawNewlinesInSourceAreNotCounted() {
        assertEquals(2, TextCounter.countWithSpaces("<p>a</p>\r\n<p>b</p>\n"));
    }

    @Test
    void attributesAndCommentsIgnored() {
        assertEquals(2, TextCounter.countWithSpaces("<p style=\"text-align:center\">가<!-- c -->나</p><hr>"));
    }

    @Test
    void withoutSpacesExcludesTabsAndNbsp() {
        assertEquals(2, TextCounter.countWithoutSpaces("a\t&nbsp; \u3000b"));
    }

    @Test
    void countFollowsSpaceSetting() {
        String html = "<p>가 나&nbsp;다</p><p>\tab c</p>";
        assertEquals(TextCounter.countWithSpaces(html), TextCounter.count(html, true));
        assertEquals(TextCounter.countWithoutSpaces(html), TextCounter.count(html, false));
        assertEquals(10, TextCounter.count(html, true)); // 탭은 공백 포함 기준에서 센다
        assertEquals(6, TextCounter.count(html, false));
    }

    @Test
    void countableCodePointsLengthMatchesCount() {
        String html = "<p>a b\u3000c</p><br>d";
        assertEquals(TextCounter.count(html, true), TextCounter.countableCodePoints(html, true).length);
        assertEquals(TextCounter.count(html, false), TextCounter.countableCodePoints(html, false).length);
        assertEquals(0, TextCounter.count(null, false));
    }
}
