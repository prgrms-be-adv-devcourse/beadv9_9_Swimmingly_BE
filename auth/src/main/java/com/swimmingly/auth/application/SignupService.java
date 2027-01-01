package com.swimmingly.auth.application;


import com.swimmingly.auth.application.dto.SignupCommand;
import com.swimmingly.auth.application.dto.VerifiedIdentity;
import com.swimmingly.auth.application.port.IdentityVerifier;
import com.swimmingly.auth.domain.exception.AuthErrorStatus;
import com.swimmingly.auth.domain.model.LocalAccount;
import com.swimmingly.auth.domain.repository.LocalAccountRepository;
import com.swimmingly.common.exception.GeneralException;
import com.swimmingly.contract.user.UserFacade;
import com.swimmingly.contract.user.dto.UserCreateRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class SignupService {

	private final LocalAccountRepository localAccountRepository;
	private final IdentityVerifier identityVerifier;
	private final UserFacade userFacade;
	private final PasswordEncoder passwordEncoder;

	@Transactional
	public Long signup(SignupCommand command){

		if(localAccountRepository.existsByLoginId(command.loginId())){
			throw new GeneralException(AuthErrorStatus.DUPLICATE_LOGIN_ID);
		}

		//본인인증 결과 조회
		VerifiedIdentity identity = identityVerifier.verify(command.receiptId());

		// 회원 생성
		Long userId = userFacade.createUser(new UserCreateRequest(
				identity.name(),
				identity.phone(),
				identity.birthDate(),
				command.nickname(),
				identity.diHash(),
				Instant.now()
		));

		// 비밀번호 해시로 변경
		String passwordHash = passwordEncoder.encode(command.password());

		// 로그인 계정 생성 및 저장, userId 반환
		LocalAccount localAccount = LocalAccount.create(userId, command.loginId(), passwordHash);
		localAccountRepository.save(localAccount);

		return userId;
	}
}
