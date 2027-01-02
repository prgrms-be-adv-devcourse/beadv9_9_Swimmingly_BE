package com.swimmingly.auth.presentation;


import com.swimmingly.auth.application.LoginService;
import com.swimmingly.auth.application.SignupService;
import com.swimmingly.auth.presentation.dto.LoginRequest;
import com.swimmingly.auth.presentation.dto.LoginResponse;
import com.swimmingly.auth.presentation.dto.SignupRequest;
import com.swimmingly.auth.presentation.dto.SignupResponse;
import com.swimmingly.common.response.ApiResponse;
import com.swimmingly.common.response.SuccessStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@Tag(name = "Auth")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AuthController {

	private final SignupService signupService;
	private final LoginService loginService;

	@Operation(summary = "일반 회원가입")
	@PostMapping("/users")
	public ResponseEntity<ApiResponse<SignupResponse>> signup(@Valid @RequestBody SignupRequest request){
		Long userId = signupService.signup(request.toCommand());
		return ResponseEntity.created(URI.create("/api/v1/users/me"))
				.body(ApiResponse.success(SuccessStatus.CREATED, new SignupResponse(userId)));
	}

	@Operation(summary = "일반 로그인")
	@PostMapping("/auth/login")
	public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request){
		String accessToken = loginService.login(request.toCommand());

		return ApiResponse.success(new LoginResponse(accessToken));
	}
}
