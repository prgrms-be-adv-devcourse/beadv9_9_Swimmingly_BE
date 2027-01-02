package com.swimmingly.user.domain.exception;

import com.swimmingly.common.response.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;


@Getter
@RequiredArgsConstructor
public enum UserErrorStatus implements ErrorCode {

	DUPLICATE_NICKNAME(HttpStatus.CONFLICT, "USER-001", "이미 사용 중인 닉네임입니다."),
	ALREADY_REGISTERED(HttpStatus.CONFLICT, "USER-002", "이미 가입된 회원입니다."),
	USER_NOT_FOUND(HttpStatus.NOT_FOUND, "USER-003", "회원을 찾을 수 없습니다.");

	private final HttpStatus httpStatus;
	private final String code;
	private final String message;
}
