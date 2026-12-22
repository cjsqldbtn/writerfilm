package com.ha.writerfilm.export;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class HtmlToTextConverterTest {

    private static List<String> lines(String html) {
        return HtmlToTextConverter.toLines(html);
    }

    @Test
    void nullAndEmpty() {
        assertEquals(List.of(), lines(null));
        assertEquals(List.of(), lines(""));
        assertEquals("", HtmlToTextConverter.toText(null, "\n"));
    }

    @Test
    void paragraphsBecomeLines() {
        assertEquals(List.of("첫 문단", "둘째 문단"), lines("<p>첫 문단</p><p>둘째 문단</p>"));
        assertEquals("a\r\nb", HtmlToTextConverter.toText("<p>a</p><p>b</p>", "\r\n"));
    }

    @Test
    void emptyParagraphKeptAsBlankLine() {
        assertEquals(List.of("a", "", "b"), lines("<p>a</p><p></p><p>b</p>"));
        assertEquals(List.of("a", "", "", "b"), lines("<p>a</p><p></p><p></p><p>b</p>"));
        assertEquals(List.of(""), lines("<p></p>"));
        assertEquals(List.of("a", "", "b"), lines("<p>a</p><p><br></p><p>b</p>"));
    }

    @Test
    void hardBreak() {
        assertEquals(List.of("한 줄", "다음 줄"), lines("<p>한 줄<br>다음 줄</p>"));
        assertEquals(List.of("a", "b"), lines("<p>a<br/>b</p>"));
        assertEquals(List.of("a", "", "b"), lines("<p>a<br><br>b</p>"));
        assertEquals(List.of("a"), lines("<p>a<br></p>"));
        assertEquals(List.of("a", "b"), lines("<p>a<br class=\"ProseMirror-trailingBreak\">b</p>"));
    }

    @Test
    void headings() {
        assertEquals(List.of("1장", "본문"), lines("<h1>1장</h1><p>본문</p>"));
        assertEquals(List.of("a", "b", "c"), lines("<h2>a</h2><h3>b</h3><p>c</p>"));
    }

    @Test
    void inlineMarksStripped() {
        assertEquals(List.of("굵게 기울임 취소 밑줄 형광"),
                lines("<p><strong>굵게</strong> <em>기울임</em> <s>취소</s> <u>밑줄</u> <mark>형광</mark></p>"));
        assertEquals(List.of("링크와 코드"),
                lines("<p><a href=\"https://x.y/?a=1&amp;b=2\" target=\"_blank\">링크</a>와 <code>코드</code></p>"));
        assertEquals(List.of("중첩"), lines("<p><strong><em><u>중첩</u></em></strong></p>"));
        assertEquals(List.of("색"), lines("<p><mark data-color=\"#ff0\" style=\"background-color: #ff0\">색</mark></p>"));
    }

    @Test
    void entitiesDecoded() {
        assertEquals(List.of("A & B < C > D \"E\" 'F' G"),
                lines("<p>A &amp; B &lt; C &gt; D &quot;E&quot; &#39;F&#x27; G</p>"));
        assertEquals(List.of("a b"), lines("<p>a&nbsp;b</p>"));
        assertEquals(List.of("a b"), lines("<p>a&#160;b</p>"));
        assertEquals(List.of("…—“”"), lines("<p>&hellip;&mdash;&ldquo;&rdquo;</p>"));
        assertEquals(List.of("😀"), lines("<p>&#x1F600;</p>"));
        assertEquals(List.of("&unknown; & &#xZZ; &"), lines("<p>&unknown; &amp; &#xZZ; &</p>"));
        assertEquals(List.of("&lt;p&gt;"), lines("<p>&amp;lt;p&amp;gt;</p>")); // 이중 해석하지 않음
    }

    @Test
    void spacesPreserved() {
        assertEquals(List.of("  들여쓰기  두 칸  "), lines("<p>  들여쓰기  두 칸  </p>"));
        assertEquals(List.of(" "), lines("<p> </p>"));
    }

    @Test
    void bulletList() {
        assertEquals(List.of("- 하나", "- 둘"), lines("<ul><li><p>하나</p></li><li><p>둘</p></li></ul>"));
        assertEquals(List.of("- a", "- b"), lines("<ul><li>a</li><li>b</li></ul>"));
    }

    @Test
    void orderedList() {
        assertEquals(List.of("1. 하나", "2. 둘", "3. 셋"),
                lines("<ol><li><p>하나</p></li><li><p>둘</p></li><li><p>셋</p></li></ol>"));
    }

    @Test
    void nestedList() {
        String html = "<ul><li><p>a</p><ol><li><p>b</p></li><li><p>c</p></li></ol></li><li><p>d</p></li></ul>";
        assertEquals(List.of("- a", "  1. b", "  2. c", "- d"), lines(html));
    }

    @Test
    void listItemWithTwoParagraphsAndEmptyItem() {
        assertEquals(List.of("- a", "b"), lines("<ul><li><p>a</p><p>b</p></li></ul>"));
        assertEquals(List.of("-"), lines("<ul><li><p></p></li></ul>"));
    }

    @Test
    void listBetweenParagraphs() {
        assertEquals(List.of("앞", "- 항목", "뒤"), lines("<p>앞</p><ul><li><p>항목</p></li></ul><p>뒤</p>"));
    }

    @Test
    void blockquote() {
        assertEquals(List.of("인용 1", "인용 2", "본문"),
                lines("<blockquote><p>인용 1</p><p>인용 2</p></blockquote><p>본문</p>"));
        assertEquals(List.of(), lines("<blockquote></blockquote>"));
    }

    @Test
    void horizontalRule() {
        assertEquals(List.of("a", "* * *", "b"), lines("<p>a</p><hr><p>b</p>"));
    }

    @Test
    void preKeepsNewlines() {
        assertEquals(List.of("line1", "  line2"), lines("<pre><code>line1\n  line2</code></pre>"));
    }

    @Test
    void sourceFormattingWhitespaceIgnored() {
        String html = "<p>a</p>\n  <p>b</p>\n<ul>\n  <li><p>c</p></li>\n</ul>\n";
        assertEquals(List.of("a", "b", "- c"), lines(html));
        assertEquals(List.of("a", "b"), lines("<p>a</p> <p>b</p>"));
        assertEquals(List.of("hello world"), lines("<p>hello\nworld</p>"));
    }

    @Test
    void plainTextWithoutTags() {
        assertEquals(List.of("첫 줄", "", "셋째 줄"), lines("첫 줄\r\n\r\n셋째 줄"));
        assertEquals(List.of("A & B"), lines("A & B"));
    }

    @Test
    void textOutsideBlocks() {
        assertEquals(List.of("앞", "문단", "뒤"), lines("앞<p>문단</p>뒤"));
    }

    @Test
    void commentsScriptsAndUnknownTagsIgnored() {
        assertEquals(List.of("a", "b"), lines("<!-- 주석 --><p>a</p><script>alert('<p>x</p>')</script><p>b</p>"));
        assertEquals(List.of("ab"), lines("<p>a<img src=\"x.png\" alt=\"그림\">b</p>"));
        assertEquals(List.of("a<b"), lines("<p>a<b</p>".replace("a<b", "a&lt;b")));
    }

    @Test
    void attributeWithGreaterThan() {
        assertEquals(List.of("text"), lines("<p><span title=\"a > b\">text</span></p>"));
    }

    @Test
    void loneLessThanTreatedAsText() {
        assertEquals(List.of("1 < 2"), lines("<p>1 < 2</p>"));
    }

    @Test
    void unclosedAndStrayTags() {
        assertEquals(List.of("a", "b"), lines("<p>a<p>b"));
        assertEquals(List.of("a"), lines("<p>a</p></li></ul>"));
        assertEquals(List.of("a", "b"), lines("<div><p>a</div><p>b</p>"));
    }

    @Test
    void upperCaseTags() {
        assertEquals(List.of("a", "b"), lines("<P>a</P><P>b<BR></P>"));
    }

    @Test
    void typicalTiptapDocument() {
        String html = "<h2>프롤로그</h2><p>“여기는…?”</p><p></p><p>나는 <strong>눈을</strong> 떴다.<br>낯선 천장이었다.</p>"
                + "<blockquote><p>회귀했다.</p></blockquote><hr><p>그리고&nbsp;&nbsp;시작됐다.</p>";
        assertEquals(List.of("프롤로그", "“여기는…?”", "", "나는 눈을 떴다.", "낯선 천장이었다.", "회귀했다.", "* * *",
                "그리고  시작됐다."), lines(html));
    }
}
