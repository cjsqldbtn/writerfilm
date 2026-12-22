package com.ha.writerfilm.export;

import java.io.IOException;
import java.io.OutputStream;

import com.ha.writerfilm.export.dto.ExportRequest;

/** 원고 내보내기 (설계서 5.14) */
public interface ExportService {
    /** 소유권, 옵션, 회차 선택을 검증하고 파일명/Content-Type을 정한다. 응답을 쓰기 전에 호출해 오류를 JSON으로 돌려준다. */
    ExportPlan prepare(Long memberId, Long novelId, ExportRequest request);

    /** 회차 본문을 하나씩 읽어 out에 쓴다 */
    void write(ExportPlan plan, OutputStream out) throws IOException;
}
