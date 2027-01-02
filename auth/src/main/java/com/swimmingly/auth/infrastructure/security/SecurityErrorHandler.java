package com.swimmingly.auth.infrastructure.security;


import com.swimmingly.common.response.ApiResponse;
import com.swimmingly.common.response.ErrorCode;
import com.swimmingly.common.response.ErrorStatus;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class SecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

	private final JsonMapper jsonMapper;

	// 로그인하지 않았을 때: 401
	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
						 AuthenticationException e) throws IOException{
		write(response, ErrorStatus.UNAUTHORIZED);
	}

	// 로그인했지만 권한이 없을 때: 403
	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
					   AccessDeniedException e) throws IOException{
		write(response, ErrorStatus.FORBIDDEN);
	}

	private void write(HttpServletResponse response, ErrorCode errorCode) throws IOException{
		response.setStatus(errorCode.getHttpStatus().value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");

		response.getWriter().write(jsonMapper.writeValueAsString(ApiResponse.error(errorCode)));
	}

}
