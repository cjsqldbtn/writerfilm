package com.ha.writerfilm.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.security.MemberDetails;

import org.springframework.http.HttpStatus;

public final class SecurityUtil {
    private SecurityUtil() {
    }

    /** 인증된 현재 사용자의 MEMBER_ID. 인증 정보가 없으면 401. */
    public static Long currentMemberId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof MemberDetails details) {
            return details.getMemberId();
        }
        throw new ApiException(HttpStatus.UNAUTHORIZED, "인증이 필요합니다.");
    }
}
