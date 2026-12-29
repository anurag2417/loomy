package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record SellerProfilePatchRequest(
		@Pattern(regexp = "(?s).*\\S.*") @Size(max = 255) String shopName,
		@Email @Size(max = 320) String contactEmail,
		@Pattern(regexp = "(?s).*\\S.*") @Size(max = 2000) String shopDescription,
		Set<@Pattern(regexp = "(?s).*\\S.*") @Size(max = 100) String> makerCategories) {
}
