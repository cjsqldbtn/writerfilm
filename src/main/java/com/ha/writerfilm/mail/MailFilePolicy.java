package com.ha.writerfilm.mail;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.text.ByteLength;

/**
 * 메일 첨부 파일 검사 (설계서 5.10 파일 보관 정책): 확장자, MIME 타입, 파일 크기, 원본 파일명.
 * 설정 {@code app.file.allowed-extensions}, {@code app.file.max-size-bytes}를 따른다.
 *
 * <p>
 * 브라우저가 보내는 Content-Type은 믿을 수 없으므로 (1) 확장자에 어울리는 값(또는 application/octet-stream·빈 값)인지 보고,
 * (2) 파일 앞부분의 시그니처(매직 바이트)를 확인하고, (3) 저장하는 CONTENT_TYPE은 확장자별 표준 값으로 정한다.
 */
@Component
public class MailFilePolicy {
    /** ORIGINAL_FILE_NAME VARCHAR2(255) */
    public static final int FILE_NAME_MAX_BYTES = 255;
    /** 한 번에 올릴 수 있는 파일 수 */
    public static final int MAX_FILES_PER_UPLOAD = 10;
    /** 메일 기록 하나에 첨부할 수 있는 파일 수 */
    public static final int MAX_FILES_PER_MAIL = 50;
    /** 시그니처 검사에 읽는 앞부분 길이 */
    public static final int HEAD_BYTES = 1024;
    public static final String OCTET_STREAM = "application/octet-stream";

    private static final String DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    /** 확장자 → 저장할 표준 MIME 타입 */
    private static final Map<String, String> CANONICAL = Map.of(
            "eml", "message/rfc822",
            "pdf", "application/pdf",
            "docx", DOCX,
            "xlsx", XLSX,
            "hwp", "application/x-hwp",
            "txt", "text/plain",
            "jpg", "image/jpeg",
            "png", "image/png",
            "zip", "application/zip");

    /** 확장자 → 브라우저가 보낼 수 있는 Content-Type (application/octet-stream과 빈 값은 항상 허용) */
    private static final Map<String, Set<String>> DECLARED = Map.of(
            "eml", Set.of("message/rfc822", "text/plain", "application/vnd.ms-outlook"),
            "pdf", Set.of("application/pdf", "application/x-pdf"),
            "docx", Set.of(DOCX, "application/zip", "application/x-zip-compressed"),
            "xlsx", Set.of(XLSX, "application/zip", "application/x-zip-compressed"),
            "hwp", Set.of("application/x-hwp", "application/haansofthwp", "application/vnd.hancom.hwp",
                    "application/hwp", "application/x-hwp-v5"),
            "txt", Set.of("text/plain"),
            "jpg", Set.of("image/jpeg", "image/pjpeg", "image/jpg"),
            "png", Set.of("image/png", "image/x-png"),
            "zip", Set.of("application/zip", "application/x-zip-compressed", "application/x-zip",
                    "multipart/x-zip"));

