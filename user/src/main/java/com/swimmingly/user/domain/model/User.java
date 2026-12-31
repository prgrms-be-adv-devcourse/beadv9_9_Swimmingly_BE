package com.swimmingly.user.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

/**
 회원. 구매자와 판매자가 동일 계정
 */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 50)
	private String name;

	@Column(nullable = false, length = 20)
	private String phone;

	// 만 14세 이상인지 확인할 때 씁니다.
	@Column(nullable = false)
	private LocalDate birthDate;

	@Column(nullable = false, unique = true, length = 30)
	private String nickname;

	// 동일인 식별값(DI)의 HMAC-SHA256 해시
	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(nullable = false, unique = true, length = 64)
	private String diHash;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private UserRole role;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private UserStatus status;

	// 탈퇴한 시각
	private Instant withdrawnAt;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@UpdateTimestamp
	@Column(nullable = false)
	private Instant updatedAt;

	@Column(nullable = false)
	private Instant termsAgreedAt;


	// user 생성
	public static User create(String name, String phone, LocalDate birthDate, String nickname, String diHash, Instant termsAgreedAt){
		User user = new User();
		user.name = name;
		user.phone = phone;
		user.birthDate = birthDate;
		user.nickname = nickname;
		user.diHash = diHash;
		user.termsAgreedAt = termsAgreedAt;

		user.role = UserRole.USER;
		user.status = UserStatus.ACTIVE;

		return user;
	}
}
