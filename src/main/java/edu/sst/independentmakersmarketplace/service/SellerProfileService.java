package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional
public class SellerProfileService {

	private final SellerProfileRepository repository;

	public SellerProfileService(SellerProfileRepository repository) {
		this.repository = repository;
	}

	public SellerProfileResponse create(SellerProfileCreateRequest request) {
		String email = normalizeEmail(request.contactEmail());
		ensureEmailAvailable(email, null);
		SellerProfile profile = new SellerProfile(
				request.shopName().trim(),
				email,
				request.shopDescription().trim(),
				normalizeTags(request.makerCategories()));
		return toResponse(repository.save(profile));
	}

	@Transactional(readOnly = true)
	public List<SellerProfileResponse> findAll() {
		return repository.findAll().stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public SellerProfileResponse findById(Long id) {
		return toResponse(findProfile(id));
	}

	public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
		SellerProfile profile = findProfile(id);
		String email = normalizeEmail(request.contactEmail());
		ensureEmailAvailable(email, id);
		profile.setShopName(request.shopName().trim());
		profile.setContactEmail(email);
		profile.setShopDescription(request.shopDescription().trim());
		profile.setMakerCategories(normalizeTags(request.makerCategories()));
		return toResponse(repository.save(profile));
	}

	public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
		SellerProfile profile = findProfile(id);
		if (request.shopName() != null) {
			profile.setShopName(request.shopName().trim());
		}
		if (request.contactEmail() != null) {
			String email = normalizeEmail(request.contactEmail());
			ensureEmailAvailable(email, id);
			profile.setContactEmail(email);
		}
		if (request.shopDescription() != null) {
			profile.setShopDescription(request.shopDescription().trim());
		}
		if (request.makerCategories() != null) {
			profile.setMakerCategories(normalizeTags(request.makerCategories()));
		}
		return toResponse(repository.save(profile));
	}

	@Transactional(readOnly = true)
	public List<SellerProfileResponse> searchByTag(String tag) {
		return repository.findDistinctByTag(normalizeTag(tag)).stream().map(this::toResponse).toList();
	}

	private SellerProfile findProfile(Long id) {
		return repository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Seller profile " + id + " was not found"));
	}

	private void ensureEmailAvailable(String email, Long currentId) {
		repository.findByEmailIgnoreCase(email).ifPresent(existing -> {
			if (!existing.getId().equals(currentId)) {
				throw new ContactEmailConflictException("Contact email is already in use");
			}
		});
	}

	private SellerProfileResponse toResponse(SellerProfile profile) {
		return new SellerProfileResponse(profile.getId(), profile.getShopName(), profile.getContactEmail(),
				profile.getShopDescription(), Set.copyOf(profile.getMakerCategories()));
	}

	private String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private Set<String> normalizeTags(Set<String> tags) {
		Set<String> normalized = new LinkedHashSet<>();
		for (String tag : tags) {
			normalized.add(normalizeTag(tag));
		}
		return normalized;
	}

	private String normalizeTag(String tag) {
		if (tag == null || tag.isBlank()) {
			throw new InvalidRequestException("Tag must not be blank");
		}
		return tag.trim().toLowerCase(Locale.ROOT);
	}
}
