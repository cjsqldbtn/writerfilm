package com.ha.writerfilm.export;

import java.util.List;

import com.ha.writerfilm.export.dto.ExportChapter;
import com.ha.writerfilm.export.dto.ExportRequest;

/** DOCX/PDF 테스트용 예제 원고 */
final class ExportSamples {
    private ExportSamples() {
    }

    static final String CHAPTER1 = "<p>비가 내리는 밤이었다. 그녀는 <strong>천천히</strong> 문을 열었다.</p>"
            + "<p><em>“누구세요?”</em> 목소리가 <u>떨렸다</u>. <s>아무도 없었다.</s></p>"
            + "<p></p>"
            + "<h2>작은 제목</h2>"
            + "<ul><li><p>첫 번째 단서: 젖은 발자국</p></li><li><p>두 번째 단서: <strong><em>깨진 유리</em></strong></p></li></ul>"
            + "<ol><li><p>문을 잠근다</p></li><li><p>불을 켠다</p></li></ol>"
            + "<blockquote><p>“기억은 언제나 비 냄새와 함께 돌아온다.”</p></blockquote>"
            + "<hr>"
            + "<p>English &amp; 한글 &lt;섞인&gt; 문장, 숫자 12345.<br>줄바꿈 다음 줄.</p>"
            + "<p>" + "띄어쓰기없이아주길게이어지는한국어문장이줄끝에서제대로넘어가는지확인합니다".repeat(4) + "</p>";

    static final String CHAPTER2 = "<p>다음 날 아침, 하늘은 거짓말처럼 맑았다.</p><p>그는 <code>code()</code>를 중얼거렸다.</p>";

    static List<ExportChapter> chapters() {
        return List.of(new ExportChapter(1L, 1, "첫번째 만남", CHAPTER1), new ExportChapter(2L, 2, "운명의 시작", CHAPTER2));
    }

    static ExportOptions options(String format) {
        ExportRequest r = new ExportRequest();
        r.setFormat(format);
        return ExportOptions.from(r);
    }
}
