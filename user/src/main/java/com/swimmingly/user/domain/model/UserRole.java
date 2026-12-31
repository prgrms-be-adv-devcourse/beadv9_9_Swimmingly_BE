package com.swimmingly.user.domain.model;

/**
 * 회원 권한. 판매자 자격은 Seller로 따로 관리합니다. 값을 바꾸면 users의 CHECK 제약도 함께 바꿉니다.
 */
public enum UserRole {

	USER,
	ADMIN
}
