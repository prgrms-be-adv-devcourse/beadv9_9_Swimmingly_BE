package com.swimmingly.common.response;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * 여러 도메인이 함께 쓰는 공통 에러 코드
 */
@Getter
@RequiredArgsConstructor
public enum ErrorStatus implements ErrorCode {

	BAD_REQUEST(HttpStatus.BAD_REQUEST, "COMMON-001", "입력값이 올바르지 않습니다."),
	UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "COMMON-002", "인증이 필요합니다."),
	FORBIDDEN(HttpStatus.FORBIDDEN, "COMMON-003", "접근 권한이 없습니다."),
	NOT_FOUND(HttpStatus.NOT_FOUND, "COMMON-004", "요청한 리소스를 찾을 수 없습니다."),
	INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "COMMON-005", "서버 오류가 발생했습니다."),
	METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "COMMON-006", "지원하지 않는 HTTP 메서드입니다.");

	private final HttpStatus httpStatus;
	private final String code;
	private final String message;
}
