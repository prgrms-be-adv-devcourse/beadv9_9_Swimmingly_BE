package com.swimmingly.auth.application;


import com.swimmingly.auth.application.dto.LoginCommand;
import com.swimmingly.auth.domain.exception.AuthErrorStatus;
import com.swimmingly.auth.domain.model.LocalAccount;
import com.swimmingly.auth.domain.repository.LocalAccountRepository;
import com.swimmingly.common.exception.GeneralException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LoginService {

	private final LocalAccountRepository localAccountRepository;
	private final PasswordEncoder passwordEncoder;

	@Transactional(readOnly = true)
	public Long login(LoginCommand command){

		// 1. 아이디로 계정 찾기, 없으면 예외
		LocalAccount localAccount = localAccountRepository.findByLoginId(command.loginId())
				.orElseThrow(() -> new GeneralException(AuthErrorStatus.INVALID_CREDENTIALS));

		// 2. 비밀번호 비교, 다르면 예외
		if(!passwordEncoder.matches(command.password(), localAccount.getPasswordHash())){
			throw new GeneralException(AuthErrorStatus.INVALID_CREDENTIALS);
		}

		// 3. 맞으면 회원 ID 반환
		return localAccount.getUserId();
	}
}
