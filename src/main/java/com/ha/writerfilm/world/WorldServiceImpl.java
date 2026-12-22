package com.ha.writerfilm.world;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.world.dto.WorldCategoryDto;
import com.ha.writerfilm.world.dto.WorldRelationDto;
import com.ha.writerfilm.world.dto.WorldRelationRequest;
import com.ha.writerfilm.world.dto.WorldSettingDetailDto;
import com.ha.writerfilm.world.dto.WorldSettingRequest;
import com.ha.writerfilm.world.dto.WorldSettingSummaryDto;

@Service
public class WorldServiceImpl implements WorldService {
    private final WorldMapper mapper;
    private final NovelAccessValidator accessValidator;

    public WorldServiceImpl(WorldMapper mapper, NovelAccessValidator accessValidator) {
        this.mapper = mapper;
        this.accessValidator = accessValidator;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorldSettingSummaryDto> getSettings(Long memberId, Long novelId, String category, String keyword) {
        accessValidator.checkOwner(memberId, novelId);
        String kw = WorldRules.keyword(keyword);
        return mapper.findSettings(novelId, WorldRules.categoryFilter(category), kw,
                kw == null ? null : WorldRules.escapeLike(kw));
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorldCategoryDto> getCategories(Long memberId, Long novelId) {
        accessValidator.checkOwner(memberId, novelId);
        return mapper.findCategories(novelId);
    }

    @Override
    @Transactional(readOnly = true)
    public WorldSettingDetailDto getSetting(Long memberId, Long settingId) {
        return toDetail(loadOwned(memberId, settingId));
    }

    @Override
    @Transactional
    public WorldSettingDetailDto createSetting(Long memberId, Long novelId, WorldSettingRequest request) {
        accessValidator.checkOwner(memberId, novelId);
        WorldSettingRow row = validRow(request);
        row.setNovelId(novelId);
        mapper.insertSetting(row);
        return toDetail(mapper.findSetting(row.getSettingId()));
    }

    @Override
    @Transactional
    public WorldSettingDetailDto updateSetting(Long memberId, Long settingId, WorldSettingRequest request) {
        WorldSettingRow current = loadOwned(memberId, settingId);
        WorldSettingRow row = validRow(request);
        row.setSettingId(settingId);
        row.setNovelId(current.getNovelId());
        if (mapper.updateSetting(row) == 0) {
            throw ApiException.notFound("세계관 설정을 찾을 수 없습니다.");
        }
        return toDetail(mapper.findSetting(settingId));
    }

    @Override
    @Transactional
    public void deleteSetting(Long memberId, Long settingId) {
        loadOwned(memberId, settingId);
        mapper.deleteSetting(settingId);
    }

    /** 관계 추가: 같은 작품의 다른 설정만, 같은 출발·대상·유형의 관계는 중복 등록 불가(409) */
    @Override
    @Transactional
    public WorldRelationDto createRelation(Long memberId, Long sourceSettingId, WorldRelationRequest request) {
        WorldSettingRow source = loadOwned(memberId, sourceSettingId);
        String relationType = WorldRules.required(request.getRelationType(), WorldRules.RELATION_TYPE_MAX_BYTES,
                "관계 유형");
        Long targetId = request.getTargetSettingId();
        Long targetNovelId = null;
        if (targetId != null && !targetId.equals(sourceSettingId)) {
            WorldSettingRow target = mapper.findSetting(targetId);
            targetNovelId = target == null ? null : target.getNovelId();
        }
        WorldRules.checkRelationTarget(sourceSettingId, source.getNovelId(), targetId, targetNovelId);

        // 같은 출발 설정의 관계 추가를 직렬화해 중복 등록을 막는다 (유니크 제약 없음)
        if (mapper.lockSetting(sourceSettingId) == null) {
            throw ApiException.notFound("세계관 설정을 찾을 수 없습니다.");
        }
        if (mapper.countRelation(sourceSettingId, targetId, WorldRules.relationTypeKey(relationType)) > 0) {
            throw ApiException.conflict("이미 같은 관계가 등록되어 있습니다.");
        }
        WorldRelationRow row = new WorldRelationRow();
        row.setSourceSettingId(sourceSettingId);
        row.setTargetSettingId(targetId);
        row.setRelationType(relationType);
        mapper.insertRelation(row);
        return mapper.findRelationDto(row.getRelationId());
    }

    @Override
    @Transactional
    public void deleteRelation(Long memberId, Long relationId) {
        WorldRelationRow relation = mapper.findRelation(relationId);
        if (relation == null) {
            throw ApiException.notFound("세계관 관계를 찾을 수 없습니다.");
        }
        accessValidator.checkOwner(memberId, relation.getNovelId());
        mapper.deleteRelation(relationId);
    }

    private WorldSettingRow loadOwned(Long memberId, Long settingId) {
        WorldSettingRow row = mapper.findSetting(settingId);
        if (row == null) {
            throw ApiException.notFound("세계관 설정을 찾을 수 없습니다.");
        }
        accessValidator.checkOwner(memberId, row.getNovelId());
        return row;
    }

    private static WorldSettingRow validRow(WorldSettingRequest request) {
        WorldSettingRow row = new WorldSettingRow();
        row.setCategory(WorldRules.required(request.getCategory(), WorldRules.CATEGORY_MAX_BYTES, "카테고리"));
        row.setTitle(WorldRules.required(request.getTitle(), WorldRules.TITLE_MAX_BYTES, "설정 제목"));
        row.setContent(WorldRules.content(request.getContent()));
        return row;
    }

    private WorldSettingDetailDto toDetail(WorldSettingRow row) {
        if (row == null) {
            throw ApiException.notFound("세계관 설정을 찾을 수 없습니다.");
        }
        WorldSettingDetailDto d = new WorldSettingDetailDto();
        d.setSettingId(row.getSettingId());
        d.setNovelId(row.getNovelId());
        d.setCategory(row.getCategory());
        d.setTitle(row.getTitle());
        d.setContent(row.getContent());
        d.setRelations(mapper.findRelations(row.getSettingId()));
        return d;
    }
}
