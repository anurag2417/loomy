package edu.sst.independentmakersmarketplace.exception;

import edu.sst.independentmakersmarketplace.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(SellerProfileNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleSellerProfileNotFound(
			SellerProfileNotFoundException exception, HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, exception.getMessage(), request, Map.of());
	}

	@ExceptionHandler(ProductNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleProductNotFound(
			ProductNotFoundException exception, HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, exception.getMessage(), request, Map.of());
	}

	@ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
	public ResponseEntity<ErrorResponse> handlePathNotFound(Exception exception, HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "Path not found", request, Map.of());
	}

	@ExceptionHandler(AccessForbiddenException.class)
	public ResponseEntity<ErrorResponse> handleAccessForbidden(
			AccessForbiddenException exception, HttpServletRequest request) {
		return response(HttpStatus.FORBIDDEN, exception.getMessage(), request, Map.of());
	}

	@ExceptionHandler(DuplicateSellerProfileEmailException.class)
	public ResponseEntity<ErrorResponse> handleDuplicateSellerProfileEmail(
			DuplicateSellerProfileEmailException exception, HttpServletRequest request) {
		return response(HttpStatus.CONFLICT, exception.getMessage(), request, Map.of());
	}

	@ExceptionHandler(InvalidRequestException.class)
	public ResponseEntity<ErrorResponse> handleInvalidRequest(
			InvalidRequestException exception, HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, exception.getMessage(), request, Map.of());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleBodyValidation(
			MethodArgumentNotValidException exception, HttpServletRequest request) {
		Map<String, String> errors = new LinkedHashMap<>();
		for (FieldError error : exception.getBindingResult().getFieldErrors()) {
			errors.putIfAbsent(error.getField(), error.getDefaultMessage());
		}
		return response(HttpStatus.BAD_REQUEST, "Request validation failed", request, errors);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ErrorResponse> handleParameterValidation(
			ConstraintViolationException exception, HttpServletRequest request) {
		Map<String, String> errors = new LinkedHashMap<>();
		exception.getConstraintViolations().forEach(violation -> {
			String parameterName = null;
			for (Path.Node node : violation.getPropertyPath()) {
				if (node.getName() != null) {
					parameterName = node.getName();
				}
			}
			if (parameterName != null) {
				errors.putIfAbsent(parameterName, violation.getMessage());
			}
		});
		return response(HttpStatus.BAD_REQUEST, "Request validation failed", request, errors);
	}

	@ExceptionHandler({
			HttpMessageNotReadableException.class,
			MissingServletRequestParameterException.class,
			MethodArgumentTypeMismatchException.class
	})
	public ResponseEntity<ErrorResponse> handleMalformedRequest(
			Exception exception, HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "Malformed or invalid request", request, Map.of());
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMethodNotSupported(
			HttpRequestMethodNotSupportedException exception, HttpServletRequest request) {
		return response(HttpStatus.METHOD_NOT_ALLOWED, exception.getMessage(), request, Map.of());
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMediaTypeNotSupported(
			HttpMediaTypeNotSupportedException exception, HttpServletRequest request) {
		return response(HttpStatus.UNSUPPORTED_MEDIA_TYPE, exception.getMessage(), request, Map.of());
	}

	@ExceptionHandler(org.springframework.web.ErrorResponseException.class)
	public ResponseEntity<ErrorResponse> handleFrameworkError(
			org.springframework.web.ErrorResponseException exception, HttpServletRequest request) {
		String message = exception.getBody().getDetail();
		if (message == null || message.isBlank()) {
			message = exception.getMessage();
		}
		return response(exception.getStatusCode(), message, request, Map.of());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> catchAll(Exception exception, HttpServletRequest request) {
		logger.error("Unhandled error processing request {}", request.getRequestURI(), exception);
		return response(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", request, Map.of());
	}

	private ResponseEntity<ErrorResponse> response(
			HttpStatusCode status, String message, HttpServletRequest request, Map<String, String> errors) {
		return ResponseEntity.status(status)
				.body(new ErrorResponse(status.value(), message, request.getRequestURI(), errors));
	}
}
