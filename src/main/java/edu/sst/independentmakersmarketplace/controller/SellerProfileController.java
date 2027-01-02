package edu.sst.independentmakersmarketplace.controller;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePageResponse;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.service.SellerProfileService;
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
@RequestMapping("/api/profiles")
@Validated
public class SellerProfileController {

	private final SellerProfileService service;

	public SellerProfileController(SellerProfileService service) {
		this.service = service;
	}

	@PostMapping
	public ResponseEntity<SellerProfileResponse> create(@Valid @RequestBody SellerProfileCreateRequest request) {
		SellerProfileResponse response = service.create(request);
		return ResponseEntity.created(URI.create("/api/profiles/" + response.id())).body(response);
	}

	@GetMapping
	public SellerProfilePageResponse findAll(
			@Min(0) @RequestParam(defaultValue = "0") int page,
			@Min(1) @Max(100) @RequestParam(defaultValue = "10") int size) {
		return service.findAll(pageable(page, size));
	}

	@GetMapping("/{id}")
	public SellerProfileResponse findById(@Positive @PathVariable Long id) {
		return service.findById(id);
	}

	@PutMapping("/{id}")
	public SellerProfileResponse replace(@Positive @PathVariable Long id,
			@Valid @RequestBody SellerProfileReplaceRequest request) {
		return service.replace(id, request);
	}

	@PatchMapping("/{id}")
	public SellerProfileResponse patch(@Positive @PathVariable Long id,
			@Valid @RequestBody SellerProfilePatchRequest request) {
		return service.patch(id, request);
	}

	@GetMapping("/search")
	public SellerProfilePageResponse searchByTag(
			@NotBlank @RequestParam String tag,
			@Min(0) @RequestParam(defaultValue = "0") int page,
			@Min(1) @Max(100) @RequestParam(defaultValue = "10") int size) {
		return service.searchByTag(tag, pageable(page, size));
	}

	private Pageable pageable(int page, int size) {
		return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
	}
}
