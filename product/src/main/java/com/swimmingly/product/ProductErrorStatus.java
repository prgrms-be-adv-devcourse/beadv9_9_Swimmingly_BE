package com.swimmingly.product;

import com.swimmingly.common.response.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ProductErrorStatus implements ErrorCode {

	OUT_OF_STOCK(HttpStatus.CONFLICT, "PRODUCT-001", "재고가 부족합니다.");

	private final HttpStatus httpStatus;
	private final String code;
	private final String message;
}
