package com.swimmingly.auth.infrastructure.security;

import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;


import java.time.Duration;

import io.jsonwebtoken.security.SignatureException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;


class JwtTokenProviderTest {

	private static final String KEY = "test-only-jwt-secret-key-at-least-32-bytes";
	private static final String OTHER_KEY = "another-test-jwt-secret-key-at-least-32-bytes";

	@Test
	void 발급한_토큰에서_회원_ID와_권한을_꺼낸다() {
		JwtTokenProvider provider = new JwtTokenProvider(KEY, Duration.ofMinutes(30));

		String token = provider.createAccessToken(1L, "USER");
		Authentication authentication = provider.getAuthentication(token);

		assertThat(authentication.getPrincipal()).isEqualTo(1L);
		assertThat(authentication.getAuthorities())
				.extracting(GrantedAuthority::getAuthority)
				.containsExactly("ROLE_USER");
	}

	@Test
	void 만료된_토큰은_거절한다() {
		// 유효기간을 -1분으로 해서 이미 만료된 토큰을 만듦
		JwtTokenProvider provider = new JwtTokenProvider(KEY, Duration.ofMinutes(-1));
		String token = provider.createAccessToken(1L, "USER");

		assertThatThrownBy(() -> provider.getAuthentication(token))
				.isInstanceOf(ExpiredJwtException.class);
	}

	@Test
	void 다른_키로_만든_토큰은_거절한다() {
		JwtTokenProvider provider = new JwtTokenProvider(KEY, Duration.ofMinutes(30));
		JwtTokenProvider attacker = new JwtTokenProvider(OTHER_KEY, Duration.ofMinutes(30));
		String forged = attacker.createAccessToken(1L, "ADMIN");

		assertThatThrownBy(() -> provider.getAuthentication(forged))
				.isInstanceOf(SignatureException.class);
	}
}
