package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record ProductPatchRequest(
		@NotBlank @Size(max = 255) String productName,
		@NotBlank @Size(max = 2000) String description,
		Set<@NotBlank String> categoryTags,
		@Positive Long sellerProfileId) {
}
