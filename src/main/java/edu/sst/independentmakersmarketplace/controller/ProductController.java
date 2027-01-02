package edu.sst.independentmakersmarketplace.controller;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPageResponse;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.service.ProductService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/listings")
@Validated
public class ProductController {

	private final ProductService service;

	public ProductController(ProductService service) {
		this.service = service;
	}

	@PostMapping
	public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductCreateRequest request) {
		ProductResponse response = service.create(request);
		return ResponseEntity.created(URI.create("/api/listings/" + response.id())).body(response);
	}

	@GetMapping
	public ProductPageResponse findAll(
			@Min(0) @RequestParam(defaultValue = "0") int page,
			@Min(1) @Max(100) @RequestParam(defaultValue = "10") int size) {
		return service.findAll(pageable(page, size));
	}

	@GetMapping("/{id}")
	public ProductResponse findById(@Positive @PathVariable Long id) {
		return service.findById(id);
	}

	@PutMapping("/{id}")
	public ProductResponse replace(@Positive @PathVariable Long id,
			@Valid @RequestBody ProductReplaceRequest request) {
		return service.replace(id, request);
	}

	@PatchMapping("/{id}")
	public ProductResponse patch(@Positive @PathVariable Long id,
			@Valid @RequestBody ProductPatchRequest request) {
		return service.patch(id, request);
	}

	@GetMapping("/search")
	public ProductPageResponse searchByTag(
			@NotBlank @RequestParam String tag,
			@Min(0) @RequestParam(defaultValue = "0") int page,
			@Min(1) @Max(100) @RequestParam(defaultValue = "10") int size) {
		return service.searchByTag(tag, pageable(page, size));
	}

	@GetMapping("/by-owner/{ownerId}")
	public ProductPageResponse findByOwnerId(
			@Positive @PathVariable Long ownerId,
			@Min(0) @RequestParam(defaultValue = "0") int page,
			@Min(1) @Max(100) @RequestParam(defaultValue = "10") int size) {
		return service.findByOwnerId(ownerId, pageable(page, size));
	}

	private Pageable pageable(int page, int size) {
		return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
	}
}
