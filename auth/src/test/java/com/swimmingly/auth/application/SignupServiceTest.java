package com.swimmingly.auth.application;


import com.swimmingly.auth.application.dto.SignupCommand;
import com.swimmingly.auth.application.dto.VerifiedIdentity;
import com.swimmingly.auth.application.port.IdentityVerifier;
import com.swimmingly.auth.domain.model.LocalAccount;
import com.swimmingly.auth.domain.repository.LocalAccountRepository;
import com.swimmingly.contract.user.UserFacade;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import com.swimmingly.common.exception.GeneralException;

@ExtendWith(MockitoExtension.class)
public class SignupServiceTest {

	// 가짜 객체
	@Mock LocalAccountRepository localAccountRepository;
	@Mock
	IdentityVerifier identityVerifier;
	@Mock UserFacade userFacade;
	@Mock PasswordEncoder passwordEncoder;
	// 진짜 객체: 위의 가짜 객체들을 넣어서 생성
	@InjectMocks SignupService signupService;

	private final SignupCommand command =
			new SignupCommand("hong123", "password123!", "길동", "test-1");

	@Test
	void 비밀번호를_해시로_바꿔_로그인_계정을_저장한다(){

		// given: 가짜 객체가 돌려줄 값 정하기

		// 본인인증을 조회하면 홍길동의 정보를 돌려줌
		given(identityVerifier.verify("test-1")).willReturn(
				new VerifiedIdentity("홍길동", "01012345678",
						LocalDate.of(2000, 1, 1), "di-hash")
		);

		// 어떤 값으로든 회원을 생성하면 userId로 1을 돌려줌
		given(userFacade.createUser(any())).willReturn(1L);

		// 비밀번호를 암호화하면 "hashed" 돌려줌
		given(passwordEncoder.encode("password123!")).willReturn("hashed");

		// when: 실행
		Long userId = signupService.signup(command);

		// then: 결과 확인
		// 생성된 회원의 ID를 돌려주는지 확인
		assertThat(userId).isEqualTo(1L);

		// save()에 전달된 LocalAccount를 꺼내기 위한 도구
		ArgumentCaptor<LocalAccount> captor =
				ArgumentCaptor.forClass(LocalAccount.class);

		// save()가 호출됐는지 확인
		verify(localAccountRepository).save(captor.capture());

		// 비밀번호가 해시로 저장됐는지 확인
		assertThat(captor.getValue().getPasswordHash()).isEqualTo("hashed");
	}

	@Test
	void 아이디가_중복이면_회원을_만들지_않는다(){

		// given: 아이디가 있다고 가정
		given(localAccountRepository.existsByLoginId("hong123")).willReturn(true);

		// when, then: 회원가입을 실행하면 예외가 발생하는지 확인
		assertThatThrownBy(() -> signupService.signup(command))
				.isInstanceOf(GeneralException.class)
				.hasMessage("이미 사용 중인 아이디입니다.");

		// 회원 생성과 로그인 계정 저장이 실행되지 않았는지 확인
		verify(userFacade, never()).createUser(any());
		verify(localAccountRepository, never()).save(any());

	}

}
