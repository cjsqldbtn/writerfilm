package com.ha.writerfilm.member.dto;

import com.ha.writerfilm.member.MemberPolicy;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 비밀번호 변경 요청 */
@Getter
@Setter
public class ChangePasswordRequest {
    @NotBlank(message = "현재 비밀번호를 입력해 주세요.")
    private String currentPassword;

    @NotBlank(message = "새 비밀번호를 입력해 주세요.")
    @Size(min = MemberPolicy.PASSWORD_MIN_LENGTH, message = "비밀번호는 최소 8자 이상이어야 합니다.")
    private String newPassword;
}
