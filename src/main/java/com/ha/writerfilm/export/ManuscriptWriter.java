package com.ha.writerfilm.export;

import java.io.IOException;
import java.io.OutputStream;

import com.ha.writerfilm.export.dto.ExportChapter;

/**
 * 형식별 원고 문서 작성기. 새 형식(DOCX, PDF)은 이 인터페이스를 구현한 빈을 추가하면 서비스가 자동으로 사용한다.
 * 구현체는 상태가 없어야 한다.
 */
public interface ManuscriptWriter {
    ExportFormat format();

    /** 점 없는 확장자 (예: "txt") */
    String extension();

    /** 단일 파일 응답의 Content-Type (예: "text/plain; charset=UTF-8") */
    String contentType();

    /**
     * 회차들을 문서 하나로 쓴다. 회차별 분리 시에는 회차 하나씩 호출된다.
     * chapters는 순회할 때 본문을 읽어 오므로 한 번만 순회한다. out은 닫지 않는다.
     */
    void write(String novelTitle, Iterable<ExportChapter> chapters, ExportOptions options, OutputStream out)
            throws IOException;
}
