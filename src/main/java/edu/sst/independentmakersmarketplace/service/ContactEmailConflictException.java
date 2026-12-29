package edu.sst.independentmakersmarketplace.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class ContactEmailConflictException extends RuntimeException {

	public ContactEmailConflictException(String message) {
		super(message);
	}
}
