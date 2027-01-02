package com.swimmingly.auth.application.dto;

public record SignupCommand(
		String loginId,
		String password,
		String nickname,
		String receiptId
) {
}
