package com.swimmingly.common.exception;

import com.swimmingly.common.response.ErrorCode;
import lombok.Getter;

@Getter
public class GeneralException extends RuntimeException {

	private final ErrorCode errorCode;

	public GeneralException(ErrorCode errorCode) {
		super(errorCode.getMessage());
		this.errorCode = errorCode;
	}
}
