package com.swimmingly.auth.presentation.dto;

import com.swimmingly.auth.application.dto.SignupCommand;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignupRequest(
		@NotBlank(message = "아이디를 입력해 주세요.")
		@Size(min = 4, max = 20, message = "아이디는 4~20자로 입력해 주세요.")
		String loginId,

		@NotBlank(message = "비밀번호를 입력해 주세요.")
		@Size(min = 8, max = 30, message = "비밀번호는 8~30자로 입력해 주세요.")
		String password,

		@NotBlank(message = "닉네임을 입력해 주세요.")
		@Size(max = 10, message = "닉네임은 10자 이하로 입력해주세요.")
		String nickname,

		@NotBlank(message = "본인인증을 완료해 주세요.")
		@Size(max = 100, message = "본인인증 정보가 올바르지 않습니다.")
		String receiptId,

		@AssertTrue(message = "약관에 동의해 주세요.")
		boolean termsAgreed

) {
	public SignupCommand toCommand(){
		return new SignupCommand(loginId, password, nickname, receiptId);
	}
}
