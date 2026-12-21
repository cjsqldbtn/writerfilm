package com.ha.writerfilm.member.dto;

import com.ha.writerfilm.member.MemberPolicy;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 최초 계정 설정 요청 */
@Getter
@Setter
public class SetupRequest {
    @NotBlank(message = "아이디를 입력해 주세요.")
    @Size(max = 50, message = "아이디는 50자 이하여야 합니다.")
    private String loginId;

    @NotBlank(message = "비밀번호를 입력해 주세요.")
    @Size(min = MemberPolicy.PASSWORD_MIN_LENGTH, message = "비밀번호는 최소 8자 이상이어야 합니다.")
    private String password;

    @NotBlank(message = "필명을 입력해 주세요.")
    @Size(max = MemberPolicy.PEN_NAME_MAX_LENGTH, message = "필명은 20자 이하여야 합니다.")
    private String penName;
}
