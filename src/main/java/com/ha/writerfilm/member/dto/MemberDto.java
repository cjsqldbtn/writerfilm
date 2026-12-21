package com.ha.writerfilm.member.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MemberDto {
    Long memberId;
    String loginId;
    String passwordHash;
    String penName;
    String role;
}
