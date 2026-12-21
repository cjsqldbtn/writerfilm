package com.ha.writerfilm.member.dto;

/** 로그인 성공 결과 (컨트롤러 내부 전달용: 토큰은 헤더로, member는 본문으로 내려간다) */
public record LoginResult(String token, MemberResponse member) {
}
