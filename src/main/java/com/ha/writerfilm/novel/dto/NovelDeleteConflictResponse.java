package com.ha.writerfilm.novel.dto;

import java.util.List;

/**
 * 출판 계약이 있는 작품을 확인 없이 삭제하려 할 때의 409 응답 [N5].
 * 클라이언트는 경고를 띄우고 사용자가 확인하면 DELETE /api/novels/{novelId}?confirm=true로 다시 요청한다.
 */
public record NovelDeleteConflictResponse(int status, String message, String code, List<NovelContractDto> contracts) {
}
