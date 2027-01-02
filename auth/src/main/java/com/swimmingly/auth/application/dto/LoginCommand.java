package com.swimmingly.auth.application.dto;

public record LoginCommand(
		String loginId,
		String password
) {
}
