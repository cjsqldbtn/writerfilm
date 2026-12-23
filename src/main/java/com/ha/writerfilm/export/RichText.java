package com.ha.writerfilm.export;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 에디터(TipTap)가 저장한 리치 텍스트 HTML을 DOCX/PDF 작성용 문단 목록으로 바꾼다 (설계서 5.14: 지원 가능한 문단·인라인 서식 유지).
 *
 * <p>
 * 외부 라이브러리 없는 관대한 스캐너다. 결과에는 글자와 아래 서식 정보만 남는다. 속성(style, class, href, on* …)은 모두 버리고,
 * 모르는 태그는 태그만 버리고 글자는 남기며, script/style 등은 내용까지 버린다. 따라서 결과를 다시 HTML로 쓸 때는 글자만
 * 이스케이프하면 된다.
 *
 * <ul>
 * <li>문단: p, div, pre, li, h1~h6 (h4~h6은 h3으로). 빈 문단 {@code <p></p>}도 빈 문단으로 남긴다.</li>
 * <li>인라인: strong/b 굵게, em/i 기울임, u 밑줄, s/strike/del 취소선, code/kbd/samp 코드, br 줄바꿈.</li>
 * <li>blockquote 인용 깊이, ul/ol 목록 깊이와 표시("• ", "1. "; ol의 start 속성만 읽는다), hr 구분선.</li>
 * <li>pre 바깥 소스의 줄바꿈은 공백으로, 블록 사이 공백뿐인 텍스트는 버린다. 엔티티는 {@link HtmlToTextConverter}와 같이 해석.</li>
 * <li>태그가 전혀 없는 입력은 일반 텍스트로 보고 줄마다 문단 하나.</li>
 * </ul>
 */
public final class RichText {

    public enum BlockType {
        PARAGRAPH, HEADING1, HEADING2, HEADING3, RULE
    }

    /** 서식이 같은 글자 묶음. lineBreak면 text는 비어 있고 줄바꿈 하나를 뜻한다. text에는 줄바꿈 문자가 없다. */
    public record Run(String text, boolean bold, boolean italic, boolean underline, boolean strike, boolean code,
            boolean lineBreak) {

        static Run lineBreakRun() {
            return new Run("", false, false, false, false, false, true);
        }

        boolean sameFormat(Run o) {
            return !lineBreak && !o.lineBreak && bold == o.bold && italic == o.italic && underline == o.underline
                    && strike == o.strike && code == o.code;
        }
    }

    /**
     * 문단 하나.
     *
     * @param quoteDepth 인용(blockquote) 깊이
     * @param listDepth  목록 깊이 (0이면 목록 밖)
     * @param listMarker 목록 항목의 첫 문단이면 "• " 또는 "3. ", 아니면 null
     */
    public record Block(BlockType type, int quoteDepth, int listDepth, String listMarker, List<Run> runs) {

