package edu.sst.independentmakersmarketplace;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:firebase-auth;DB_CLOSE_DELAY=-1",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"marketplace.auth.enabled=true",
		"firebase.project-id="
})
@AutoConfigureMockMvc
@Import(FirebaseAuthenticationTests.MockFirebaseConfiguration.class)
class FirebaseAuthenticationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private FirebaseAuth firebaseAuth;

	@Test
	void requiresBearerTokenForMarketplaceApi() throws Exception {
		mockMvc.perform(get("/api/profiles")).andExpect(status().isUnauthorized());
	}

	@Test
	void acceptsVerifiedFirebaseIdToken() throws Exception {
		FirebaseToken token = mock(FirebaseToken.class);
		when(token.getUid()).thenReturn("maker-123");
		when(firebaseAuth.verifyIdToken("verified-token")).thenReturn(token);

		mockMvc.perform(get("/api/profiles").header("Authorization", "Bearer verified-token"))
				.andExpect(status().isOk());
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class MockFirebaseConfiguration {

		@Bean
		@Primary
		FirebaseAuth firebaseAuth() {
			return mock(FirebaseAuth.class);
		}
	}
}
