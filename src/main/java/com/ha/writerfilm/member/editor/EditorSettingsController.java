package com.ha.writerfilm.member.editor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ha.writerfilm.common.security.SecurityUtil;

/**
 * 에디터·자동 저장 설정 API (설계서 6 환경 설정, DB변경_v4.6 Q7).
 *
 * <pre>
 * GET /api/members/me/editor-settings
 * PUT /api/members/me/editor-settings  {fontFamily, fontSize, lineHeight, editorWidth, autosaveDelayMs}
 *   fontFamily: SANS | SERIF | MONO, fontSize 12~28, lineHeight 1.2~3.0, editorWidth 560~1200, autosaveDelayMs 500~10000
 *   범위를 벗어나면 400
 * </pre>
 */
@RestController
@RequestMapping("/api/members/me/editor-settings")
public class EditorSettingsController {
    private final EditorSettingsService service;

    public EditorSettingsController(EditorSettingsService service) {
        this.service = service;
    }

    @GetMapping
    public EditorSettings get() {
        return service.get(SecurityUtil.currentMemberId());
    }

    @PutMapping
    public EditorSettings update(@RequestBody EditorSettings request) {
        return service.update(SecurityUtil.currentMemberId(), request);
    }
}
