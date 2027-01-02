package edu.sst.independentmakersmarketplace;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:marketplace;DB_CLOSE_DELAY=-1",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"marketplace.auth.enabled=false"
})
@AutoConfigureMockMvc
class IndependentMakersMarketplaceApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private SellerProfileRepository sellerProfileRepository;

	@BeforeEach
	void clearMarketplace() {
		productRepository.deleteAll();
		sellerProfileRepository.deleteAll();
	}

	@Test
	void sellerAndProductApiSupportsCrudSearchAndOwnerLookups() throws Exception {
		MvcResult createdProfile = mockMvc.perform(post("/api/profiles")
						.contentType("application/json")
						.content("""
								{"shopName":"Clay Studio","contactEmail":"clay@example.test","shopDescription":"Makes ceramic kitchenware","makerCategories":["ceramics"]}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.shopName").value("Clay Studio"))
				.andReturn();
		long profileId = idFromLocation(createdProfile.getResponse().getHeader("Location"));

		mockMvc.perform(post("/api/profiles")
						.contentType("application/json")
						.content("""
								{"shopName":"Duplicate","contactEmail":"CLAY@example.test","shopDescription":"Another shop","makerCategories":["craft"]}
								"""))
				.andExpect(status().isConflict());
		mockMvc.perform(get("/api/profiles")).andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(10))
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.totalPages").value(1))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));
		mockMvc.perform(get("/api/profiles/{id}", profileId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.contactEmail").value("clay@example.test"));
		mockMvc.perform(get("/api/profiles/search").param("tag", "CERAMICS"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)));
		mockMvc.perform(get("/api/profiles/search").param("tag", "textiles"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));

		MvcResult createdProduct = mockMvc.perform(post("/api/listings")
						.contentType("application/json")
						.content("""
								{"productName":"Glazed tea mug","description":"Handmade blue stoneware mug","categoryTags":["drinkware"],"sellerProfileId":%d}
								""".formatted(profileId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.sellerProfileId").value(profileId))
				.andReturn();
		long productId = idFromLocation(createdProduct.getResponse().getHeader("Location"));

		mockMvc.perform(get("/api/listings")).andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)));
		mockMvc.perform(get("/api/listings/{id}", productId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.productName").value("Glazed tea mug"));
		mockMvc.perform(get("/api/listings/search").param("tag", "DRINKWARE"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)));
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].sellerProfileId").value(profileId));

		mockMvc.perform(patch("/api/listings/{id}", productId)
						.contentType("application/json")
						.content("""
								{"description":"Refined blue mug"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.productName").value("Glazed tea mug"))
				.andExpect(jsonPath("$.description").value("Refined blue mug"))
				.andExpect(jsonPath("$.categoryTags", hasSize(1)))
				.andExpect(jsonPath("$.sellerProfileId").value(profileId));
		mockMvc.perform(put("/api/listings/{id}", productId)
						.contentType("application/json")
						.content("""
								{"productName":"Tea cup","description":"Full replacement","categoryTags":["tableware"],"sellerProfileId":%d}
								""".formatted(profileId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.productName").value("Tea cup"));

		mockMvc.perform(patch("/api/profiles/{id}", profileId)
						.contentType("application/json")
						.content("""
								{"shopDescription":"Updated description"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value("Clay Studio"))
				.andExpect(jsonPath("$.makerCategories", hasSize(1)));
		mockMvc.perform(put("/api/profiles/{id}", profileId)
						.contentType("application/json")
						.content("""
								{"shopName":"Clay Studio Updated","contactEmail":"clay@example.test","shopDescription":"Replacement profile","makerCategories":["pottery"]}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value("Clay Studio Updated"));

		mockMvc.perform(post("/api/listings")
						.contentType("application/json")
						.content("""
								{"productName":"","description":"Invalid","categoryTags":["ceramics"],"sellerProfileId":%d}
								""".formatted(profileId)))
				.andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/listings/{id}", 999999))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 999999))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/listings")
						.contentType("application/json")
						.content("""
								{"productName":"Orphan","description":"No owner","categoryTags":["ceramics"],"sellerProfileId":999999}
								"""))
				.andExpect(status().isNotFound());
	}

	@Test
	void validatesTrimmedFieldsAndPatchNullsBeforeChangingStoredData() throws Exception {
		MvcResult createdProfile = mockMvc.perform(post("/api/profiles")
						.contentType("application/json")
						.content("""
								{"shopName":"  Clay Studio  ","contactEmail":" clay@example.test ","shopDescription":"  Handmade pottery  ","makerCategories":[]}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.shopName").value("Clay Studio"))
				.andExpect(jsonPath("$.makerCategories", hasSize(0)))
				.andReturn();
		long profileId = idFromLocation(createdProfile.getResponse().getHeader("Location"));

		mockMvc.perform(post("/api/profiles")
						.contentType("application/json")
						.content("""
								{"shopName":" x ","contactEmail":"invalid","shopDescription":"tiny","makerCategories":[""]}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.path").value("/api/profiles"))
				.andExpect(jsonPath("$.errors.shopName").exists());
		mockMvc.perform(post("/api/profiles")
						.contentType("application/json")
						.content("""
								{"shopName":"%s","contactEmail":"maker@example.test","shopDescription":"%s","makerCategories":["tag0","tag1","tag2","tag3","tag4","tag5","tag6","tag7","tag8","tag9","tag10"]}
								""".formatted("n".repeat(101), "d".repeat(1001))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.shopName").exists())
				.andExpect(jsonPath("$.errors.shopDescription").exists())
				.andExpect(jsonPath("$.errors.makerCategories").exists());

		mockMvc.perform(patch("/api/profiles/{id}", profileId)
						.contentType("application/json")
						.content("""
								{"shopName":null}
								"""))
				.andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/profiles/{id}", profileId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value("Clay Studio"));
		mockMvc.perform(patch("/api/profiles/{id}", profileId)
						.contentType("application/json")
						.content("""
								{"makerCategories":[]}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.makerCategories", hasSize(0)));
		mockMvc.perform(patch("/api/profiles/{id}", profileId)
						.contentType("application/json")
						.content("{}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value("Clay Studio"));

		MvcResult createdProduct = mockMvc.perform(post("/api/listings")
						.contentType("application/json")
						.content("""
								{"productName":"  Tea Mug  ","description":"  Blue stoneware mug  ","categoryTags":[],"sellerProfileId":%d}
								""".formatted(profileId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.productName").value("Tea Mug"))
				.andExpect(jsonPath("$.categoryTags", hasSize(0)))
				.andReturn();
		long productId = idFromLocation(createdProduct.getResponse().getHeader("Location"));

		mockMvc.perform(patch("/api/listings/{id}", productId)
						.contentType("application/json")
						.content("""
								{"description":null}
								"""))
				.andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/listings/{id}", productId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.description").value("Blue stoneware mug"));
		mockMvc.perform(patch("/api/listings/{id}", productId)
						.contentType("application/json")
						.content("""
								{"categoryTags":[]}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.categoryTags", hasSize(0)));

		mockMvc.perform(post("/api/listings")
						.contentType("application/json")
						.content("{malformed"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors").isMap());
		mockMvc.perform(get("/api/listings").param("page", "-1"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.page").exists());
		mockMvc.perform(get("/api/profiles").param("size", "101"))
				.andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/profiles/-1"))
				.andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/profiles/999999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.errors").isMap());
		mockMvc.perform(patch("/api/profiles"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.status").value(405));
		mockMvc.perform(post("/api/profiles")
						.contentType("text/plain")
						.content("not JSON"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.status").value(415));
	}

	@Test
	void paginatesCollectionsSearchAndOwnerResultsWithAccurateTotals() throws Exception {
		long firstProfileId = createProfile("First Studio", "first@example.test");
		createProfile("Second Studio", "second@example.test");
		mockMvc.perform(patch("/api/profiles/{id}", firstProfileId)
						.contentType("application/json")
						.content("""
								{"makerCategories":["ceramics"]}
								"""))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/profiles").param("page", "0").param("size", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(1))
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(false));
		mockMvc.perform(get("/api/profiles").param("page", "9").param("size", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.first").value(false))
				.andExpect(jsonPath("$.last").value(true));
		mockMvc.perform(get("/api/profiles/search").param("tag", "ceramics").param("size", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.totalPages").value(1));
		mockMvc.perform(get("/api/profiles/search").param("tag", "missing").param("page", "4"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.totalPages").value(0))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));

		createProduct(firstProfileId, "First listing");
		createProduct(firstProfileId, "Second listing");
		mockMvc.perform(get("/api/listings").param("page", "0").param("size", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.totalPages").value(2));
		mockMvc.perform(get("/api/listings/search").param("tag", "craft"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2));
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", firstProfileId).param("size", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.totalPages").value(2));
	}

	private long createProfile(String shopName, String email) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/profiles")
						.contentType("application/json")
						.content("""
								{"shopName":"%s","contactEmail":"%s","shopDescription":"Handmade goods","makerCategories":[]}
								""".formatted(shopName, email)))
				.andExpect(status().isCreated())
				.andReturn();
		return idFromLocation(result.getResponse().getHeader("Location"));
	}

	private void createProduct(long sellerProfileId, String productName) throws Exception {
		mockMvc.perform(post("/api/listings")
						.contentType("application/json")
						.content("""
								{"productName":"%s","description":"A handmade product","categoryTags":["craft"],"sellerProfileId":%d}
								""".formatted(productName, sellerProfileId)))
				.andExpect(status().isCreated());
	}

	private long idFromLocation(String location) {
		return Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
	}
}
