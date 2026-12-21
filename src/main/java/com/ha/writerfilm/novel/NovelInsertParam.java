package com.ha.writerfilm.novel;

import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** INSERT용 파라미터 (selectKey로 novelId가 채워진다) */
@Getter
@Setter
@NoArgsConstructor
public class NovelInsertParam {
    private Long novelId;
    private Long memberId;
    private String title;
    private Long targetWordCount;
    private LocalDate deadline;
    private String status;
}
