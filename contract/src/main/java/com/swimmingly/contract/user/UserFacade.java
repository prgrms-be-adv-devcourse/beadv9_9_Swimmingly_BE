package com.swimmingly.contract.user;

import com.swimmingly.contract.user.dto.UserCreateRequest;

public interface UserFacade {

    // 회원을 생성하고 ID를 반환
    Long createUser(UserCreateRequest command);
}
