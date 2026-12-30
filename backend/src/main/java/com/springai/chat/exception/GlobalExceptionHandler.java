package com.springai.chat.exception;

import org.springframework.web.HttpMediaTypeNotSupportedException;
import com.springai.chat.dto.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import com.google.genai.errors.ClientException;
import com.openai.errors.OpenAIIoException;
import java.io.InterruptedIOException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiError> handleValidationException(MethodArgumentNotValidException ex,
			HttpServletRequest request) {
		String message = ex.getBindingResult().getFieldErrors().stream().findFirst()
				.map(error -> error.getDefaultMessage()).orElse("Invalid request");
		return buildError(HttpStatus.BAD_REQUEST, message, request.getRequestURI());
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiError> handleInvalidJson(HttpMessageNotReadableException ex, HttpServletRequest request) {
		return buildError(HttpStatus.BAD_REQUEST, "Invalid JSON request body", request.getRequestURI());
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<ApiError> handleBadRequest(IllegalArgumentException ex, HttpServletRequest request) {
		return buildError(HttpStatus.BAD_REQUEST, ex.getMessage(), request.getRequestURI());
	}

	@ExceptionHandler(ClientException.class)
	public ResponseEntity<ApiError> handleGoogleApiException(ClientException ex, HttpServletRequest request) {

		String message = ex.getMessage();

		if (message != null && message.contains("429 RESOURCE_EXHAUSTED")) {

			log.warn("Google AI API quota exceeded.");

			return buildError(HttpStatus.TOO_MANY_REQUESTS,
					"AI service quota exceeded. Please try again " + "later or upload a smaller PDF.",
					request.getRequestURI());
		}

		log.warn("Google AI API request failed.");

		return buildError(HttpStatus.BAD_GATEWAY, "The external AI service could not process " + "your request.",
				request.getRequestURI());
	}
	
	@ExceptionHandler(OpenAIIoException.class)
	public ResponseEntity<ApiError> handleAiConnectionException(
	        OpenAIIoException ex,
	        HttpServletRequest request) {

	    Throwable cause = ex;

	    while (cause != null) {

	        if (cause instanceof InterruptedIOException
	                && cause.getMessage() != null
	                && cause.getMessage()
	                        .toLowerCase(java.util.Locale.ROOT)
	                        .contains("timeout")) {

	            log.warn("External AI provider timed out.");

	            return buildError(
	                    HttpStatus.GATEWAY_TIMEOUT,
	                    "The AI provider took too long to respond. "
	                    + "Please try again.",
	                    request.getRequestURI()
	            );
	        }

	        cause = cause.getCause();
	    }

	    log.warn("External AI provider connection failed.");

	    return buildError(
	            HttpStatus.BAD_GATEWAY,
	            "Unable to communicate with the AI provider. "
	            + "Please try again later.",
	            request.getRequestURI()
	    );
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiError> handleGeneralException(Exception ex, HttpServletRequest request) {
		log.error("Unexpected API error", ex);
		return buildError(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong while processing your request",
				request.getRequestURI());
	}

	private ResponseEntity<ApiError> buildError(HttpStatus status, String message, String path) {
		ApiError error = new ApiError(Instant.now(), status.value(), status.getReasonPhrase(), message, path);
		return ResponseEntity.status(status).body(error);
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ApiError> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex,
			HttpServletRequest request) {

		return buildError(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
				"Unsupported Content-Type. Please use multipart/form-data.", request.getRequestURI());
	}
	
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ApiError> handleFileSizeExceeded(
	        MaxUploadSizeExceededException ex,
	        HttpServletRequest request) {

	    return buildError(
	            HttpStatus.CONTENT_TOO_LARGE,
	            "PDF file exceeds the maximum allowed size of 10 MB.",
	            request.getRequestURI()
	    );
	}
}
