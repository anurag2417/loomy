package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record SellerProfileReplaceRequest(
		@NotBlank @Size(max = 255) String shopName,
		@NotBlank @Email @Size(max = 320) String contactEmail,
		@NotBlank @Size(max = 2000) String shopDescription,
		@NotEmpty Set<@NotBlank @Size(max = 100) String> makerCategories) {
}
