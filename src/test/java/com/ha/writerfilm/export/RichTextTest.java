package com.ha.writerfilm.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.export.RichText.Block;
import com.ha.writerfilm.export.RichText.BlockType;
import com.ha.writerfilm.export.RichText.Run;

class RichTextTest {

    private static List<String> texts(List<Block> blocks) {
        return blocks.stream().map(Block::plainText).toList();
    }

    @Test
    void paragraphsAndEmptyParagraphs() {
        List<Block> blocks = RichText.parse("<p>하나</p><p></p><p>둘<br>셋</p>");
        assertEquals(List.of("하나", "", "둘\n셋"), texts(blocks));
        assertTrue(blocks.get(1).isEmpty());
        assertTrue(blocks.get(2).runs().get(1).lineBreak());
    }

    @Test
    void inlineFormatting() {
        List<Run> runs = RichText.parse("<p>a<strong>b<em>c</em></strong><u>d</u><s>e</s><code>f</code></p>").get(0)
                .runs();
        assertEquals(6, runs.size());
        assertFalse(runs.get(0).bold());
        assertTrue(runs.get(1).bold() && !runs.get(1).italic());
        assertTrue(runs.get(2).bold() && runs.get(2).italic());
        assertTrue(runs.get(3).underline());
        assertTrue(runs.get(4).strike());
        assertTrue(runs.get(5).code());
    }

    @Test
    void adjacentRunsWithSameFormatMerge() {
        List<Run> runs = RichText.parse("<p>가<span>나</span><a href=\"x\">다</a></p>").get(0).runs();
        assertEquals(1, runs.size());
        assertEquals("가나다", runs.get(0).text());
    }

    @Test
    void headingsListsQuotesRules() {
        List<Block> blocks = RichText.parse("<h1>H1</h1><h2>H2</h2><h5>H5</h5>"
                + "<ul><li><p>a</p><ul><li><p>b</p></li></ul></li></ul>"
                + "<ol start=\"3\"><li><p>c</p><p>c2</p></li><li></li></ol>"
                + "<blockquote><p>q</p><blockquote><p>qq</p></blockquote></blockquote><hr>");
        assertEquals(BlockType.HEADING1, blocks.get(0).type());
        assertEquals(BlockType.HEADING2, blocks.get(1).type());
        assertEquals(BlockType.HEADING3, blocks.get(2).type());

        Block a = blocks.get(3);
        assertEquals("\u2022 ", a.listMarker());
        assertEquals(1, a.listDepth());
        Block b = blocks.get(4);
        assertEquals(2, b.listDepth());
        Block c = blocks.get(5);
        assertEquals("3. ", c.listMarker());
        Block c2 = blocks.get(6);
        assertNull(c2.listMarker(), "목록 항목의 두 번째 문단은 표시 없이 들여쓰기만");
        assertEquals(1, c2.listDepth());
        Block empty = blocks.get(7);
        assertEquals("4. ", empty.listMarker());
        assertTrue(empty.isEmpty());

        assertEquals(1, blocks.get(8).quoteDepth());
        assertEquals(2, blocks.get(9).quoteDepth());
        assertEquals(BlockType.RULE, blocks.get(10).type());
        assertEquals(11, blocks.size());
    }

    @Test
    void dropsScriptsStylesAndAttributes() {
        List<Block> blocks = RichText.parse("<p style=\"color:red\" onclick=\"x()\">보임</p><script>alert(1)</script>"
                + "<style>p{}</style><p>a<img src=\"http://evil\">b</p><svg><text>x</text></svg>");
        assertEquals(List.of("보임", "ab"), texts(blocks));
    }

    @Test
    void entitiesAndWhitespace() {
        List<Block> blocks = RichText.parse("<p>a &amp; b &lt;c&gt; &nbsp;&#x2026;</p>\n  <p>줄\n바꿈</p>");
        assertEquals(List.of("a & b <c>  \u2026", "줄 바꿈"), texts(blocks));
    }

    @Test
    void tolerantOfBrokenMarkup() {
        assertEquals(List.of("a", "b"), texts(RichText.parse("<p>a<p>b")));
        assertEquals(List.of("굵게 끝", "다음"), texts(RichText.parse("<p><strong>굵게 끝</p><p>다음</strong></p>")));
        assertEquals(List.of("x"), texts(RichText.parse("</li></blockquote></ol><div><p>x</p></div>")));
        assertEquals(List.of("1 < 2"), texts(RichText.parse("<p>1 < 2</p>")));
        assertEquals(List.of("최상위 글자"), texts(RichText.parse("최상위 <b>글자</b>")));
    }

    @Test
    void plainTextAndPre() {
        assertEquals(List.of("첫 줄", "", "셋째"), texts(RichText.parse("첫 줄\r\n\r\n셋째")));
        assertEquals(List.of("a\n  b"), texts(RichText.parse("<pre><code>a\n  b</code></pre>")));
        assertTrue(RichText.parse(null).isEmpty());
    }
}
