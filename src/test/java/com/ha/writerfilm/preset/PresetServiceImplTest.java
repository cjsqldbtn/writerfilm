package com.ha.writerfilm.preset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.preset.dto.PresetDto;
import com.ha.writerfilm.preset.dto.PresetRequest;

/** DB 없이 메모리 매퍼(동적 프록시)로 기본 프리셋 생성·기본 지정·삭제 규칙을 검증한다. */
class PresetServiceImplTest {
    private static final long MEMBER = 1L;
    private static final long OTHER = 2L;

    private final Map<Long, PresetRow> table = new TreeMap<>();
    private final List<String> events = new ArrayList<>();
    private long seq = 0;
    private PresetServiceImpl service;

    @BeforeEach
    void setUp() {
        PresetMapper mapper = (PresetMapper) Proxy.newProxyInstance(PresetMapper.class.getClassLoader(),
                new Class<?>[] { PresetMapper.class }, (p, m, args) -> switch (m.getName()) {
                    case "lockMember" -> {
                        events.add("lock");
                        long id = (Long) args[0];
                        yield id == MEMBER || id == OTHER ? id : null;
                    }
                    case "findByMember" -> table.values().stream()
                            .filter(r -> r.getMemberId().equals(args[0])).toList();
                    case "findOne" -> {
                        PresetRow r = table.get(args[1]);
                        yield r != null && r.getMemberId().equals(args[0]) ? r : null;
                    }
                    case "countByMember" -> (int) table.values().stream()
                            .filter(r -> r.getMemberId().equals(args[0])).count();
                    case "countByName" -> (int) table.values().stream()
                            .filter(r -> r.getMemberId().equals(args[0])
                                    && PresetRules.nameKey(r.getPlatformName()).equals(args[1])
                                    && (args[2] == null || !r.getPresetId().equals(args[2])))
                            .count();
                    case "insert" -> {
                        PresetRow r = (PresetRow) args[0];
                        r.setPresetId(++seq);
                        table.put(r.getPresetId(), r);
                        events.add("insert");
                        yield 1;
                    }
                    case "update" -> {
                        PresetRow r = (PresetRow) args[0];
                        PresetRow cur = table.get(r.getPresetId());
                        if (cur == null || !cur.getMemberId().equals(r.getMemberId())) {
                            yield 0;
                        }
                        r.setIsDefault(cur.getIsDefault());
                        table.put(r.getPresetId(), r);
                        yield 1;
                    }
                    case "delete" -> table.remove(args[1]) == null ? 0 : 1;
                    case "updateDefault" -> {
                        table.values().stream().filter(r -> r.getMemberId().equals(args[0]))
                                .forEach(r -> r.setIsDefault(r.getPresetId().equals(args[1]) ? "Y" : "N"));
                        yield 1;
                    }
                    case "findFirstId" -> table.values().stream().filter(r -> r.getMemberId().equals(args[0]))
                            .map(PresetRow::getPresetId).findFirst().orElse(null);
                    default -> throw new UnsupportedOperationException(m.getName());
                });
        service = new PresetServiceImpl(mapper);
    }

    private static PresetRequest request(String name) {
        PresetRequest r = new PresetRequest();
        r.setPlatformName(name);
        r.setViewportWidthPx(360);
        r.setFontFamily("Pretendard");
        r.setFontSizePx(new BigDecimal("16"));
        r.setLineHeight(new BigDecimal("1.8"));
        r.setParagraphGapPx(16);
        r.setIndentPx(16);
        r.setPaddingXPx(20);
        r.setThemeMode("LIGHT");
        return r;
    }

    private static long defaults(List<PresetDto> list) {
        return list.stream().filter(PresetDto::isDefaultPreset).count();
    }

    @Test
    void firstListSeedsDefaultsOnceWithSingleDefault() {
        List<PresetDto> first = service.getPresets(MEMBER);
        assertEquals(PresetDefaults.rows().size(), first.size());
        assertEquals(1, defaults(first));
        assertTrue(first.get(0).isDefaultPreset());

        int inserts = (int) events.stream().filter("insert"::equals).count();
        List<PresetDto> second = service.getPresets(MEMBER);
        assertEquals(first.size(), second.size());
        assertEquals(inserts, events.stream().filter("insert"::equals).count(), "두 번째 조회는 새로 만들지 않는다");
    }

    @Test
    void setDefaultKeepsExactlyOne() {
        List<PresetDto> list = service.getPresets(MEMBER);
        Long third = list.get(2).getPresetId();
        List<PresetDto> after = service.setDefault(MEMBER, third);
        assertEquals(1, defaults(after));
        assertTrue(after.stream().filter(PresetDto::isDefaultPreset).allMatch(d -> d.getPresetId().equals(third)));
    }

    @Test
    void duplicateNameIgnoringCaseAndSpacesIsConflict() {
        service.create(MEMBER, request("Ridi Custom"));
        ApiException e = assertThrows(ApiException.class, () -> service.create(MEMBER, request("  ridi custom ")));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        // 다른 회원은 같은 이름 사용 가능
        service.create(OTHER, request("Ridi Custom"));
    }

    @Test
    void renameToOwnNameIsAllowedButNotToAnother() {
        PresetDto a = service.create(MEMBER, request("A"));
        service.create(MEMBER, request("B"));
        service.update(MEMBER, a.getPresetId(), request("a"));
        ApiException e = assertThrows(ApiException.class, () -> service.update(MEMBER, a.getPresetId(), request("b")));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
    }

    @Test
    void firstCreatedPresetBecomesDefault() {
        PresetDto a = service.create(MEMBER, request("A"));
        PresetDto b = service.create(MEMBER, request("B"));
        assertTrue(a.isDefaultPreset());
        assertFalse(b.isDefaultPreset());
    }

    @Test
    void deletingDefaultPromotesFirstAndLastCannotBeDeleted() {
        PresetDto a = service.create(MEMBER, request("A"));
        PresetDto b = service.create(MEMBER, request("B"));
        service.delete(MEMBER, a.getPresetId());
        List<PresetDto> left = service.getPresets(MEMBER);
        assertEquals(1, left.size());
        assertTrue(left.get(0).isDefaultPreset());
        assertEquals(b.getPresetId(), left.get(0).getPresetId());

        ApiException e = assertThrows(ApiException.class, () -> service.delete(MEMBER, b.getPresetId()));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @Test
    void otherMembersPresetIsNotFound() {
        PresetDto mine = service.create(MEMBER, request("A"));
        service.create(OTHER, request("X"));
        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ApiException.class, () -> service.update(OTHER, mine.getPresetId(), request("Y")))
                        .getStatus());
        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ApiException.class, () -> service.setDefault(OTHER, mine.getPresetId())).getStatus());
        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ApiException.class, () -> service.delete(OTHER, mine.getPresetId())).getStatus());
    }

    @Test
    void writesLockMemberRow() {
        service.create(MEMBER, request("A"));
        assertTrue(events.indexOf("lock") >= 0 && events.indexOf("lock") < events.indexOf("insert"));
    }
}
