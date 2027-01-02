package edu.sst.independentmakersmarketplace.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "seller_profiles", uniqueConstraints = {
		@UniqueConstraint(name = "uk_seller_profiles_contact_email", columnNames = "contact_email")
})
public class SellerProfile {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "shop_name", nullable = false, length = 100)
	private String shopName;

	@Column(name = "contact_email", nullable = false, length = 254)
	private String contactEmail;

	@Column(name = "shop_description", nullable = false, length = 1000)
	private String shopDescription;

	@ElementCollection
	@CollectionTable(name = "seller_profile_tags", joinColumns = @JoinColumn(name = "seller_profile_id"))
	@Column(name = "tag", nullable = false, length = 40)
	private Set<String> makerCategories = new LinkedHashSet<>();

	/** Firebase UID of the user who created the profile; null if it was created without authentication. */
	@Column(name = "owner_uid", length = 128, updatable = false)
	private String ownerUid;

	protected SellerProfile() {
	}

	public SellerProfile(String shopName, String contactEmail, String shopDescription, Set<String> makerCategories,
			String ownerUid) {
		this.shopName = shopName;
		this.contactEmail = contactEmail;
		this.shopDescription = shopDescription;
		this.makerCategories = new LinkedHashSet<>(makerCategories);
		this.ownerUid = ownerUid;
	}

	public Long getId() {
		return id;
	}

	public String getOwnerUid() {
		return ownerUid;
	}

	public String getShopName() {
		return shopName;
	}

	public void setShopName(String shopName) {
		this.shopName = shopName;
	}

	public String getContactEmail() {
		return contactEmail;
	}

	public void setContactEmail(String contactEmail) {
		this.contactEmail = contactEmail;
	}

	public String getShopDescription() {
		return shopDescription;
	}

	public void setShopDescription(String shopDescription) {
		this.shopDescription = shopDescription;
	}

	public Set<String> getMakerCategories() {
		return makerCategories;
	}

	public void setMakerCategories(Set<String> makerCategories) {
		this.makerCategories = new LinkedHashSet<>(makerCategories);
	}
}
