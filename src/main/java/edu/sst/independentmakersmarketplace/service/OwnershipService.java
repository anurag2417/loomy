package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.AccessForbiddenException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Links seller profiles to Firebase users. Checks are skipped when authentication is disabled for local development.
 */
@Service
public class OwnershipService {

	private final boolean authEnabled;

	public OwnershipService(@Value("${marketplace.auth.enabled:true}") boolean authEnabled) {
		this.authEnabled = authEnabled;
	}

	/** Returns the signed-in user's Firebase UID, or null when authentication is disabled. */
	public String currentUserUid() {
		if (!authEnabled) {
			return null;
		}
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !authentication.isAuthenticated()) {
			throw new AccessForbiddenException("A signed-in user is required");
		}
		return authentication.getName();
	}

	public void requireOwner(SellerProfile profile) {
		if (authEnabled && !currentUserUid().equals(profile.getOwnerUid())) {
			throw new AccessForbiddenException("You do not own seller profile " + profile.getId());
		}
	}
}
