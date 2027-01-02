package com.swimmingly.auth.application.port;

public interface TokenProvider {

	// 로그인한 회원의 Access Token 발급
	String createAccessToken(Long userId, String role);
}
