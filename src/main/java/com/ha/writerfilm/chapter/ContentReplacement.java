package com.ha.writerfilm.chapter;

import com.ha.writerfilm.chapter.dto.ChapterSaveResult;
import com.ha.writerfilm.common.text.TextDiff;

/**
 * 조건부 본문 교체 결과 ({@link ChapterService#replaceContent}). 자동 저장과 버전 복원이 함께 쓴다.
 *
 * @param novelId      회차의 작품 ID
 * @param oldContent   교체 직전 본문 (baseUpdatedAt 시점의 본문, null이면 빈 문자열)
 * @param oldWordCount 교체 직전 글자 수 (DB 저장값)
 * @param newContent   교체한 본문
 * @param changed      실제로 본문이 바뀌었는지 (같으면 저장·로그 없이 현재 토큰만 돌려준다)
 * @param diff         집필 로그에 기록한 추가/삭제 글자 수 (바뀌지 않았으면 NONE)
 * @param saved        저장 결과 (다음 저장의 수정 토큰 포함)
 */
public record ContentReplacement(Long novelId, String oldContent, int oldWordCount, String newContent,
        boolean changed, TextDiff.Result diff, ChapterSaveResult saved) {
}
