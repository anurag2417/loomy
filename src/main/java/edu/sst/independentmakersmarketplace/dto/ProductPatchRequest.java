package edu.sst.independentmakersmarketplace.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

public class ProductPatchRequest {

	@Pattern(regexp = "(?s).*\\S.*")
	@Size(min = 2, max = 100)
	private String productName;

	@Pattern(regexp = "(?s).*\\S.*")
	@Size(min = 5, max = 1000)
	private String description;

	@Size(max = 10)
	private Set<@NotBlank @Size(min = 1, max = 40) String> categoryTags;

	@Positive
	private Long sellerProfileId;

	private boolean productNameSet;
	private boolean descriptionSet;
	private boolean categoryTagsSet;
	private boolean sellerProfileIdSet;

	@JsonSetter("productName")
	public void setProductName(String productName) {
		this.productName = RequestFieldNormalizer.trim(productName);
		productNameSet = true;
	}

	public String getProductName() {
		return productName;
	}

	@JsonSetter("description")
	public void setDescription(String description) {
		this.description = RequestFieldNormalizer.trim(description);
		descriptionSet = true;
	}

	public String getDescription() {
		return description;
	}

	@JsonSetter("categoryTags")
	public void setCategoryTags(Set<String> categoryTags) {
		this.categoryTags = RequestFieldNormalizer.trimTags(categoryTags);
		categoryTagsSet = true;
	}

	public Set<String> getCategoryTags() {
		return categoryTags;
	}

	@JsonSetter("sellerProfileId")
	public void setSellerProfileId(Long sellerProfileId) {
		this.sellerProfileId = sellerProfileId;
		sellerProfileIdSet = true;
	}

	public Long getSellerProfileId() {
		return sellerProfileId;
	}

	@JsonIgnore
	public boolean isProductNameSet() {
		return productNameSet;
	}

	@JsonIgnore
	public boolean isDescriptionSet() {
		return descriptionSet;
	}

	@JsonIgnore
	public boolean isCategoryTagsSet() {
		return categoryTagsSet;
	}

	@JsonIgnore
	public boolean isSellerProfileIdSet() {
		return sellerProfileIdSet;
	}
}
