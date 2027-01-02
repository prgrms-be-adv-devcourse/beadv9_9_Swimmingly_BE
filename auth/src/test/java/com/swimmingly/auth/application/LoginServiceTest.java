package com.swimmingly.auth.application;


import com.swimmingly.auth.application.dto.LoginCommand;
import com.swimmingly.auth.application.port.TokenProvider;
import com.swimmingly.auth.domain.model.LocalAccount;
import com.swimmingly.auth.domain.repository.LocalAccountRepository;
import com.swimmingly.common.exception.GeneralException;
import com.swimmingly.contract.user.UserFacade;
import com.swimmingly.contract.user.dto.UserAuthResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class LoginServiceTest {

	@Mock LocalAccountRepository localAccountRepository;
	@Mock PasswordEncoder passwordEncoder;
	@Mock UserFacade userFacade;
	@Mock TokenProvider tokenProvider;
	@InjectMocks LoginService loginService;

	private final LoginCommand command = new LoginCommand("hong123", "password123!");
	private final LocalAccount account = LocalAccount.create(1L, "hong123", "hashed");

	@Test
	void 아이디와_비밀번호가_맞으면_토큰을_발급한다(){

		// given: 계정이 있고, 비밀번호가 맞고, 탈퇴하지 않은 회원

		given(localAccountRepository.findByLoginId("hong123")).willReturn(Optional.of(account));
		given(passwordEncoder.matches("password123!", "hashed")).willReturn(true);
		given(userFacade.getUserAuth(1L)).willReturn(new UserAuthResult(1L, "USER", true));
		given(tokenProvider.createAccessToken(1L, "USER")).willReturn("token");

		// when, then
		assertThat(loginService.login(command)).isEqualTo("token");
	}

	@Test
	void 비밀번호가_틀리면_토큰을_발급하지_않는다(){

		// given: 계정이 있고, 비밀번호가 틀림
		given(localAccountRepository.findByLoginId("hong123")).willReturn(Optional.of(account));
		given(passwordEncoder.matches("password123!", "hashed")).willReturn(false);

		assertThatThrownBy(() -> loginService.login(command))
				.isInstanceOf(GeneralException.class)
				.hasMessage("아이디 또는 비밀번호가 올바르지 않습니다.");
		verify(tokenProvider, never()).createAccessToken(any(), any());
	}

	@Test
	void 없는_아이디면_비밀번호가_틀렸을_때와_같은_오류가_난다(){

		LoginCommand unknown = new LoginCommand("unknown", "password123!");

		// given: 계정을 찾을 수 없음
		given(localAccountRepository.findByLoginId("unknown")).willReturn(Optional.empty());

		assertThatThrownBy(() -> loginService.login(unknown))
				.isInstanceOf(GeneralException.class)
				.hasMessage("아이디 또는 비밀번호가 올바르지 않습니다.");
		verify(tokenProvider, never()).createAccessToken(any(), any());
	}

	@Test
	void 탈퇴한_회원이면_토큰을_발급하지_않는다(){

		// given: 비밀번호는 맞지만 active가 false인 회원
		given(localAccountRepository.findByLoginId("hong123")).willReturn(Optional.of(account));
		given(passwordEncoder.matches("password123!", "hashed")).willReturn(true);
		given(userFacade.getUserAuth(1L)).willReturn(new UserAuthResult(1L, "USER", false));

		// when, then
		assertThatThrownBy(() -> loginService.login(command))
				.isInstanceOf(GeneralException.class)
				.hasMessage("탈퇴한 회원입니다.");
		verify(tokenProvider, never()).createAccessToken(any(), any());
	}

}
