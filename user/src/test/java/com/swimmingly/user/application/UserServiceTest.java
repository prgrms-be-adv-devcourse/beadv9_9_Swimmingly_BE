package com.swimmingly.user.application;

import com.swimmingly.contract.user.dto.UserCreateRequest;
import com.swimmingly.user.domain.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.swimmingly.common.exception.GeneralException;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

	@Mock UserRepository userRepository;
	@InjectMocks UserService userService;

	private final UserCreateRequest request = new UserCreateRequest(
			"홍길동", "01012345678", LocalDate.of(2000, 1, 1), "길동", "di-hash", Instant.now());

	@Test
	void 닉네임이_중복이면_회원을_저장하지_않는다(){

		// given: 닉네임이 이미 있다고 가정
		given(userRepository.existsByNickname("길동")).willReturn(true);

		// when, then
		assertThatThrownBy(() -> userService.createUser(request))
				.isInstanceOf(GeneralException.class)
				.hasMessage("이미 사용 중인 닉네임입니다.");

		verify(userRepository, never()).save(any());
	}

	@Test
	void 이미_가입된_회원이면_저장하지_않는다(){
		// given: 가입된 회원이라고 가정
		given(userRepository.existsByDiHash("di-hash")).willReturn(true);

		// when, then
		assertThatThrownBy(() -> userService.createUser(request))
				.isInstanceOf(GeneralException.class)
				.hasMessage("이미 가입된 회원입니다.");

		verify(userRepository, never()).save(any());

	}
}
