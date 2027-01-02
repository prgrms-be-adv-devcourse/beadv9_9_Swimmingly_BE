package com.swimmingly.user.application;

import com.swimmingly.common.exception.GeneralException;
import com.swimmingly.contract.user.dto.UserAuthResult;
import com.swimmingly.contract.user.dto.UserCreateRequest;
import com.swimmingly.contract.user.UserFacade;
import com.swimmingly.user.application.dto.MyInfoResult;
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

	// 회원 생성: 중복 확인 후 회원 ID 반환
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


	// 로그인에 필요한 회원 정보 조회: 권한과 탈퇴 여부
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

	// 내 정보 조회
	@Transactional(readOnly = true)
	public MyInfoResult getMyInfo(Long userId){

		User user = findUser(userId);
		return new MyInfoResult(
				user.getId(),
				user.getNickname(),
				user.getName(),
				user.getPhone(),
				user.getRole().name()
		);
	}
	// 회원을 찾고, 없으면 예외
	private User findUser(Long userId){
		return userRepository.findById(userId)
				.orElseThrow(() -> new GeneralException(UserErrorStatus.USER_NOT_FOUND));
	}

}
