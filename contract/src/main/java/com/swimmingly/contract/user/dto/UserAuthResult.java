package com.swimmingly.contract.user.dto;

public record UserAuthResult(
		Long userId,
		String role,
		boolean active // 회원 탈퇴 확인
) {
}
