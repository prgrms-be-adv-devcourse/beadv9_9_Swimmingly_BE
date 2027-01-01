package com.swimmingly.user.application;

import com.swimmingly.common.exception.GeneralException;
import com.swimmingly.contract.user.dto.UserAuthResult;
import com.swimmingly.contract.user.dto.UserCreateRequest;
import com.swimmingly.contract.user.UserFacade;
import com.swimmingly.user.domain.exception.UserErrorStatus;
import com.swimmingly.user.domain.model.User;
import com.swimmingly.user.domain.model.UserStatus;
import com.swimmingly.user.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService implements UserFacade {

	private final UserRepository userRepository;

	@Override
	@Transactional
	public Long createUser(UserCreateRequest request){

		if(userRepository.existsByNickname(request.nickname())){
			throw new GeneralException(UserErrorStatus.DUPLICATE_NICKNAME);
		}
		if(userRepository.existsByDiHash(request.diHash())){
			throw new GeneralException(UserErrorStatus.ALREADY_REGISTERED);
		}

		User user = User.create(
				request.name(),
				request.phone(),
				request.birthDate(),
				request.nickname(),
				request.diHash(),
				request.termsAgreedAt()
		);

		userRepository.save(user);

		return user.getId();

	}


	@Override
	@Transactional(readOnly = true)
	public UserAuthResult getUserAuth(Long userId){

		User user = userRepository.findById(userId)
				.orElseThrow(() -> new
						GeneralException(UserErrorStatus.USER_NOT_FOUND));

		return new UserAuthResult(
				user.getId(),
				user.getRole().name(),
				user.getStatus() == UserStatus.ACTIVE
		);
	}

}
