package edu.sst.independentmakersmarketplace;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Set;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:ownership;DB_CLOSE_DELAY=-1",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"marketplace.auth.enabled=true",
		"firebase.project-id="
})
@AutoConfigureMockMvc
@Import(FirebaseAuthenticationTests.MockFirebaseConfiguration.class)
class OwnershipTests {

	private static final String ALICE = "alice";
	private static final String BOB = "bob";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private FirebaseAuth firebaseAuth;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private SellerProfileRepository sellerProfileRepository;

	@BeforeEach
	void setUp() throws Exception {
		productRepository.deleteAll();
		sellerProfileRepository.deleteAll();
		for (String uid : new String[] {ALICE, BOB}) {
			FirebaseToken token = mock(FirebaseToken.class);
			when(token.getUid()).thenReturn(uid);
			when(firebaseAuth.verifyIdToken(uid)).thenReturn(token);
		}
	}

	@Test
	void onlyOwnerCanChangeProfile() throws Exception {
		long profileId = createProfile(ALICE);

		send(BOB, patch("/api/profiles/{id}", profileId), "{\"shopName\":\"Stolen\"}")
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.status").value(403))
				.andExpect(jsonPath("$.path").value("/api/profiles/" + profileId));
		send(BOB, put("/api/profiles/{id}", profileId), profileJson("stolen"))
				.andExpect(status().isForbidden());
		send(BOB, get("/api/profiles/{id}", profileId), null)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value("Shop alice"));

		send(ALICE, patch("/api/profiles/{id}", profileId), "{\"shopName\":\"Renamed\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value("Renamed"));
		send(ALICE, put("/api/profiles/{id}", profileId), profileJson(ALICE))
				.andExpect(status().isOk());
	}

	@Test
	void onlyShopOwnerCanCreateAndChangeListings() throws Exception {
		long aliceShop = createProfile(ALICE);

		send(BOB, post("/api/listings"), listingJson(aliceShop)).andExpect(status().isForbidden());
		long listingId = createListing(ALICE, aliceShop);

		send(BOB, patch("/api/listings/{id}", listingId), "{\"productName\":\"Stolen\"}")
				.andExpect(status().isForbidden());
		send(BOB, put("/api/listings/{id}", listingId), listingJson(aliceShop))
				.andExpect(status().isForbidden());
		send(BOB, get("/api/listings/{id}", listingId), null)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.productName").value("Tea mug"));

		send(ALICE, patch("/api/listings/{id}", listingId), "{\"productName\":\"Blue mug\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.productName").value("Blue mug"));
	}

	@Test
	void listingsCannotBeMovedIntoOrOutOfAnotherUsersShop() throws Exception {
		long aliceShop = createProfile(ALICE);
		long bobShop = createProfile(BOB);
		long listingId = createListing(ALICE, aliceShop);
		String moveToBob = "{\"sellerProfileId\":%d}".formatted(bobShop);

		send(ALICE, patch("/api/listings/{id}", listingId), moveToBob).andExpect(status().isForbidden());
		send(ALICE, put("/api/listings/{id}", listingId), listingJson(bobShop)).andExpect(status().isForbidden());
		send(BOB, patch("/api/listings/{id}", listingId), moveToBob).andExpect(status().isForbidden());
		send(BOB, put("/api/listings/{id}", listingId), listingJson(bobShop)).andExpect(status().isForbidden());

		send(ALICE, get("/api/listings/{id}", listingId), null)
				.andExpect(jsonPath("$.sellerProfileId").value(aliceShop));
	}

	@Test
	void profilesWithoutAnOwnerCannotBeChanged() throws Exception {
		long profileId = sellerProfileRepository.save(
				new SellerProfile("Old shop", "old@example.test", "Created before ownership", Set.of(), null)).getId();

		send(ALICE, patch("/api/profiles/{id}", profileId), "{\"shopName\":\"Claimed\"}")
				.andExpect(status().isForbidden());
		send(ALICE, post("/api/listings"), listingJson(profileId)).andExpect(status().isForbidden());
	}

	@Test
	void healthIsPublicAndUnknownPathsReturnNotFound() throws Exception {
		mockMvc.perform(get("/api/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));
		mockMvc.perform(get("/api/unknown")).andExpect(status().isUnauthorized());
		send(ALICE, get("/api/unknown"), null)
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.message").value("Path not found"))
				.andExpect(jsonPath("$.path").value("/api/unknown"));
	}

	private long createProfile(String uid) throws Exception {
		return idFromLocation(send(uid, post("/api/profiles"), profileJson(uid)).andExpect(status().isCreated()));
	}

	private long createListing(String uid, long profileId) throws Exception {
		return idFromLocation(send(uid, post("/api/listings"), listingJson(profileId)).andExpect(status().isCreated()));
	}

	private ResultActions send(String uid, MockHttpServletRequestBuilder request, String body) throws Exception {
		request.header("Authorization", "Bearer " + uid);
		if (body != null) {
			request.contentType("application/json").content(body);
		}
		return mockMvc.perform(request);
	}

	private String profileJson(String name) {
		return """
				{"shopName":"Shop %s","contactEmail":"%s@example.test","shopDescription":"Handmade goods","makerCategories":[]}
				""".formatted(name, name);
	}

	private String listingJson(long profileId) {
		return """
				{"productName":"Tea mug","description":"Handmade mug","categoryTags":[],"sellerProfileId":%d}
				""".formatted(profileId);
	}

	private long idFromLocation(ResultActions result) {
		String location = result.andReturn().getResponse().getHeader("Location");
		return Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
	}
}
