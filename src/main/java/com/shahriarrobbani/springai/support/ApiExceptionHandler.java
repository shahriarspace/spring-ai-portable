package com.shahriarrobbani.springai.support;

import com.shahriarrobbani.springai.rag.EmbeddingModelMismatchException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class ApiExceptionHandler {

	@ExceptionHandler({ MethodArgumentNotValidException.class, HttpMessageNotReadableException.class })
	ProblemDetail handleInvalidRequest(Exception exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "The request is invalid.");
		problem.setTitle("Invalid request");
		problem.setProperty("code", "invalid_request");
		return problem;
	}

	@ExceptionHandler(EmbeddingModelMismatchException.class)
	ProblemDetail handleEmbeddingModelMismatch(EmbeddingModelMismatchException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
				"The index was built with a different embedding model or dimension set. Reindex with force=true to replace it.");
		problem.setTitle("Embedding model mismatch");
		problem.setProperty("code", "embedding_model_mismatch");
		return problem;
	}

}
