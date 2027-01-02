package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record SellerProfileReplaceRequest(
		@NotBlank @Size(min = 2, max = 100) String shopName,
		@NotBlank @Email @Size(max = 254) String contactEmail,
		@NotBlank @Size(min = 5, max = 1000) String shopDescription,
		@NotNull @Size(max = 10) Set<@NotBlank @Size(min = 1, max = 40) String> makerCategories) {

	public SellerProfileReplaceRequest {
		shopName = RequestFieldNormalizer.trim(shopName);
		contactEmail = RequestFieldNormalizer.trim(contactEmail);
		shopDescription = RequestFieldNormalizer.trim(shopDescription);
		makerCategories = RequestFieldNormalizer.trimTags(makerCategories);
	}
}