        /** 글자도 줄바꿈도 없는 문단 */
        public boolean isEmpty() {
            for (Run r : runs) {
                if (r.lineBreak() || !r.text().isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        /** 서식을 뺀 글자 (줄바꿈은 \n) */
        public String plainText() {
            StringBuilder sb = new StringBuilder();
            for (Run r : runs) {
                sb.append(r.lineBreak() ? "\n" : r.text());
            }
            return sb.toString();
        }
    }

    /** 표시에 쓰는 최대 들여쓰기 깊이. 그보다 깊은 중첩은 이 깊이로 표시한다. */
    public static final int MAX_DEPTH = 8;

    private static final Set<String> LEAF_BLOCKS = Set.of("p", "h1", "h2", "h3", "h4", "h5", "h6", "div", "pre",
            "dt", "dd", "td", "th", "figcaption", "address", "summary");
    private static final Set<String> SKIP_CONTENT = Set.of("script", "style", "head", "title", "template",
            "textarea", "noscript", "iframe", "object", "svg", "math", "select");
    private static final Pattern OL_START = Pattern.compile("\\bstart\\s*=\\s*[\"']?\\s*(-?\\d{1,6})");

    private RichText() {
    }

    public static List<Block> parse(String html) {
        if (html == null || html.isEmpty()) {
            return new ArrayList<>();
        }
        if (html.indexOf('<') < 0) {
            List<Block> blocks = new ArrayList<>();
            for (String line : html.split("\r\n|\r|\n", -1)) {
                String text = XmlText.clean(HtmlToTextConverter.decodeEntities(line));
                List<Run> runs = text.isEmpty() ? List.of()
                        : List.of(new Run(text, false, false, false, false, false, false));
                blocks.add(new Block(BlockType.PARAGRAPH, 0, 0, null, runs));
            }
            return blocks;
        }
        return new Parser(html).run();
    }

    private static final class Parser {
        private final String html;
        private final String lower;
        private final List<Block> blocks = new ArrayList<>();

        // 현재 문단 (없으면 null)
        private BlockType curType;
        private List<Run> curRuns;
        private int curQuote;
        private int curList;
        private String curMarker;

        private int bold;
        private int italic;
        private int underline;
        private int strike;
        private int code;
        private int quoteDepth;
        private int preDepth;
        /** 목록 스택: ol이면 다음 번호, ul이면 null */
        private final Deque<int[]> lists = new ArrayDeque<>();
        private String pendingMarker;

        Parser(String html) {
            this.html = html;
            this.lower = html.toLowerCase(Locale.ROOT);
        }

        List<Block> run() {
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
                        String skip = handleTag(html.substring(i + 1, end));
                        i = end + 1;
                        if (skip != null) {
                            i = skipPast(i, skip);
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
            finish(false);
            return blocks;
        }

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

        private int skipPast(int from, String name) {
            int idx = lower.indexOf("</" + name, from);
            if (idx < 0) {
                return html.length();
            }
            int gt = html.indexOf('>', idx);
            return gt < 0 ? html.length() : gt + 1;
        }

        /** @return 내용을 건너뛸 요소 이름 또는 null */
        private String handleTag(String body) {
            if (body.isEmpty() || body.charAt(0) == '!' || body.charAt(0) == '?') {
                return null;
            }
            boolean closing = body.charAt(0) == '/';
            int start = closing ? 1 : 0;
            int k = start;
            while (k < body.length() && (Character.isLetterOrDigit(body.charAt(k)) || body.charAt(k) == '-')) {
                k++;
            }
            String name = body.substring(start, k).toLowerCase(Locale.ROOT);
            if (closing) {
                closeTag(name);
                return null;
            }
            if (SKIP_CONTENT.contains(name)) {
                return body.endsWith("/") ? null : name;
            }
            openTag(name, body);
            if (body.endsWith("/") && (LEAF_BLOCKS.contains(name) || name.equals("li"))) {
                closeTag(name);
            }
            return null;
        }

        private void openTag(String name, String body) {
            switch (name) {
                case "strong", "b" -> bold++;
                case "em", "i" -> italic++;
                case "u", "ins" -> underline++;
                case "s", "strike", "del" -> strike++;
                case "code", "kbd", "samp", "tt" -> code++;
                case "br" -> {
                    ensureBlock();
                    curRuns.add(Run.lineBreakRun());
                }
                case "hr" -> {
                    finish(false);
                    blocks.add(new Block(BlockType.RULE, depth(quoteDepth), depth(lists.size()), null, List.of()));
                }
                case "blockquote" -> {
                    finish(false);
                    quoteDepth++;
                }
                case "ul" -> {
                    finish(false);
                    lists.push(new int[] { Integer.MIN_VALUE });
                }
                case "ol" -> {
                    finish(false);
                    int startNo = 1;
                    Matcher m = OL_START.matcher(body);
                    if (m.find()) {
                        startNo = Integer.parseInt(m.group(1));
                    }
                    lists.push(new int[] { startNo });
                }
                case "li" -> {
                    finish(false);
                    int[] list = lists.peek();
                    if (list == null || list[0] == Integer.MIN_VALUE) {
                        pendingMarker = "\u2022 ";
                    } else {
                        pendingMarker = list[0]++ + ". ";
                    }
                }
                default -> {
                    if (LEAF_BLOCKS.contains(name)) {
                        finish(false);
                        startBlock(switch (name) {
                            case "h1" -> BlockType.HEADING1;
                            case "h2" -> BlockType.HEADING2;
                            case "h3", "h4", "h5", "h6" -> BlockType.HEADING3;
                            default -> BlockType.PARAGRAPH;
                        });
                        if (name.equals("pre")) {
                            preDepth++;
                        }
                    }
                    // 그 밖의 태그(a, span, mark, img …)는 무시하고 내용만 남긴다
                }
            }
        }

        private void closeTag(String name) {
            switch (name) {
                case "strong", "b" -> bold = Math.max(0, bold - 1);
                case "em", "i" -> italic = Math.max(0, italic - 1);
                case "u", "ins" -> underline = Math.max(0, underline - 1);
                case "s", "strike", "del" -> strike = Math.max(0, strike - 1);
                case "code", "kbd", "samp", "tt" -> code = Math.max(0, code - 1);
                case "blockquote" -> {
                    finish(false);
                    quoteDepth = Math.max(0, quoteDepth - 1);
                }
                case "ul", "ol" -> {
                    finish(false);
                    pendingMarker = null;
                    lists.poll();
                }
                case "li" -> {
                    if (curRuns != null) {
                        finish(true);
                    } else if (pendingMarker != null) {
                        startBlock(BlockType.PARAGRAPH); // 빈 목록 항목도 표시는 남긴다
                        finish(true);
                    }
                    pendingMarker = null;
                }
                default -> {
                    if (LEAF_BLOCKS.contains(name)) {
                        if (name.equals("pre")) {
                            preDepth = Math.max(0, preDepth - 1);
                        }
                        finish(true);
                    }
                }
            }
        }

        private void handleText(String raw) {
            if (preDepth == 0) {
                boolean hasNewline = raw.indexOf('\n') >= 0 || raw.indexOf('\r') >= 0;
                if (raw.isBlank() && (hasNewline || curRuns == null)) {
                    return; // 블록 사이 소스 서식용 공백
                }
                String text = raw.replaceAll("[ \\t]*(\\r\\n|\\r|\\n)[ \\t]*", " ");
                appendText(HtmlToTextConverter.decodeEntities(text));
                return;
            }
            String[] parts = HtmlToTextConverter.decodeEntities(raw).split("\r\n|\r|\n", -1);
            for (int p = 0; p < parts.length; p++) {
                if (p > 0) {
                    ensureBlock();
                    curRuns.add(Run.lineBreakRun());
                }
                appendText(parts[p]);
            }
        }

        private void appendText(String decoded) {
            String text = XmlText.clean(decoded).replace('\r', ' ').replace('\n', ' ');
            if (text.isEmpty()) {
                return;
            }
            ensureBlock();
            Run run = new Run(text, bold > 0, italic > 0, underline > 0, strike > 0, code > 0, false);
            int last = curRuns.size() - 1;
            if (last >= 0 && curRuns.get(last).sameFormat(run)) {
                Run prev = curRuns.get(last);
                curRuns.set(last, new Run(prev.text() + text, run.bold(), run.italic(), run.underline(), run.strike(),
                        run.code(), false));
            } else {
                curRuns.add(run);
            }
        }

        private void ensureBlock() {
            if (curRuns == null) {
                startBlock(BlockType.PARAGRAPH);
            }
        }

        private void startBlock(BlockType type) {
            curType = type;
            curRuns = new ArrayList<>();
            curQuote = depth(quoteDepth);
            curList = depth(lists.size());
            curMarker = pendingMarker;
            pendingMarker = null;
        }

        /**
         * 현재 문단을 끝낸다. 자기 닫는 태그로 끝날 때(keepEmpty)는 빈 문단도 남기고, 다른 블록이 시작되어 끝날 때는 빈 문단을 버린다
         * ({@code <div><p>a</p></div>}에서 빈 div 문단이 생기지 않도록).
         */
        private void finish(boolean keepEmpty) {
            if (curRuns == null) {
                return;
            }
            Block block = new Block(curType, curQuote, curList, curMarker, Collections.unmodifiableList(curRuns));
            if (keepEmpty || !block.isEmpty()) {
                blocks.add(block);
            } else if (curMarker != null) {
                pendingMarker = curMarker; // 목록 표시는 다음 문단에 붙인다
            }
            curRuns = null;
            curMarker = null;
        }

        private static int depth(int d) {
            return Math.min(d, MAX_DEPTH);
        }
    }
}
