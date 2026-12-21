package com.ha.writerfilm.common.text;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 리치 텍스트(HTML) 원고의 글자 수 계산기 (설계서 5.2 실시간 글자 수, 12 원고 글자 수 기준).
 *
 * <ul>
 * <li>HTML 태그를 제거해 평문으로 변환한다.</li>
 * <li>&lt;br&gt;, &lt;/p&gt;, &lt;/div&gt;, &lt;/h1~6&gt;, &lt;/li&gt;, &lt;/blockquote&gt; 는 줄바꿈으로 처리한다.</li>
 * <li>주요 엔티티(&amp;nbsp; &amp;amp; &amp;lt; &amp;gt; &amp;quot; &amp;#39; 및 숫자 엔티티)를 디코딩한다.</li>
 * <li>글자 수는 유니코드 코드 포인트 기준이며 줄바꿈은 세지 않는다.</li>
 * </ul>
 * 공백 포함/제외는 회원 설정(MEMBER.COUNT_SPACES)을 따르며({@link #count(String, boolean)}), 기본값은 공백 포함이다.
 */
public final class TextCounter {

    private static final Pattern COMMENT = Pattern.compile("<!--.*?-->", Pattern.DOTALL);
    private static final Pattern LINE_BREAK_TAG = Pattern.compile(
            "<br\\s*/?>|</(?:p|div|h[1-6]|li|blockquote)\\s*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern TAG = Pattern.compile("<[^>]*>");
    private static final Pattern ENTITY = Pattern.compile("&(#[0-9]{1,7}|#[xX][0-9a-fA-F]{1,6}|[a-zA-Z]{2,8});");

    private static final Map<String, String> NAMED_ENTITIES = Map.of(
            "nbsp", " ",
            "amp", "&",
            "lt", "<",
            "gt", ">",
            "quot", "\"",
            "apos", "'");

    private TextCounter() {
    }

    /** HTML을 평문으로 변환한다. 블록 종료 태그와 br은 '\n'으로 바뀐다. null은 빈 문자열. */
    public static String toPlainText(String html) {
        if (html == null || html.isEmpty()) {
            return "";
        }
        String s = html.replace("\r\n", "\n").replace('\r', '\n');
        s = COMMENT.matcher(s).replaceAll("");
        s = LINE_BREAK_TAG.matcher(s).replaceAll("\n");
        s = TAG.matcher(s).replaceAll("");
        return decodeEntities(s);
    }

    /** 공백 포함 글자 수 (줄바꿈 제외). 기본 글자 수 기준. */
    public static int countWithSpaces(String html) {
        return countableCodePoints(html).length;
    }

    /** 공백 제외 글자 수 (줄바꿈 및 모든 공백 문자 제외). */
    public static int countWithoutSpaces(String html) {
        return countableCodePoints(html, false).length;
    }

    /**
     * 회원 설정(MEMBER.COUNT_SPACES)에 따른 글자 수.
     *
     * @param countSpaces true면 공백 포함, false면 공백 제외 (줄바꿈은 항상 제외)
     */
    public static int count(String html, boolean countSpaces) {
        return countableCodePoints(html, countSpaces).length;
    }

    /**
     * 글자 수 계산 대상 코드 포인트 배열 (공백 포함 기준: 평문에서 줄바꿈만 제거).
     * 집필 로그 추가/삭제량 계산({@link TextDiff})도 이 배열을 기준으로 해 글자 수와 일관성을 유지한다.
     */
    public static int[] countableCodePoints(String html) {
        return countableCodePoints(html, true);
    }

    /**
     * 글자 수 계산 대상 코드 포인트 배열. 배열 길이가 곧 {@link #count(String, boolean)} 값이다.
     *
     * @param countSpaces true면 줄바꿈만 제거, false면 줄바꿈과 모든 공백 문자(탭, nbsp, 전각 공백 등)를 제거
     */
    public static int[] countableCodePoints(String html, boolean countSpaces) {
        return toPlainText(html).codePoints()
                .filter(cp -> countSpaces ? cp != '\n' : !isSpace(cp))
                .toArray();
    }

    private static boolean isSpace(int cp) {
        return Character.isWhitespace(cp) || Character.isSpaceChar(cp);
    }

    private static String decodeEntities(String s) {
        if (s.indexOf('&') < 0) {
            return s;
        }
        Matcher m = ENTITY.matcher(s);
        StringBuilder sb = new StringBuilder(s.length());
        while (m.find()) {
            String decoded = decode(m.group(1));
            m.appendReplacement(sb, Matcher.quoteReplacement(decoded != null ? decoded : m.group()));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static String decode(String body) {
        if (body.charAt(0) != '#') {
            return NAMED_ENTITIES.get(body.toLowerCase());
        }
        try {
            int cp = (body.length() > 1 && (body.charAt(1) == 'x' || body.charAt(1) == 'X'))
                    ? Integer.parseInt(body.substring(2), 16)
                    : Integer.parseInt(body.substring(1));
            if (cp <= 0 || cp > Character.MAX_CODE_POINT || (cp >= 0xD800 && cp <= 0xDFFF)) {
                return null;
            }
            return new String(Character.toChars(cp));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
