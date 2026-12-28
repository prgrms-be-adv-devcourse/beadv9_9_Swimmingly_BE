package com.swimmingly.common.response;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum SuccessStatus {

	OK(HttpStatus.OK, "OK", "요청이 성공했습니다."),
	CREATED(HttpStatus.CREATED, "CREATED", "리소스가 생성되었습니다.");

	private final HttpStatus httpStatus;
	private final String code;
	private final String message;
}
