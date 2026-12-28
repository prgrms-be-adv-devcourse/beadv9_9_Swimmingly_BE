package com.swimmingly.common.response;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class ApiResponseTest {

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	@Test
	void 성공_응답은_data를_포함한다() {
		String json = jsonMapper.writeValueAsString(ApiResponse.success(Map.of("orderId", 1024)));

		assertThat(json).isEqualTo(
			"{\"success\":true,\"code\":\"OK\",\"message\":\"요청이 성공했습니다.\",\"data\":{\"orderId\":1024}}");
	}

	@Test
	void 실패_응답은_data를_포함하지_않는다() {
		String json = jsonMapper.writeValueAsString(ApiResponse.error(ErrorStatus.NOT_FOUND));

		assertThat(json).isEqualTo(
			"{\"success\":false,\"code\":\"COMMON-004\",\"message\":\"요청한 리소스를 찾을 수 없습니다.\"}");
	}
}
