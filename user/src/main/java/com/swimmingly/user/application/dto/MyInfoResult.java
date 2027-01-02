package com.swimmingly.user.application.dto;

public record MyInfoResult(
		Long userId,
		String nickname,
		String name,
		String phone,
		String role
) {
}
