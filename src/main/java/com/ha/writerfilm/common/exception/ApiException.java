package com.ha.writerfilm.common.exception;

import org.springframework.http.HttpStatus;

import lombok.Getter;

/**
 * 비즈니스 규칙 위반 시 던지는 공통 예외. GlobalExceptionHandler가 status와 message로 응답한다.
 */
@Getter
public class ApiException extends RuntimeException {
    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public static ApiException badRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }

    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, message);
    }

    public static ApiException forbidden(String message) {
        return new ApiException(HttpStatus.FORBIDDEN, message);
    }

    /** 동시 수정 충돌, 중복 등록 등 */
    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, message);
    }
}
