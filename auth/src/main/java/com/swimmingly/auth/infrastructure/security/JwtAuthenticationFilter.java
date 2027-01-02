package com.swimmingly.auth.infrastructure.security;


import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private static final String BEARER_PREFIX = "Bearer ";
	private final JwtTokenProvider jwtTokenProvider;

	@Override
	protected void doFilterInternal(HttpServletRequest request,
									HttpServletResponse response,
									FilterChain filterChain) throws ServletException, IOException{
		// 1. 헤더에서 토큰 꺼내기
		String header = request.getHeader(HttpHeaders.AUTHORIZATION);

		if(header != null && header.startsWith(BEARER_PREFIX)){
			String token = header.substring(BEARER_PREFIX.length());
			try{
				// 2. 검증 후 SecurityContext에 저장
				SecurityContext context = SecurityContextHolder.createEmptyContext();
				context.setAuthentication(jwtTokenProvider.getAuthentication(token));
				SecurityContextHolder.setContext(context);
			}catch (JwtException | IllegalArgumentException e){
				// 잘못된 토큰이면 로그인하지 않은 상태로 둠
				SecurityContextHolder.clearContext();
			}
		}

		// 3. 다음 단계로 넘기기
		filterChain.doFilter(request, response);
	}

}
