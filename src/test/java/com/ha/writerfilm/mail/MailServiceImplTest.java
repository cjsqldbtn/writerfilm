package com.ha.writerfilm.mail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.security.NovelAccessMapper;
import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.mail.dto.MailDto;
import com.ha.writerfilm.mail.dto.MailFileUploadResult;
import com.ha.writerfilm.mail.dto.MailRequest;
import com.ha.writerfilm.publisher.PublisherMapper;

/** DB 없이 메모리 매퍼(동적 프록시)로 메일 기록·첨부 파일 서비스 규칙을 검증한다. */
class MailServiceImplTest {
    private static final long MEMBER = 1L;
    private static final long OTHER = 2L;
    private static final long MY_PUB = 10L;
    private static final long OTHER_PUB = 20L;
    private static final long NOVEL = 100L;
    private static final long OTHER_NOVEL = 200L;
    private static final long DELETED_NOVEL = 300L;

    @TempDir
    Path root;

    private final Map<Long, Long> publisherOwner = Map.of(MY_PUB, MEMBER, OTHER_PUB, OTHER);
    private final Map<Long, MailRow> mails = new TreeMap<>();
    private final Map<Long, MailFileRow> files = new TreeMap<>();
    private final List<String> events = new ArrayList<>();
    private long seq = 0;
    /** insertFile을 n번째에 실패시킨다 (0이면 실패 없음) */
    private int failInsertAt = 0;

    private MailServiceImpl mailService;
    private MailFileServiceImpl fileService;
    private MailFileStorage storage;

    private boolean ownsMail(Object memberId, Object mailId) {
        MailRow m = mails.get(mailId);
        return m != null && memberId.equals(publisherOwner.get(m.getPublisherId()));
    }

