package edu.sst.independentmakersmarketplace.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public class SellerProfilePatchRequest {

	@Pattern(regexp = "(?s).*\\S.*")
	@Size(min = 2, max = 100)
	private String shopName;

	@Pattern(regexp = "(?s).*\\S.*")
	@Email
	@Size(max = 254)
	private String contactEmail;

	@Pattern(regexp = "(?s).*\\S.*")
	@Size(min = 5, max = 1000)
	private String shopDescription;

	@Size(max = 10)
	private Set<@NotBlank @Size(min = 1, max = 40) String> makerCategories;

	private boolean shopNameSet;
	private boolean contactEmailSet;
	private boolean shopDescriptionSet;
	private boolean makerCategoriesSet;

	@JsonSetter("shopName")
	public void setShopName(String shopName) {
		this.shopName = RequestFieldNormalizer.trim(shopName);
		shopNameSet = true;
	}

	public String getShopName() {
		return shopName;
	}

	@JsonSetter("contactEmail")
	public void setContactEmail(String contactEmail) {
		this.contactEmail = RequestFieldNormalizer.trim(contactEmail);
		contactEmailSet = true;
	}

	public String getContactEmail() {
		return contactEmail;
	}

	@JsonSetter("shopDescription")
	public void setShopDescription(String shopDescription) {
		this.shopDescription = RequestFieldNormalizer.trim(shopDescription);
		shopDescriptionSet = true;
	}

	public String getShopDescription() {
		return shopDescription;
	}

	@JsonSetter("makerCategories")
	public void setMakerCategories(Set<String> makerCategories) {
		this.makerCategories = RequestFieldNormalizer.trimTags(makerCategories);
		makerCategoriesSet = true;
	}

	public Set<String> getMakerCategories() {
		return makerCategories;
	}

	@JsonIgnore
	public boolean isShopNameSet() {
		return shopNameSet;
	}

	@JsonIgnore
	public boolean isContactEmailSet() {
		return contactEmailSet;
	}

	@JsonIgnore
	public boolean isShopDescriptionSet() {
		return shopDescriptionSet;
	}

	@JsonIgnore
	public boolean isMakerCategoriesSet() {
		return makerCategoriesSet;
	}
}
