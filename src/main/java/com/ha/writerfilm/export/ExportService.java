package com.ha.writerfilm.export;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

import com.ha.writerfilm.export.dto.ExportHistoryItem;
import com.ha.writerfilm.export.dto.ExportRequest;

/** 원고 내보내기 (설계서 5.14) */
public interface ExportService {
    /** 소유권, 옵션, 회차 선택을 검증하고 파일명/Content-Type을 정한다. 응답을 쓰기 전에 호출해 오류를 JSON으로 돌려준다. */
    ExportPlan prepare(Long memberId, Long novelId, ExportRequest request);

    /** 회차 본문을 하나씩 읽어 out에 쓰고, 다 쓰면 내보내기 이력을 한 건 기록한다 */
    void write(ExportPlan plan, OutputStream out) throws IOException;

    /** 작품의 최근 내보내기 이력 (최신순 최대 20건). 403/404는 prepare와 같음 */
    List<ExportHistoryItem> recentHistory(Long memberId, Long novelId);
}
