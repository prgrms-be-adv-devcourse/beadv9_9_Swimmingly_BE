package com.swimmingly.common.response;

import org.springframework.http.HttpStatus;

/**
 * 에러 코드 형식. 도메인 에러는 각 도메인 모듈에서 이 인터페이스를 구현한 enum으로 관리합니다.
 */
public interface ErrorCode {

	HttpStatus getHttpStatus();

	String getCode();

	String getMessage();
}
