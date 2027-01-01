package com.swimmingly.user.presentation;


import com.swimmingly.common.response.ApiResponse;
import com.swimmingly.user.application.UserService;
import com.swimmingly.user.presentation.dto.MyInfoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "User")
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

	private final UserService userService;

	@Operation(summary = "내 정보 조회")
	@GetMapping("/me")
	public ApiResponse<MyInfoResponse> getMyInfo(@AuthenticationPrincipal Long userId){

		return ApiResponse.success(MyInfoResponse.from(userService.getMyInfo(userId)));
	}
}
