package com.ha.writerfilm.backup;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.backup.dto.BackupChapter;
import com.ha.writerfilm.backup.dto.BackupCharacter;
import com.ha.writerfilm.backup.dto.BackupCharacterField;
import com.ha.writerfilm.backup.dto.BackupCharacterValue;
import com.ha.writerfilm.backup.dto.BackupContract;
import com.ha.writerfilm.backup.dto.BackupMail;
import com.ha.writerfilm.backup.dto.BackupMailFile;
import com.ha.writerfilm.backup.dto.BackupNovel;
import com.ha.writerfilm.backup.dto.BackupPreset;
import com.ha.writerfilm.backup.dto.BackupPublisher;
import com.ha.writerfilm.backup.dto.BackupSbChapter;
import com.ha.writerfilm.backup.dto.BackupSbItem;
import com.ha.writerfilm.backup.dto.BackupSbLink;
import com.ha.writerfilm.backup.dto.BackupSbRelation;
import com.ha.writerfilm.backup.dto.BackupSettlement;
import com.ha.writerfilm.backup.dto.BackupTemplate;
import com.ha.writerfilm.backup.dto.BackupTemplateField;
import com.ha.writerfilm.backup.dto.BackupWorldRelation;
import com.ha.writerfilm.backup.dto.BackupWorldSetting;
import com.ha.writerfilm.backup.dto.BackupWritingSettings;

/**
 * 전체 백업용 조회 (읽기 전용). 모든 조회는 회원 범위로 제한하고, 작품 하위 데이터는 삭제되지 않은 작품(IS_DELETED = 0)만 읽는다.
 * 하위 행은 부모 ID(@JsonIgnore 필드)를 함께 읽어 {@link BackupAssembler}가 묶는다.
 */
@Mapper
public interface BackupExportMapper {
    BackupWritingSettings findWritingSettings(@Param("memberId") Long memberId);

    List<BackupPreset> findPresets(@Param("memberId") Long memberId);

    List<BackupTemplate> findTemplates(@Param("memberId") Long memberId);

    List<BackupTemplateField> findTemplateFields(@Param("memberId") Long memberId);

    List<BackupNovel> findNovels(@Param("memberId") Long memberId);

    List<BackupChapter> findChapters(@Param("memberId") Long memberId);

    List<BackupSbChapter> findSbChapters(@Param("memberId") Long memberId);

    List<BackupSbItem> findSbItems(@Param("memberId") Long memberId);

    List<BackupSbLink> findSbLinks(@Param("memberId") Long memberId);

    List<BackupSbRelation> findSbRelations(@Param("memberId") Long memberId);

    List<BackupCharacterField> findCharacterFields(@Param("memberId") Long memberId);

    List<BackupCharacter> findCharacters(@Param("memberId") Long memberId);

    List<BackupCharacterValue> findCharacterValues(@Param("memberId") Long memberId);

    List<BackupWorldSetting> findWorldSettings(@Param("memberId") Long memberId);

    List<BackupWorldRelation> findWorldRelations(@Param("memberId") Long memberId);

    List<BackupPublisher> findPublishers(@Param("memberId") Long memberId);

    List<BackupContract> findContracts(@Param("memberId") Long memberId);

    List<BackupSettlement> findSettlements(@Param("memberId") Long memberId);

    List<BackupMail> findMails(@Param("memberId") Long memberId);

    List<BackupMailFile> findMailFiles(@Param("memberId") Long memberId);
}
