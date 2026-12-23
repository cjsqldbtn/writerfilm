package com.ha.writerfilm.member.editor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.exception.ApiException;

@Service
public class EditorSettingsServiceImpl implements EditorSettingsService {
    private final EditorSettingsMapper mapper;

    public EditorSettingsServiceImpl(EditorSettingsMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public EditorSettings get(Long memberId) {
        EditorSettings settings = mapper.findByMemberId(memberId);
        if (settings == null) {
            throw ApiException.notFound("회원 정보를 찾을 수 없습니다.");
        }
        return settings;
    }

    @Override
    @Transactional
    public EditorSettings update(Long memberId, EditorSettings request) {
        EditorSettings v = EditorSettingsPolicy.validate(request);
        int updated = mapper.update(memberId, v.getFontFamily(), v.getFontSize(), v.getLineHeight(),
                v.getEditorWidth(), v.getAutosaveDelayMs());
        if (updated == 0) {
            throw ApiException.notFound("회원 정보를 찾을 수 없습니다.");
        }
        return get(memberId);
    }
}
