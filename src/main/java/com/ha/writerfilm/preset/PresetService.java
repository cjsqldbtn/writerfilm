package com.ha.writerfilm.preset;

import java.util.List;

import com.ha.writerfilm.preset.dto.PresetDto;
import com.ha.writerfilm.preset.dto.PresetRequest;

/** 모바일 미리보기 플랫폼 프리셋 (설계서 5.13). 모든 작업은 로그인한 회원의 프리셋으로 제한된다. */
public interface PresetService {

    /** 프리셋 목록 (만든 순서). 하나도 없으면 기본 프리셋을 만든 뒤 돌려준다. */
    List<PresetDto> getPresets(Long memberId);

    PresetDto create(Long memberId, PresetRequest request);

    PresetDto update(Long memberId, Long presetId, PresetRequest request);

    /** 삭제. 마지막 하나는 삭제할 수 없고, 기본 프리셋을 지우면 가장 먼저 만든 프리셋이 기본이 된다. */
    void delete(Long memberId, Long presetId);

    /** 기본 프리셋 지정 (회원당 하나만 'Y') */
    List<PresetDto> setDefault(Long memberId, Long presetId);
}
