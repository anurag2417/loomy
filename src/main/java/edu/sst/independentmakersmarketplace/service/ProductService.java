package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPageResponse;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.ProductNotFoundException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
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
public class ProductService {

	private final ProductRepository productRepository;
	private final SellerProfileRepository sellerProfileRepository;
	private final OwnershipService ownershipService;

	public ProductService(ProductRepository productRepository, SellerProfileRepository sellerProfileRepository,
			OwnershipService ownershipService) {
		this.productRepository = productRepository;
		this.sellerProfileRepository = sellerProfileRepository;
		this.ownershipService = ownershipService;
	}

	public ProductResponse create(ProductCreateRequest request) {
		SellerProfile owner = findOwnedProfile(request.sellerProfileId());
		Product product = new Product(request.productName().trim(), request.description().trim(),
				normalizeTags(request.categoryTags()), owner);
		return toResponse(productRepository.save(product));
	}

	@Transactional(readOnly = true)
	public ProductPageResponse findAll(Pageable pageable) {
		return toPageResponse(productRepository.findAll(pageable));
	}

	@Transactional(readOnly = true)
	public ProductResponse findById(Long id) {
		return toResponse(findProduct(id));
	}

	public ProductResponse replace(Long id, ProductReplaceRequest request) {
		Product product = findProduct(id);
		ownershipService.requireOwner(product.getOwner());
		SellerProfile owner = findOwnedProfile(request.sellerProfileId());
		product.setProductName(request.productName().trim());
		product.setDescription(request.description().trim());
		product.setCategoryTags(normalizeTags(request.categoryTags()));
		product.setOwner(owner);
		return toResponse(productRepository.save(product));
	}

	public ProductResponse patch(Long id, ProductPatchRequest request) {
		validatePatch(request);
		Product product = findProduct(id);
		ownershipService.requireOwner(product.getOwner());
		if (request.isProductNameSet()) {
			product.setProductName(request.getProductName().trim());
		}
		if (request.isDescriptionSet()) {
			product.setDescription(request.getDescription().trim());
		}
		if (request.isCategoryTagsSet()) {
			product.setCategoryTags(normalizeTags(request.getCategoryTags()));
		}
		if (request.isSellerProfileIdSet()) {
			product.setOwner(findOwnedProfile(request.getSellerProfileId()));
		}
		return toResponse(productRepository.save(product));
	}

	@Transactional(readOnly = true)
	public ProductPageResponse searchByTag(String tag, Pageable pageable) {
		return toPageResponse(productRepository.findDistinctByTag(normalizeTag(tag), pageable));
	}

	@Transactional(readOnly = true)
	public ProductPageResponse findByOwnerId(Long ownerId, Pageable pageable) {
		if (!sellerProfileRepository.existsById(ownerId)) {
			throw new SellerProfileNotFoundException("Seller profile " + ownerId + " was not found");
		}
		return toPageResponse(productRepository.findByOwner_Id(ownerId, pageable));
	}

	private Product findProduct(Long id) {
		return productRepository.findById(id)
				.orElseThrow(() -> new ProductNotFoundException("Product " + id + " was not found"));
	}

	private SellerProfile findOwnedProfile(Long profileId) {
		SellerProfile profile = sellerProfileRepository.findById(profileId)
				.orElseThrow(() -> new SellerProfileNotFoundException("Seller profile " + profileId + " was not found"));
		ownershipService.requireOwner(profile);
		return profile;
	}

	private ProductResponse toResponse(Product product) {
		return new ProductResponse(product.getId(), product.getProductName(), product.getDescription(),
				Set.copyOf(product.getCategoryTags()), product.getOwner().getId());
	}

	private ProductPageResponse toPageResponse(Page<Product> page) {
		List<ProductResponse> content = page.getContent().stream().map(this::toResponse).toList();
		boolean noMatches = page.getTotalElements() == 0;
		return new ProductPageResponse(content, page.getNumber(), page.getSize(), page.getTotalElements(),
				page.getTotalPages(), noMatches || page.isFirst(), noMatches || page.isLast());
	}

	private void validatePatch(ProductPatchRequest request) {
		if ((request.isProductNameSet() && request.getProductName() == null)
				|| (request.isDescriptionSet() && request.getDescription() == null)
				|| (request.isCategoryTagsSet() && request.getCategoryTags() == null)
				|| (request.isSellerProfileIdSet() && request.getSellerProfileId() == null)) {
			throw new InvalidRequestException("PATCH fields must not be null");
		}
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
