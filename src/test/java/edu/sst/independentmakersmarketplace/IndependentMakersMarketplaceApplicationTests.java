package edu.sst.independentmakersmarketplace;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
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
		mockMvc.perform(get("/api/profiles")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
		mockMvc.perform(get("/api/profiles/{id}", profileId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.contactEmail").value("clay@example.test"));
		mockMvc.perform(get("/api/profiles/search").param("tag", "CERAMICS"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)));
		mockMvc.perform(get("/api/profiles/search").param("tag", "textiles"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));

		MvcResult createdProduct = mockMvc.perform(post("/api/listings")
						.contentType("application/json")
						.content("""
								{"productName":"Glazed tea mug","description":"Handmade blue stoneware mug","categoryTags":["drinkware"],"sellerProfileId":%d}
								""".formatted(profileId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.sellerProfileId").value(profileId))
				.andReturn();
		long productId = idFromLocation(createdProduct.getResponse().getHeader("Location"));

		mockMvc.perform(get("/api/listings")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
		mockMvc.perform(get("/api/listings/{id}", productId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.productName").value("Glazed tea mug"));
		mockMvc.perform(get("/api/listings/search").param("tag", "DRINKWARE"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)));
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].sellerProfileId").value(profileId));

		mockMvc.perform(patch("/api/listings/{id}", productId)
						.contentType("application/json")
						.content("""
								{"description":"Refined blue mug","productName":null}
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

	private long idFromLocation(String location) {
		return Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
	}
}
