package com.ha.writerfilm.export;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 내보내기 파일명 규칙 (설계서 5.14 "파일명 규칙").
 *
 * <p>
 * 패턴 토큰: {@code {novel}} 작품명, {@code {title}} 회차 제목, {@code {no}} 회차 번호,
 * {@code {no2}} {@code {no3}} {@code {no4}} 자릿수를 0으로 채운 회차 번호. 알 수 없는 토큰은 글자 그대로 남는다.
 * 전체 원고 한 파일로 내보낼 때는 회차 토큰이 빈 문자열이 된다.
 */
public final class ExportFileNames {
    public static final String DEFAULT_SPLIT_PATTERN = "{no3}_{title}";
    public static final String DEFAULT_SINGLE_PATTERN = "{novel}_전체원고";
    public static final String FALLBACK_NAME = "untitled";
    public static final String CHAPTERS_DIR = "Chapters";
    /** 확장자를 제외한 파일명 최대 길이 (문자 수) */
    public static final int MAX_BASE_LENGTH = 100;
    public static final int MAX_PATTERN_LENGTH = 200;

    private ExportFileNames() {
    }

    /** 패턴의 토큰을 치환한다. chapterNo가 null이면 회차 토큰은 빈 문자열 */
    public static String applyPattern(String pattern, String novelTitle, Integer chapterNo, String chapterTitle) {
        // 한 번에 치환해야 작품명/제목 안의 "{title}" 같은 글자가 다시 치환되지 않는다
        Matcher m = TOKEN.matcher(pattern);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String value = switch (m.group(1)) {
                case "novel" -> nullToEmpty(novelTitle);
                case "title" -> chapterNo == null ? "" : nullToEmpty(chapterTitle);
                case "no" -> chapterNo == null ? "" : String.valueOf(chapterNo);
                case "no2" -> pad(chapterNo, 2);
                case "no3" -> pad(chapterNo, 3);
                default -> pad(chapterNo, 4);
            };
            m.appendReplacement(sb, Matcher.quoteReplacement(value));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static final Pattern TOKEN = Pattern.compile("\\{(novel|title|no|no2|no3|no4)\\}");

    private static String pad(Integer n, int width) {
        if (n == null) {
            return "";
        }
        String s = String.valueOf(n);
        return s.length() >= width ? s : "0".repeat(width - s.length()) + s;
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    /**
     * 파일명(확장자 제외)으로 쓸 수 없는 문자를 정리한다. \ / : * ? " &lt; &gt; | 와 제어 문자를 지우고, 공백을 하나로 줄이고,
     * 앞뒤 공백과 마침표를 떼어 내고, 최대 길이로 자른다. 결과가 비거나 Windows 예약어면 "untitled"를 쓴다.
     */
    public static String sanitize(String name) {
        if (name == null) {
            return FALLBACK_NAME;
        }
        StringBuilder sb = new StringBuilder(name.length());
        name.codePoints().forEach(cp -> {
            if (cp == '\t' || cp == '\n' || cp == '\r' || (cp > 0x20 && Character.isSpaceChar(cp))
                    || cp == ' ') {
                sb.append(' '); // 탭, 줄바꿈, nbsp 등은 공백 하나로
            } else if (cp < 0x20 || cp == 0x7F || (cp >= 0x80 && cp < 0xA0) || "\\/:*?\"<>|".indexOf(cp) >= 0) {
                return;
            } else {
                sb.appendCodePoint(cp);
            }
        });
        String s = sb.toString().replaceAll(" {2,}", " ");
        s = stripDotsAndSpaces(s);
        if (s.codePointCount(0, s.length()) > MAX_BASE_LENGTH) {
            s = s.substring(0, s.offsetByCodePoints(0, MAX_BASE_LENGTH));
            s = stripDotsAndSpaces(s);
        }
        if (s.isEmpty() || isReservedWindowsName(s)) {
            return FALLBACK_NAME;
        }
        return s;
    }

    private static String stripDotsAndSpaces(String s) {
        int start = 0;
        int end = s.length();
        while (start < end && (s.charAt(start) == ' ' || s.charAt(start) == '.')) {
            start++;
        }
        while (end > start && (s.charAt(end - 1) == ' ' || s.charAt(end - 1) == '.')) {
            end--;
        }
        return s.substring(start, end);
    }

    private static boolean isReservedWindowsName(String s) {
        String upper = s.toUpperCase(Locale.ROOT);
        return upper.matches("CON|PRN|AUX|NUL|COM[0-9]|LPT[0-9]");
    }

    /** 패턴 적용 + 정리 + 확장자 */
    public static String fileName(String pattern, String novelTitle, Integer chapterNo, String chapterTitle,
            String extension) {
        return sanitize(applyPattern(pattern, novelTitle, chapterNo, chapterTitle)) + "." + extension;
    }

    /** ZIP 안에서 같은 파일명이 나오면 "이름 (2).txt" 식으로 바꾼다. 대소문자만 다른 이름도 중복으로 본다. */
    public static final class Deduplicator {
        private final Set<String> used = new HashSet<>();

        public String unique(String fileName) {
            int dot = fileName.lastIndexOf('.');
            String base = dot > 0 ? fileName.substring(0, dot) : fileName;
            String ext = dot > 0 ? fileName.substring(dot) : "";
            String candidate = fileName;
            int n = 2;
            while (!used.add(candidate.toLowerCase(Locale.ROOT))) {
                candidate = base + " (" + n++ + ")" + ext;
            }
            return candidate;
        }
    }

    /**
     * Content-Disposition 헤더 값. RFC 6266/5987에 따라 ASCII 대체 이름(filename)과 UTF-8 이름(filename*)을 함께 보낸다.
     */
    public static String contentDisposition(String fileName) {
        return "attachment; filename=\"" + asciiFallback(fileName) + "\"; filename*=UTF-8''"
                + rfc5987Encode(fileName);
    }

    /** ASCII 이외 문자와 따옴표/역슬래시를 '_'로 바꾼 이름. 이름 부분이 '_'뿐이면 "manuscript"를 쓴다. */
    static String asciiFallback(String fileName) {
        int dot = fileName.lastIndexOf('.');
        String base = dot > 0 ? fileName.substring(0, dot) : fileName;
        String ext = dot > 0 ? fileName.substring(dot) : "";
        String ascii = toAscii(base).replaceAll("_{2,}", "_");
        if (ascii.replace("_", "").isBlank()) {
            ascii = "manuscript";
        }
        return ascii + toAscii(ext);
    }

    private static String toAscii(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        s.codePoints().forEach(cp -> {
            if (cp >= 0x20 && cp < 0x7F && cp != '"' && cp != '\\') {
                sb.append((char) cp);
            } else {
                sb.append('_');
            }
        });
        return sb.toString();
    }

    /** RFC 5987 ext-value 인코딩 (attr-char 이외는 UTF-8 바이트 단위 %XX) */
    static String rfc5987Encode(String s) {
        StringBuilder sb = new StringBuilder();
        for (byte b : s.getBytes(StandardCharsets.UTF_8)) {
            int c = b & 0xFF;
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                    || "!#$&+-.^_`|~".indexOf(c) >= 0) {
                sb.append((char) c);
            } else {
                sb.append('%').append(Character.toUpperCase(Character.forDigit(c >> 4, 16)))
                        .append(Character.toUpperCase(Character.forDigit(c & 0xF, 16)));
            }
        }
        return sb.toString();
    }
}
