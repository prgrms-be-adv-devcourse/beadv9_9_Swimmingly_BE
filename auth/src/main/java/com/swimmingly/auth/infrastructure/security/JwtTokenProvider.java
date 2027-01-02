package com.swimmingly.auth.infrastructure.security;

import com.swimmingly.auth.application.port.TokenProvider;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.time.Duration;
import java.time.Instant;
import java.util.List;


@Component
public class JwtTokenProvider implements TokenProvider {

	private final SecretKey secretKey;
	private final Duration accessTokenExpiration;

	// 설정 파일에서 키와 유효기간을 가져옴
	public JwtTokenProvider(
			@Value("${jwt.secret-key}") String secretKey,
			@Value("${jwt.access-token-expiration}") Duration accessTokenExpiration){

		// 문자열을 서명에 쓸 수 있는 키로 변환
		this.secretKey = Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));
		this.accessTokenExpiration = accessTokenExpiration;
	}

	@Override
	public String createAccessToken(Long userId, String role){
		Instant now = Instant.now();

		return Jwts.builder()
				.subject(userId.toString())
				.claim("role", role)
				.issuedAt(Date.from(now))
				.expiration(Date.from(now.plus(accessTokenExpiration)))
				.signWith(secretKey)
				.compact();
	}

	// 토큰을 검증하고 회원 정보를 꺼냄
	// 위조 또는 만료된 토큰이면 예외 발생
	public Authentication getAuthentication(String token){
		Claims claims = Jwts.parser()
				.verifyWith(secretKey)	// 우리 키로 서명했는지 확인
				.build()
				.parseSignedClaims(token)	// 서명과 만료 시각 검증
				.getPayload();

		Long userId = Long.valueOf(claims.getSubject());
		String role = claims.get("role", String.class);

		// 첫 번째 값이 @AuthenticationPrincipal로 들어감
		return UsernamePasswordAuthenticationToken.authenticated(
				userId, null, List.of(new SimpleGrantedAuthority("ROLE_" + role))
		);
	}


}
