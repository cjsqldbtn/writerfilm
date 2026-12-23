package com.ha.writerfilm.mail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.text.ByteLength;

class MailFilePolicyTest {
    private static final long MAX = 20L * 1024 * 1024;
    private final MailFilePolicy policy = new MailFilePolicy(" eml, PDF ,docx,hwp,txt,jpg,png,zip", MAX);

    static final byte[] PDF = "%PDF-1.7\n...".getBytes(StandardCharsets.US_ASCII);
    static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0 };
    static final byte[] JPG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0 };
    static final byte[] ZIP = { 'P', 'K', 3, 4, 20, 0 };
    static final byte[] OLE = { (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, (byte) 0xA1, (byte) 0xB1, 0x1A,
            (byte) 0xE1 };

    private static void bad(Runnable r) {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class, r::run).getStatus());
    }

    @Test
    void readsConfiguredExtensions() {
        assertEquals(List.of("eml", "pdf", "docx", "hwp", "txt", "jpg", "png", "zip"), policy.allowedExtensions());
        assertEquals(MAX, policy.maxSizeBytes());
    }

    @Test
    void acceptsValidFilesWithCanonicalType() {
        MailFilePolicy.Checked c = policy.check("계약서.PDF", "application/pdf", 100, PDF);
        assertEquals("계약서.PDF", c.fileName());
        assertEquals("pdf", c.extension());
        assertEquals("application/pdf", c.contentType());
        assertEquals("image/png", policy.check("a.png", "image/png", 10, PNG).contentType());
        assertEquals("image/jpeg", policy.check("a.jpg", "image/jpeg", 10, JPG).contentType());
        assertEquals("application/zip", policy.check("a.zip", "application/x-zip-compressed", 10, ZIP).contentType());
        policy.check("a.docx", null, 10, ZIP);
        policy.check("a.hwp", "application/octet-stream", 10, OLE);
        policy.check("a.hwp", "", 10, ZIP);
        assertEquals("text/plain", policy.check("메모.txt", "text/plain; charset=UTF-8", 5,
                "안녕".getBytes(StandardCharsets.UTF_8)).contentType());
        assertEquals("message/rfc822", policy.check("re.eml", "message/rfc822", 5,
                "From: a@b.com\r\n".getBytes(StandardCharsets.US_ASCII)).contentType());
        // UTF-16 텍스트(BOM)는 NUL이 있어도 허용
        policy.check("u16.txt", "text/plain", 4, new byte[] { (byte) 0xFF, (byte) 0xFE, 'a', 0 });
    }

    @Test
    void xlsxAllowedWhenConfigured() {
        MailFilePolicy p = new MailFilePolicy("eml,pdf,docx,xlsx,hwp,txt,jpg,png,zip", MAX);
        assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                p.check("정산.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", 10, ZIP).contentType());
        bad(() -> p.check("가짜.xlsx", null, 10, PDF));
        bad(() -> policy.check("정산.xlsx", null, 10, ZIP)); // 설정에 없으면 거부
    }

    @Test
    void rejectsExtensionSizeTypeAndSignatureMismatch() {
        bad(() -> policy.check("run.exe", null, 10, new byte[] { 'M', 'Z' }));
        bad(() -> policy.check("noext", null, 10, PDF));
        bad(() -> policy.check("photo.jpeg", "image/jpeg", 10, JPG)); // 설정에 jpeg 없음
        bad(() -> policy.check("a.pdf", "application/pdf", 0, PDF));
        bad(() -> policy.check("a.pdf", "application/pdf", MAX + 1, PDF));
        policy.check("a.pdf", "application/pdf", MAX, PDF);
        bad(() -> policy.check("a.pdf", "text/html", 10, PDF));
        bad(() -> policy.check("a.pdf", "application/pdf", 10, "<html>".getBytes(StandardCharsets.US_ASCII)));
        bad(() -> policy.check("a.png", "image/png", 10, JPG));
        bad(() -> policy.check("a.docx", null, 10, PDF));
        bad(() -> policy.check("a.txt", "text/plain", 3, new byte[] { 'a', 0, 'b' }));
        bad(() -> policy.check("a.hwp", null, 10, PDF));
    }

    @Test
    void sanitizesFileNames() {
        assertEquals("evil.pdf", MailFilePolicy.sanitizeFileName("../../etc/evil.pdf"));
        assertEquals("evil.pdf", MailFilePolicy.sanitizeFileName("C:\\Users\\x\\evil.pdf"));
        assertEquals("ab.pdf", MailFilePolicy.sanitizeFileName("a\u0000b\r\n.pdf"));
        // 방향 전환 문자(RLO)로 확장자를 속이는 이름
        assertEquals("invoicefdp.exe", MailFilePolicy.sanitizeFileName("invoice\u202Efdp.exe"));
        assertEquals("report.pdf", MailFilePolicy.sanitizeFileName("  report.pdf.. "));
        // macOS NFD 한글 → NFC
        String nfd = java.text.Normalizer.normalize("계약서.pdf", java.text.Normalizer.Form.NFD);
        assertEquals("계약서.pdf", MailFilePolicy.sanitizeFileName(nfd));
        bad(() -> MailFilePolicy.sanitizeFileName(".."));
        bad(() -> MailFilePolicy.sanitizeFileName("dir/"));
        bad(() -> MailFilePolicy.sanitizeFileName(null));
    }

    @Test
    void longNamesAreCutToByteLimitKeepingExtension() {
        String longName = "가".repeat(200) + ".pdf";
        String s = MailFilePolicy.sanitizeFileName(longName);
        assertTrue(ByteLength.fits(s, MailFilePolicy.FILE_NAME_MAX_BYTES));
        assertTrue(s.endsWith(".pdf"));
        assertEquals("pdf", MailFilePolicy.extension(s));
    }

    @Test
    void extensionParsing() {
        assertEquals("pdf", MailFilePolicy.extension("a.b.PDF"));
        assertNull(MailFilePolicy.extension(".pdf"));
        assertNull(MailFilePolicy.extension("a."));
        assertNull(MailFilePolicy.extension("abc"));
    }

    @Test
    void contentDispositionEncodesUtf8() {
        String h = MailFilePolicy.contentDisposition("계약 \"초안\".pdf");
        assertTrue(h.startsWith("attachment; filename=\""));
        assertFalse(h.substring(0, h.indexOf("filename*")).contains("계약"));
        assertTrue(h.contains("filename*=UTF-8''%EA%B3%84%EC%95%BD%20%22%EC%B4%88%EC%95%88%22.pdf"));
        assertEquals("attachment.pdf", MailFilePolicy.asciiFallback("계약.pdf"));
        assertEquals("report_v2.pdf", MailFilePolicy.asciiFallback("report_v2.pdf"));
    }

    @Test
    void humanSize() {
        assertEquals("20MB", MailFilePolicy.humanSize(MAX));
        assertEquals("1.5MB", MailFilePolicy.humanSize(1024 * 1024 * 3 / 2));
        assertEquals("2KB", MailFilePolicy.humanSize(2048));
    }
}
