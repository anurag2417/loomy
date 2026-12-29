package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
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

	public ProductService(ProductRepository productRepository, SellerProfileRepository sellerProfileRepository) {
		this.productRepository = productRepository;
		this.sellerProfileRepository = sellerProfileRepository;
	}

	public ProductResponse create(ProductCreateRequest request) {
		SellerProfile owner = findOwner(request.sellerProfileId());
		Product product = new Product(request.productName().trim(), request.description().trim(),
				normalizeTags(request.categoryTags()), owner);
		return toResponse(productRepository.save(product));
	}

	@Transactional(readOnly = true)
	public List<ProductResponse> findAll() {
		return productRepository.findAll().stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public ProductResponse findById(Long id) {
		return toResponse(findProduct(id));
	}

	public ProductResponse replace(Long id, ProductReplaceRequest request) {
		Product product = findProduct(id);
		product.setProductName(request.productName().trim());
		product.setDescription(request.description().trim());
		product.setCategoryTags(normalizeTags(request.categoryTags()));
		product.setOwner(findOwner(request.sellerProfileId()));
		return toResponse(productRepository.save(product));
	}

	public ProductResponse patch(Long id, ProductPatchRequest request) {
		Product product = findProduct(id);
		if (request.productName() != null) {
			product.setProductName(request.productName().trim());
		}
		if (request.description() != null) {
			product.setDescription(request.description().trim());
		}
		if (request.categoryTags() != null) {
			product.setCategoryTags(normalizeTags(request.categoryTags()));
		}
		if (request.sellerProfileId() != null) {
			product.setOwner(findOwner(request.sellerProfileId()));
		}
		return toResponse(productRepository.save(product));
	}

	@Transactional(readOnly = true)
	public List<ProductResponse> searchByTag(String tag) {
		return productRepository.findDistinctByTag(normalizeTag(tag)).stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public List<ProductResponse> findByOwnerId(Long ownerId) {
		if (!sellerProfileRepository.existsById(ownerId)) {
			throw new ResourceNotFoundException("Seller profile " + ownerId + " was not found");
		}
		return productRepository.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
	}

	private Product findProduct(Long id) {
		return productRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Product " + id + " was not found"));
	}

	private SellerProfile findOwner(Long ownerId) {
		return sellerProfileRepository.findById(ownerId)
				.orElseThrow(() -> new ResourceNotFoundException("Seller profile " + ownerId + " was not found"));
	}

	private ProductResponse toResponse(Product product) {
		return new ProductResponse(product.getId(), product.getProductName(), product.getDescription(),
				Set.copyOf(product.getCategoryTags()), product.getOwner().getId());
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
