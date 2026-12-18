package io.github.anurag2417.loomy;

import org.springframework.boot.SpringApplication;

public class TestLoomyApplication {

	public static void main(String[] args) {
		SpringApplication.from(LoomyApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
