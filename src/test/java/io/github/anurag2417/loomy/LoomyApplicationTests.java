package io.github.anurag2417.loomy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class LoomyApplicationTests {

	@Test
	void contextLoads() {
	}

}
