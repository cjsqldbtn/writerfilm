package com.ha.writerfilm.publisher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.security.NovelAccessMapper;
import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.mail.MailFileStorage;
import com.ha.writerfilm.publisher.dto.ContractDto;
import com.ha.writerfilm.publisher.dto.ContractRequest;
import com.ha.writerfilm.publisher.dto.PublisherDto;
import com.ha.writerfilm.publisher.dto.PublisherRequest;

/** DB 없이 메모리 매퍼(동적 프록시)로 출판사·계약 서비스 규칙을 검증한다. */
class PublisherServiceImplTest {
    private static final long MEMBER = 1L;
    private static final long OTHER = 2L;
    private static final long NOVEL = 100L;
    private static final long OTHER_NOVEL = 200L;
    private static final long DELETED_NOVEL = 300L;

    @TempDir
    Path root;

    private final Map<Long, PublisherRow> publishers = new TreeMap<>();
    private final Map<Long, ContractRow> contracts = new TreeMap<>();
    /** publisherId → 메일 첨부 저장 키 */
    private final Map<Long, List<String>> fileKeys = new HashMap<>();
    private final Map<Long, Integer> settlements = new HashMap<>();
    private final List<String> events = new ArrayList<>();
    private long seq = 0;

    private PublisherServiceImpl publisherService;
    private ContractServiceImpl contractService;
    private MailFileStorage storage;

    private boolean owns(long memberId, Object publisherId) {
        PublisherRow p = publishers.get(publisherId);
        return p != null && p.getMemberId() == memberId;
    }