    @BeforeEach
    void setUp() {
        MailMapper mm = (MailMapper) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { MailMapper.class }, (p, m, a) -> switch (m.getName()) {
                    case "findOne" -> ownsMail(a[0], a[1]) ? withCount(mails.get(a[1])) : null;
                    case "lockMail" -> {
                        events.add("lockMail");
                        yield ownsMail(a[0], a[1]) ? (Long) a[1] : null;
                    }
                    case "insert" -> {
                        MailRow r = (MailRow) a[0];
                        r.setMailId(++seq);
                        mails.put(r.getMailId(), r);
                        yield 1;
                    }
                    case "update" -> {
                        MailRow r = (MailRow) a[0];
                        mails.put(r.getMailId(), r);
                        yield 1;
                    }
                    case "updateStatus" -> {
                        mails.get(a[0]).setProcessStatus((String) a[1]);
                        yield 1;
                    }
                    case "delete" -> {
                        mails.remove(a[0]);
                        files.values().removeIf(f -> f.getMailId().equals(a[0]));
                        yield 1;
                    }
                    case "findFiles" -> files.values().stream().filter(f -> f.getMailId().equals(a[0])).toList();
                    case "countFiles" -> (int) files.values().stream().filter(f -> f.getMailId().equals(a[0])).count();
                    case "findFileKeys" -> files.values().stream().filter(f -> f.getMailId().equals(a[0]))
                            .map(MailFileRow::getStoredFileKey).toList();
                    case "findFile" -> {
                        MailFileRow f = files.get(a[1]);
                        yield f != null && ownsMail(a[0], f.getMailId()) ? f : null;
                    }
                    case "insertFile" -> {
                        if (failInsertAt > 0 && --failInsertAt == 0) {
                            throw new org.springframework.dao.DataIntegrityViolationException("boom");
                        }
                        MailFileRow f = (MailFileRow) a[0];
                        f.setMailFileId(++seq);
                        files.put(f.getMailFileId(), f);
                        events.add("insertFile");
                        yield 1;
                    }
                    case "deleteFile" -> files.remove(a[0]) == null ? 0 : 1;
                    default -> throw new UnsupportedOperationException(m.getName());
                });
        PublisherMapper pm = (PublisherMapper) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { PublisherMapper.class }, (p, m, a) -> switch (m.getName()) {
                    case "lockPublisher" -> {
                        events.add("lockPublisher");
                        yield a[0].equals(publisherOwner.get(a[1])) ? (Long) a[1] : null;
                    }
                    default -> throw new UnsupportedOperationException(m.getName());
                });
        NovelAccessMapper nam = (NovelAccessMapper) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { NovelAccessMapper.class }, (p, m, a) -> switch (m.getName()) {
                    case "existsNovel" -> a[0].equals(NOVEL) || a[0].equals(OTHER_NOVEL) ? 1 : 0;
                    case "isNovelOwner" -> a[0].equals(MEMBER) && a[1].equals(NOVEL) ? 1 : 0;
                    default -> throw new UnsupportedOperationException(m.getName());
                });
        storage = new MailFileStorage(root.toString());
        mailService = new MailServiceImpl(mm, pm, new NovelAccessValidator(nam), storage);
        fileService = new MailFileServiceImpl(mm, new MailFilePolicy("eml,pdf,docx,hwp,txt,jpg,png,zip", 1024), storage);
    }

    private MailRow withCount(MailRow r) {
        r.setFileCount((int) files.values().stream().filter(f -> f.getMailId().equals(r.getMailId())).count());
        return r;
    }

    private static MailRequest req(long publisherId, Long novelId) {
        MailRequest r = new MailRequest();
        r.setPublisherId(publisherId);
        r.setNovelId(novelId);
        r.setMailType("REPLY");
        r.setSubject("회신");
        return r;
    }

    private static HttpStatus status(Runnable r) {
        return assertThrows(ApiException.class, r::run).getStatus();
    }

    private static MultipartFile pdf(String name, int size) {
        byte[] b = new byte[size];
        byte[] head = "%PDF-1.4".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(head, 0, b, 0, Math.min(head.length, size));
        return new MockMultipartFile("files", name, "application/pdf", b);
    }

    private long storedFileCount() throws Exception {
        Path dir = root.resolve(String.valueOf(MEMBER));
        if (!Files.isDirectory(dir)) {
            return 0;
        }
        try (var s = Files.list(dir)) {
            return s.count();
        }
    }

    @Test
    void createChecksPublisherAndNovelOwnership() {
        MailDto common = mailService.create(MEMBER, req(MY_PUB, null));
        assertNull(common.getNovelId());
        assertEquals("UNREAD", common.getProcessStatus());
        assertEquals(0, common.getFiles().size());
        mailService.create(MEMBER, req(MY_PUB, NOVEL));

        assertEquals(HttpStatus.NOT_FOUND, status(() -> mailService.create(MEMBER, req(OTHER_PUB, null))));
        assertEquals(HttpStatus.FORBIDDEN, status(() -> mailService.create(MEMBER, req(MY_PUB, OTHER_NOVEL))));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> mailService.create(MEMBER, req(MY_PUB, DELETED_NOVEL))));
        assertEquals(2, mails.size());
    }

    @Test
    void updateKeepsDeletedNovelButCannotMoveToForeignOne() {
        MailDto m = mailService.create(MEMBER, req(MY_PUB, NOVEL));
        mails.get(m.getMailId()).setNovelId(DELETED_NOVEL); // 연결된 작품이 나중에 삭제됨
        MailRequest edit = req(MY_PUB, DELETED_NOVEL);
        edit.setSubject("제목 변경");
        assertEquals("제목 변경", mailService.update(MEMBER, m.getMailId(), edit).getSubject());
        assertEquals(HttpStatus.FORBIDDEN,
                status(() -> mailService.update(MEMBER, m.getMailId(), req(MY_PUB, OTHER_NOVEL))));
        assertEquals(HttpStatus.NOT_FOUND,
                status(() -> mailService.update(MEMBER, m.getMailId(), req(OTHER_PUB, null))));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> mailService.update(OTHER, m.getMailId(), edit)));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> mailService.get(OTHER, m.getMailId())));
    }

    @Test
    void quickStatusChange() {
        MailDto m = mailService.create(MEMBER, req(MY_PUB, null));
        assertEquals("FOLLOW_UP", mailService.updateStatus(MEMBER, m.getMailId(), "follow_up").getProcessStatus());
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> mailService.updateStatus(MEMBER, m.getMailId(), "DONE")));
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> mailService.updateStatus(MEMBER, m.getMailId(), null)));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> mailService.updateStatus(OTHER, m.getMailId(), "CONFIRMED")));
    }

    @Test
    void uploadStoresFilesThenRowsAndDownloadDeleteWork() throws Exception {
        MailDto m = mailService.create(MEMBER, req(MY_PUB, null));
        events.clear();
        MailFileUploadResult r = fileService.upload(MEMBER, m.getMailId(),
                List.of(pdf("../계약서.pdf", 100), pdf("b.pdf", 50)));
        assertEquals("lockMail", events.get(0));
        assertEquals(2, r.uploaded().size());
        assertEquals(2, r.files().size());
        assertEquals("계약서.pdf", r.uploaded().get(0).getOriginalFileName());
        assertEquals("application/pdf", r.uploaded().get(0).getContentType());
        assertEquals(100, r.uploaded().get(0).getFileSize());
        assertEquals(2, storedFileCount());
        assertEquals(2, mailService.get(MEMBER, m.getMailId()).getFileCount());

        Long fileId = r.uploaded().get(0).getMailFileId();
        MailFileService.Download d = fileService.download(MEMBER, fileId);
        assertEquals("계약서.pdf", d.fileName());
        assertEquals(100, d.size());
        assertTrue(d.path().startsWith(root.toAbsolutePath().normalize()));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> fileService.download(OTHER, fileId)));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> fileService.delete(OTHER, fileId)));

        fileService.delete(MEMBER, fileId);
        assertEquals(1, storedFileCount());
        assertEquals(HttpStatus.NOT_FOUND, status(() -> fileService.download(MEMBER, fileId)));

        // 메일 삭제 → 남은 파일도 디스크에서 삭제
        mailService.delete(MEMBER, m.getMailId());
        assertEquals(0, storedFileCount());
        assertTrue(files.isEmpty());
    }

    @Test
    void uploadValidatesAllFilesBeforeWritingAny() throws Exception {
        MailDto m = mailService.create(MEMBER, req(MY_PUB, null));
        MultipartFile exe = new MockMultipartFile("files", "x.exe", "application/octet-stream", new byte[] { 'M', 'Z' });
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> fileService.upload(MEMBER, m.getMailId(), List.of(pdf("a.pdf", 10), exe))));
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> fileService.upload(MEMBER, m.getMailId(), List.of(pdf("big.pdf", 1025)))));
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> fileService.upload(MEMBER, m.getMailId(), List.of())));
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> fileService.upload(MEMBER, m.getMailId(), null)));
        List<MultipartFile> eleven = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            eleven.add(pdf(i + ".pdf", 10));
        }
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> fileService.upload(MEMBER, m.getMailId(), eleven)));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> fileService.upload(OTHER, m.getMailId(), List.of(pdf("a.pdf", 10)))));
        assertEquals(0, storedFileCount());
        assertTrue(files.isEmpty());
    }

    @Test
    void failedInsertRemovesWrittenFiles() throws Exception {
        MailDto m = mailService.create(MEMBER, req(MY_PUB, null));
        failInsertAt = 2;
        assertThrows(RuntimeException.class,
                () -> fileService.upload(MEMBER, m.getMailId(), List.of(pdf("a.pdf", 10), pdf("b.pdf", 10))));
        assertEquals(0, storedFileCount(), "DB 저장에 실패하면 이번에 쓴 파일을 지운다");
    }

    @Test
    void perMailFileLimit() {
        MailDto m = mailService.create(MEMBER, req(MY_PUB, null));
        for (int i = 0; i < MailFilePolicy.MAX_FILES_PER_MAIL; i++) {
            MailFileRow f = new MailFileRow();
            f.setMailFileId(1000L + i);
            f.setMailId(m.getMailId());
            f.setStoredFileKey(MailFileStorage.newKey());
            files.put(f.getMailFileId(), f);
        }
        assertEquals(HttpStatus.BAD_REQUEST,
                status(() -> fileService.upload(MEMBER, m.getMailId(), List.of(pdf("a.pdf", 10)))));
        assertFalse(files.isEmpty());
    }
}
