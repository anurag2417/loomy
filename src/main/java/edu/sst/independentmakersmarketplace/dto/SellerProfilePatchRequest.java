package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record SellerProfilePatchRequest(
		@NotBlank @Size(max = 255) String shopName,
		@Email @Size(max = 320) String contactEmail,
		@NotBlank @Size(max = 2000) String shopDescription,
		Set<@NotBlank String> makerCategories) {
}
