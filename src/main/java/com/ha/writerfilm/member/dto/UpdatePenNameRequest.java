package com.ha.writerfilm.member.dto;

import com.ha.writerfilm.member.MemberPolicy;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 필명 변경 요청 */
@Getter
@Setter
public class UpdatePenNameRequest {
    @NotBlank(message = "필명을 입력해 주세요.")
    @Size(max = MemberPolicy.PEN_NAME_MAX_LENGTH, message = "필명은 20자 이하여야 합니다.")
    private String penName;
}
