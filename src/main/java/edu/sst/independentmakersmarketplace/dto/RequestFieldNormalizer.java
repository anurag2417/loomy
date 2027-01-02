package edu.sst.independentmakersmarketplace.dto;

import java.util.LinkedHashSet;
import java.util.Set;

final class RequestFieldNormalizer {

	private RequestFieldNormalizer() {
	}

	static String trim(String value) {
		return value == null ? null : value.trim();
	}

	static Set<String> trimTags(Set<String> tags) {
		if (tags == null) {
			return null;
		}
		Set<String> trimmed = new LinkedHashSet<>();
		for (String tag : tags) {
			trimmed.add(trim(tag));
		}
		return trimmed;
	}
}
