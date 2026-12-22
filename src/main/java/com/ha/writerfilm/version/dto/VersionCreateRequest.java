package com.ha.writerfilm.version.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 수동 버전 생성 요청. 서버에 저장된 현재 회차 본문을 버전으로 남긴다. */
@Getter
@Setter
@NoArgsConstructor
public class VersionCreateRequest {
    /** 버전 메모 (선택, 최대 500바이트) */
    private String memo;

    /**
     * 선택. 클라이언트가 보고 있는 본문의 수정 토큰. 주면 서버 값과 다를 때 409를 반환해,
     * 화면과 다른(다른 기기에서 바뀐) 본문으로 버전이 만들어지지 않게 한다.
     */
    private LocalDateTime baseUpdatedAt;
}
