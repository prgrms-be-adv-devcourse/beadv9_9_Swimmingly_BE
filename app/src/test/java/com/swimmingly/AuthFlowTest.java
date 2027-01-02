package com.swimmingly;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.hamcrest.Matchers.not;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "jwt.secret-key=test-only-jwt-secret-key-at-least-32-bytes")
@AutoConfigureMockMvc
@Transactional
class AuthFlowTest {

	@Autowired MockMvc mockMvc;

	@Test
	void 토큰이_없으면_401을_응답한다() throws Exception {
		mockMvc.perform(get("/api/v1/users/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("COMMON-002"));
	}

	@Test
	void 가입하고_로그인한_토큰으로_내_정보를_조회한다() throws Exception {
		String token = signupAndLogin();

		mockMvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.nickname").value("테스트회원"))
				.andExpect(jsonPath("$.data.phone").value("010-****-5678"));
	}

	@Test
	void 일반_회원이_관리자_API를_호출하면_403을_응답한다() throws Exception {
		String token = signupAndLogin();

		mockMvc.perform(get("/api/v1/admin/test").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("COMMON-003"));
	}

	// 회원가입 후 로그인해서 토큰을 돌려줌
	private String signupAndLogin() throws Exception {
		mockMvc.perform(post("/api/v1/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "loginId": "flowtest",
								  "password": "password123!",
								  "nickname": "테스트회원",
								  "receiptId": "flow-test-1",
								  "termsAgreed": true
								}
								"""))
				.andExpect(status().isCreated());

		String response = mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "loginId": "flowtest",
								  "password": "password123!"
								}
								"""))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();

		return JsonPath.read(response, "$.data.accessToken");
	}

	@Test
	void 상품_조회는_토큰이_없어도_막지_않는다() throws Exception {
		mockMvc.perform(get("/api/v1/products"))
				.andExpect(status().is(not(401)));
		mockMvc.perform(get("/api/v1/products/1"))
				.andExpect(status().is(not(401)));
	}

	@Test
	void 상품_등록은_토큰이_없으면_401을_응답한다() throws Exception {
		mockMvc.perform(post("/api/v1/products"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void 경매_조회는_토큰이_없어도_막지_않는다() throws Exception {
		mockMvc.perform(get("/api/v1/auctions"))
				.andExpect(status().is(not(401)));
		mockMvc.perform(get("/api/v1/auctions/1"))
				.andExpect(status().is(not(401)));
	}
}