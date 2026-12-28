package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record ProductPatchRequest(
		@Pattern(regexp = "(?s).*\\S.*") @Size(max = 255) String productName,
		@Pattern(regexp = "(?s).*\\S.*") @Size(max = 2000) String description,
		Set<@Pattern(regexp = "(?s).*\\S.*") @Size(max = 100) String> categoryTags,
		@Positive Long sellerProfileId) {
}