    @BeforeEach
    void setUp() {
        PublisherMapper pm = (PublisherMapper) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { PublisherMapper.class }, (p, m, a) -> switch (m.getName()) {
                    case "findByMember" -> publishers.values().stream().filter(r -> r.getMemberId().equals(a[0]))
                            .toList();
                    case "findOne" -> owns((Long) a[0], a[1]) ? publishers.get(a[1]) : null;
                    case "lockPublisher" -> {
                        events.add("lockPublisher");
                        yield owns((Long) a[0], a[1]) ? (Long) a[1] : null;
                    }
                    case "countByName" -> (int) publishers.values().stream()
                            .filter(r -> r.getMemberId().equals(a[0])
                                    && PublisherRules.nameKey(r.getPublisherName()).equals(a[1])
                                    && (a[2] == null || !r.getPublisherId().equals(a[2])))
                            .count();
                    case "insert" -> {
                        PublisherRow r = (PublisherRow) a[0];
                        r.setPublisherId(++seq);
                        r.setMailCount(0);
                        publishers.put(r.getPublisherId(), r);
                        yield 1;
                    }
                    case "update" -> {
                        PublisherRow r = (PublisherRow) a[0];
                        PublisherRow cur = publishers.get(r.getPublisherId());
                        cur.setPublisherName(r.getPublisherName());
                        cur.setEmail(r.getEmail());
                        yield 1;
                    }
                    case "delete" -> {
                        events.add("delete");
                        yield owns((Long) a[0], a[1]) && publishers.remove(a[1]) != null ? 1 : 0;
                    }
                    case "countContracts" -> (int) contracts.values().stream()
                            .filter(c -> c.getPublisherId().equals(a[0])).count();
                    case "countMails" -> 0;
                    case "findFileKeys" -> fileKeys.getOrDefault((Long) a[0], List.of());
                    default -> throw new UnsupportedOperationException(m.getName());
                });
        ContractMapper cm = (ContractMapper) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { ContractMapper.class }, (p, m, a) -> switch (m.getName()) {
                    case "findContracts" -> contracts.values().stream()
                            .filter(c -> owns((Long) a[0], c.getPublisherId())
                                    && (a[1] == null || c.getPublisherId().equals(a[1]))
                                    && (a[2] == null || c.getNovelId().equals(a[2])))
                            .toList();
                    case "findOne" -> {
                        ContractRow c = contracts.get(a[1]);
                        yield c != null && owns((Long) a[0], c.getPublisherId()) ? c : null;
                    }
                    case "lockContract" -> {
                        ContractRow c = contracts.get(a[1]);
                        yield c != null && owns((Long) a[0], c.getPublisherId()) ? (Long) a[1] : null;
                    }
                    case "insert" -> {
                        ContractRow c = (ContractRow) a[0];
                        c.setContractId(++seq);
                        contracts.put(c.getContractId(), c);
                        events.add("insertContract");
                        yield 1;
                    }
                    case "update" -> {
                        ContractRow c = (ContractRow) a[0];
                        contracts.put(c.getContractId(), c);
                        yield 1;
                    }
                    case "delete" -> contracts.remove(a[0]) == null ? 0 : 1;
                    case "countSettlements" -> settlements.getOrDefault((Long) a[0], 0);
                    default -> throw new UnsupportedOperationException(m.getName());
                });
        NovelAccessMapper nam = (NovelAccessMapper) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { NovelAccessMapper.class }, (p, m, a) -> switch (m.getName()) {
                    case "existsNovel" -> a[0].equals(NOVEL) || a[0].equals(OTHER_NOVEL) ? 1 : 0;
                    case "isNovelOwner" -> a[0].equals(MEMBER) && a[1].equals(NOVEL) ? 1 : 0;
                    default -> throw new UnsupportedOperationException(m.getName());
                });
        storage = new MailFileStorage(root.toString());
        publisherService = new PublisherServiceImpl(pm, cm, storage);
        contractService = new ContractServiceImpl(cm, pm, new NovelAccessValidator(nam));
    }

    private static PublisherRequest pub(String name) {
        PublisherRequest r = new PublisherRequest();
        r.setPublisherName(name);
        r.setEmail("editor@example.com");
        return r;
    }

    private static ContractRequest contract(long publisherId, long novelId, String status) {
        ContractRequest r = new ContractRequest();
        r.setPublisherId(publisherId);
        r.setNovelId(novelId);
        r.setRoyaltyRate(new BigDecimal("60"));
        r.setContractDate(LocalDate.of(2026, 12, 1));
        r.setContractStatus(status);
        return r;
    }

    private static HttpStatus status(Runnable r) {
        return assertThrows(ApiException.class, r::run).getStatus();
    }

    @Test
    void duplicateNamePerMemberIsConflict() {
        PublisherDto a = publisherService.create(MEMBER, pub("Ridi"));
        assertEquals(HttpStatus.CONFLICT, status(() -> publisherService.create(MEMBER, pub("  ridi "))));
        publisherService.create(OTHER, pub("Ridi")); // 다른 회원은 같은 이름 가능
        publisherService.update(MEMBER, a.getPublisherId(), pub("RIDI")); // 자기 이름은 바꿔도 됨
        publisherService.create(MEMBER, pub("Munpia"));
        assertEquals(HttpStatus.CONFLICT,
                status(() -> publisherService.update(MEMBER, a.getPublisherId(), pub("munpia"))));
    }

    @Test
    void otherMembersPublisherIsNotFound() {
        PublisherDto a = publisherService.create(MEMBER, pub("A"));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> publisherService.update(OTHER, a.getPublisherId(), pub("B"))));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> publisherService.delete(OTHER, a.getPublisherId())));
        assertEquals(HttpStatus.NOT_FOUND,
                status(() -> contractService.create(OTHER, contract(a.getPublisherId(), NOVEL, "ACTIVE"))));
        assertTrue(publisherService.getPublishers(OTHER, null, ContractFilter.ALL).isEmpty());
    }

    @Test
    void deleteWithContractsIsConflictAndKeepsPublisher() {
        PublisherDto a = publisherService.create(MEMBER, pub("A"));
        contractService.create(MEMBER, contract(a.getPublisherId(), NOVEL, "ENDED"));
        assertEquals(HttpStatus.CONFLICT, status(() -> publisherService.delete(MEMBER, a.getPublisherId())));
        assertTrue(publishers.containsKey(a.getPublisherId()));
    }

    @Test
    void deleteRemovesStoredMailFiles() throws Exception {
        PublisherDto a = publisherService.create(MEMBER, pub("A"));
        String key = MailFileStorage.newKey();
        storage.write(MEMBER, key, new java.io.ByteArrayInputStream("hello".getBytes()));
        Path file = storage.resolve(MEMBER, key);
        assertTrue(Files.exists(file));
        fileKeys.put(a.getPublisherId(), List.of(key));

        events.clear();
        publisherService.delete(MEMBER, a.getPublisherId());
        assertFalse(publishers.containsKey(a.getPublisherId()));
        assertFalse(Files.exists(file), "트랜잭션이 없으면 바로 지운다 (있으면 커밋 후)");
        assertEquals("lockPublisher", events.get(0));
    }

    @Test
    void listUsesNovelBasisAndFilter() {
        PublisherDto a = publisherService.create(MEMBER, pub("A"));
        PublisherDto b = publisherService.create(MEMBER, pub("B"));
        publisherService.create(MEMBER, pub("C"));
        contractService.create(MEMBER, contract(a.getPublisherId(), NOVEL, "ACTIVE"));
        contracts.put(++seq, deletedNovelContract(b.getPublisherId(), seq));

        List<PublisherDto> active = publisherService.getPublishers(MEMBER, null, ContractFilter.ACTIVE);
        assertEquals(1, active.size());
        assertTrue(active.get(0).isContracted());
        assertEquals(1, publisherService.getPublishers(MEMBER, null, ContractFilter.ENDED).size());
        assertEquals(1, publisherService.getPublishers(MEMBER, null, ContractFilter.NONE).size());
        // 작품 NOVEL 기준이면 B의 계약(다른 작품)은 보지 않는다 → B도 미계약
        assertEquals(2, publisherService.getPublishers(MEMBER, NOVEL, ContractFilter.NONE).size());
    }

    private static ContractRow deletedNovelContract(long publisherId, long id) {
        ContractRow c = new ContractRow();
        c.setContractId(id);
        c.setPublisherId(publisherId);
        c.setNovelId(DELETED_NOVEL);
        c.setRoyaltyRate(new BigDecimal("50.00"));
        c.setContractDate(LocalDate.of(2025, 1, 1));
        c.setContractStatus("ENDED");
        c.setNovelDeleted(1);
        return c;
    }

    @Test
    void contractNovelOwnershipRules() {
        PublisherDto a = publisherService.create(MEMBER, pub("A"));
        long pid = a.getPublisherId();
        assertEquals(HttpStatus.FORBIDDEN, status(() -> contractService.create(MEMBER, contract(pid, OTHER_NOVEL, "ACTIVE"))));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> contractService.create(MEMBER, contract(pid, DELETED_NOVEL, "ACTIVE"))));

        // 삭제된 작품의 기존 계약: 작품을 그대로 두면 상태를 고칠 수 있고, 다른 삭제 작품으로 옮길 수는 없다
        long cid = ++seq;
        contracts.put(cid, deletedNovelContract(pid, cid));
        ContractDto updated = contractService.update(MEMBER, cid, contract(pid, DELETED_NOVEL, "CANCELLED"));
        assertEquals("CANCELLED", updated.getContractStatus());
        assertEquals(HttpStatus.FORBIDDEN, status(() -> contractService.update(MEMBER, cid, contract(pid, OTHER_NOVEL, "ACTIVE"))));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> contractService.update(OTHER, cid, contract(pid, NOVEL, "ACTIVE"))));
    }

    @Test
    void contractWithSettlementsCannotBeDeleted() {
        PublisherDto a = publisherService.create(MEMBER, pub("A"));
        ContractDto c = contractService.create(MEMBER, contract(a.getPublisherId(), NOVEL, "ACTIVE"));
        assertEquals(new BigDecimal("60.00"), c.getRoyaltyRate());
        settlements.put(c.getContractId(), 2);
        ApiException e = assertThrows(ApiException.class, () -> contractService.delete(MEMBER, c.getContractId()));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertTrue(e.getMessage().contains("2건"));
        settlements.clear();
        contractService.delete(MEMBER, c.getContractId());
        assertTrue(contracts.isEmpty());
        assertEquals(HttpStatus.NOT_FOUND, status(() -> contractService.delete(MEMBER, c.getContractId())));
    }

    @Test
    void contractCreateLocksPublisherBeforeInsert() {
        PublisherDto a = publisherService.create(MEMBER, pub("A"));
        events.clear();
        contractService.create(MEMBER, contract(a.getPublisherId(), NOVEL, "NEGOTIATING"));
        assertTrue(events.indexOf("lockPublisher") >= 0
                && events.indexOf("lockPublisher") < events.indexOf("insertContract"));
    }
}
