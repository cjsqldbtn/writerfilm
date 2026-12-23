package com.ha.writerfilm.backup;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.backup.dto.BackupChapter;
import com.ha.writerfilm.backup.dto.BackupCharacter;
import com.ha.writerfilm.backup.dto.BackupCharacterField;
import com.ha.writerfilm.backup.dto.BackupContract;
import com.ha.writerfilm.backup.dto.BackupMail;
import com.ha.writerfilm.backup.dto.BackupNovel;
import com.ha.writerfilm.backup.dto.BackupPublisher;
import com.ha.writerfilm.backup.dto.BackupSbChapter;
import com.ha.writerfilm.backup.dto.BackupSbItem;
import com.ha.writerfilm.backup.dto.BackupSettlement;
import com.ha.writerfilm.backup.dto.BackupTemplateField;
import com.ha.writerfilm.backup.dto.BackupWorldSetting;
import com.ha.writerfilm.preset.PresetRow;

/**
 * 복원(추가 복원)용 조회·저장. 새 ID는 {@link #nextId}로 먼저 받은 뒤 넘긴다.
 * 정규화는 {@link BackupPlanner}가 끝낸 값만 넘어온다.
 */
@Mapper
public interface BackupRestoreMapper {
    /** 회원 단위 쓰기 직렬화 (SELECT ... FOR UPDATE, 회원이 없으면 null) */
    Long lockMember(@Param("memberId") Long memberId);

    /** 시퀀스 다음 값. sequence는 {@link BackupSequence} 이름만 넘긴다 */
    Long nextId(@Param("sequence") String sequence);

    /** 삭제되지 않은 작품 중 가장 작은 표시 순서 (작품이 없으면 1) */
    int findTopNovelOrder(@Param("memberId") Long memberId);

    /** 기존 프리셋 플랫폼명 키 UPPER(TRIM()) */
    List<String> findPresetNameKeys(@Param("memberId") Long memberId);

    /** 기존 캐릭터 속성 양식명 키 UPPER(TRIM()) (UX_CSTMPL_NAME 기준) */
    List<String> findTemplateNameKeys(@Param("memberId") Long memberId);

    List<PublisherKeyRow> findPublisherKeys(@Param("memberId") Long memberId);

    int insertPreset(@Param("memberId") Long memberId, @Param("p") PresetRow preset);

    int insertTemplate(@Param("id") Long id, @Param("memberId") Long memberId, @Param("name") String name,
            @Param("description") String description);

    int insertTemplateField(@Param("templateId") Long templateId, @Param("f") BackupTemplateField field,
            @Param("required") int required);

    int insertNovel(@Param("id") Long id, @Param("memberId") Long memberId, @Param("n") BackupNovel novel,
            @Param("displayOrder") int displayOrder);

    int insertChapter(@Param("id") Long id, @Param("novelId") Long novelId, @Param("c") BackupChapter chapter,
            @Param("wordCount") int wordCount);

    int insertSbChapter(@Param("id") Long id, @Param("novelId") Long novelId, @Param("c") BackupSbChapter chapter);

    int insertSbItem(@Param("id") Long id, @Param("sbChapterId") Long sbChapterId, @Param("i") BackupSbItem item,
            @Param("needsCheck") int needsCheck);

    int insertSbLink(@Param("itemId") Long itemId, @Param("chapterId") Long chapterId,
            @Param("linkRole") String linkRole);

    int insertSbRelation(@Param("sourceId") Long sourceId, @Param("targetId") Long targetId,
            @Param("relationType") String relationType);

    int insertCharacterField(@Param("id") Long id, @Param("novelId") Long novelId,
            @Param("f") BackupCharacterField field, @Param("required") int required,
            @Param("sourceTemplateId") Long sourceTemplateId);

    int insertCharacter(@Param("id") Long id, @Param("novelId") Long novelId, @Param("c") BackupCharacter character);

    int insertCharacterValue(@Param("characterId") Long characterId, @Param("fieldId") Long fieldId,
            @Param("value") String value);

    int insertWorldSetting(@Param("id") Long id, @Param("novelId") Long novelId, @Param("s") BackupWorldSetting setting);

    int insertWorldRelation(@Param("sourceId") Long sourceId, @Param("targetId") Long targetId,
            @Param("relationType") String relationType);

    int insertPublisher(@Param("id") Long id, @Param("memberId") Long memberId, @Param("p") BackupPublisher publisher);

    int insertContract(@Param("id") Long id, @Param("novelId") Long novelId, @Param("publisherId") Long publisherId,
            @Param("c") BackupContract contract);

    int insertSettlement(@Param("contractId") Long contractId, @Param("s") BackupSettlement settlement);

    int insertMail(@Param("publisherId") Long publisherId, @Param("novelId") Long novelId, @Param("m") BackupMail mail);
}
