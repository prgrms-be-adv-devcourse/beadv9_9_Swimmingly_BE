package com.swimmingly.common.exception;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.swimmingly.common.response.ErrorStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

class ExceptionAdviceTest {

	private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
		.setControllerAdvice(new ExceptionAdvice())
		.build();

	@Test
	void GeneralException은_담긴_에러_코드로_응답한다() throws Exception {
		mockMvc.perform(get("/general"))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success").value(false))
			.andExpect(jsonPath("$.code").value("COMMON-003"))
			.andExpect(jsonPath("$.data").doesNotExist());
	}

	@Test
	void 요청_본문_검증_실패는_필드별_이유를_포함한다() throws Exception {
		mockMvc.perform(post("/validate").contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":0}"))
			.andExpect(status().isBadRequest())
			.andExpect(content().json("""
				{
				  "success": false,
				  "code": "COMMON-001",
				  "message": "입력값이 올바르지 않습니다.",
				  "errors": [{ "field": "quantity", "reason": "1 이상이어야 합니다." }]
				}
				""", JsonCompareMode.STRICT));
	}

	@Test
	void 파라미터_검증_실패는_파라미터_이름과_이유를_포함한다() throws Exception {
		mockMvc.perform(get("/param").param("size", "0"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("COMMON-001"))
			.andExpect(jsonPath("$.errors[0].field").value("size"))
			.andExpect(jsonPath("$.errors[0].reason").value("1 이상이어야 합니다."));
	}

	@Test
	void 타입_변환_실패는_내부_메시지를_노출하지_않는다() throws Exception {
		mockMvc.perform(get("/model").param("quantity", "abc"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("quantity"))
			.andExpect(jsonPath("$.errors[0].reason").value("형식이 올바르지 않습니다."));
	}

	@Test
	void 읽을_수_없는_본문은_errors_없이_400으로_응답한다() throws Exception {
		mockMvc.perform(post("/validate").contentType(MediaType.APPLICATION_JSON).content("{"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("COMMON-001"))
			.andExpect(jsonPath("$.errors").doesNotExist());
	}

	@Test
	void 지원하지_않는_메서드는_405로_응답한다() throws Exception {
		mockMvc.perform(post("/general"))
			.andExpect(status().isMethodNotAllowed())
			.andExpect(jsonPath("$.code").value("COMMON-006"));
	}

	@Test
	void 처리하지_못한_예외는_내부_메시지를_숨기고_500으로_응답한다() throws Exception {
		mockMvc.perform(get("/unexpected"))
			.andExpect(status().isInternalServerError())
			.andExpect(jsonPath("$.code").value("COMMON-005"))
			.andExpect(jsonPath("$.message").value("서버 오류가 발생했습니다."));
	}

	@Test
	void 인가_예외는_Security가_처리하도록_다시_던진다() {
		assertThatThrownBy(() -> mockMvc.perform(get("/denied")))
			.hasRootCauseInstanceOf(AccessDeniedException.class);
	}

	@RestController
	static class TestController {

		@GetMapping("/general")
		void general() {
			throw new GeneralException(ErrorStatus.FORBIDDEN);
		}

		@PostMapping("/validate")
		void validate(@Valid @RequestBody TestRequest request) {
		}

		@GetMapping("/param")
		void param(@RequestParam @Min(value = 1, message = "1 이상이어야 합니다.") int size) {
		}

		@GetMapping("/model")
		void model(@Valid TestRequest request) {
		}

		@GetMapping("/unexpected")
		void unexpected() {
			throw new IllegalStateException("내부 정보");
		}

		@GetMapping("/denied")
		void denied() {
			throw new AccessDeniedException("denied");
		}
	}

	record TestRequest(@Min(value = 1, message = "1 이상이어야 합니다.") int quantity) {
	}
}
