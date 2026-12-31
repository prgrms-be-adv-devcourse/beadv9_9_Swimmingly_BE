package com.swimmingly.auth.domain.exception;

import com.swimmingly.common.response.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum AuthErrorStatus implements ErrorCode {

    DUPLICATE_LOGIN_ID(HttpStatus.CONFLICT, "AUTH-001", "이미 사용 중인 아이디입니다.");

    private final HttpStatus httpStatus;
    private final String code;
    private final String message;
}
