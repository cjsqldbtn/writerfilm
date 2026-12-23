package com.ha.writerfilm.backup;

import java.util.List;

import com.ha.writerfilm.backup.dto.BackupCharacter;
import com.ha.writerfilm.backup.dto.BackupData;
import com.ha.writerfilm.backup.dto.BackupNovel;
import com.ha.writerfilm.backup.dto.BackupSbChapter;
import com.ha.writerfilm.backup.dto.BackupSbItem;
import com.ha.writerfilm.common.exception.ApiException;

/**
 * 한 번에 복원할 수 있는 항목 수 상한. 개인용 집필 도구의 현실적인 최대치보다 넉넉하게 잡되, 잘못 만든 파일이나
 * 악의적인 파일이 한 트랜잭션에서 지나치게 많은 행을 쓰지 못하게 한다. 넘으면 아무것도 쓰지 않고 400으로 거부한다.
 *
 * <pre>
 * 작품 500 / 회차 50,000 / 스토리보드 챕터 20,000 / 스토리보드 항목 100,000 / 항목-회차 연결 200,000
 * 항목 관계 100,000 / 캐릭터 50,000 / 작품 속성 50,000 (작품당 100은 기존 규칙대로 초과분 건너뜀)
 * 캐릭터 속성 값 500,000 / 세계관 설정 50,000 / 세계관 관계 100,000
 * 프리셋 100 (회원당 30개 규칙은 복원 시 적용) / 캐릭터 속성 양식 500 (양식당 항목 100은 기존 규칙)
 * 출판사 2,000 / 계약 10,000 / 정산 100,000 / 메일 기록 50,000
 * 전체 합계 1,000,000
 * 회차 본문 HTML 2,000,000자 / 스토리보드 항목 내용 1,000,000자 (세계관 본문은 기존 규칙 200,000자)
 * 요청 크기 100MB (BackupFormat.MAX_REQUEST_BYTES)
 * </pre>
 */
public final class BackupLimits {
    public static final int MAX_NOVELS = 500;
    public static final int MAX_CHAPTERS = 50_000;
    public static final int MAX_SB_CHAPTERS = 20_000;
    public static final int MAX_SB_ITEMS = 100_000;
    public static final int MAX_SB_LINKS = 200_000;
    public static final int MAX_SB_RELATIONS = 100_000;
    public static final int MAX_CHARACTERS = 50_000;
    public static final int MAX_CHARACTER_FIELDS = 50_000;
    public static final int MAX_CHARACTER_VALUES = 500_000;
    public static final int MAX_WORLD_SETTINGS = 50_000;
    public static final int MAX_WORLD_RELATIONS = 100_000;
    public static final int MAX_PRESETS = 100;
    public static final int MAX_TEMPLATES = 500;
    public static final int MAX_PUBLISHERS = 2_000;
    public static final int MAX_CONTRACTS = 10_000;
    public static final int MAX_SETTLEMENTS = 100_000;
    public static final int MAX_MAILS = 50_000;
    public static final int MAX_TOTAL = 1_000_000;

    /** 회차 본문(HTML) 최대 글자 수 */
    public static final int CHAPTER_CONTENT_MAX_LENGTH = 2_000_000;
    /** 스토리보드 항목 내용 최대 글자 수 */
    public static final int SB_ITEM_CONTENT_MAX_LENGTH = 1_000_000;

    private BackupLimits() {
    }

    /** 항목 수 검사. 넘으면 400 */
    public static void check(BackupData data) {
        long total = 0;
        total += limit(size(data.getPreviewPresets()), MAX_PRESETS, "미리보기 프리셋");
        total += limit(size(data.getCharacterTemplates()), MAX_TEMPLATES, "캐릭터 속성 양식");
        total += limit(size(data.getNovels()), MAX_NOVELS, "작품");
        total += limit(size(data.getPublishers()), MAX_PUBLISHERS, "출판사");
        total += limit(size(data.getContracts()), MAX_CONTRACTS, "계약");
        total += limit(size(data.getSettlements()), MAX_SETTLEMENTS, "정산");
        total += limit(size(data.getMails()), MAX_MAILS, "메일 기록");

        long chapters = 0, sbChapters = 0, sbItems = 0, sbLinks = 0, sbRelations = 0, characters = 0, fields = 0,
                values = 0, worldSettings = 0, worldRelations = 0;
        for (BackupNovel n : nonNull(data.getNovels())) {
            chapters += size(n.getChapters());
            sbRelations += size(n.getStoryboardRelations());
            fields += size(n.getCharacterFields());
            worldSettings += size(n.getWorldSettings());
            worldRelations += size(n.getWorldRelations());
            for (BackupSbChapter c : nonNull(n.getStoryboardChapters())) {
                sbChapters++;
                for (BackupSbItem i : nonNull(c.getItems())) {
                    sbItems++;
                    sbLinks += size(i.getLinks());
                }
            }
            for (BackupCharacter c : nonNull(n.getCharacters())) {
                characters++;
                values += size(c.getValues());
            }
        }
        total += limit(chapters, MAX_CHAPTERS, "회차");
        total += limit(sbChapters, MAX_SB_CHAPTERS, "스토리보드 챕터");
        total += limit(sbItems, MAX_SB_ITEMS, "스토리보드 항목");
        total += limit(sbLinks, MAX_SB_LINKS, "스토리보드 항목-회차 연결");
        total += limit(sbRelations, MAX_SB_RELATIONS, "스토리보드 항목 관계");
        total += limit(characters, MAX_CHARACTERS, "캐릭터");
        total += limit(fields, MAX_CHARACTER_FIELDS, "캐릭터 속성");
        total += limit(values, MAX_CHARACTER_VALUES, "캐릭터 속성 값");
        total += limit(worldSettings, MAX_WORLD_SETTINGS, "세계관 설정");
        total += limit(worldRelations, MAX_WORLD_RELATIONS, "세계관 관계");
        if (total > MAX_TOTAL) {
            throw ApiException.badRequest("백업 파일의 항목이 너무 많습니다. (전체 " + total + "개, 최대 " + MAX_TOTAL + "개)");
        }
    }

    private static long limit(long count, int max, String label) {
        if (count > max) {
            throw ApiException.badRequest("백업 파일의 " + label + " 수가 너무 많습니다. (" + count + "개, 최대 " + max + "개)");
        }
        return count;
    }

    private static int size(List<?> list) {
        return list == null ? 0 : list.size();
    }

    private static <T> List<T> nonNull(List<T> list) {
        return list == null ? List.of() : list.stream().filter(java.util.Objects::nonNull).toList();
    }
}
