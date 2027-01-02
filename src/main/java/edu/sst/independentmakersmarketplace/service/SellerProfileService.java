package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePageResponse;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.DuplicateSellerProfileEmailException;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
	private final OwnershipService ownershipService;

	public SellerProfileService(SellerProfileRepository repository, OwnershipService ownershipService) {
		this.repository = repository;
		this.ownershipService = ownershipService;
	}

	public SellerProfileResponse create(SellerProfileCreateRequest request) {
		String email = normalizeEmail(request.contactEmail());
		ensureEmailAvailable(email, null);
		SellerProfile profile = new SellerProfile(
				request.shopName().trim(),
				email,
				request.shopDescription().trim(),
				normalizeTags(request.makerCategories()),
				ownershipService.currentUserUid());
		return toResponse(saveProfile(profile));
	}

	@Transactional(readOnly = true)
	public SellerProfilePageResponse findAll(Pageable pageable) {
		return toPageResponse(repository.findAll(pageable));
	}

	@Transactional(readOnly = true)
	public SellerProfileResponse findById(Long id) {
		return toResponse(findProfile(id));
	}

	public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
		SellerProfile profile = findProfile(id);
		ownershipService.requireOwner(profile);
		String email = normalizeEmail(request.contactEmail());
		ensureEmailAvailable(email, id);
		profile.setShopName(request.shopName().trim());
		profile.setContactEmail(email);
		profile.setShopDescription(request.shopDescription().trim());
		profile.setMakerCategories(normalizeTags(request.makerCategories()));
		return toResponse(saveProfile(profile));
	}

	public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
		validatePatch(request);
		SellerProfile profile = findProfile(id);
		ownershipService.requireOwner(profile);
		if (request.isShopNameSet()) {
			profile.setShopName(request.getShopName().trim());
		}
		if (request.isContactEmailSet()) {
			String email = normalizeEmail(request.getContactEmail());
			ensureEmailAvailable(email, id);
			profile.setContactEmail(email);
		}
		if (request.isShopDescriptionSet()) {
			profile.setShopDescription(request.getShopDescription().trim());
		}
		if (request.isMakerCategoriesSet()) {
			profile.setMakerCategories(normalizeTags(request.getMakerCategories()));
		}
		return toResponse(saveProfile(profile));
	}

	@Transactional(readOnly = true)
	public SellerProfilePageResponse searchByTag(String tag, Pageable pageable) {
		return toPageResponse(repository.findDistinctByTag(normalizeTag(tag), pageable));
	}

	private SellerProfile findProfile(Long id) {
		return repository.findById(id)
				.orElseThrow(() -> new SellerProfileNotFoundException("Seller profile " + id + " was not found"));
	}

	private void ensureEmailAvailable(String email, Long currentId) {
		repository.findByEmailIgnoreCase(email).ifPresent(existing -> {
			if (!existing.getId().equals(currentId)) {
				throw new DuplicateSellerProfileEmailException("Contact email is already in use");
			}
		});
	}

	private SellerProfile saveProfile(SellerProfile profile) {
		try {
			return repository.saveAndFlush(profile);
		} catch (DataIntegrityViolationException exception) {
			if (isEmailConstraintViolation(exception)) {
				throw new DuplicateSellerProfileEmailException("Contact email is already in use");
			}
			throw exception;
		}
	}

	private boolean isEmailConstraintViolation(Throwable exception) {
		Throwable cause = exception;
		while (cause != null) {
			String message = cause.getMessage();
			if (message != null && message.toLowerCase(Locale.ROOT).contains("uk_seller_profiles_contact_email")) {
				return true;
			}
			cause = cause.getCause();
		}
		return false;
	}

	private SellerProfileResponse toResponse(SellerProfile profile) {
		return new SellerProfileResponse(profile.getId(), profile.getShopName(), profile.getContactEmail(),
				profile.getShopDescription(), Set.copyOf(profile.getMakerCategories()));
	}

	private SellerProfilePageResponse toPageResponse(Page<SellerProfile> page) {
		List<SellerProfileResponse> content = page.getContent().stream().map(this::toResponse).toList();
		boolean noMatches = page.getTotalElements() == 0;
		return new SellerProfilePageResponse(content, page.getNumber(), page.getSize(), page.getTotalElements(),
				page.getTotalPages(), noMatches || page.isFirst(), noMatches || page.isLast());
	}

	private void validatePatch(SellerProfilePatchRequest request) {
		if ((request.isShopNameSet() && request.getShopName() == null)
				|| (request.isContactEmailSet() && request.getContactEmail() == null)
				|| (request.isShopDescriptionSet() && request.getShopDescription() == null)
				|| (request.isMakerCategoriesSet() && request.getMakerCategories() == null)) {
			throw new InvalidRequestException("PATCH fields must not be null");
		}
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
		String normalized = tag.trim();
		if (normalized.length() > 40) {
			throw new InvalidRequestException("Tag must not exceed 40 characters");
		}
		return normalized.toLowerCase(Locale.ROOT);
	}
}
