package com.swimmingly.common.response;

/**
 * 검증에 실패한 필드와 이유
 */
public record ValidationError(String field, String reason) {
}
