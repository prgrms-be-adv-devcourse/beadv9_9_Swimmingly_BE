package com.swimmingly.auth.application;


import com.swimmingly.auth.application.dto.LoginCommand;
import com.swimmingly.auth.application.port.TokenProvider;
import com.swimmingly.auth.domain.exception.AuthErrorStatus;
import com.swimmingly.auth.domain.model.LocalAccount;
import com.swimmingly.auth.domain.repository.LocalAccountRepository;
import com.swimmingly.common.exception.GeneralException;
import com.swimmingly.contract.user.UserFacade;
import com.swimmingly.contract.user.dto.UserAuthResult;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LoginService {

	private final LocalAccountRepository localAccountRepository;
	private final PasswordEncoder passwordEncoder;

	private final UserFacade userFacade;
	private final TokenProvider tokenProvider;

	@Transactional(readOnly = true)
	public String login(LoginCommand command){

		// 1. 아이디로 계정 찾기, 없으면 예외
		LocalAccount localAccount = localAccountRepository.findByLoginId(command.loginId())
				.orElseThrow(() -> new GeneralException(AuthErrorStatus.INVALID_CREDENTIALS));

		// 2. 비밀번호 비교, 다르면 예외
		if(!passwordEncoder.matches(command.password(), localAccount.getPasswordHash())){
			throw new GeneralException(AuthErrorStatus.INVALID_CREDENTIALS);
		}

		// 3. 탈퇴 회원이면 예외
		UserAuthResult user = userFacade.getUserAuth(localAccount.getUserId());

		if(!user.active()){
			throw new GeneralException(AuthErrorStatus.WITHDRAWN_USER);
		}

		// 4. 토큰 발급
		return tokenProvider.createAccessToken
				(user.userId(), user.role());
	}
}
