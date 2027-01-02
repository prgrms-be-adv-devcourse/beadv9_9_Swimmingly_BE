package com.swimmingly.auth.domain.exception;

import com.swimmingly.common.response.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum AuthErrorStatus implements ErrorCode {

	DUPLICATE_LOGIN_ID(HttpStatus.CONFLICT, "AUTH-001", "이미 사용 중인 아이디입니다."),
	INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "AUTH-002", "아이디 또는 비밀번호가 올바르지 않습니다."),
	WITHDRAWN_USER(HttpStatus.FORBIDDEN, "AUTH-003", "탈퇴한 회원입니다.");

	private final HttpStatus httpStatus;
	private final String code;
	private final String message;
}
