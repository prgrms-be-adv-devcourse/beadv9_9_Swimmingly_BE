package com.swimmingly.common.exception;

import com.swimmingly.common.response.ApiResponse;
import com.swimmingly.common.response.ErrorCode;
import com.swimmingly.common.response.ErrorStatus;
import com.swimmingly.common.response.ValidationError;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.Errors;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice
public class ExceptionAdvice extends ResponseEntityExceptionHandler {

	@ExceptionHandler(GeneralException.class)
	public ResponseEntity<ApiResponse<Void>> handleGeneralException(GeneralException e) {
		return toResponse(e.getErrorCode());
	}

	// 아래의 Exception 처리기가 500으로 바꾸지 않도록 다시 던져 Spring Security가 처리하게 합니다.
	@ExceptionHandler({AuthenticationException.class, AccessDeniedException.class})
	public void rethrowSecurityException(RuntimeException e) {
		throw e;
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse<Void>> handleUnexpectedException(Exception e) {
		log.error("처리하지 못한 예외가 발생했습니다.", e);
		return toResponse(ErrorStatus.INTERNAL_SERVER_ERROR);
	}

	// @Valid를 붙인 요청 객체의 검증 실패
	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(
		MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
		return toValidationResponse(e, toValidationErrors(e).toList(), headers, statusCode, request);
	}

	// @RequestParam, @PathVariable 등 파라미터에 직접 붙인 제약의 검증 실패
	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(
		HandlerMethodValidationException e, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
		// 반환값 검증 실패는 클라이언트의 입력 문제가 아니라 서버 오류입니다.
		if (e.isForReturnValue()) {
			return handleExceptionInternal(e, null, headers, statusCode, request);
		}
		List<ValidationError> errors = e.getParameterValidationResults().stream()
			.flatMap(this::toValidationErrors)
			.toList();
		return toValidationResponse(e, errors, headers, statusCode, request);
	}

	// 위에서 처리하지 않은 404, 405 등 Spring MVC 예외는 모두 이 메서드를 거칩니다. HTTP 상태는 그대로 둡니다.
	@Override
	protected ResponseEntity<Object> handleExceptionInternal(
		Exception e, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
		if (statusCode.is5xxServerError()) {
			log.error("Spring MVC 처리 중 서버 오류가 발생했습니다.", e);
		}
		return super.handleExceptionInternal(e, ApiResponse.error(toErrorStatus(statusCode)), headers, statusCode, request);
	}

	private ResponseEntity<Object> toValidationResponse(
		Exception e, List<ValidationError> errors, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
		return super.handleExceptionInternal(
			e, ApiResponse.error(ErrorStatus.BAD_REQUEST, errors), headers, statusCode, request);
	}

	private Stream<ValidationError> toValidationErrors(ParameterValidationResult result) {
		if (result instanceof ParameterErrors parameterErrors) {
			return toValidationErrors((Errors) parameterErrors);
		}
		String field = result.getMethodParameter().getParameterName();
		return result.getResolvableErrors().stream()
			.map(error -> new ValidationError(field, error.getDefaultMessage()));
	}

	private Stream<ValidationError> toValidationErrors(Errors errors) {
		return errors.getAllErrors().stream().map(this::toValidationError);
	}

	private ValidationError toValidationError(ObjectError error) {
		if (error instanceof FieldError fieldError) {
			// 타입 변환 실패의 기본 메시지에는 내부 클래스 이름이 들어 있어 노출하지 않습니다.
			String reason = fieldError.isBindingFailure() ? "형식이 올바르지 않습니다." : fieldError.getDefaultMessage();
			return new ValidationError(fieldError.getField(), reason);
		}
		return new ValidationError(error.getObjectName(), error.getDefaultMessage());
	}

	private ErrorStatus toErrorStatus(HttpStatusCode statusCode) {
		return Arrays.stream(ErrorStatus.values())
			.filter(status -> status.getHttpStatus().isSameCodeAs(statusCode))
			.findFirst()
			.orElse(statusCode.is4xxClientError() ? ErrorStatus.BAD_REQUEST : ErrorStatus.INTERNAL_SERVER_ERROR);
	}

	private ResponseEntity<ApiResponse<Void>> toResponse(ErrorCode errorCode) {
		return ResponseEntity.status(errorCode.getHttpStatus()).body(ApiResponse.error(errorCode));
	}
}
