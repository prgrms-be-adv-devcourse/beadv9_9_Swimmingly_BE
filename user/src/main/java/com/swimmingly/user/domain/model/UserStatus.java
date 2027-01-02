package com.swimmingly.user.domain.model;

/**
 * 회원 상태. 값을 바꾸면 users의 CHECK 제약도 함께 바꿉니다.
 */
public enum UserStatus {

	ACTIVE,
	WITHDRAWN
}
