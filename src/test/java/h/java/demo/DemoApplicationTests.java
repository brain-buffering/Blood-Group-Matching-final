package h.java.demo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"hospital.accounts={\"test-hospital\":\"test-only-password-123456\",\"other-hospital\":\"other-only-password-789012\"}"
})
class DemoApplicationTests {

	@Test
	void contextLoads() {
	}

}
