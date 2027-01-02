package com.swimmingly.auth.presentation.dto;

import com.swimmingly.auth.application.dto.LoginCommand;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(

		@NotBlank(message = "아이디를 입력해 주세요.")
		String loginId,

		@NotBlank(message = "비밀번호를 입력해 주세요.")
		String password
) {

	public LoginCommand toCommand(){
		return new LoginCommand(loginId, password);
	}
}
