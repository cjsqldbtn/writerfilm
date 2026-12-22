package com.ha.writerfilm.world;

import java.util.List;

import com.ha.writerfilm.world.dto.WorldCategoryDto;
import com.ha.writerfilm.world.dto.WorldRelationDto;
import com.ha.writerfilm.world.dto.WorldRelationRequest;
import com.ha.writerfilm.world.dto.WorldSettingDetailDto;
import com.ha.writerfilm.world.dto.WorldSettingRequest;
import com.ha.writerfilm.world.dto.WorldSettingSummaryDto;

/** 세계관 시트 (설계서 5.9) */
public interface WorldService {
    List<WorldSettingSummaryDto> getSettings(Long memberId, Long novelId, String category, String keyword);

    List<WorldCategoryDto> getCategories(Long memberId, Long novelId);

    WorldSettingDetailDto getSetting(Long memberId, Long settingId);

    WorldSettingDetailDto createSetting(Long memberId, Long novelId, WorldSettingRequest request);

    WorldSettingDetailDto updateSetting(Long memberId, Long settingId, WorldSettingRequest request);

    void deleteSetting(Long memberId, Long settingId);

    WorldRelationDto createRelation(Long memberId, Long sourceSettingId, WorldRelationRequest request);

    void deleteRelation(Long memberId, Long relationId);
}
