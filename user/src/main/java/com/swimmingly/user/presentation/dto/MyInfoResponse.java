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
		return new MyInfoResponse(result.userId(), result.nickname(), result.name(), result.phone(), result.role());
	}
}
