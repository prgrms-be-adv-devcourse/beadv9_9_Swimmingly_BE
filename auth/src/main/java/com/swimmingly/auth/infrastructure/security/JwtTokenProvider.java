package com.swimmingly.auth.infrastructure.security;

import com.swimmingly.auth.application.TokenProvider;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.time.Duration;
import java.time.Instant;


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


}
