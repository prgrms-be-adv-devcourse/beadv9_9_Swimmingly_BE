package com.swimmingly.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.util.List;

/**
 * 모든 API의 공통 응답 형식. data와 errors는 null이면 응답에서 제외됩니다.
 */
@JsonPropertyOrder({"success", "code", "message", "data", "errors"})
public record ApiResponse<T>(
	boolean success,
	String code,
	String message,
	@JsonInclude(JsonInclude.Include.NON_NULL)
	T data,
	@JsonInclude(JsonInclude.Include.NON_NULL)
	List<ValidationError> errors
) {

	public static <T> ApiResponse<T> success(T data) {
		return success(SuccessStatus.OK, data);
	}

	public static <T> ApiResponse<T> success(SuccessStatus status, T data) {
		return new ApiResponse<>(true, status.getCode(), status.getMessage(), data, null);
	}

	public static ApiResponse<Void> error(ErrorCode errorCode) {
		return error(errorCode, null);
	}

	public static ApiResponse<Void> error(ErrorCode errorCode, List<ValidationError> errors) {
		return new ApiResponse<>(false, errorCode.getCode(), errorCode.getMessage(), null, errors);
	}
}
