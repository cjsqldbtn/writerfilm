package com.ha.writerfilm.preset;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.preset.dto.PresetDto;
import com.ha.writerfilm.preset.dto.PresetRequest;

@Service
public class PresetServiceImpl implements PresetService {
    private final PresetMapper mapper;

    public PresetServiceImpl(PresetMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * 목록 조회. 프리셋이 없으면(최초 사용) 회원 행을 잠근 뒤 다시 확인하고 기본 프리셋을 만든다.
     * 동시에 여러 번 열어도 한 번만 만들어지도록 쓰기 트랜잭션으로 둔다.
     */
    @Override
    @Transactional
    public List<PresetDto> getPresets(Long memberId) {
        List<PresetRow> rows = mapper.findByMember(memberId);
        if (!rows.isEmpty()) {
            return toDtos(rows);
        }
        lockMember(memberId);
        if (mapper.countByMember(memberId) == 0) {
            boolean first = true;
            for (PresetRow row : PresetDefaults.rows()) {
                row.setMemberId(memberId);
                row.setIsDefault(PresetRules.flag(first));
                mapper.insert(row);
                first = false;
            }
        }
        return toDtos(mapper.findByMember(memberId));
    }

    /** 생성: 같은 이름 불가(409), 회원당 최대 개수 제한. 첫 프리셋이면 기본으로 지정한다. */
    @Override
    @Transactional
    public PresetDto create(Long memberId, PresetRequest request) {
        PresetRow row = PresetRules.validate(request);
        lockMember(memberId);
        int count = mapper.countByMember(memberId);
        if (count >= PresetRules.MAX_PRESETS_PER_MEMBER) {
            throw ApiException.badRequest("프리셋은 최대 " + PresetRules.MAX_PRESETS_PER_MEMBER + "개까지 만들 수 있습니다.");
        }
        checkNameUnique(memberId, row.getPlatformName(), null);
        row.setMemberId(memberId);
        row.setIsDefault(PresetRules.flag(count == 0));
        mapper.insert(row);
        return load(memberId, row.getPresetId()).toDto();
    }

    @Override
    @Transactional
    public PresetDto update(Long memberId, Long presetId, PresetRequest request) {
        PresetRow row = PresetRules.validate(request);
        lockMember(memberId);
        load(memberId, presetId);
        checkNameUnique(memberId, row.getPlatformName(), presetId);
        row.setPresetId(presetId);
        row.setMemberId(memberId);
        if (mapper.update(row) == 0) {
            throw ApiException.notFound("프리셋을 찾을 수 없습니다.");
        }
        return load(memberId, presetId).toDto();
    }

    @Override
    @Transactional
    public void delete(Long memberId, Long presetId) {
        lockMember(memberId);
        PresetRow current = load(memberId, presetId);
        if (mapper.countByMember(memberId) <= 1) {
            throw ApiException.badRequest("프리셋은 최소 1개 이상 있어야 합니다.");
        }
        mapper.delete(memberId, presetId);
        if (PresetRules.FLAG_YES.equals(current.getIsDefault())) {
            Long firstId = mapper.findFirstId(memberId);
            if (firstId != null) {
                mapper.updateDefault(memberId, firstId);
            }
        }
    }

    /** 기본 프리셋 지정: 같은 트랜잭션에서 나머지를 'N'으로 바꾼다 (회원 행 잠금으로 직렬화) */
    @Override
    @Transactional
    public List<PresetDto> setDefault(Long memberId, Long presetId) {
        lockMember(memberId);
        load(memberId, presetId);
        mapper.updateDefault(memberId, presetId);
        return toDtos(mapper.findByMember(memberId));
    }

    private void lockMember(Long memberId) {
        if (mapper.lockMember(memberId) == null) {
            throw ApiException.notFound("회원 정보를 찾을 수 없습니다.");
        }
    }

    /** 다른 회원의 프리셋은 존재 여부를 드러내지 않도록 404로 응답한다 */
    private PresetRow load(Long memberId, Long presetId) {
        PresetRow row = presetId == null ? null : mapper.findOne(memberId, presetId);
        if (row == null) {
            throw ApiException.notFound("프리셋을 찾을 수 없습니다.");
        }
        return row;
    }

    private void checkNameUnique(Long memberId, String name, Long excludeId) {
        if (mapper.countByName(memberId, PresetRules.nameKey(name), excludeId) > 0) {
            throw ApiException.conflict("같은 이름의 프리셋이 이미 있습니다: " + name);
        }
    }

    private static List<PresetDto> toDtos(List<PresetRow> rows) {
        return rows.stream().map(PresetRow::toDto).toList();
    }
}
