package com.swimmingly;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "jwt.secret-key=test-only-jwt-secret-key-at-least-32-bytes")
class SwimminglyApplicationTests {

	@Test
	void contextLoads() {
	}

}