    private static final byte[] PDF = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A };
    private static final byte[] JPG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF };
    private static final byte[] OLE = { (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, (byte) 0xA1, (byte) 0xB1, 0x1A,
            (byte) 0xE1 };
    private static final byte[][] ZIP = { { 'P', 'K', 0x03, 0x04 }, { 'P', 'K', 0x05, 0x06 },
            { 'P', 'K', 0x07, 0x08 } };

    private final Set<String> allowedExtensions;
    /** 설정에 적힌 순서 (안내 문구용) */
    private final List<String> orderedExtensions;
    private final long maxSizeBytes;

    public MailFilePolicy(@Value("${app.file.allowed-extensions}") String allowedExtensions,
            @Value("${app.file.max-size-bytes}") long maxSizeBytes) {
        Set<String> set = new LinkedHashSet<>();
        if (allowedExtensions != null) {
            Arrays.stream(allowedExtensions.split(",")).map(s -> s.strip().toLowerCase(Locale.ROOT))
                    .map(s -> s.startsWith(".") ? s.substring(1) : s).filter(s -> !s.isEmpty()).forEach(set::add);
        }
        this.allowedExtensions = Set.copyOf(set);
        this.orderedExtensions = List.copyOf(set);
        this.maxSizeBytes = maxSizeBytes;
    }

    public List<String> allowedExtensions() {
        return orderedExtensions;
    }

    public long maxSizeBytes() {
        return maxSizeBytes;
    }

    /** 검사를 통과한 파일 정보 */
    public record Checked(String fileName, String extension, String contentType, long size) {
    }

    /**
     * 파일 하나를 검사한다.
     *
     * @param originalName 브라우저가 보낸 원본 파일명
     * @param declaredType 브라우저가 보낸 Content-Type (null 가능)
     * @param size         파일 크기 (byte)
     * @param head         파일 앞부분 (최대 {@link #HEAD_BYTES}바이트, 파일이 더 짧으면 전체)
     */
    public Checked check(String originalName, String declaredType, long size, byte[] head) {
        String name = sanitizeFileName(originalName);
        String ext = extension(name);
        if (ext == null || !allowedExtensions.contains(ext)) {
            throw ApiException.badRequest("허용되지 않는 파일 형식입니다: " + name + " (허용: "
                    + String.join(", ", orderedExtensions) + ")");
        }
        if (size <= 0) {
            throw ApiException.badRequest("빈 파일은 올릴 수 없습니다: " + name);
        }
        if (size > maxSizeBytes) {
            throw ApiException.badRequest("파일이 너무 큽니다: " + name + " (최대 " + humanSize(maxSizeBytes) + ")");
        }
        if (!declaredTypeFits(ext, declaredType)) {
            throw ApiException.badRequest("파일 형식이 확장자와 맞지 않습니다: " + name);
        }
        if (!signatureFits(ext, head == null ? new byte[0] : head)) {
            throw ApiException.badRequest("파일 내용이 확장자(." + ext + ")와 맞지 않습니다: " + name);
        }
        return new Checked(name, ext, CANONICAL.getOrDefault(ext, OCTET_STREAM), size);
    }

    /**
     * 원본 파일명 정리: 경로 부분 제거, 유니코드 NFC 정규화(macOS 한글 자모 분리 대응), 제어·서식 문자(방향 전환 문자 포함) 제거,
     * 끝의 공백·마침표 제거, 확장자를 살려 255바이트 이하로 자른다. 남는 이름이 없으면 400.
     */
    public static String sanitizeFileName(String original) {
        if (original == null) {
            throw ApiException.badRequest("파일 이름이 없습니다.");
        }
        String s = Normalizer.normalize(original, Normalizer.Form.NFC);
        int slash = Math.max(s.lastIndexOf('/'), s.lastIndexOf('\\'));
        if (slash >= 0) {
            s = s.substring(slash + 1);
        }
        StringBuilder sb = new StringBuilder(s.length());
        s.codePoints().forEach(cp -> {
            int type = Character.getType(cp);
            if (type == Character.CONTROL || type == Character.FORMAT || type == Character.UNASSIGNED
                    || type == Character.SURROGATE || type == Character.LINE_SEPARATOR
                    || type == Character.PARAGRAPH_SEPARATOR) {
                return;
            }
            sb.appendCodePoint(Character.isSpaceChar(cp) ? ' ' : cp);
        });
        String name = stripEnds(sb.toString());
        if (name.isEmpty() || name.equals(".") || name.equals("..")) {
            throw ApiException.badRequest("파일 이름이 올바르지 않습니다.");
        }
        if (ByteLength.fits(name, FILE_NAME_MAX_BYTES)) {
            return name;
        }
        int dot = name.lastIndexOf('.');
        String ext = dot > 0 && name.length() - dot <= 11 ? name.substring(dot) : "";
        String base = ext.isEmpty() ? name : name.substring(0, dot);
        int budget = FILE_NAME_MAX_BYTES - ByteLength.utf8(ext);
        StringBuilder cut = new StringBuilder();
        int used = 0;
        for (int i = 0; i < base.length();) {
            int cp = base.codePointAt(i);
            int len = ByteLength.utf8(new String(Character.toChars(cp)));
            if (used + len > budget) {
                break;
            }
            cut.appendCodePoint(cp);
            used += len;
            i += Character.charCount(cp);
        }
        return stripEnds(cut.toString()) + ext;
    }

    /** 마지막 점 뒤의 확장자 (소문자). 점이 없거나 이름이 점으로 시작하는 것뿐이면 null */
    public static String extension(String fileName) {
        if (fileName == null) {
            return null;
        }
        int dot = fileName.lastIndexOf('.');
        if (dot <= 0 || dot == fileName.length() - 1) {
            return null;
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    static boolean declaredTypeFits(String ext, String declaredType) {
        if (declaredType == null || declaredType.isBlank()) {
            return true;
        }
        String t = declaredType.split(";", 2)[0].strip().toLowerCase(Locale.ROOT);
        if (t.isEmpty() || t.equals(OCTET_STREAM)) {
            return true;
        }
        Set<String> allowed = DECLARED.get(ext);
        return allowed == null || allowed.contains(t); // 설정으로 추가한 확장자는 검사 규칙이 없어 통과
    }

    static boolean signatureFits(String ext, byte[] head) {
        return switch (ext) {
            case "pdf" -> indexOf(head, PDF) >= 0;
            case "png" -> startsWith(head, PNG);
            case "jpg" -> startsWith(head, JPG);
            case "docx", "xlsx", "zip" -> isZip(head);
            case "hwp" -> startsWith(head, OLE) || isZip(head); // HWP 5.0(OLE 복합 문서) 또는 HWPX(ZIP)
            case "txt", "eml" -> looksLikeText(head);
            default -> true;
        };
    }

    private static boolean isZip(byte[] head) {
        for (byte[] sig : ZIP) {
            if (startsWith(head, sig)) {
                return true;
            }
        }
        return false;
    }

    /** 텍스트 파일: NUL 바이트가 없어야 한다 (UTF-16 BOM으로 시작하면 허용) */
    private static boolean looksLikeText(byte[] head) {
        if (head.length >= 2 && ((head[0] == (byte) 0xFF && head[1] == (byte) 0xFE)
                || (head[0] == (byte) 0xFE && head[1] == (byte) 0xFF))) {
            return true;
        }
        for (byte b : head) {
            if (b == 0) {
                return false;
            }
        }
        return true;
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        if (data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private static int indexOf(byte[] data, byte[] needle) {
        outer: for (int i = 0; i + needle.length <= data.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (data[i + j] != needle[j]) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }

    private static String stripEnds(String s) {
        int start = 0;
        int end = s.length();
        while (start < end && s.charAt(start) == ' ') {
            start++;
        }
        while (end > start && (s.charAt(end - 1) == ' ' || s.charAt(end - 1) == '.')) {
            end--;
        }
        return s.substring(start, end);
    }

    public static String humanSize(long bytes) {
        if (bytes >= 1024L * 1024) {
            long mb = bytes / (1024L * 1024);
            return (bytes % (1024L * 1024) == 0 ? String.valueOf(mb) : String.format(Locale.ROOT, "%.1f",
                    bytes / 1024.0 / 1024.0)) + "MB";
        }
        if (bytes >= 1024) {
            return (bytes / 1024) + "KB";
        }
        return bytes + "B";
    }

    /**
     * 내려받기 Content-Disposition 값. RFC 6266/5987: ASCII 대체 이름(filename)과 UTF-8 이름(filename*)을 함께 보낸다.
     */
    public static String contentDisposition(String fileName) {
        String name = fileName == null || fileName.isBlank() ? "attachment" : fileName;
        return "attachment; filename=\"" + asciiFallback(name) + "\"; filename*=UTF-8''" + rfc5987Encode(name);
    }

    static String asciiFallback(String fileName) {
        int dot = fileName.lastIndexOf('.');
        String base = dot > 0 ? fileName.substring(0, dot) : fileName;
        String ext = dot > 0 ? fileName.substring(dot) : "";
        String ascii = toAscii(base).replaceAll("_{2,}", "_");
        if (ascii.replace("_", "").isBlank()) {
            ascii = "attachment";
        }
        return ascii + toAscii(ext);
    }

    private static String toAscii(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        s.codePoints().forEach(cp -> sb.append(cp >= 0x20 && cp < 0x7F && cp != '"' && cp != '\\' ? (char) cp : '_'));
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
