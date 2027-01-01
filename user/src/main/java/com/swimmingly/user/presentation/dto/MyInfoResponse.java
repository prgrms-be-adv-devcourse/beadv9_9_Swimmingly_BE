package com.swimmingly.user.presentation.dto;


import com.swimmingly.user.application.dto.MyInfoResult;

public record MyInfoResponse(
		Long userId,
		String nickname,
		String name,
		String phone,
		String role
) {

	public static MyInfoResponse from(MyInfoResult result){
		return new MyInfoResponse(result.userId(), result.nickname(), result.name(), maskPhone(result.phone()), result.role());
	}

	// 전화번호 마스킹 처리
	private static String maskPhone(String phone){
		return phone.substring(0, 3) + "-****-" + phone.substring(phone.length() - 4);
	}
}
