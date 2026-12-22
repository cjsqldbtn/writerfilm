package com.ha.writerfilm.export;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 에디터(TipTap)가 저장한 리치 텍스트 HTML을 일반 텍스트 줄 목록으로 바꾼다 (설계서 5.14: TXT는 서식 제거).
 *
 * <ul>
 * <li>문단(p, h1~h6, li, div, pre) 하나가 한 줄. 빈 문단 {@code <p></p>}은 빈 줄로 남긴다.</li>
 * <li>{@code <br>}은 줄바꿈.</li>
 * <li>인라인 서식(strong, em, s, u, mark, code, a, span …)은 태그만 제거하고 글자는 남긴다.</li>
 * <li>목록은 "- " / "1. " 표시를 붙이고, 구분선(hr)은 "* * *"로 바꾼다.</li>
 * <li>HTML 엔티티(&amp;amp; &amp;nbsp; &amp;#39; &amp;#x2026; …)는 문자로 바꾼다. nbsp는 일반 공백으로.</li>
 * <li>pre 바깥 HTML 소스의 줄바꿈은 공백으로 취급하고, 블록 사이 공백뿐인 텍스트는 버린다.</li>
 * <li>태그가 전혀 없는 입력은 일반 텍스트로 보고 줄 단위로 그대로 둔다.</li>
 * </ul>
 *
 * 외부 라이브러리 없이 TipTap이 내보내는 정형 HTML을 대상으로 한 단순 스캐너다. 상태가 없으므로 스레드 안전하다.
 */
public final class HtmlToTextConverter {

    /** 닫힐 때 내용이 없으면 빈 줄을 남기는 문단형 블록 */
    private static final Set<String> LEAF_BLOCKS = Set.of("p", "h1", "h2", "h3", "h4", "h5", "h6", "li", "div",
            "pre", "dt", "dd", "td", "th", "figcaption", "address");
    /** 자식 블록을 감싸기만 하는 블록 (비어 있어도 빈 줄을 만들지 않음) */
    private static final Set<String> CONTAINER_BLOCKS = Set.of("ul", "ol", "blockquote", "table", "thead",
            "tbody", "tfoot", "tr", "section", "article", "header", "footer", "aside", "nav", "figure", "dl",
            "details", "summary", "main", "body", "html");
    /** 내용까지 통째로 버리는 요소 */
    private static final Set<String> SKIP_CONTENT = Set.of("script", "style", "head", "title", "template");
    private static final Set<String> VOID_ELEMENTS = Set.of("br", "hr", "img", "input", "meta", "link", "wbr",
            "area", "base", "col", "embed", "source", "track");

    static final String HR_TEXT = "* * *";

    private static final Map<String, String> NAMED_ENTITIES = Map.ofEntries(
            Map.entry("amp", "&"), Map.entry("lt", "<"), Map.entry("gt", ">"), Map.entry("quot", "\""),
            Map.entry("apos", "'"), Map.entry("nbsp", " "), Map.entry("hellip", "\u2026"),
            Map.entry("mdash", "\u2014"), Map.entry("ndash", "\u2013"), Map.entry("lsquo", "\u2018"),
            Map.entry("rsquo", "\u2019"), Map.entry("ldquo", "\u201C"), Map.entry("rdquo", "\u201D"),
            Map.entry("middot", "\u00B7"), Map.entry("bull", "\u2022"), Map.entry("laquo", "\u00AB"),
            Map.entry("raquo", "\u00BB"), Map.entry("times", "\u00D7"), Map.entry("copy", "\u00A9"),
            Map.entry("reg", "\u00AE"), Map.entry("trade", "\u2122"), Map.entry("shy", ""),
            Map.entry("zwj", "\u200D"), Map.entry("zwnj", "\u200C"), Map.entry("ensp", " "),
            Map.entry("emsp", " "), Map.entry("thinsp", " "));

    private HtmlToTextConverter() {
    }

    /** 줄 목록을 separator로 이어 붙인 텍스트 */
    public static String toText(String html, String separator) {
        return String.join(separator, toLines(html));
    }

    /** HTML을 줄 목록으로 변환. null/빈 문자열이면 빈 목록 */
    public static List<String> toLines(String html) {
        if (html == null || html.isEmpty()) {
            return new ArrayList<>();
        }
        if (html.indexOf('<') < 0) {
            return plainTextLines(html);
        }
        return new Scanner(html).run();
    }

    private static List<String> plainTextLines(String text) {
        return new ArrayList<>(List.of(text.split("\r\n|\r|\n", -1)));
    }

    /** 엔티티 해석. 알 수 없는 엔티티와 잘못된 숫자 참조는 원문 그대로 둔다. */
    static String decodeEntities(String s) {
        int amp = s.indexOf('&');
        if (amp < 0) {
            return s;
        }
        StringBuilder sb = new StringBuilder(s.length());
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c != '&') {
                sb.append(c);
                i++;
                continue;
            }
            int semi = s.indexOf(';', i + 1);
            if (semi < 0 || semi - i > 12) {
                sb.append(c);
                i++;
                continue;
            }
            String name = s.substring(i + 1, semi);
            String decoded = decodeEntity(name);
            if (decoded == null) {
                sb.append(c);
                i++;
            } else {
                sb.append(decoded);
                i = semi + 1;
            }
        }
        return sb.toString();
    }

    private static String decodeEntity(String name) {
        if (name.isEmpty()) {
            return null;
        }
        if (name.charAt(0) == '#') {
            try {
                int cp;
                if (name.length() > 1 && (name.charAt(1) == 'x' || name.charAt(1) == 'X')) {
                    cp = Integer.parseInt(name.substring(2), 16);
                } else {
                    cp = Integer.parseInt(name.substring(1), 10);
                }
                if (cp == 0xA0) {
                    return " ";
                }
                if (cp <= 0 || cp > Character.MAX_CODE_POINT || (cp >= 0xD800 && cp <= 0xDFFF)) {
                    return null;
                }
                return new String(Character.toChars(cp));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return NAMED_ENTITIES.get(name);
    }

    /** 단일 변환 작업의 상태 */
    private static final class Scanner {
        private final String html;
        private final List<String> lines = new ArrayList<>();
        private final StringBuilder line = new StringBuilder();
        /** 열린 블록 스택. 각 블록 안에서 줄이 나간 적이 있는지 기록 */
        private final Deque<Block> blocks = new ArrayDeque<>();
        /** 목록 스택: ol이면 다음 번호, ul이면 -1 */
        private final Deque<int[]> lists = new ArrayDeque<>();
        private int preDepth;
        private String pendingPrefix;

        Scanner(String html) {
            this.html = html;
        }

        List<String> run() {
            int i = 0;
            int len = html.length();
            while (i < len) {
                char c = html.charAt(i);
                if (c == '<') {
                    if (html.startsWith("<!--", i)) {
                        int end = html.indexOf("-->", i + 4);
                        i = end < 0 ? len : end + 3;
                        continue;
                    }
                    int end = tagEnd(i);
                    if (end > 0) {
                        handleTag(html.substring(i + 1, end));
                        i = end + 1;
                        if (skipTarget != null) {
                            i = skipPast(i, skipTarget);
                            skipTarget = null;
                        }
                        continue;
                    }
                }
                int next = html.indexOf('<', i + 1);
                if (next < 0) {
                    next = len;
                }
                handleText(html.substring(i, next));
                i = next;
            }
            if (line.length() > 0) {
                flush();
            }
            return lines;
        }

        private String skipTarget;

        /** i 위치의 '<'가 태그를 시작하면 닫는 '>'의 위치, 아니면 -1 (따옴표 안의 '>'는 무시) */
        private int tagEnd(int i) {
            int j = i + 1;
            if (j >= html.length()) {
                return -1;
            }
            char first = html.charAt(j);
            if (first == '/') {
                j++;
                if (j >= html.length() || !Character.isLetter(html.charAt(j))) {
                    return -1;
                }
            } else if (!Character.isLetter(first) && first != '!' && first != '?') {
                return -1;
            }
            char quote = 0;
            for (; j < html.length(); j++) {
                char c = html.charAt(j);
                if (quote != 0) {
                    if (c == quote) {
                        quote = 0;
                    }
                } else if (c == '"' || c == '\'') {
                    quote = c;
                } else if (c == '>') {
                    return j;
                }
            }
            return -1;
        }

        /** 닫는 태그 {@code </name>}까지 건너뛴다 (대소문자 무시) */
        private int skipPast(int from, String name) {
            String lower = html.toLowerCase(Locale.ROOT);
            String close = "</" + name;
            int idx = lower.indexOf(close, from);
            if (idx < 0) {
                return html.length();
            }
            int gt = html.indexOf('>', idx);
            return gt < 0 ? html.length() : gt + 1;
        }

        private void handleTag(String body) {
            if (body.isEmpty() || body.charAt(0) == '!' || body.charAt(0) == '?') {
                return; // doctype, 처리 지시문
            }
            boolean closing = body.charAt(0) == '/';
            int start = closing ? 1 : 0;
            int k = start;
            while (k < body.length() && (Character.isLetterOrDigit(body.charAt(k)) || body.charAt(k) == '-')) {
                k++;
            }
            String name = body.substring(start, k).toLowerCase(Locale.ROOT);
            boolean selfClosing = !closing && body.endsWith("/");
            if (closing) {
                closeTag(name);
            } else {
                openTag(name);
                if (selfClosing && !VOID_ELEMENTS.contains(name)) {
                    closeTag(name);
                }
            }
        }

        private void openTag(String name) {
            if (SKIP_CONTENT.contains(name)) {
                skipTarget = name;
                return;
            }
            switch (name) {
                case "br" -> flush();
                case "hr" -> {
                    if (line.length() > 0) {
                        flush();
                    }
                    line.append(HR_TEXT);
                    flush();
                }
                case "pre" -> {
                    openBlock(name);
                    preDepth++;
                }
                case "ul" -> {
                    openBlock(name);
                    lists.push(new int[] { -1 });
                }
                case "ol" -> {
                    openBlock(name);
                    lists.push(new int[] { 1 });
                }
                case "li" -> {
                    openBlock(name);
                    int[] list = lists.peek();
                    String indent = "  ".repeat(Math.max(0, lists.size() - 1));
                    if (list == null || list[0] < 0) {
                        pendingPrefix = indent + "- ";
                    } else {
                        pendingPrefix = indent + list[0]++ + ". ";
                    }
                }
                default -> {
                    if (LEAF_BLOCKS.contains(name) || CONTAINER_BLOCKS.contains(name)) {
                        openBlock(name);
                    }
                }
            }
        }

        private void closeTag(String name) {
            if (!LEAF_BLOCKS.contains(name) && !CONTAINER_BLOCKS.contains(name)) {
                return; // 인라인 태그
            }
            if (!containsOpen(name)) {
                return; // 짝이 없는 닫는 태그
            }
            // 짝이 맞지 않게 열려 있던 안쪽 블록부터 닫는다
            Block block;
            do {
                block = blocks.pop();
                endBlock(block);
            } while (!block.name.equals(name));
        }

        private boolean containsOpen(String name) {
            for (Block b : blocks) {
                if (b.name.equals(name)) {
                    return true;
                }
            }
            return false;
        }

        private void openBlock(String name) {
            if (line.length() > 0) {
                flush(); // 블록 앞의 인라인 텍스트
            }
            blocks.push(new Block(name));
        }

        private void endBlock(Block block) {
            boolean leaf = LEAF_BLOCKS.contains(block.name);
            if (line.length() > 0 || (leaf && !block.emitted)) {
                flush();
            } else if (block.name.equals("li")) {
                pendingPrefix = null;
            }
            switch (block.name) {
                case "pre" -> preDepth = Math.max(0, preDepth - 1);
                case "ul", "ol" -> lists.poll();
                default -> {
                }
            }
        }

        private void handleText(String raw) {
            String text = raw;
            if (preDepth == 0) {
                boolean hasNewline = text.indexOf('\n') >= 0 || text.indexOf('\r') >= 0;
                if (text.isBlank() && (hasNewline || betweenBlocks())) {
                    return; // 블록 사이 소스 서식용 공백/줄바꿈
                }
                text = text.replaceAll("[ \\t]*(\\r\\n|\\r|\\n)[ \\t]*", " ");
                appendText(decodeEntities(text));
                return;
            }
            String decoded = decodeEntities(text);
            String[] parts = decoded.split("\r\n|\r|\n", -1);
            for (int p = 0; p < parts.length; p++) {
                if (p > 0) {
                    flush();
                }
                appendText(parts[p]);
            }
        }

        /** 줄이 비어 있고 문단 안이 아닌 위치 (최상위, ul/blockquote 같은 컨테이너 바로 아래, li 시작 직후) */
        private boolean betweenBlocks() {
            if (line.length() > 0) {
                return false;
            }
            Block top = blocks.peek();
            return top == null || CONTAINER_BLOCKS.contains(top.name) || top.name.equals("li");
        }

        private void appendText(String text) {
            if (text.isEmpty()) {
                return;
            }
            if (pendingPrefix != null) {
                line.append(pendingPrefix);
                pendingPrefix = null;
            }
            line.append(text);
        }

        private void flush() {
            if (pendingPrefix != null) {
                line.append(pendingPrefix.stripTrailing());
                pendingPrefix = null;
            }
            lines.add(line.toString());
            line.setLength(0);
            for (Block b : blocks) {
                b.emitted = true;
            }
        }
    }

    private static final class Block {
        final String name;
        boolean emitted;

        Block(String name) {
            this.name = name;
        }
    }
}
