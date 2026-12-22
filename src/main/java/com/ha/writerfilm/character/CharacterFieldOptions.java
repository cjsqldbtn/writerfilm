package com.ha.writerfilm.character;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.ha.writerfilm.common.exception.ApiException;

/**
 * 선택형(SELECT) 속성의 선택지 처리 (설계서 7.2: OPTIONS_DATA는 CLOB 텍스트로 저장하고 서버에서 검증).
 *
 * <p>저장 형식: 선택지를 줄바꿈('\n')으로 구분한 텍스트. 선택지가 없으면 NULL.
 */
public final class CharacterFieldOptions {
    public static final int MAX_OPTIONS = 50;
    /** 선택지 하나의 최대 글자 수 */
    public static final int MAX_OPTION_LENGTH = 100;

    private CharacterFieldOptions() {
    }

    /**
     * 요청 선택지 검증·정리. 앞뒤 공백을 제거하고 빈 항목은 버린다.
     * 선택형이 아니면 선택지를 저장하지 않으므로 빈 목록을 돌려준다.
     *
     * @throws ApiException 선택형인데 선택지가 없거나, 중복·줄바꿈·길이·개수 제한을 위반한 경우 400
     */
    public static List<String> normalize(CharacterFieldType type, List<String> options) {
        if (type != CharacterFieldType.SELECT) {
            return List.of();
        }
        Set<String> result = new LinkedHashSet<>();
        if (options != null) {
            for (String raw : options) {
                if (raw == null || raw.isBlank()) {
                    continue;
                }
                String option = raw.strip();
                if (option.indexOf('\n') >= 0 || option.indexOf('\r') >= 0) {
                    throw ApiException.badRequest("선택지에는 줄바꿈을 넣을 수 없습니다.");
                }
                if (option.codePointCount(0, option.length()) > MAX_OPTION_LENGTH) {
                    throw ApiException.badRequest("선택지는 " + MAX_OPTION_LENGTH + "자 이하로 입력해 주세요: " + option);
                }
                if (!result.add(option)) {
                    throw ApiException.badRequest("중복된 선택지가 있습니다: " + option);
                }
            }
        }
        if (result.isEmpty()) {
            throw ApiException.badRequest("선택형 속성은 선택지를 1개 이상 등록해 주세요.");
        }
        if (result.size() > MAX_OPTIONS) {
            throw ApiException.badRequest("선택지는 최대 " + MAX_OPTIONS + "개까지 등록할 수 있습니다.");
        }
        return List.copyOf(result);
    }

    /** 저장용 텍스트로 변환. 빈 목록이면 null */
    public static String serialize(List<String> options) {
        if (options == null || options.isEmpty()) {
            return null;
        }
        return String.join("\n", options);
    }

    /** 저장된 텍스트 파싱. 줄 단위로 나누고 공백 제거, 빈 줄·중복은 버린다 (null이면 빈 목록) */
    public static List<String> parse(String data) {
        if (data == null || data.isBlank()) {
            return List.of();
        }
        Set<String> result = new LinkedHashSet<>();
        for (String line : data.split("\\r?\\n|\\r")) {
            String option = line.strip();
            if (!option.isEmpty()) {
                result.add(option);
            }
        }
        return new ArrayList<>(result);
    }
}
