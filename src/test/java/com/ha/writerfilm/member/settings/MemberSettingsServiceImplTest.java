package com.ha.writerfilm.member.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.chapter.ChapterMapper;
import com.ha.writerfilm.chapter.dto.ChapterDetailDto;
import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.schedule.ScheduleService;
import com.ha.writerfilm.version.VersionMapper;
import com.ha.writerfilm.version.dto.VersionDetailDto;

/** DB 없이 메모리 매퍼(동적 프록시)로 설정 변경 규칙을 검증한다. */
class MemberSettingsServiceImplTest {
    private static final long MEMBER = 1L;

    /** 호출 순서 기록 */
    private final List<String> events = new ArrayList<>();
    private MemberSettingsRow stored;
    /** chapterId -> [content, wordCount] */
    private final Map<Long, Object[]> chapters = new LinkedHashMap<>();
    /** versionId -> [chapterId, content, wordCount] */
    private final Map<Long, Object[]> versions = new LinkedHashMap<>();
    private MemberSettingsServiceImpl service;

    @BeforeEach
    void setUp() {
        stored = row(100, 1, 1, 0);
        chapters.put(10L, new Object[] { "<p>a b c</p>", 5 });
        chapters.put(11L, new Object[] { "<p>abc</p>", 3 });
        versions.put(100L, new Object[] { 10L, "<p>a b</p>", 3 });
        versions.put(101L, new Object[] { 11L, "<p>ab</p>", 2 });

        MemberSettingsMapper settingsMapper = proxy(MemberSettingsMapper.class, (name, args) -> switch (name) {
            case "findByMemberId", "findByMemberIdForUpdate" -> ((Long) args[0]) == MEMBER ? copy(stored) : null;
            case "update" -> {
                events.add("update");
                stored = row((int) args[1], (int) args[2], (int) args[3], (int) args[4]);
                yield 1;
            }
            default -> throw new UnsupportedOperationException(name);
        });
        ChapterMapper chapterMapper = proxy(ChapterMapper.class, (name, args) -> switch (name) {
            case "findAllIdsByMember" -> new ArrayList<>(chapters.keySet());
            case "findContentForRecount" -> {
                Object[] c = chapters.get(args[0]);
                ChapterDetailDto dto = new ChapterDetailDto();
                dto.setChapterId((Long) args[0]);
                dto.setContent((String) c[0]);
                dto.setWordCount((Integer) c[1]);
                yield dto;
            }
            case "updateWordCountOnly" -> {
                events.add("recount:" + args[0]);
                chapters.get(args[0])[1] = args[1];
                yield 1;
            }
            default -> throw new UnsupportedOperationException(name);
        });
        VersionMapper versionMapper = proxy(VersionMapper.class, (name, args) -> switch (name) {
            case "findIdsForRecount" -> versions.entrySet().stream()
                    .filter(e -> e.getValue()[0].equals(args[0])).map(Map.Entry::getKey).toList();
            case "findContentForRecount" -> {
                Object[] v = versions.get(args[0]);
                VersionDetailDto dto = new VersionDetailDto();
                dto.setVersionId((Long) args[0]);
                dto.setContent((String) v[1]);
                dto.setWordCount((Integer) v[2]);
                yield dto;
            }
            case "updateWordCountOnly" -> {
                events.add("version:" + args[0]);
                versions.get(args[0])[2] = args[1];
                yield 1;
            }
            default -> throw new UnsupportedOperationException(name);
        });
        ScheduleService schedule = proxy(ScheduleService.class, (name, args) -> {
            if (name.equals("freezePastSnapshots")) {
                events.add("freeze");
                return null;
            }
            throw new UnsupportedOperationException(name);
        });
        StaticListableBeanFactory factory = new StaticListableBeanFactory();
        factory.addBean("scheduleService", schedule);
        service = new MemberSettingsServiceImpl(settingsMapper, chapterMapper, versionMapper,
                factory.getBeanProvider(ScheduleService.class));
    }

    @Test
    void getConvertsFlags() {
        assertEquals(MemberSettings.DEFAULT, service.get(MEMBER));
        ApiException e = assertThrows(ApiException.class, () -> service.get(99L));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    }

    @Test
    void plainUpdateDoesNotFreezeOrRecount() {
        // 마감일 포함 여부만 바꾸면 스냅샷 고정·재계산 없음
        MemberSettings result = service.update(MEMBER, new MemberSettings(100, true, false, false));
        assertEquals(new MemberSettings(100, true, false, false), result);
        assertEquals(List.of("update"), events);
    }

    @Test
    void minDailyCountChangeFreezesSnapshotsBeforeSaving() {
        // v4.3: 하루 최소 집필량을 바꾸면 지난 날짜 기준을 먼저 고정한다
        service.update(MEMBER, new MemberSettings(300, true, true, false));
        assertEquals(List.of("freeze", "update"), events);
    }

    @Test
    void weekendChangeFreezesSnapshotsBeforeSaving() {
        service.update(MEMBER, new MemberSettings(100, true, true, true));
        assertEquals(List.of("freeze", "update"), events);
    }

    @Test
    void countSpacesChangeRecountsOnlyChangedChapters() {
        service.update(MEMBER, new MemberSettings(100, false, true, false));
        assertEquals(List.of("update", "recount:10", "version:100"), events);
        assertEquals(3, chapters.get(10L)[1]);
        assertEquals(2, versions.get(100L)[2]);
        assertEquals(2, versions.get(101L)[2]);
        assertEquals(3, chapters.get(11L)[1]);
        assertTrue(!service.get(MEMBER).countSpaces());
    }

    @Test
    void invalidMinDailyCountRejected() {
        assertThrows(ApiException.class, () -> service.update(MEMBER, new MemberSettings(-1, true, true, false)));
        assertThrows(ApiException.class,
                () -> service.update(MEMBER, new MemberSettings(100_001, true, true, false)));
        assertTrue(events.isEmpty());
    }

    @Test
    void unknownMemberIs404() {
        ApiException e = assertThrows(ApiException.class,
                () -> service.update(99L, new MemberSettings(100, true, true, false)));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    }

    @Test
    void rowNullFlagsFallBackToDefault() {
        assertEquals(MemberSettings.DEFAULT, new MemberSettingsRow().toSettings());
    }

    // ===== helpers =====

    @FunctionalInterface
    interface Handler {
        Object handle(String name, Object[] args);
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, Handler handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] { type }, (p, m, args) -> {
            if (m.getDeclaringClass() == Object.class) {
                return switch (m.getName()) {
                    case "toString" -> type.getSimpleName() + "Fake";
                    case "hashCode" -> System.identityHashCode(p);
                    case "equals" -> p == args[0];
                    default -> null;
                };
            }
            return handler.handle(m.getName(), args);
        });
    }

    private static MemberSettingsRow row(int min, int spaces, int deadline, int weekends) {
        MemberSettingsRow r = new MemberSettingsRow();
        r.setMinDailyCount(min);
        r.setCountSpaces(spaces);
        r.setIncludeDeadlineDay(deadline);
        r.setExcludeWeekends(weekends);
        return r;
    }

    private static MemberSettingsRow copy(MemberSettingsRow r) {
        return row(r.getMinDailyCount(), r.getCountSpaces(), r.getIncludeDeadlineDay(), r.getExcludeWeekends());
    }
}
