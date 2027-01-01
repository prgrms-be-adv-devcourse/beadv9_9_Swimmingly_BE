package com.swimmingly.contract.user;

import com.swimmingly.contract.user.dto.UserAuthResult;
import com.swimmingly.contract.user.dto.UserCreateRequest;

public interface UserFacade {

	// 회원을 생성하고 ID를 반환
	Long createUser(UserCreateRequest command);

	// 로그인에 필요한 회원 정보 조회
	UserAuthResult getUserAuth(Long userId);
}
